package kr.ac.hufs.ledgerlab.ledger;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * 원장 해시 체인 계산 규칙.
 *
 * <pre>
 * row_hash = SHA-256( ledger_id; tx_id; account_id; business_date; entry_type; asset_code; amount;
 *                     order_id; reversal_of; memo; prev_hash; )
 * </pre>
 *
 * 각 필드는 "글자 수:값;"으로 이어 붙이고, null은 "~;"로 씁니다. 글자 수를 붙이는 이유는 memo에
 * 구분자가 들어가도 필드 경계가 바뀌지 않게 하기 위해서입니다. 결과는 소문자 16진수 64자입니다.
 * 같은 규칙을 SQL로 옮긴 식이 demo/attack-3-dba-rehash.sql에 있습니다.
 *
 * created_at은 넣지 않습니다. DB 기본값으로 채워져 애플리케이션이 저장 전에 값을 알 수 없기 때문입니다.
 */
public final class LedgerHasher {

	/** 첫 전표의 prev_hash */
	public static final String GENESIS = "0".repeat(64);

	private LedgerHasher() {
	}

	public static String hash(LedgerEntry e) {
		StringBuilder sb = new StringBuilder();
		field(sb, e.getLedgerId());
		field(sb, e.getTxId());
		field(sb, e.getAccountId());
		field(sb, e.getBusinessDate());
		field(sb, e.getEntryType() == null ? null : e.getEntryType().name());
		field(sb, e.getAssetCode());
		field(sb, e.getAmount());
		field(sb, e.getOrderId());
		field(sb, e.getReversalOf());
		field(sb, e.getMemo());
		field(sb, e.getPrevHash());
		return sha256(sb.toString());
	}

	private static void field(StringBuilder sb, Object value) {
		if (value == null) {
			sb.append("~;");
			return;
		}
		String s = value.toString();
		// PostgreSQL length()와 같게 코드 포인트 수를 씁니다
		sb.append(s.codePointCount(0, s.length())).append(':').append(s).append(';');
	}

	private static String sha256(String s) {
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(md.digest(s.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

}
