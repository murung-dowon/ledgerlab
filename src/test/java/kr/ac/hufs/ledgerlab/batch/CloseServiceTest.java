package kr.ac.hufs.ledgerlab.batch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import kr.ac.hufs.ledgerlab.ledger.BusinessDateService;
import kr.ac.hufs.ledgerlab.ledger.BusinessException;
import kr.ac.hufs.ledgerlab.ledger.CashService;
import kr.ac.hufs.ledgerlab.ledger.ErrorCode;
import kr.ac.hufs.ledgerlab.ledger.LedgerEntry;
import kr.ac.hufs.ledgerlab.ledger.LedgerService;
import kr.ac.hufs.ledgerlab.ledger.MemberService;
import kr.ac.hufs.ledgerlab.ledger.OrderService;
import kr.ac.hufs.ledgerlab.ledger.OrderSide;

/**
 * 일마감 + 잔고 스냅샷 검증. 테스트마다 롤백됩니다.
 */
@SpringBootTest
@Transactional
class CloseServiceTest {

	@Autowired
	CloseService closeService;

	@Autowired
	BusinessDateService businessDateService;

	@Autowired
	MemberService memberService;

	@Autowired
	CashService cashService;

	@Autowired
	OrderService orderService;

	@Autowired
	LedgerService ledgerService;

	@Autowired
	JdbcTemplate jdbc;

	long accountId;

	@BeforeEach
	void setUp() {
		memberService.signup("close-test", "password123", "마감테스트");
		accountId = memberService.login("close-test", "password123").accountId();
		cashService.deposit(accountId, 1_000_000);
	}

	@Test
	void 마감하면_운영_잔고가_확정_잔고로_저장된다() {
		orderService.place(accountId, "005930", OrderSide.BUY, 3);
		LocalDate today = businessDateService.current();

		CloseResult result = closeService.close(today);

		assertThat(result.closedDate()).isEqualTo(today);
		Map<String, Long> snapshot = snapshotOf(today);
		long cash = jdbc.queryForObject("SELECT cash_balance FROM account WHERE account_id = ?", Long.class, accountId);
		assertThat(snapshot).containsEntry("KRW", cash).containsEntry("005930", 3L).hasSize(2);
	}

	@Test
	void 마감하면_영업일이_하루_넘어가고_이후_거래는_다음_영업일로_기록된다() {
		LocalDate today = businessDateService.current();

		closeService.close(today);
		cashService.deposit(accountId, 5_000);

		assertThat(businessDateService.current()).isEqualTo(today.plusDays(1));
		assertThat(businessDateService.lastClosed()).isEqualTo(today);
		LedgerEntry latest = ledgerService.findRecent(accountId, 1).get(0);
		assertThat(latest.getBusinessDate()).isEqualTo(today.plusDays(1));
	}

	@Test
	void 전량_매도한_종목은_확정_잔고에_저장하지_않는다() {
		orderService.place(accountId, "005930", OrderSide.BUY, 1);
		orderService.place(accountId, "005930", OrderSide.SELL, 1);
		LocalDate today = businessDateService.current();

		closeService.close(today);

		assertThat(snapshotOf(today)).containsOnlyKeys("KRW");
	}

	@Test
	void 화면에서_본_영업일이_이미_마감됐으면_다시_마감하지_않는다() {
		LocalDate today = businessDateService.current();
		closeService.close(today);

		assertThatThrownBy(() -> closeService.close(today))
				.isInstanceOf(BusinessException.class)
				.extracting(e -> ((BusinessException) e).getErrorCode())
				.isEqualTo(ErrorCode.ALREADY_CLOSED);
		assertThat(businessDateService.current()).isEqualTo(today.plusDays(1));
	}

	private Map<String, Long> snapshotOf(LocalDate date) {
		List<Map<String, Object>> rows = jdbc.queryForList(
				"SELECT asset_code, quantity FROM daily_balance WHERE business_date = ? AND account_id = ?", date, accountId);
		return rows.stream().collect(java.util.stream.Collectors.toMap(
				r -> (String) r.get("asset_code"), r -> ((Number) r.get("quantity")).longValue()));
	}

}
