package kr.ac.hufs.ledgerlab.web;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.SessionAttribute;

import kr.ac.hufs.ledgerlab.ledger.AccountMapper;
import kr.ac.hufs.ledgerlab.ledger.BusinessDateService;
import kr.ac.hufs.ledgerlab.ledger.HoldingMapper;
import kr.ac.hufs.ledgerlab.ledger.HoldingView;
import kr.ac.hufs.ledgerlab.ledger.LedgerService;
import kr.ac.hufs.ledgerlab.ledger.LoginMember;
import kr.ac.hufs.ledgerlab.ledger.SessionConst;
import kr.ac.hufs.ledgerlab.ledger.Stock;
import kr.ac.hufs.ledgerlab.ledger.StockMapper;

/**
 * 거래 화면. 왼쪽은 종목과 매수·매도 버튼, 오른쪽은 방금 한 거래가 원장에 기록된 모습(원장 패널)입니다.
 */
@Controller
public class TradeController {

	private static final int PANEL_SIZE = 10;

	private final BusinessDateService businessDateService;
	private final AccountMapper accountMapper;
	private final StockMapper stockMapper;
	private final HoldingMapper holdingMapper;
	private final LedgerService ledgerService;

	public TradeController(BusinessDateService businessDateService, AccountMapper accountMapper,
			StockMapper stockMapper, HoldingMapper holdingMapper, LedgerService ledgerService) {
		this.businessDateService = businessDateService;
		this.accountMapper = accountMapper;
		this.stockMapper = stockMapper;
		this.holdingMapper = holdingMapper;
		this.ledgerService = ledgerService;
	}

	@GetMapping("/trade")
	public String trade(@SessionAttribute(SessionConst.LOGIN_MEMBER) LoginMember me, Model model) {
		List<Stock> stocks = stockMapper.findAll();
		Map<String, Long> holdings = holdingMapper.findByAccount(me.accountId()).stream()
				.collect(Collectors.toMap(HoldingView::getStockCode, HoldingView::getQuantity));

		model.addAttribute("businessDate", businessDateService.current());
		model.addAttribute("account", accountMapper.findByMemberId(me.memberId()));
		model.addAttribute("stocks", stocks);
		model.addAttribute("stockNames", stocks.stream()
				.collect(Collectors.toMap(Stock::getStockCode, Stock::getStockName)));
		model.addAttribute("holdings", holdings);
		model.addAttribute("recentLedger", ledgerService.findRecent(me.accountId(), PANEL_SIZE));
		return "trade";
	}

}
