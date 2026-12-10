package kr.ac.hufs.ledgerlab.ledger;

import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 종목 가격 갱신. 외부 시세 대신 직전 가격에서 ±5% 안의 무작위 값으로 바꿉니다.
 * 영업일마다 한 번만 바뀌므로 같은 날 두 번 실행하면 두 번째는 거절합니다.
 */
@Service
public class PriceService {

	private final StockMapper stockMapper;
	private final BusinessDateService businessDateService;

	public PriceService(StockMapper stockMapper, BusinessDateService businessDateService) {
		this.stockMapper = stockMapper;
		this.businessDateService = businessDateService;
	}

	/**
	 * 모든 종목의 가격을 현재 영업일 가격으로 바꿉니다. 이미 체결된 주문의 가격(orders.price)은 바뀌지 않습니다.
	 *
	 * @return 가격 기준일 (현재 영업일)
	 * @throws BusinessException PRICE_ALREADY_UPDATED: 오늘 이미 갱신함
	 */
	@Transactional
	public LocalDate refresh() {
		LocalDate businessDate = businessDateService.current();
		if (stockMapper.refreshPrices(businessDate) == 0) {
			throw new BusinessException(ErrorCode.PRICE_ALREADY_UPDATED);
		}
		return businessDate;
	}

}
