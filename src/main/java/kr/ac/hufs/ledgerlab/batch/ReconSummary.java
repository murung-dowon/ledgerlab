package kr.ac.hufs.ledgerlab.batch;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 검산 실행 1회 요약.
 */
public class ReconSummary {

	private LocalDate businessDate;
	private LocalDateTime runAt;
	private long total;
	private long mismatched;

	public boolean isAllMatched() {
		return mismatched == 0;
	}

	public LocalDate getBusinessDate() {
		return businessDate;
	}

	public void setBusinessDate(LocalDate businessDate) {
		this.businessDate = businessDate;
	}

	public LocalDateTime getRunAt() {
		return runAt;
	}

	public void setRunAt(LocalDateTime runAt) {
		this.runAt = runAt;
	}

	public long getTotal() {
		return total;
	}

	public void setTotal(long total) {
		this.total = total;
	}

	public long getMismatched() {
		return mismatched;
	}

	public void setMismatched(long mismatched) {
		this.mismatched = mismatched;
	}

}
