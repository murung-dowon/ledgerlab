package kr.ac.hufs.ledgerlab.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 회원가입 입력 값. 길이 제한은 member 테이블 컬럼 크기에 맞춤.
 * 비번 최대 64자는 BCrypt가 72바이트를 무시해서임.
 */
public class SignupForm {
    @NotBlank @Size(min = 4, max = 30)
    @Pattern(regexp = "^[a-zA-Z0-9_]+$")
    private String loginId;

    @NotBlank @Size(min = 8, max = 64)
    private String password;

    @NotBlank @Size(max = 30)
    private String name;

    public String getLoginId() {
        return loginId;
    }

    public void setLoginId(String loginId) {
        this.loginId = loginId;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
