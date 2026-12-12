package kr.ac.hufs.ledgerlab.ledger;

/**
 * 해시 체인의 마지막 전표.
 *
 * @param ledgerId 마지막 전표 번호. 원장이 비어 있으면 0
 * @param rowHash  마지막 전표의 row_hash. 원장이 비어 있으면 {@link LedgerHasher#GENESIS}
 */
public record ChainHead(long ledgerId, String rowHash) {

	public static final ChainHead EMPTY = new ChainHead(0, LedgerHasher.GENESIS);

}
