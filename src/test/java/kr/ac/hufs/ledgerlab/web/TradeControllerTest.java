package kr.ac.hufs.ledgerlab.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import kr.ac.hufs.ledgerlab.ledger.CashService;
import kr.ac.hufs.ledgerlab.ledger.LoginMember;
import kr.ac.hufs.ledgerlab.ledger.MemberService;
import kr.ac.hufs.ledgerlab.ledger.SessionConst;

/**
 * 거래 화면 + 원장 패널, 로그인 후 이동 화면 검증.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TradeControllerTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	MemberService memberService;

	@Autowired
	CashService cashService;

	LoginMember me;
	MockHttpSession session;

	@BeforeEach
	void setUp() {
		memberService.signup("trade-web", "password123", "거래고객");
		me = memberService.login("trade-web", "password123");
		session = new MockHttpSession();
		session.setAttribute(SessionConst.LOGIN_MEMBER, me);
	}

	@Test
	void 거래가_없어도_화면이_열린다() throws Exception {
		mockMvc.perform(get("/trade").session(session))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("원장 패널")))
				.andExpect(content().string(containsString("아직 기록이 없습니다")));
	}

	@Test
	void 매수하면_원장_패널에_예수금과_종목_두_줄이_강조된다() throws Exception {
		cashService.deposit(me.accountId(), 100_000_000);
		MvcResult order = mockMvc.perform(post("/orders").session(session)
						.param("stockCode", "005930").param("side", "BUY").param("quantity", "2"))
				.andExpect(redirectedUrl("/trade"))
				.andExpect(flash().attribute("message", containsString("삼성전자 2주 매수 체결")))
				.andReturn();

		String html = mockMvc.perform(get("/trade").session(session).flashAttrs(order.getFlashMap()))
				.andExpect(content().string(containsString("+2주")))
				.andReturn().getResponse().getContentAsString();
		org.assertj.core.api.Assertions.assertThat(html.split("table-warning", -1)).hasSize(3);
	}

	@Test
	void 로그인하면_회원은_거래_화면_운영자는_대시보드로_간다() throws Exception {
		mockMvc.perform(post("/login").param("loginId", "trade-web").param("password", "password123"))
				.andExpect(redirectedUrl("/trade"));
		mockMvc.perform(post("/login").param("loginId", "admin").param("password", "admin1234"))
				.andExpect(redirectedUrl("/admin"));
	}

}
