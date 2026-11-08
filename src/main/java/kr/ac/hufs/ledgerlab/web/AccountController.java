package kr.ac.hufs.ledgerlab.web;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import kr.ac.hufs.ledgerlab.ledger.Account;
import kr.ac.hufs.ledgerlab.ledger.AccountMapper;
import kr.ac.hufs.ledgerlab.ledger.BusinessException;
import kr.ac.hufs.ledgerlab.ledger.CashService;
import kr.ac.hufs.ledgerlab.ledger.ErrorCode;
import kr.ac.hufs.ledgerlab.ledger.HoldingMapper;
import kr.ac.hufs.ledgerlab.ledger.HoldingView;
import kr.ac.hufs.ledgerlab.ledger.LedgerMapper;
import kr.ac.hufs.ledgerlab.ledger.LedgerService;
import kr.ac.hufs.ledgerlab.ledger.LoginMember;
import kr.ac.hufs.ledgerlab.ledger.SessionConst;

/**
 * 내 계좌: 잔고 조회(예수금 + 보유 종목), 거래내역 조회, 예수금 입금·출금 (PRG 패턴).
 * 계좌는 세션의 LoginMember.accountId()만 사용합니다.
 */
@Controller
@RequestMapping("/account")
public class AccountController {

    private final AccountMapper accountMapper;
    private final HoldingMapper holdingMapper;
    private final LedgerMapper ledgerMapper;
    private final CashService cashService;
    private final LedgerService ledgerService;

    public AccountController(AccountMapper accountMapper, HoldingMapper holdingMapper, LedgerMapper ledgerMapper,
                             CashService cashService, LedgerService ledgerService) {
        this.accountMapper = accountMapper;
        this.holdingMapper = holdingMapper;
        this.ledgerMapper = ledgerMapper;
        this.cashService = cashService;
        this.ledgerService = ledgerService;
    }

    /** 잔고 조회: 예수금, 보유 종목과 평가금액, 총자산, 최근 원장 10줄을 보여 줍니다. */
    @GetMapping
    public String account(@SessionAttribute(SessionConst.LOGIN_MEMBER) LoginMember me, Model model) {
        Account account = accountMapper.findByMemberId(me.memberId());
        List<HoldingView> holdings = holdingMapper.findByAccount(me.accountId());
        long stockValue = holdings.stream().mapToLong(HoldingView::getEvalAmount).sum();

        model.addAttribute("account", account);
        model.addAttribute("holdings", holdings);
        model.addAttribute("stockValue", stockValue);
        model.addAttribute("totalAsset", account.getCashBalance() + stockValue);
        model.addAttribute("entries", ledgerService.findRecent(me.accountId(), 10));
        return "account";
    }

    /** 거래내역 조회: 원장을 거래 단위로 묶어 최근 100건을 보여 줍니다. */
    @GetMapping("/history")
    public String history(@SessionAttribute(SessionConst.LOGIN_MEMBER) LoginMember me, Model model) {
        model.addAttribute("histories", ledgerMapper.findHistoryByAccount(me.accountId(), 100));
        return "history";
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