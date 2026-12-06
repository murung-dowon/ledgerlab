package kr.ac.hufs.ledgerlab.batch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import kr.ac.hufs.ledgerlab.ledger.AccountMapper;
import kr.ac.hufs.ledgerlab.ledger.BusinessDateService;
import kr.ac.hufs.ledgerlab.ledger.BusinessException;
import kr.ac.hufs.ledgerlab.ledger.CashService;
import kr.ac.hufs.ledgerlab.ledger.ErrorCode;
import kr.ac.hufs.ledgerlab.ledger.MemberService;
import kr.ac.hufs.ledgerlab.ledger.OrderService;
import kr.ac.hufs.ledgerlab.ledger.OrderSide;

/**
 * 검산 실행 + 불일치 검출 검증. 테스트마다 롤백됩니다.
 * 다른 계좌의 데이터가 DB에 있어도 영향을 받지 않도록 테스트 계좌의 결과만 확인합니다.
 */
@SpringBootTest
@Transactional
class ReconServiceTest {

	@Autowired
	ReconService reconService;

	@Autowired
	ReconMapper reconMapper;

	@Autowired
	CloseService closeService;

	@Autowired
	FaultInjectionService faultInjectionService;

	@Autowired
	BusinessDateService businessDateService;

	@Autowired
	MemberService memberService;

	@Autowired
	CashService cashService;

	@Autowired
	OrderService orderService;

	@Autowired
	AccountMapper accountMapper;

	@Autowired
	JdbcTemplate jdbc;

	long accountId;
	String accountNo;

	@BeforeEach
	void setUp() {
		memberService.signup("recon-test", "password123", "검산테스트");
		accountId = memberService.login("recon-test", "password123").accountId();
		accountNo = accountMapper.findByIdForUpdate(accountId).getAccountNo();
		cashService.deposit(accountId, 1_000_000);
		orderService.place(accountId, "005930", OrderSide.BUY, 2);
	}

	@Test
	void 정상_거래만_있으면_모든_자산이_일치한다() {
		LocalDate today = closeToday();

		reconService.run(today);

		List<ReconResult> mine = myResults();
		assertThat(mine).extracting(ReconResult::getAssetCode).containsExactlyInAnyOrder("KRW", "005930");
		assertThat(mine).allMatch(ReconResult::isMatched);
		assertThat(mine).allMatch(r -> r.getDiff() == 0);
	}

	@Test
	void 원장_없이_예수금이_바뀌면_불일치로_검출된다() {
		faultInjectionService.corruptCash(accountNo, 10_000);
		LocalDate today = closeToday();

		ReconSummary summary = reconService.run(today);

		assertThat(summary.getMismatched()).isGreaterThanOrEqualTo(1);
		ReconResult krw = myResults().stream().filter(r -> r.getAssetCode().equals("KRW")).findFirst().orElseThrow();
		assertThat(krw.isMatched()).isFalse();
		assertThat(krw.getDiff()).isEqualTo(10_000);
		assertThat(krw.getSnapshotQty() - krw.getLedgerQty()).isEqualTo(10_000);
		assertThat(krw.getAccountNo()).isEqualTo(accountNo);
	}

	@Test
	void 불일치를_찾아도_잔고를_자동으로_고치지_않는다() {
		faultInjectionService.corruptCash(accountNo, 10_000);
		long before = accountMapper.findByIdForUpdate(accountId).getCashBalance();
		LocalDate today = closeToday();

		reconService.run(today);

		assertThat(accountMapper.findByIdForUpdate(accountId).getCashBalance()).isEqualTo(before);
	}

	@Test
	void 확정_잔고에_없는_종목이_원장에_남아_있으면_불일치로_검출된다() {
		LocalDate today = closeToday();
		// 마감 후 스냅샷에서 종목 행이 빠진 상황 (잔고 반영 누락)
		jdbc.update("DELETE FROM daily_balance WHERE business_date = ? AND account_id = ? AND asset_code = '005930'",
				today, accountId);

		reconService.run(today);

		ReconResult stock = myResults().stream().filter(r -> r.getAssetCode().equals("005930")).findFirst().orElseThrow();
		assertThat(stock.isMatched()).isFalse();
		assertThat(stock.getLedgerQty()).isEqualTo(2);
		assertThat(stock.getSnapshotQty()).isZero();
		assertThat(stock.getDiff()).isEqualTo(-2);
	}

	@Test
	void 검산은_그날까지의_원장만_대조한다() {
		LocalDate today = closeToday();
		cashService.deposit(accountId, 7_000); // 다음 영업일 거래

		reconService.run(today);

		assertThat(myResults()).allMatch(ReconResult::isMatched);
	}

	@Test
	void 마감되지_않은_날은_검산할_수_없다() {
		LocalDate notClosed = businessDateService.current();

		assertThatThrownBy(() -> reconService.run(notClosed))
				.isInstanceOf(BusinessException.class)
				.extracting(e -> ((BusinessException) e).getErrorCode())
				.isEqualTo(ErrorCode.NOT_CLOSED);
	}

	@Test
	void 날짜를_생략하면_마지막_마감일을_검산한다() {
		LocalDate today = closeToday();

		ReconSummary summary = reconService.run(null);

		assertThat(summary.getBusinessDate()).isEqualTo(today);
		assertThat(reconMapper.findLatestSummary(null).getRunAt()).isEqualTo(summary.getRunAt());
	}

	private LocalDate closeToday() {
		return closeService.close(businessDateService.current()).closedDate();
	}

	private List<ReconResult> myResults() {
		ReconSummary latest = reconMapper.findLatestSummary(null);
		return reconMapper.findResults(latest.getRunAt(), false).stream()
				.filter(r -> r.getAccountId() == accountId)
				.toList();
	}

}
