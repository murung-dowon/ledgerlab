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
import kr.ac.hufs.ledgerlab.ledger.CashService;
import kr.ac.hufs.ledgerlab.ledger.EntryType;
import kr.ac.hufs.ledgerlab.ledger.ErrorCode;
import kr.ac.hufs.ledgerlab.ledger.LedgerEntry;
import kr.ac.hufs.ledgerlab.ledger.LedgerMapper;
import kr.ac.hufs.ledgerlab.ledger.MemberService;

/**
 * 보정 전표 검증. 테스트마다 롤백됩니다.
 */
@SpringBootTest
@Transactional
class AdjustServiceTest {

	@Autowired
	AdjustService adjustService;

	@Autowired
	FaultInjectionService faultInjectionService;

	@Autowired
	CloseService closeService;

	@Autowired
	ReconService reconService;

	@Autowired
	ReconMapper reconMapper;

	@Autowired
	BusinessDateService businessDateService;

	@Autowired
	MemberService memberService;

	@Autowired
	CashService cashService;

	@Autowired
	AccountMapper accountMapper;

	@Autowired
	LedgerMapper ledgerMapper;

	@Autowired
	JdbcTemplate jdbcTemplate;

	long accountId;
	String accountNo;

	@BeforeEach
	void setUp() {
		memberService.signup("adjust-test", "password123", "보정테스트");
		accountId = memberService.login("adjust-test", "password123").accountId();
		accountNo = accountMapper.findByIdForUpdate(accountId).getAccountNo();
		cashService.deposit(accountId, 100_000);
	}

	@Test
	void 보정하면_잔고는_그대로고_다음_검산부터_일치하며_지난_결과는_남는다() {
		faultInjectionService.corruptCash(accountNo, 10_000);
		LocalDate day1 = closeToday();
		assertThat(diffOn(day1)).isEqualTo(10_000);

		long txId = adjustService.adjust(accountNo, "KRW", 10_000, " 입금 전표 누락 ");

		LedgerEntry entry = ledgerMapper.findByTxId(txId).get(0);
		assertThat(entry.getEntryType()).isEqualTo(EntryType.ADJUST);
		assertThat(entry.getMemo()).isEqualTo("입금 전표 누락");
		assertThat(accountMapper.findByIdForUpdate(accountId).getCashBalance()).isEqualTo(110_000);

		LocalDate day2 = closeToday();
		assertThat(diffOn(day2)).isZero();
		assertThat(diffOn(day1)).isEqualTo(10_000);
	}

	@Test
	void 같은_보정을_두_번_누르면_두_번째는_거절한다() {
		faultInjectionService.corruptCash(accountNo, 10_000);
		adjustService.adjust(accountNo, "KRW", 10_000, "사유");

		assertThatThrownBy(() -> adjustService.adjust(accountNo, "KRW", 10_000, "사유"))
				.extracting("errorCode").isEqualTo(ErrorCode.ADJUST_AMOUNT_CHANGED);
		assertThat(ledgerMapper.sumByAccountAndAsset(accountId, "KRW")).isEqualTo(110_000);
	}

	@Test
	void 종목_수량도_보정할_수_있다() {
		jdbcTemplate.update("INSERT INTO holding (account_id, stock_code, quantity) VALUES (?, '005930', 3)", accountId);

		adjustService.adjust(accountNo, "005930", 3, "매수 전표 누락");

		assertThat(ledgerMapper.sumByAccountAndAsset(accountId, "005930")).isEqualTo(3);
	}

	@Test
	void 사유가_없거나_계좌와_자산이_없으면_INVALID_INPUT() {
		faultInjectionService.corruptCash(accountNo, 10_000);

		assertInvalid(accountNo, "KRW", " ");
		assertInvalid(accountNo, "KRW", "가".repeat(201));
		assertInvalid("999-999999", "KRW", "사유");
		assertInvalid(accountNo, "NOPE", "사유");
	}

	@Test
	void 보정한_뒤_새로_어긋나면_새로_어긋난_날을_짚는다() {
		faultInjectionService.corruptCash(accountNo, 10_000);
		LocalDate day1 = closeToday();
		assertThat(openBreak().getBusinessDate()).isEqualTo(day1);

		adjustService.adjust(accountNo, "KRW", 10_000, "사유");
		closeToday();
		assertThat(openBreak()).isNull();

		faultInjectionService.corruptCash(accountNo, -3_000);
		LocalDate day3 = closeToday();
		assertThat(openBreak().getBusinessDate()).isEqualTo(day3);
		assertThat(openBreak().getDayDiff()).isEqualTo(-3_000);
	}

	private void assertInvalid(String no, String asset, String memo) {
		assertThatThrownBy(() -> adjustService.adjust(no, asset, 10_000, memo))
				.extracting("errorCode").isEqualTo(ErrorCode.INVALID_INPUT);
	}

	private ReconTrace openBreak() {
		return ReconTrace.findOpenBreak(reconMapper.findDailyTrace(accountId, "KRW"));
	}

	private long diffOn(LocalDate date) {
		List<ReconResult> results = reconMapper.findResults(reconService.run(date).getRunAt(), false);
		return results.stream().filter(r -> r.getAccountId() == accountId && r.getAssetCode().equals("KRW"))
				.findFirst().orElseThrow().getDiff();
	}

	private LocalDate closeToday() {
		return closeService.close(businessDateService.current()).closedDate();
	}

}
