package kr.ac.hufs.ledgerlab.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import kr.ac.hufs.ledgerlab.ledger.*;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 회원가입, 로그인, 로그아웃 화면(PRG 패턴). 오류는 flash 속성 error에 ErrorCode 이름을 담아서 redirect.
 */
@Controller
public class AuthController {

    private final MemberService memberService;

    public AuthController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping("/signup")
    public String signupForm() {
        return "signup";
    }

    /**
     * 가입 처리 성공하면 로그인 화면으로 이동.
     */
    @PostMapping("/signup")
    public String signup(@Valid SignupForm form, BindingResult binding, RedirectAttributes ra) {

        if (binding.hasErrors()) {
            ra.addFlashAttribute("error", ErrorCode.INVALID_INPUT.name());
            return "redirect:/signup";
        }

        try {
            memberService.signup(form.getLoginId(), form.getPassword(), form.getName());
        } catch (BusinessException e) {
            ra.addFlashAttribute("error", e.getErrorCode().name());
            return "redirect:/signup";
        }
        ra.addFlashAttribute("message", "가입이 완료되었습니다. 로그인해 주세요");
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginForm() {
        return "login";
    }

    /**
     * 로그인 처리. 세션 고정 공격을 막기 위해 기존 세션을 버리고 새 세션에 LOGIN_MEMBER 저장.
     */
    @PostMapping("/login")
    public String login(@RequestParam String loginId, @RequestParam String password, HttpServletRequest request, RedirectAttributes ra) {

        LoginMember login;
        try {
            login = memberService.login(loginId, password);
        } catch (BusinessException e) {
            ra.addFlashAttribute("error", e.getErrorCode().name());
            return "redirect:/login";
        }
        HttpSession old = request.getSession(false);
        if(old != null) {
            old.invalidate();
        }
        request.getSession(true).setAttribute(SessionConst.LOGIN_MEMBER, login);
        return "ADMIN".equals(login.role()) ? "redirect:/admin" : "redirect:/trade";
    }

    /**
     * 세션 무효화. 링크 클릭, 프리페치로 로그아웃되지 않도록 POST만 받음.
     */
    @PostMapping("/logout")
    public String logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/login";
    }
}
