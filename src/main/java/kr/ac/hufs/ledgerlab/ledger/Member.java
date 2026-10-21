package kr.ac.hufs.ledgerlab.ledger;

import java.time.LocalDateTime;

/**
 * 회원 테이블, password는 BCrypt 해시로 세션에는 안 넣음 -> LoginMember 사용함.
 */
public class Member {

    private long memberId;
    private String loginId;
    private String password;
    private String name;
    private String role;
    private LocalDateTime createAt;

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public long getMemberId() {
        return memberId;
    }

    public void setMemberId(long memberId) {
        this.memberId = memberId;
    }

    public String getLoginId() {
        return loginId;
    }

    public void setLoginId(String loginId) {
        this.loginId = loginId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public LocalDateTime getCreateAt() {
        return createAt;
    }

    public void setCreateAt(LocalDateTime createAt) {
        this.createAt = createAt;
    }
}
