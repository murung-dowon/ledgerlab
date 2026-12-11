package kr.ac.hufs.ledgerlab.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import kr.ac.hufs.ledgerlab.ledger.CashService;
import kr.ac.hufs.ledgerlab.ledger.LoginMember;
import kr.ac.hufs.ledgerlab.ledger.MemberService;
import kr.ac.hufs.ledgerlab.ledger.SessionConst;

/**
 * 종목 화면 렌더링과 주문 요청 흐름 검증. 템플릿 이름이 틀리면 여기서 걸립니다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderControllerTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	MemberService memberService;

	@Autowired
	CashService cashService;

	MockHttpSession session;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@BeforeEach
	void setUp() {
		// 로컬 DB에서 가격을 갱신했어도 결과가 같도록 시드 가격으로 맞춥니다 (롤백됨)
		jdbcTemplate.update("UPDATE stock SET price = 70000 WHERE stock_code = '005930'");
		memberService.signup("web-test", "password123", "테스트");
		LoginMember me = memberService.login("web-test", "password123");
		cashService.deposit(me.accountId(), 100_000);
		session = new MockHttpSession();
		session.setAttribute(SessionConst.LOGIN_MEMBER, me);
	}

	@Test
	void 종목_목록과_상세_화면이_열린다() throws Exception {
		mockMvc.perform(get("/stocks").session(session))
				.andExpect(status().isOk())
				.andExpect(view().name("stocks"));
		mockMvc.perform(get("/stocks/005930").session(session))
				.andExpect(status().isOk())
				.andExpect(view().name("stock-detail"));
	}

	@Test
	void 매수하면_거래_화면으로_돌아가_체결_메시지를_보여준다() throws Exception {
		mockMvc.perform(post("/orders").session(session)
						.param("stockCode", "005930").param("side", "BUY").param("quantity", "1"))
				.andExpect(redirectedUrl("/trade"))
				.andExpect(flash().attributeExists("message", "orderId"));
	}

	@Test
	void 예수금이_부족하면_오류_코드를_담아_돌아간다() throws Exception {
		mockMvc.perform(post("/orders").session(session)
						.param("stockCode", "005930").param("side", "BUY").param("quantity", "2"))
				.andExpect(redirectedUrl("/trade"))
				.andExpect(flash().attribute("error", "INSUFFICIENT_CASH"));
	}

	@Test
	void 수량이_없으면_INVALID_INPUT() throws Exception {
		mockMvc.perform(post("/orders").session(session)
						.param("stockCode", "005930").param("side", "SELL"))
				.andExpect(redirectedUrl("/trade"))
				.andExpect(flash().attribute("error", "INVALID_INPUT"));
	}

}
