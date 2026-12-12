package kr.ac.hufs.ledgerlab.ledger;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 원장 전표 한 행 (ledger 테이블).
 */
public class LedgerEntry {

	private Long ledgerId;
	private long txId;
	private long accountId;
	private LocalDate businessDate;
	private EntryType entryType;
	private String assetCode;
	private long amount;
	private Long orderId;
	private Long reversalOf;
	private String memo;
	private String prevHash;
	private String rowHash;
	private LocalDateTime createdAt;

	public Long getLedgerId() {
		return ledgerId;
	}

	public void setLedgerId(Long ledgerId) {
		this.ledgerId = ledgerId;
	}

	public long getTxId() {
		return txId;
	}

	public void setTxId(long txId) {
		this.txId = txId;
	}

	public long getAccountId() {
		return accountId;
	}

	public void setAccountId(long accountId) {
		this.accountId = accountId;
	}

	public LocalDate getBusinessDate() {
		return businessDate;
	}

	public void setBusinessDate(LocalDate businessDate) {
		this.businessDate = businessDate;
	}

	public EntryType getEntryType() {
		return entryType;
	}

	public void setEntryType(EntryType entryType) {
		this.entryType = entryType;
	}

	public String getAssetCode() {
		return assetCode;
	}

	public void setAssetCode(String assetCode) {
		this.assetCode = assetCode;
	}

	public long getAmount() {
		return amount;
	}

	public void setAmount(long amount) {
		this.amount = amount;
	}

	public Long getOrderId() {
		return orderId;
	}

	public void setOrderId(Long orderId) {
		this.orderId = orderId;
	}

	public Long getReversalOf() {
		return reversalOf;
	}

	public void setReversalOf(Long reversalOf) {
		this.reversalOf = reversalOf;
	}

	public String getMemo() {
		return memo;
	}

	public void setMemo(String memo) {
		this.memo = memo;
	}

	public String getPrevHash() {
		return prevHash;
	}

	public void setPrevHash(String prevHash) {
		this.prevHash = prevHash;
	}

	public String getRowHash() {
		return rowHash;
	}

	public void setRowHash(String rowHash) {
		this.rowHash = rowHash;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

}
