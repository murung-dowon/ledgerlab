package kr.ac.hufs.ledgerlab.ledger;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 매수·매도 주문. 시장가(stock.price)로 즉시 체결합니다.
 *
 * <pre>
 * 매수: 예수금 -금액, 보유 +수량 → orders 1행 → 원장 2줄 (KRW -금액, 종목 +수량)
 * 매도: 보유 -수량, 예수금 +금액 → orders 1행 → 원장 2줄 (종목 -수량, KRW +금액)
 * </pre>
 *
 * 계좌 행을 먼저 잠그므로 같은 계좌의 입출금·주문은 한 번에 하나씩만 처리됩니다.
 */
@Service
public class OrderService {

	private final AccountMapper accountMapper;
	private final HoldingMapper holdingMapper;
	private final StockMapper stockMapper;
	private final OrderMapper orderMapper;
	private final LedgerService ledgerService;
	private final BusinessDateService businessDateService;

	public OrderService(AccountMapper accountMapper, HoldingMapper holdingMapper, StockMapper stockMapper,
			OrderMapper orderMapper, LedgerService ledgerService, BusinessDateService businessDateService) {
		this.accountMapper = accountMapper;
		this.holdingMapper = holdingMapper;
		this.stockMapper = stockMapper;
		this.orderMapper = orderMapper;
		this.ledgerService = ledgerService;
		this.businessDateService = businessDateService;
	}

	/**
	 * 주문을 체결합니다.
	 *
	 * @return 체결된 주문
	 * @throws BusinessException INVALID_INPUT, STOCK_NOT_FOUND, INSUFFICIENT_CASH(매수), INSUFFICIENT_QUANTITY(매도)
	 */
	@Transactional
	public Order place(long accountId, String stockCode, OrderSide side, long quantity) {
		if (side == null || quantity <= 0) {
			throw new BusinessException(ErrorCode.INVALID_INPUT);
		}
		Stock stock = stockMapper.findByCode(stockCode);
		if (stock == null) {
			throw new BusinessException(ErrorCode.STOCK_NOT_FOUND);
		}
		long amount;
		try {
			amount = Math.multiplyExact(stock.getPrice(), quantity);
		} catch (ArithmeticException e) {
			throw new BusinessException(ErrorCode.INVALID_INPUT);
		}

		Account account = accountMapper.findByIdForUpdate(accountId);

		if (side == OrderSide.BUY) {
			if (account.getCashBalance() < amount) {
				throw new BusinessException(ErrorCode.INSUFFICIENT_CASH);
			}
			accountMapper.addCash(accountId, -amount);
			holdingMapper.increase(accountId, stockCode, quantity);
		} else {
			if (holdingMapper.findQuantity(accountId, stockCode) < quantity) {
				throw new BusinessException(ErrorCode.INSUFFICIENT_QUANTITY);
			}
			holdingMapper.decrease(accountId, stockCode, quantity);
			accountMapper.addCash(accountId, amount);
		}

		Order order = new Order();
		order.setAccountId(accountId);
		order.setStockCode(stockCode);
		order.setSide(side);
		order.setQuantity(quantity);
		order.setPrice(stock.getPrice());
		order.setAmount(amount);
		order.setBusinessDate(businessDateService.current());
		orderMapper.insert(order);

		if (side == OrderSide.BUY) {
			ledgerService.recordOrder(accountId, EntryType.BUY, order.getOrderId(),
					Posting.cash(-amount), Posting.stock(stockCode, quantity));
		} else {
			ledgerService.recordOrder(accountId, EntryType.SELL, order.getOrderId(),
					Posting.stock(stockCode, -quantity), Posting.cash(amount));
		}
		return order;
	}

}
