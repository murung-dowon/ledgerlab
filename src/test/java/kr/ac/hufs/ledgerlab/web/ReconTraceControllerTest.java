package kr.ac.hufs.ledgerlab.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import kr.ac.hufs.ledgerlab.batch.CloseService;
import kr.ac.hufs.ledgerlab.batch.FaultInjectionService;
import kr.ac.hufs.ledgerlab.ledger.AccountMapper;
import kr.ac.hufs.ledgerlab.ledger.BusinessDateService;
import kr.ac.hufs.ledgerlab.ledger.CashService;
import kr.ac.hufs.ledgerlab.ledger.LoginMember;
import kr.ac.hufs.ledgerlab.ledger.MemberService;
import kr.ac.hufs.ledgerlab.ledger.SessionConst;

/**
 * 원인 추적 화면 렌더링과 권한 검사.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReconTraceControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    MemberService memberService;

    @Autowired
    CashService cashService;

    @Autowired
    CloseService closeService;

    @Autowired
    FaultInjectionService faultInjectionService;

    @Autowired
    BusinessDateService businessDateService;

    @Autowired
    AccountMapper accountMapper;

    MockHttpSession admin;
    MockHttpSession user;
    String accountNo;

    @BeforeEach
    void setUp() {
        admin = sessionOf(memberService.login("admin", "admin1234"));
        memberService.signup("trace-web", "password123", "추적고객");
        LoginMember member = memberService.login("trace-web", "password123");
        user = sessionOf(member);
        accountNo = accountMapper.findByIdForUpdate(member.accountId()).getAccountNo();

        cashService.deposit(member.accountId(), 100_000);
        closeService.close(businessDateService.current());
        faultInjectionService.corruptCash(accountNo, 10_000);
        closeService.close(businessDateService.current());
    }

    @Test
    void 운영자는_처음_어긋난_날을_볼_수_있다() throws Exception {
        mockMvc.perform(get("/admin/recon/trace").session(admin).param("accountNo", accountNo).param("asset", "KRW"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/recon-trace"))
                .andExpect(model().attributeExists("firstBreak"))
                .andExpect(content().string(containsString("처음 어긋난 날")));
    }

    @Test
    void 일반_회원은_원인_추적을_볼_수_없다() throws Exception {
        mockMvc.perform(get("/admin/recon/trace").session(user).param("accountNo", accountNo).param("asset", "KRW"))
                .andExpect(status().isForbidden());
    }

    private MockHttpSession sessionOf(LoginMember member) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionConst.LOGIN_MEMBER, member);
        return session;
    }

}