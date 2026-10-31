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

/**
 * 매수·매도 주문 (PRG 패턴). 결과는 종목 상세 화면에 표시합니다.
 * 거래 화면(/trade)이 생기면 redirect 대상을 바꿉니다.
 */
@Controller
public class OrderController {

	private final OrderService orderService;

	public OrderController(OrderService orderService) {
		this.orderService = orderService;
	}

	@PostMapping("/orders")
	public String order(@SessionAttribute(SessionConst.LOGIN_MEMBER) LoginMember me,
			@Valid OrderForm form, BindingResult binding, RedirectAttributes ra) {
		String back = form.getStockCode() == null || form.getStockCode().isBlank()
				? "redirect:/stocks"
				: "redirect:/stocks/" + form.getStockCode();

		if (binding.hasErrors()) {
			ra.addFlashAttribute("error", ErrorCode.INVALID_INPUT.name());
			return back;
		}

		Order order;
		try {
			order = orderService.place(me.accountId(), form.getStockCode(), form.getSide(), form.getQuantity());
		} catch (BusinessException e) {
			ra.addFlashAttribute("error", e.getErrorCode().name());
			return e.getErrorCode() == ErrorCode.STOCK_NOT_FOUND ? "redirect:/stocks" : back;
		}

		String sideName = order.getSide() == OrderSide.BUY ? "매수" : "매도";
		ra.addFlashAttribute("message", String.format("%,d주 %s 체결 (%,d원 × %,d주 = %,d원, 주문 #%d)",
				order.getQuantity(), sideName, order.getPrice(), order.getQuantity(), order.getAmount(),
				order.getOrderId()));
		return back;
	}

}
