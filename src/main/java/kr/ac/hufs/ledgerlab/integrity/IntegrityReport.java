package kr.ac.hufs.ledgerlab.integrity;

import java.time.LocalDate;
import java.util.List;

import kr.ac.hufs.ledgerlab.ledger.LedgerEntry;

/**
 * 원장 무결성 검증 결과.
 *
 * @param checkedRows  검사한 전표 수
 * @param firstBreak   체인이 처음 어긋난 전표. 이상 없으면 null
 * @param breakReason  어긋난 이유
 * @param anchorChecks 마감 앵커별 대조 결과
 * @param unanchoredDates 마감은 됐지만 앵커 파일에 기록이 없는 영업일. 그날까지의 원장은 체인 재계산 공격을 탐지할 수 없습니다
 */
public record IntegrityReport(int checkedRows, LedgerEntry firstBreak, String breakReason,
		List<AnchorCheck> anchorChecks, List<LocalDate> unanchoredDates) {

	public boolean isChainOk() {
		return firstBreak == null;
	}

	public boolean isAnchorsOk() {
		return anchorChecks.stream().allMatch(AnchorCheck::ok);
	}

	public boolean isOk() {
		return isChainOk() && isAnchorsOk();
	}

	public long getAnchorMismatches() {
		return anchorChecks.stream().filter(c -> !c.ok()).count();
	}

	/**
	 * @param actualHash 지금 원장에서 같은 ledger_id 전표의 row_hash. 전표가 없으면 null
	 */
	public record AnchorCheck(LedgerAnchor anchor, String actualHash, boolean ok) {
	}

}
