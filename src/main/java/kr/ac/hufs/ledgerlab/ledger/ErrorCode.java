package kr.ac.hufs.ledgerlab.ledger;

/**
 * 오류 코드 (API 명세 5장). Controller는 flash 속성 error에 이 이름을 담아 redirect합니다.
 */
public enum ErrorCode {
	INVALID_INPUT,
	DUPLICATE_LOGIN_ID,
	LOGIN_FAILED,
	FORBIDDEN,
	INSUFFICIENT_CASH,
	INSUFFICIENT_QUANTITY,
	STOCK_NOT_FOUND,
	ALREADY_CANCELED,
	NOT_CLOSED,
	ALREADY_CLOSED,
	PRICE_ALREADY_UPDATED,
	ADJUST_AMOUNT_CHANGED
}
