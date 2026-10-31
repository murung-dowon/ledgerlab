package kr.ac.hufs.ledgerlab.ledger;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface HoldingMapper {

	/** 보유 수량(운영 잔고). 보유 이력이 없으면 0 */
	long findQuantity(@Param("accountId") long accountId, @Param("stockCode") String stockCode);

	/** 보유 수량을 늘립니다. 처음 사는 종목이면 행을 만듭니다. */
	int increase(@Param("accountId") long accountId, @Param("stockCode") String stockCode,
			@Param("quantity") long quantity);

	/** 보유 수량을 줄입니다. 호출 전에 보유 수량이 충분한지 확인해야 합니다. */
	int decrease(@Param("accountId") long accountId, @Param("stockCode") String stockCode,
			@Param("quantity") long quantity);

}
