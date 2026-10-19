package kr.ac.hufs.ledgerlab.ledger;

/**
 * 원장 전표 유형. ledger.entry_type CHECK 제약과 값이 같아야 합니다.
 */
public enum EntryType {
	DEPOSIT,
	WITHDRAW,
	BUY,
	SELL,
	REVERSAL,
	ADJUST
}
