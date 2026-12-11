package kr.ac.hufs.ledgerlab.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import kr.ac.hufs.ledgerlab.ledger.LoginMember;
import kr.ac.hufs.ledgerlab.ledger.MemberService;
import kr.ac.hufs.ledgerlab.ledger.SessionConst;

/**
 * 모든 화면에 공통 메뉴(홈 / 거래 / 종목 / 내 계좌)가 붙는지 확인합니다.
 */
@SpringBootTest
@AutoConfigureMockMvc
class NavigationTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	MemberService memberService;

	@Test
	void 로그인하지_않으면_메뉴에_로그인과_회원가입이_보인다() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("href=\"/stocks\"")))
				.andExpect(content().string(containsString("href=\"/signup\"")));
	}

	@Test
	void 로그인하면_모든_화면에_메뉴와_로그아웃이_보인다() throws Exception {
		MockHttpSession session = new MockHttpSession();
		LoginMember admin = memberService.login("admin", "admin1234");
		session.setAttribute(SessionConst.LOGIN_MEMBER, admin);

		for (String url : new String[] { "/", "/trade", "/stocks", "/stocks/005930", "/account" }) {
			mockMvc.perform(get(url).session(session))
					.andExpect(status().isOk())
					.andExpect(content().string(containsString("href=\"/account\"")))
					.andExpect(content().string(containsString("action=\"/logout\"")));
		}
	}

	@Test
	void 첫_화면_종목_이름은_주문_화면으로_연결된다() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(content().string(containsString("href=\"/stocks/005930\"")));
	}

}
