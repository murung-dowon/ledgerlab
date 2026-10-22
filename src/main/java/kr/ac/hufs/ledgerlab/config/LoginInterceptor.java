package kr.ac.hufs.ledgerlab.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import kr.ac.hufs.ledgerlab.ledger.LoginMember;
import kr.ac.hufs.ledgerlab.ledger.SessionConst;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 세션 로그인 검사, 로그인 하지 않으면 /login, /admin/**은 ADMIN만 통과.
 * 적용 경로는 WebConfig에서 지정.
 */
public class LoginInterceptor implements HandlerInterceptor {

    /**
     * 컨트롤러 실행 전 세선의 LOGIN_MEMBER 확인. false 반환하면 요청 중단
     */
    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
        HttpSession session = req.getSession(false);
        LoginMember login = (session == null) ? null : (LoginMember) session.getAttribute(SessionConst.LOGIN_MEMBER);

        if (login == null) {
            res.sendRedirect("/login");
            return false;
        }
        if (req.getRequestURI().startsWith("/admin") && !"ADMIN".equals(login.role())) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        return true;
    }
}
