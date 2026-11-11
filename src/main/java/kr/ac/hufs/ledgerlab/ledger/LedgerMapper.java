package kr.ac.hufs.ledgerlab.ledger;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LedgerMapper {

	/** 한 거래로 생기는 전표 묶음 번호 */
	long nextTxId();

	int insert(LedgerEntry entry);

	List<LedgerEntry> findByTxId(long txId);

	/** 계좌의 최근 전표 (최신순) */
	List<LedgerEntry> findRecentByAccount(@Param("accountId") long accountId, @Param("limit") int limit);

	/** 계좌·자산별 원장 합계. 운영 잔고와 같아야 합니다. */
	long sumByAccountAndAsset(@Param("accountId") long accountId, @Param("assetCode") String assetCode);

	/** 거래내역 (tx_id 단위로 묶음, 최신순) */
	List<TradeHistory> findHistoryByAccount(@Param("accountId") long accountId, @Param("limit") int limit);
}
