package kr.ac.hufs.ledgerlab.ledger;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AccountMapper {

	/** 거래 중 다른 거래가 같은 계좌를 바꾸지 못하도록 행을 잠그고 조회합니다. */
	Account findByIdForUpdate(long accountId);

	/** 예수금(운영 잔고)을 delta만큼 증감합니다. */
	int addCash(@Param("accountId") long accountId, @Param("delta") long delta);

}
