package kr.ac.hufs.ledgerlab.ledger;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MemberMapper {

    /** 로그인 ID로 회원 조회. 없으면 null. */
    Member findByLoginId(String loginId);

    /** 로그인 ID 사용 여부 확인. */
    boolean existsByLoginId(String loginId);

    /** 회원 등록. 실행 후 member.getMemberId()에 저장된 ID가채워짐. role은 DB의 기본 값임. */
    int insert(Member member);
}
