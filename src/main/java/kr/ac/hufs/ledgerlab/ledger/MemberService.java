package kr.ac.hufs.ledgerlab.ledger;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 회원가입, 로그인 가입 시 계좌 1개를 같은 트랜젝션에서 함께 생성.
 */
@Service
public class MemberService {

    private final MemberMapper memberMapper;
    private final AccountMapper accountMapper;
    private final PasswordEncoder passwordEncoder;

    public MemberService(MemberMapper memberMapper, AccountMapper accountMapper, PasswordEncoder passwordEncoder) {
        this.memberMapper = memberMapper;
        this.accountMapper = accountMapper;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 회원 등록하고 계좌 생성. 계좌번호는 100-{member_id}
     * 잔고는 0으로 시작. 원장 전표는 안 남김.
     *
     * @param loginId
     * @param rawPassword
     * @param name
     * @return 생성된 회원 ID
     * @throws BusinessException DUPLICATE_LOGIN_ID: 이미 사용 중인 로그인 ID
     */
    @Transactional
    public long signup(String loginId, String rawPassword, String name) {

        if (memberMapper.existsByLoginId(loginId)) {
            throw new BusinessException(ErrorCode.DUPLICATE_LOGIN_ID);
        }

        Member member = new Member();
        member.setLoginId(loginId);
        member.setPassword(passwordEncoder.encode(rawPassword));
        member.setName(name);

        try {
            memberMapper.insert(member);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.DUPLICATE_LOGIN_ID);
        }

        Account account = new Account();
        account.setMemberId(member.getMemberId());
        account.setAccountNo(String.format("100-%06d", member.getMemberId()));
        accountMapper.insert(account);
        return member.getMemberId();
    }

    /**
     * 아이디, 비번 확인하고 세션에 넣을 로그인 정보 만듦
     *아이디가 없는 것과 비번이 틀리는 오류를 같은 오류로 처리해 아이디 존재 여부 드러내지 x
     *
     * @param loginId
     * @param rawPassword
     * @return
     * @throws BusinessException LOGIN_FAILED
     */
    public LoginMember login(String loginId, String rawPassword) {
        Member member = memberMapper.findByLoginId(loginId);
        if (member == null || !passwordEncoder.matches(rawPassword, member.getPassword())) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        Account account = accountMapper.findByMemberId(member.getMemberId());
        return new LoginMember(member.getMemberId(), member.getLoginId(), member.getName(), member.getRole(), account.getAccountId());
    }
}
