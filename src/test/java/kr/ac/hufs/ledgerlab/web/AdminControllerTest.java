package kr.ac.hufs.ledgerlab.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import kr.ac.hufs.ledgerlab.ledger.AccountMapper;
import kr.ac.hufs.ledgerlab.ledger.BusinessDateService;
import kr.ac.hufs.ledgerlab.ledger.CashService;
import kr.ac.hufs.ledgerlab.ledger.LoginMember;
import kr.ac.hufs.ledgerlab.ledger.MemberService;
import kr.ac.hufs.ledgerlab.ledger.SessionConst;

/**
 * 운영자 화면: 마감 → 장애 주입 → 마감 → 검산 시연 흐름과 권한 검사.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminControllerTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	MemberService memberService;

	@Autowired
	CashService cashService;

	@Autowired
	AccountMapper accountMapper;

	@Autowired
	BusinessDateService businessDateService;

	MockHttpSession admin;
	MockHttpSession user;
	String userAccountNo;

	@BeforeEach
	void setUp() {
		admin = sessionOf(memberService.login("admin", "admin1234"));
		memberService.signup("admin-ctl-test", "password123", "시연고객");
		LoginMember member = memberService.login("admin-ctl-test", "password123");
		user = sessionOf(member);
		userAccountNo = accountMapper.findByIdForUpdate(member.accountId()).getAccountNo();
		cashService.deposit(member.accountId(), 500_000);
	}

	@Test
	void 일반_회원은_운영자_화면에_들어갈_수_없다() throws Exception {
		mockMvc.perform(get("/admin").session(user)).andExpect(status().isForbidden());
		mockMvc.perform(post("/admin/close").session(user)).andExpect(status().isForbidden());
	}

	@Test
	void 운영자_메뉴는_운영자에게만_보인다() throws Exception {
		mockMvc.perform(get("/account").session(admin))
				.andExpect(content().string(containsString("href=\"/admin\"")));
		mockMvc.perform(get("/account").session(user))
				.andExpect(content().string(not(containsString("href=\"/admin\""))));
	}

	@Test
	void 대시보드에_현재_영업일과_마감_버튼이_보인다() throws Exception {
		LocalDate today = businessDateService.current();

		mockMvc.perform(get("/admin").session(admin))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString(today + " 마감 실행")))
				.andExpect(content().string(containsString("action=\"/admin/recon\"")));
	}

	@Test
	void 장애를_주입하고_마감_후_검산하면_불일치_계좌가_보인다() throws Exception {
		mockMvc.perform(post("/admin/demo/fault").session(admin)
						.param("accountNo", userAccountNo).param("amount", "10000"))
				.andExpect(redirectedUrl("/admin"));

		LocalDate today = businessDateService.current();
		mockMvc.perform(post("/admin/close").session(admin).param("businessDate", today.toString()))
				.andExpect(redirectedUrl("/admin"))
				.andExpect(flash().attribute("message", containsString(today + " 마감 완료")));

		mockMvc.perform(post("/admin/recon").session(admin))
				.andExpect(redirectedUrl("/admin/recon?date=" + today));

		mockMvc.perform(get("/admin/recon").param("date", today.toString()).session(admin))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("불일치")))
				.andExpect(content().string(containsString(userAccountNo)))
				.andExpect(content().string(containsString("+10,000")));
	}

	@Test
	void 이미_마감한_영업일을_다시_마감하면_오류를_보여준다() throws Exception {
		String today = businessDateService.current().toString();
		mockMvc.perform(post("/admin/close").session(admin).param("businessDate", today));

		mockMvc.perform(post("/admin/close").session(admin).param("businessDate", today))
				.andExpect(redirectedUrl("/admin"))
				.andExpect(flash().attribute("error", "ALREADY_CLOSED"));
	}

	@Test
	void 없는_계좌에_장애를_주입하면_오류를_보여준다() throws Exception {
		mockMvc.perform(post("/admin/demo/fault").session(admin)
						.param("accountNo", "999-999999").param("amount", "10000"))
				.andExpect(flash().attribute("error", "INVALID_INPUT"));
	}

	private MockHttpSession sessionOf(LoginMember member) {
		MockHttpSession session = new MockHttpSession();
		session.setAttribute(SessionConst.LOGIN_MEMBER, member);
		return session;
	}

}
