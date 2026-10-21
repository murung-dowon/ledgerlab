package kr.ac.hufs.ledgerlab.ledger;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class MemberServiceTest {

    @Autowired
    MemberService memberService;

    @Autowired
    MemberMapper memberMapper;

    @Autowired
    AccountMapper accountMapper;

    @Test
    void 가입하면_잔고_0인_계좌_1개_생성() {
        long memberId = memberService.signup("member-test", "password123", "테스트");

        Account account = accountMapper.findByMemberId(memberId);
        assertThat(account).isNotNull();
        assertThat(account.getCashBalance()).isZero();
        assertThat(account.getAccountNo()).isEqualTo(String.format("100-%06d", memberId));
    }

    @Test
    void 비밀번호는_평문이_아니라_해시로_저장() {
        memberService.signup("member-test", "password123", "테스트");

        Member member = memberMapper.findByLoginId("member-test");
        assertThat(member.getPassword()).isNotEqualTo("password123").startsWith("$2");
        assertThat(member.getRole()).isEqualTo("USER");
    }

    @Test
    void 같은_아이디로_다시_가입하면_DUPLICATE_LOGIN_ID() {
        memberService.signup("member-test", "password123", "테스트");

        assertThatThrownBy(() -> memberService.signup("member-test", "otherpass1", "다른사람"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DUPLICATE_LOGIN_ID);
    }

    @Test
    void 로그인하면_세션에_넣을_정보와_본인_계좌ID를_돌려줌() {
        long memberId = memberService.signup("member-test", "password123", "테스트");

        LoginMember login = memberService.login("member-test", "password123");

        assertThat(login.memberId()).isEqualTo(memberId);
        assertThat(login.name()).isEqualTo("테스트");
        assertThat(login.role()).isEqualTo("USER");
        assertThat(login.accountId()).isEqualTo(accountMapper.findByMemberId(memberId).getAccountId());
    }

    @Test
    void 비밀번호가_틀리면_LOGIN_FAILED() {
        memberService.signup("member-test", "password123", "테스트");

        assertThatThrownBy(() -> memberService.login("member-test", "wrongpass"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.LOGIN_FAILED);
    }

    @Test
    void 없는_아이디로_로그인_LOGIN_FAILED() {
        assertThatThrownBy(() -> memberService.login("no-such-user", "password123"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.LOGIN_FAILED);
    }

    @Test
    void 시드_운영자_계정으로_로그인() {
        LoginMember login = memberService.login("admin", "admin1234");

        assertThat(login.role()).isEqualTo("ADMIN");
    }
}