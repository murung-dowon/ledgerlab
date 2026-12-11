package kr.ac.hufs.ledgerlab.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * 통합 테스트. 발표 시연 순서를 화면 요청 그대로 처음부터 끝까지 실행합니다.
 * 가입 → 로그인 → 입금 → 매수 → 매도 → 마감 → 검산(일치) → 장애 주입 → 마감 → 검산(불일치) → 원인 추적 → 보정 → 마감 → 검산(일치)
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DemoScenarioTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@Test
	void 가입부터_보정까지_시연_흐름이_끊기지_않는다() throws Exception {
		mockMvc.perform(post("/signup").param("loginId", "demoflow").param("password", "password123").param("name", "시연"))
				.andExpect(redirectedUrl("/login"));
		MockHttpSession user = login("demoflow", "password123");
		MockHttpSession admin = login("admin", "admin1234");
		String accountNo = jdbcTemplate.queryForObject(
				"SELECT account_no FROM account JOIN member USING (member_id) WHERE login_id = 'demoflow'", String.class);

		ok(user, post("/account/deposit").param("amount", "10000000"));
		ok(user, post("/orders").param("stockCode", "005930").param("side", "BUY").param("quantity", "3"));
		ok(user, post("/orders").param("stockCode", "005930").param("side", "SELL").param("quantity", "1"));
		mockMvc.perform(get("/trade").session(user))
				.andExpect(content().string(containsString("+3주")))
				.andExpect(content().string(containsString("-1주")))
				.andExpect(content().string(containsString("+10,000,000원")));

		closeAndRecon(admin);
		recon(admin).andExpect(content().string(not(containsString(accountNo))));

		ok(admin, post("/admin/demo/fault").param("accountNo", accountNo).param("amount", "10000"));
		closeAndRecon(admin);
		recon(admin).andExpect(content().string(containsString(accountNo)));
		trace(admin, accountNo)
				.andExpect(content().string(containsString("처음 어긋난 날")))
				.andExpect(content().string(containsString("보정 전표 등록")));

		ok(admin, post("/admin/adjust").param("accountNo", accountNo).param("asset", "KRW")
				.param("amount", "10000").param("memo", "시연 보정"));
		trace(admin, accountNo)
				.andExpect(content().string(not(containsString("보정 전표 등록"))))
				.andExpect(content().string(containsString("현재 잔고와 원장 합계는 같습니다")));

		closeAndRecon(admin);
		recon(admin).andExpect(content().string(not(containsString(accountNo))));
		trace(admin, accountNo).andExpect(content().string(containsString("마지막 마감일 기준 일치")));
		mockMvc.perform(get("/account/history").session(user)).andExpect(content().string(containsString("보정")));
	}

	@Test
	void 보정과_가격_갱신은_운영자만_할_수_있다() throws Exception {
		mockMvc.perform(post("/signup").param("loginId", "demouser").param("password", "password123").param("name", "회원"));
		MockHttpSession user = login("demouser", "password123");

		mockMvc.perform(post("/admin/adjust").session(user)).andExpect(status().isForbidden());
		mockMvc.perform(post("/admin/prices").session(user)).andExpect(status().isForbidden());
	}

	@Test
	void 없는_자산을_추적하면_일치로_표시하지_않고_오류로_돌려보낸다() throws Exception {
		MockHttpSession admin = login("admin", "admin1234");
		mockMvc.perform(get("/admin/recon/trace").session(admin).param("accountNo", "100-000001").param("asset", "NOPE"))
				.andExpect(redirectedUrl("/admin"))
				.andExpect(flash().attribute("error", "INVALID_INPUT"));
	}

	private MockHttpSession login(String loginId, String password) throws Exception {
		return (MockHttpSession) mockMvc.perform(post("/login").param("loginId", loginId).param("password", password))
				.andExpect(status().is3xxRedirection()).andReturn().getRequest().getSession(false);
	}

	private void ok(MockHttpSession session, MockHttpServletRequestBuilder request) throws Exception {
		mockMvc.perform(request.session(session)).andExpect(flash().attributeExists("message"));
	}

	private void closeAndRecon(MockHttpSession admin) throws Exception {
		ok(admin, post("/admin/close"));
		mockMvc.perform(post("/admin/recon").session(admin)).andExpect(status().is3xxRedirection());
	}

	private ResultActions recon(MockHttpSession admin) throws Exception {
		return mockMvc.perform(get("/admin/recon").session(admin)).andExpect(status().isOk());
	}

	private ResultActions trace(MockHttpSession admin, String accountNo) throws Exception {
		return mockMvc.perform(get("/admin/recon/trace").session(admin).param("accountNo", accountNo).param("asset", "KRW"))
				.andExpect(status().isOk());
	}

}
