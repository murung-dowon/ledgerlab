package kr.ac.hufs.ledgerlab.integrity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import kr.ac.hufs.ledgerlab.ledger.LedgerEntry;
import kr.ac.hufs.ledgerlab.ledger.LedgerHasher;

/**
 * 해시 체인 + 마감 앵커 검증. DB에 접근하지 않는 순수 계산입니다.
 *
 * <pre>
 * 1. 체인: 전표를 ledger_id 순으로 읽으며 prev_hash가 앞 전표의 row_hash와 같은지, row_hash를 다시 계산해 같은지 확인
 * 2. 앵커: 마감 때 파일에 남긴 (ledger_id, row_hash)가 지금 원장의 같은 전표와 같은지 확인
 * </pre>
 *
 * 1은 원장 한 줄을 고치거나 지우면 잡아냅니다. 2는 체인 전체를 다시 계산해 1을 통과시킨 경우와
 * 마지막 전표들을 지운 경우를 잡아냅니다.
 */
public final class ChainVerifier {

	private ChainVerifier() {
	}

	/**
	 * @param entries ledger_id 오름차순 전체 전표
	 * @param anchors 앵커 파일 내용
	 * @param closedDates 마감된 영업일 전체. 앵커가 빠진 날을 찾는 데 씁니다
	 */
	public static IntegrityReport verify(List<LedgerEntry> entries, List<LedgerAnchor> anchors,
			List<LocalDate> closedDates) {
		String prev = LedgerHasher.GENESIS;
		LedgerEntry firstBreak = null;
		String reason = null;
		Map<Long, String> hashById = new HashMap<>();

		for (LedgerEntry e : entries) {
			hashById.put(e.getLedgerId(), e.getRowHash());
			if (firstBreak == null) {
				if (!prev.equals(e.getPrevHash())) {
					firstBreak = e;
					reason = "앞 전표와 연결이 끊어졌습니다 (prev_hash가 앞 전표의 row_hash와 다름). 앞쪽 전표가 삭제되었거나 바뀌었습니다.";
				} else if (!LedgerHasher.hash(e).equals(e.getRowHash())) {
					firstBreak = e;
					reason = "전표 내용이 기록 당시와 다릅니다 (row_hash를 다시 계산한 값과 다름).";
				}
			}
			prev = e.getRowHash();
		}

		List<IntegrityReport.AnchorCheck> checks = new ArrayList<>();
		for (LedgerAnchor anchor : anchors) {
			String actual = anchor.ledgerId() == 0 ? LedgerHasher.GENESIS : hashById.get(anchor.ledgerId());
			checks.add(new IntegrityReport.AnchorCheck(anchor, actual, anchor.rowHash().equals(actual)));
		}
		List<LocalDate> unanchored = closedDates.stream()
				.filter(d -> anchors.stream().noneMatch(a -> a.businessDate().equals(d)))
				.toList();
		return new IntegrityReport(entries.size(), firstBreak, reason, checks, unanchored);
	}

}
