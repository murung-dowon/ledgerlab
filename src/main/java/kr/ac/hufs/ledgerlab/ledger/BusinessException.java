package kr.ac.hufs.ledgerlab.ledger;

/**
 * 업무 규칙 위반. 던지면 트랜잭션이 롤백됩니다 (RuntimeException).
 */
public class BusinessException extends RuntimeException {

	private final ErrorCode errorCode;

	public BusinessException(ErrorCode errorCode) {
		super(errorCode.name());
		this.errorCode = errorCode;
	}

	public ErrorCode getErrorCode() {
		return errorCode;
	}

}
