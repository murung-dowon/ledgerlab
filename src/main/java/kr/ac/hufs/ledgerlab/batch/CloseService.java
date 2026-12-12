package kr.ac.hufs.ledgerlab.batch;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import kr.ac.hufs.ledgerlab.ledger.BusinessDateService;
import kr.ac.hufs.ledgerlab.ledger.BusinessException;
import kr.ac.hufs.ledgerlab.ledger.ChainHead;
import kr.ac.hufs.ledgerlab.ledger.ErrorCode;
import kr.ac.hufs.ledgerlab.ledger.LedgerMapper;
import kr.ac.hufs.ledgerlab.integrity.AnchorStore;
import kr.ac.hufs.ledgerlab.integrity.LedgerAnchor;

/**
 * 일마감 + 잔고 스냅샷 (기능 11·12).
 *
 * <pre>
 * 1. account·holding 잠금        마감 중 거래가 끼어들지 않게 합니다
 * 2. 현재 영업일 D 확인            화면에서 본 영업일과 다르면 이미 마감된 것 (버튼 두 번 클릭 방지)
 * 3. 운영 잔고 → daily_balance(D)  계좌별 예수금 + 보유 종목
 * 4. 마감 앵커                      해시 체인 끝(마지막 전표 번호·해시)을 커밋 후 DB 밖 앵커 파일에 남김
 * </pre>
 *
 * 현재 영업일은 MAX(daily_balance.business_date) + 1이므로, 스냅샷을 저장하는 것만으로 영업일이 D + 1로 넘어갑니다.
 */
@Service
public class CloseService {

	private static final Logger log = LoggerFactory.getLogger(CloseService.class);

	private final CloseMapper closeMapper;
	private final BusinessDateService businessDateService;
	private final LedgerMapper ledgerMapper;
	private final AnchorStore anchorStore;

	public CloseService(CloseMapper closeMapper, BusinessDateService businessDateService,
			LedgerMapper ledgerMapper, AnchorStore anchorStore) {
		this.closeMapper = closeMapper;
		this.businessDateService = businessDateService;
		this.ledgerMapper = ledgerMapper;
		this.anchorStore = anchorStore;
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

		// 원장을 쓰는 중인 거래가 끝날 때까지 기다린 뒤 체인 끝을 읽습니다
		ledgerMapper.lockChain();
		ChainHead head = ledgerMapper.findChainHead();
		if (head == null) {
			head = ChainHead.EMPTY;
		}
		registerAnchor(new LedgerAnchor(businessDate, head.ledgerId(), head.rowHash(), LocalDateTime.now()));
		return new CloseResult(businessDate, rows);
	}

	/** 마감이 커밋된 뒤에만 앵커를 남깁니다. 롤백된 마감의 앵커가 파일에 남지 않게 하기 위해서입니다. */
	private void registerAnchor(LedgerAnchor anchor) {
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				try {
					anchorStore.append(anchor);
				} catch (RuntimeException e) {
					// 마감은 이미 커밋됐습니다. 앵커가 빠진 날은 무결성 검증 화면에서 앵커 없음으로 드러납니다
					log.error("마감 앵커 기록 실패: {}", anchor, e);
				}
			}
		});
	}

}
