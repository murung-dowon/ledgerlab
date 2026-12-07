package kr.ac.hufs.ledgerlab.batch;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 검산 결과 한 줄 (recon_result + 계좌번호·회원 이름).
 * diff = snapshotQty - ledgerQty. 양수면 운영 잔고가 원장보다 많다는 뜻입니다.
 */
public class ReconResult {

	private long reconId;
	private LocalDate businessDate;
	private long accountId;
	private String accountNo;
	private String memberName;
	private String assetCode;
	private long ledgerQty;
	private long snapshotQty;
	private long diff;
	private boolean matched;
	private LocalDateTime runAt;

	public long getReconId() {
		return reconId;
	}

	public void setReconId(long reconId) {
		this.reconId = reconId;
	}

	public LocalDate getBusinessDate() {
		return businessDate;
	}

	public void setBusinessDate(LocalDate businessDate) {
		this.businessDate = businessDate;
	}

	public long getAccountId() {
		return accountId;
	}

	public void setAccountId(long accountId) {
		this.accountId = accountId;
	}

	public String getAccountNo() {
		return accountNo;
	}

	public void setAccountNo(String accountNo) {
		this.accountNo = accountNo;
	}

	public String getMemberName() {
		return memberName;
	}

	public void setMemberName(String memberName) {
		this.memberName = memberName;
	}

	public String getAssetCode() {
		return assetCode;
	}

	public void setAssetCode(String assetCode) {
		this.assetCode = assetCode;
	}

	public long getLedgerQty() {
		return ledgerQty;
	}

	public void setLedgerQty(long ledgerQty) {
		this.ledgerQty = ledgerQty;
	}

	public long getSnapshotQty() {
		return snapshotQty;
	}

	public void setSnapshotQty(long snapshotQty) {
		this.snapshotQty = snapshotQty;
	}

	public long getDiff() {
		return diff;
	}

	public void setDiff(long diff) {
		this.diff = diff;
	}

	public boolean isMatched() {
		return matched;
	}

	public void setMatched(boolean matched) {
		this.matched = matched;
	}

	public LocalDateTime getRunAt() {
		return runAt;
	}

	public void setRunAt(LocalDateTime runAt) {
		this.runAt = runAt;
	}

}
