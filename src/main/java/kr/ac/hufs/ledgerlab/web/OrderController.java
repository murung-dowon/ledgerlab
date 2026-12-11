package kr.ac.hufs.ledgerlab.web;

import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import kr.ac.hufs.ledgerlab.ledger.BusinessException;
import kr.ac.hufs.ledgerlab.ledger.ErrorCode;
import kr.ac.hufs.ledgerlab.ledger.LoginMember;
import kr.ac.hufs.ledgerlab.ledger.Order;
import kr.ac.hufs.ledgerlab.ledger.OrderService;
import kr.ac.hufs.ledgerlab.ledger.OrderSide;
import kr.ac.hufs.ledgerlab.ledger.SessionConst;
import kr.ac.hufs.ledgerlab.ledger.StockMapper;

/**
 * 매수·매도 주문 (PRG 패턴). 결과는 거래 화면(/trade)에 표시하고, 방금 기록된 원장을 강조합니다.
 */
@Controller
public class OrderController {

	private final OrderService orderService;
	private final StockMapper stockMapper;

	public OrderController(OrderService orderService, StockMapper stockMapper) {
		this.orderService = orderService;
		this.stockMapper = stockMapper;
	}

	@PostMapping("/orders")
	public String order(@SessionAttribute(SessionConst.LOGIN_MEMBER) LoginMember me,
			@Valid OrderForm form, BindingResult binding, RedirectAttributes ra) {
		if (binding.hasErrors()) {
			ra.addFlashAttribute("error", ErrorCode.INVALID_INPUT.name());
			return "redirect:/trade";
		}

		Order order;
		try {
			order = orderService.place(me.accountId(), form.getStockCode(), form.getSide(), form.getQuantity());
		} catch (BusinessException e) {
			ra.addFlashAttribute("error", e.getErrorCode().name());
			return "redirect:/trade";
		}

		String sideName = order.getSide() == OrderSide.BUY ? "매수" : "매도";
		ra.addFlashAttribute("message", String.format("%s %,d주 %s 체결 (%,d원 × %,d주 = %,d원, 주문 #%d)",
				stockMapper.findByCode(order.getStockCode()).getStockName(), order.getQuantity(), sideName, order.getPrice(), order.getQuantity(), order.getAmount(),
				order.getOrderId()));
		ra.addFlashAttribute("orderId", order.getOrderId());
		return "redirect:/trade";
	}

}
