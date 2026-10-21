package kr.ac.hufs.ledgerlab.ledger;

import java.io.Serializable;

/**
 * 세션에 저장하는 로그인 정보(세션 키: LOGIN_MEMBER), 비밀번호는 x
 * 거래 기능은 요청 파라미터 대신 accountId를 사용해 본인의 계좌만 다루게 함.
 */
public record LoginMember(long memberId, String loginId, String name, String role, long accountId) implements Serializable {
}
