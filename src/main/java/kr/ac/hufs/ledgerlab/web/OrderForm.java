package kr.ac.hufs.ledgerlab.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import kr.ac.hufs.ledgerlab.ledger.OrderSide;

/**
 * 매수·매도 주문 입력값.
 */
public class OrderForm {

	@NotBlank
	private String stockCode;

	@NotNull
	private OrderSide side;

	@NotNull
	@Positive
	private Long quantity;

	public String getStockCode() {
		return stockCode;
	}

	public void setStockCode(String stockCode) {
		this.stockCode = stockCode;
	}

	public OrderSide getSide() {
		return side;
	}

	public void setSide(OrderSide side) {
		this.side = side;
	}

	public Long getQuantity() {
		return quantity;
	}

	public void setQuantity(Long quantity) {
		this.quantity = quantity;
	}

}
