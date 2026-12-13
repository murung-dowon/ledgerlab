package kr.ac.hufs.ledgerlab.integrity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 마감 앵커: 일마감 시점의 해시 체인 끝. DB 밖(앵커 파일)에 한 줄씩 남깁니다.
 *
 * @param businessDate 마감한 영업일
 * @param ledgerId     그때 마지막 전표 번호 (원장이 비어 있으면 0)
 * @param rowHash      그 전표의 row_hash
 * @param closedAt     기록 시각
 */
public record LedgerAnchor(LocalDate businessDate, long ledgerId, String rowHash, LocalDateTime closedAt) {

	String toLine() {
		return businessDate + "\t" + ledgerId + "\t" + rowHash + "\t" + closedAt;
	}

	static LedgerAnchor parse(String line) {
		String[] f = line.split("\t");
		if (f.length != 4) {
			throw new IllegalArgumentException("invalid anchor line: " + line);
		}
		return new LedgerAnchor(LocalDate.parse(f[0]), Long.parseLong(f[1]), f[2], LocalDateTime.parse(f[3]));
	}

}
