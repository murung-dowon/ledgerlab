package kr.ac.hufs.ledgerlab.config;


import kr.ac.hufs.ledgerlab.ledger.LoginMember;
import kr.ac.hufs.ledgerlab.ledger.SessionConst;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.*;

class LoginInterceptorTest {

    LoginInterceptor interceptor = new LoginInterceptor();

    @Test
    void 로그인하지_않으면_로그인_화면으로_보임() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/orders");
        MockHttpServletResponse res = new MockHttpServletResponse();

        assertThat(interceptor.preHandle(req, res, new Object())).isFalse();
        assertThat(res.getRedirectedUrl()).isEqualTo("/login");
    }

    @Test
    void 로그인한_USER는_일반_화면_통과() throws Exception {
        MockHttpServletRequest req = requestAs("USER", "/orders");

        assertThat(interceptor.preHandle(req, new MockHttpServletResponse(), new Object())).isTrue();
    }

    @Test
    void USER가_admin_화면에_오면_403에러() throws Exception {
        MockHttpServletRequest req = requestAs("USER", "/admin/close");
        MockHttpServletResponse res = new MockHttpServletResponse();

        assertThat(interceptor.preHandle(req, res, new Object())).isFalse();
        assertThat(res.getStatus()).isEqualTo(403);
    }

    @Test
    void ADMIN은_admin_화면을_통과함() throws Exception {
        MockHttpServletRequest req =requestAs("ADMIN", "/admin/close");

        assertThat(interceptor.preHandle(req, new MockHttpServletResponse(), new Object())).isTrue();
    }

    private MockHttpServletRequest requestAs(String role, String uri) {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", uri);
        req.getSession().setAttribute(SessionConst.LOGIN_MEMBER, new LoginMember(1L, "tester", "테스터", role, 1L));
        
        return req;
    }
}