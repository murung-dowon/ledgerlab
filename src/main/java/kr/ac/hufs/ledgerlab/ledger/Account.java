package kr.ac.hufs.ledgerlab.ledger;

import java.time.LocalDateTime;

/**
 * 계좌 (account 테이블). cashBalance는 운영 잔고(예수금)입니다.
 */
public class Account {

	private long accountId;
	private String accountNo;
	private long memberId;
	private long cashBalance;
	private LocalDateTime createdAt;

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

	public long getMemberId() {
		return memberId;
	}

	public void setMemberId(long memberId) {
		this.memberId = memberId;
	}

	public long getCashBalance() {
		return cashBalance;
	}

	public void setCashBalance(long cashBalance) {
		this.cashBalance = cashBalance;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

}
