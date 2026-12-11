package kr.ac.hufs.ledgerlab.batch;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import kr.ac.hufs.ledgerlab.ledger.LedgerEntry;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ReconMapper {

	/**
	 * 검산: businessDate까지의 원장 합계와 그날 저장된 확정 잔고를 계좌·자산별로 대조해 recon_result에 쌓습니다.
	 *
	 * @param runAt 이번 실행을 묶는 시각. 같은 실행의 모든 행이 같은 값을 가집니다.
	 * @return 저장한 행 수 (대조한 계좌·자산 수)
	 */
	int insertRecon(@Param("businessDate") LocalDate businessDate, @Param("runAt") LocalDateTime runAt);

	/** 실행 1회의 요약. businessDate가 null이면 전체에서 가장 최근 실행 */
	ReconSummary findLatestSummary(@Param("businessDate") LocalDate businessDate);

	/** 최근 실행 요약 목록 (최신순) */
	List<ReconSummary> findRecentSummaries(@Param("limit") int limit);

	/** 실행 1회의 결과 행. 불일치가 먼저 오고, 계좌번호·자산 순 */
	List<ReconResult> findResults(@Param("runAt") LocalDateTime runAt, @Param("mismatchedOnly") boolean mismatchedOnly);

	/** 원인 추적: 계좌·자산 하나를 마감일별로 다시 맞춰 본 결과 (오래된 날부터) */
	List<ReconTrace> findDailyTrace(@Param("accountId") long accountId, @Param("assetCode") String assetCode);

	/** 원인 추적: 그날의 계좌·자산 원장 기록 */
	List<LedgerEntry> findDayEntries(@Param("accountId") long accountId, @Param("assetCode") String assetCode,
									 @Param("businessDate") LocalDate businessDate);

}
