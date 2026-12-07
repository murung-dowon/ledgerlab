package kr.ac.hufs.ledgerlab.batch;

import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import kr.ac.hufs.ledgerlab.ledger.BusinessDateService;
import kr.ac.hufs.ledgerlab.ledger.BusinessException;
import kr.ac.hufs.ledgerlab.ledger.ErrorCode;

/**
 * 일마감 + 잔고 스냅샷 (기능 11·12).
 *
 * <pre>
 * 1. account·holding 잠금        마감 중 거래가 끼어들지 않게 합니다
 * 2. 현재 영업일 D 확인            화면에서 본 영업일과 다르면 이미 마감된 것 (버튼 두 번 클릭 방지)
 * 3. 운영 잔고 → daily_balance(D)  계좌별 예수금 + 보유 종목
 * </pre>
 *
 * 현재 영업일은 MAX(daily_balance.business_date) + 1이므로, 스냅샷을 저장하는 것만으로 영업일이 D + 1로 넘어갑니다.
 */
@Service
public class CloseService {

	private final CloseMapper closeMapper;
	private final BusinessDateService businessDateService;

	public CloseService(CloseMapper closeMapper, BusinessDateService businessDateService) {
		this.closeMapper = closeMapper;
		this.businessDateService = businessDateService;
	}

	/**
	 * 현재 영업일을 마감합니다.
	 *
	 * @param expectedDate 마감하려는 영업일 (화면에 표시된 값). null이면 확인하지 않습니다.
	 * @throws BusinessException ALREADY_CLOSED: expectedDate가 이미 마감됨
	 */
	@Transactional
	public CloseResult close(LocalDate expectedDate) {
		closeMapper.lockForClose();

		LocalDate businessDate = businessDateService.current();
		if (expectedDate != null && !expectedDate.equals(businessDate)) {
			throw new BusinessException(ErrorCode.ALREADY_CLOSED);
		}
		int rows = closeMapper.insertSnapshot(businessDate);
		return new CloseResult(businessDate, rows);
	}

}
