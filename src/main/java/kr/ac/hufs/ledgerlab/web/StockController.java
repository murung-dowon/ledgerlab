package kr.ac.hufs.ledgerlab.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import kr.ac.hufs.ledgerlab.ledger.AccountMapper;
import kr.ac.hufs.ledgerlab.ledger.ErrorCode;
import kr.ac.hufs.ledgerlab.ledger.HoldingMapper;
import kr.ac.hufs.ledgerlab.ledger.LoginMember;
import kr.ac.hufs.ledgerlab.ledger.SessionConst;
import kr.ac.hufs.ledgerlab.ledger.Stock;
import kr.ac.hufs.ledgerlab.ledger.StockMapper;

/**
 * 종목 목록·상세 조회. 가격은 실시간이 아니라 영업일마다 갱신되는 고정값(stock.price).
 */
@Controller
@RequestMapping("/stocks")
public class StockController {

    private final StockMapper stockMapper;
    private final AccountMapper accountMapper;
    private final HoldingMapper holdingMapper;

    public StockController(StockMapper stockMapper, AccountMapper accountMapper, HoldingMapper holdingMapper) {
        this.stockMapper = stockMapper;
        this.accountMapper = accountMapper;
        this.holdingMapper = holdingMapper;
    }

    /** 고정 10종목을 코드순으로 보여 줌. */
    @GetMapping
    public String list(Model model) {
        model.addAttribute("stocks", stockMapper.findAll());
        return "stocks";
    }

    /** 종목 하나와 내 예수금·보유 수량, 주문 폼을 보여 줌. 없는 코드면 목록으로 돌아가 STOCK_NOT_FOUND를 표시. */
    @GetMapping("/{stockCode}")
    public String detail(@SessionAttribute(SessionConst.LOGIN_MEMBER) LoginMember me,
                         @PathVariable String stockCode, Model model, RedirectAttributes ra) {
        Stock stock = stockMapper.findByCode(stockCode);
        if (stock == null) {
            ra.addFlashAttribute("error", ErrorCode.STOCK_NOT_FOUND.name());
            return "redirect:/stocks";
        }
        model.addAttribute("stock", stock);
        model.addAttribute("account", accountMapper.findByMemberId(me.memberId()));
        model.addAttribute("holdingQty", holdingMapper.findQuantity(me.accountId(), stockCode));
        return "stock-detail";
    }

}