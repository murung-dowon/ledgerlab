package kr.ac.hufs.ledgerlab.ledger;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LedgerMapper {

	/** 한 거래로 생기는 전표 묶음 번호 */
	long nextTxId();

	/**
	 * 원장 쓰기를 한 줄로 세웁니다 (트랜잭션 단위 advisory lock). 해시 체인은 앞 전표를 알아야 하므로
	 * 체인 끝 조회부터 INSERT까지 다른 트랜잭션이 끼어들면 안 됩니다. 커밋·롤백 때 자동으로 풀립니다.
	 */
	void lockChain();

	/** 체인 끝 전표. 원장이 비어 있으면 null */
	ChainHead findChainHead();

	/** 다음 ledger_id. 해시에 ledger_id가 들어가므로 INSERT 전에 받아 둡니다 */
	long nextLedgerId();

	/** ledgerId·prevHash·rowHash까지 채운 전표를 저장합니다 */
	int insert(LedgerEntry entry);

	/** 체인 검증용 전체 전표 (ledger_id 순) */
	List<LedgerEntry> findAllForChain();

	List<LedgerEntry> findByTxId(long txId);

	/** 계좌의 최근 전표 (최신순) */
	List<LedgerEntry> findRecentByAccount(@Param("accountId") long accountId, @Param("limit") int limit);

	/** 계좌·자산별 원장 합계. 운영 잔고와 같아야 합니다. */
	long sumByAccountAndAsset(@Param("accountId") long accountId, @Param("assetCode") String assetCode);

	/** 거래내역 (tx_id 단위로 묶음, 최신순) */
	List<TradeHistory> findHistoryByAccount(@Param("accountId") long accountId, @Param("limit") int limit);
}
