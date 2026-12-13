package kr.ac.hufs.ledgerlab.batch;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CloseMapper {

	/**
	 * 마감 중에는 운영 잔고가 바뀌지 않도록 account·holding을 잠급니다.
	 * 진행 중인 거래가 있으면 그 거래가 끝날 때까지 기다리고, 마감이 끝날 때까지 새 거래는 대기합니다.
	 * 마감 두 개가 동시에 돌지도 않습니다.
	 */
	void lockForClose();

	/** 운영 잔고(account.cash_balance, holding.quantity)를 daily_balance로 복사합니다. @return 저장한 행 수 */
	int insertSnapshot(@Param("businessDate") LocalDate businessDate);

	/** 해당 영업일 스냅샷이 있는지 (= 마감된 날인지) */
	boolean existsSnapshot(@Param("businessDate") LocalDate businessDate);

	/** 마감된 영업일 전체 (오래된 순) */
	List<LocalDate> findClosedDates();

	/** 최근 마감 이력 (최신순) */
	List<CloseHistory> findRecentCloses(@Param("limit") int limit);

}
