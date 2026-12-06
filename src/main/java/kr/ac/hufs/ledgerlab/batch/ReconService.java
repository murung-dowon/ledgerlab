package kr.ac.hufs.ledgerlab.batch;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import kr.ac.hufs.ledgerlab.ledger.BusinessDateService;
import kr.ac.hufs.ledgerlab.ledger.BusinessException;
import kr.ac.hufs.ledgerlab.ledger.ErrorCode;

/**
 * 검산 실행 + 불일치 검출 (기능 14·15).
 *
 * 원장(증거)을 다시 합산한 값과 마감 때 저장한 확정 잔고(daily_balance)를 계좌·자산별로 대조합니다.
 * 불일치를 찾아도 자동으로 고치지 않습니다. 숫자만 맞추면 원인인 버그가 그대로 남기 때문에,
 * 운영자가 원인을 확인할 수 있도록 결과만 recon_result에 남깁니다.
 */
@Service
public class ReconService {

	private final ReconMapper reconMapper;
	private final CloseMapper closeMapper;
	private final BusinessDateService businessDateService;

	public ReconService(ReconMapper reconMapper, CloseMapper closeMapper, BusinessDateService businessDateService) {
		this.reconMapper = reconMapper;
		this.closeMapper = closeMapper;
		this.businessDateService = businessDateService;
	}

	/**
	 * 마감된 영업일을 검산합니다.
	 *
	 * @param businessDate 검산할 영업일. null이면 마지막 마감일
	 * @return 이번 실행 요약
	 * @throws BusinessException NOT_CLOSED: 마감 이력이 없거나 마감되지 않은 날
	 */
	@Transactional
	public ReconSummary run(LocalDate businessDate) {
		LocalDate target = businessDate != null ? businessDate : businessDateService.lastClosed();
		if (target == null || !closeMapper.existsSnapshot(target)) {
			throw new BusinessException(ErrorCode.NOT_CLOSED);
		}
		// PostgreSQL TIMESTAMP 정밀도(마이크로초)에 맞춰 저장값과 조회 조건이 정확히 같게 합니다
		LocalDateTime runAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
		reconMapper.insertRecon(target, runAt);
		return reconMapper.findLatestSummary(target);
	}

}
