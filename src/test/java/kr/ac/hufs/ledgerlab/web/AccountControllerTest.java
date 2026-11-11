package kr.ac.hufs.ledgerlab.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

import kr.ac.hufs.ledgerlab.ledger.CashService;
import kr.ac.hufs.ledgerlab.ledger.LoginMember;
import kr.ac.hufs.ledgerlab.ledger.MemberService;
import kr.ac.hufs.ledgerlab.ledger.OrderService;
import kr.ac.hufs.ledgerlab.ledger.OrderSide;
import kr.ac.hufs.ledgerlab.ledger.SessionConst;

/**
 * 잔고 조회·거래내역 화면 렌더링 검증.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AccountControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    MemberService memberService;

    @Autowired
    CashService cashService;

    @Autowired
    OrderService orderService;

    MockHttpSession session;

    @BeforeEach
    void setUp() {
        memberService.signup("account-web", "password123", "테스트");
        LoginMember me = memberService.login("account-web", "password123");
        cashService.deposit(me.accountId(), 1_000_000);
        orderService.place(me.accountId(), "005930", OrderSide.BUY, 2);
        session = new MockHttpSession();
        session.setAttribute(SessionConst.LOGIN_MEMBER, me);
    }

    @Test
    void 잔고_조회_화면에_보유_종목과_총자산이_담긴다() throws Exception {
        mockMvc.perform(get("/account").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("account"))
                .andExpect(model().attributeExists("holdings", "stockValue", "totalAsset"));
    }

    @Test
    void 거래내역_화면이_열린다() throws Exception {
        mockMvc.perform(get("/account/history").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("history"))
                .andExpect(model().attributeExists("histories"));
    }

}