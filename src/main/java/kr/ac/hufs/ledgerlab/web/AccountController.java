package kr.ac.hufs.ledgerlab.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import kr.ac.hufs.ledgerlab.ledger.AccountMapper;
import kr.ac.hufs.ledgerlab.ledger.BusinessException;
import kr.ac.hufs.ledgerlab.ledger.CashService;
import kr.ac.hufs.ledgerlab.ledger.ErrorCode;
import kr.ac.hufs.ledgerlab.ledger.LedgerService;
import kr.ac.hufs.ledgerlab.ledger.LoginMember;
import kr.ac.hufs.ledgerlab.ledger.SessionConst;

/**
 * 내 계좌 화면과 예수금 입금·출금 (PRG 패턴). 계좌는 세션의 LoginMember.accountId()만 사용합니다.
 * 잔고·원장 표는 잔고 조회·거래내역 조회·원장 패널 정식 구현 전까지 쓰는 임시 화면입니다.
 */
@Controller
@RequestMapping("/account")
public class AccountController {

    private final AccountMapper accountMapper;
    private final CashService cashService;
    private final LedgerService ledgerService;

    public AccountController(AccountMapper accountMapper, CashService cashService, LedgerService ledgerService) {
        this.accountMapper = accountMapper;
        this.cashService = cashService;
        this.ledgerService = ledgerService;
    }

    /** 계좌번호·예수금과 최근 원장 20건을 보여 줍니다. */
    @GetMapping
    public String account(@SessionAttribute(SessionConst.LOGIN_MEMBER) LoginMember me, Model model) {
        model.addAttribute("account", accountMapper.findByMemberId(me.memberId()));
        model.addAttribute("entries", ledgerService.findRecent(me.accountId(), 20));
        return "account";
    }

    /** 입금 처리. 성공하면 방금 기록된 전표 번호(txId)를 넘겨 화면에서 강조합니다. */
    @PostMapping("/deposit")
    public String deposit(@SessionAttribute(SessionConst.LOGIN_MEMBER) LoginMember me,
                          @Valid CashForm form, BindingResult binding, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            ra.addFlashAttribute("error", ErrorCode.INVALID_INPUT.name());
            return "redirect:/account";
        }
        long txId;
        try {
            txId = cashService.deposit(me.accountId(), form.getAmount());
        } catch (BusinessException e) {
            ra.addFlashAttribute("error", e.getErrorCode().name());
            return "redirect:/account";
        }
        ra.addFlashAttribute("message", String.format("%,d원을 입금했습니다. (전표 #%d)", form.getAmount(), txId));
        ra.addFlashAttribute("txId", txId);
        return "redirect:/account";
    }

    /** 출금 처리. 잔고가 부족하면 INSUFFICIENT_CASH를 보여 줍니다. */
    @PostMapping("/withdraw")
    public String withdraw(@SessionAttribute(SessionConst.LOGIN_MEMBER) LoginMember me,
                           @Valid CashForm form, BindingResult binding, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            ra.addFlashAttribute("error", ErrorCode.INVALID_INPUT.name());
            return "redirect:/account";
        }
        long txId;
        try {
            txId = cashService.withdraw(me.accountId(), form.getAmount());
        } catch (BusinessException e) {
            ra.addFlashAttribute("error", e.getErrorCode().name());
            return "redirect:/account";
        }
        ra.addFlashAttribute("message", String.format("%,d원을 출금했습니다. (전표 #%d)", form.getAmount(), txId));
        ra.addFlashAttribute("txId", txId);
        return "redirect:/account";
    }

}