package kr.ac.hufs.ledgerlab.batch;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 마감 이력 한 줄 (daily_balance를 영업일별로 묶은 값).
 */
public class CloseHistory {

	private LocalDate businessDate;
	private long accountCount;
	private long rowCount;
	private LocalDateTime closedAt;

	public LocalDate getBusinessDate() {
		return businessDate;
	}

	public void setBusinessDate(LocalDate businessDate) {
		this.businessDate = businessDate;
	}

	public long getAccountCount() {
		return accountCount;
	}

	public void setAccountCount(long accountCount) {
		this.accountCount = accountCount;
	}

	public long getRowCount() {
		return rowCount;
	}

	public void setRowCount(long rowCount) {
		this.rowCount = rowCount;
	}

	public LocalDateTime getClosedAt() {
		return closedAt;
	}

	public void setClosedAt(LocalDateTime closedAt) {
		this.closedAt = closedAt;
	}

}
