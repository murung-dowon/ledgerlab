package kr.ac.hufs.ledgerlab.integrity;

import java.nio.file.Path;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import kr.ac.hufs.ledgerlab.batch.CloseMapper;
import kr.ac.hufs.ledgerlab.ledger.LedgerMapper;

/**
 * 원장 무결성 검증 (해시 체인 + 마감 앵커).
 *
 * 검산(ReconService)은 "운영 잔고가 원장과 맞는가"를 봅니다. 이 검증은 "원장 자체가 기록 당시 그대로인가"를 봅니다.
 * 원장이 고쳐지면 검산의 기준이 흔들리므로 두 검증을 함께 돌려야 숫자를 믿을 수 있습니다.
 */
@Service
public class IntegrityService {

	private final LedgerMapper ledgerMapper;
	private final CloseMapper closeMapper;
	private final AnchorStore anchorStore;

	public IntegrityService(LedgerMapper ledgerMapper, CloseMapper closeMapper, AnchorStore anchorStore) {
		this.ledgerMapper = ledgerMapper;
		this.closeMapper = closeMapper;
		this.anchorStore = anchorStore;
	}

	@Transactional(readOnly = true)
	public IntegrityReport verify() {
		return ChainVerifier.verify(ledgerMapper.findAllForChain(), anchorStore.readAll(),
				closeMapper.findClosedDates());
	}

	public Path anchorFile() {
		return anchorStore.getFile();
	}

}
