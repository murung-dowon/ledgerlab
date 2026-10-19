package kr.ac.hufs.ledgerlab.ledger;

/**
 * 전표 한 줄의 자산 증감. amount는 부호 있는 값입니다 (KRW는 원, 종목은 주).
 */
public record Posting(String assetCode, long amount) {

	public static final String KRW = "KRW";

	public Posting {
		if (assetCode == null || assetCode.isBlank()) {
			throw new IllegalArgumentException("assetCode is required");
		}
		if (amount == 0) {
			throw new IllegalArgumentException("amount must not be 0");
		}
	}

	/** 예수금 증감 */
	public static Posting cash(long amount) {
		return new Posting(KRW, amount);
	}

	/** 보유 수량 증감 */
	public static Posting stock(String stockCode, long quantity) {
		return new Posting(stockCode, quantity);
	}

}
