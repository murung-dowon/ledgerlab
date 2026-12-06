package kr.ac.hufs.ledgerlab.batch;

import java.time.LocalDate;

/**
 * 일마감 결과. closedDate를 마감했고, 다음 영업일은 closedDate + 1입니다.
 */
public record CloseResult(LocalDate closedDate, int snapshotRows) {

	public LocalDate nextBusinessDate() {
		return closedDate.plusDays(1);
	}

}
