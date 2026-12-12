package kr.ac.hufs.ledgerlab.integrity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import kr.ac.hufs.ledgerlab.batch.CloseService;
import kr.ac.hufs.ledgerlab.batch.ReconMapper;
import kr.ac.hufs.ledgerlab.batch.ReconResult;
import kr.ac.hufs.ledgerlab.batch.ReconService;
import kr.ac.hufs.ledgerlab.ledger.BusinessDateService;
import kr.ac.hufs.ledgerlab.ledger.CashService;
import kr.ac.hufs.ledgerlab.ledger.ChainHead;
import kr.ac.hufs.ledgerlab.ledger.LedgerMapper;
import kr.ac.hufs.ledgerlab.ledger.MemberService;
import kr.ac.hufs.ledgerlab.ledger.OrderService;
import kr.ac.hufs.ledgerlab.ledger.OrderSide;

/**
 * DB 관리자 공격 시나리오. demo/ 폴더의 시연 스크립트를 그대로 실행해, 시연 결과와 테스트가 같은지 확인합니다.
 * 테스트 계정은 테이블 소유자라서 스크립트의 트리거 끄기가 실제로 실행됩니다. 테스트마다 롤백됩니다.
 *
 * <pre>
 * 공격 2: 원장 + 운영 잔고 + 확정 잔고를 같이 고침  → 검산 통과, 해시 체인이 탐지
 * 공격 3: 공격 2 + 체인 전체 재계산               → 검산·체인 통과, 마감 앵커가 탐지
 * </pre>
 */
@SpringBootTest
@Transactional
class AttackScenarioTest {

	@Autowired
	MemberService memberService;

	@Autowired
	CashService cashService;

	@Autowired
	OrderService orderService;

	@Autowired
	CloseService closeService;

	@Autowired
	ReconService reconService;

	@Autowired
	ReconMapper reconMapper;

	@Autowired
	BusinessDateService businessDateService;

	@Autowired
	LedgerMapper ledgerMapper;

	@Autowired
	JdbcTemplate jdbc;

	long accountId;
	LocalDate closedDate;
	List<LedgerAnchor> anchors;
	long targetLedgerId;

	@BeforeEach
	void setUp() {
		// 로컬 DB에서 공격 시연을 이미 했다면 원장 전체 검증이 처음부터 실패하므로 건너뜁니다
		assumeTrue(ChainVerifier.verify(ledgerMapper.findAllForChain(), List.of(), List.of()).isChainOk(),
				"로컬 DB 원장이 이미 변조되어 있습니다. docker compose down -v 후 다시 실행하세요");

		memberService.signup("attack-test", "password123", "공격테스트");
		accountId = memberService.login("attack-test", "password123").accountId();
		cashService.deposit(accountId, 1_000_000);
		orderService.place(accountId, "005930", OrderSide.BUY, 2);

		closedDate = closeService.close(businessDateService.current()).closedDate();
		// 테스트 트랜잭션은 커밋되지 않아 앵커 파일이 생기지 않으므로, 마감 직후 체인 끝으로 앵커를 직접 만듭니다
		ChainHead head = ledgerMapper.findChainHead();
		anchors = List.of(new LedgerAnchor(closedDate, head.ledgerId(), head.rowHash(), LocalDateTime.now()));

		targetLedgerId = jdbc.queryForObject("SELECT min(ledger_id) FROM ledger WHERE entry_type = 'DEPOSIT'", Long.class);
	}

	@Test
	void 공격_전에는_검산과_무결성_검증이_모두_통과한다() {
		assertThat(myReconMatched()).isTrue();
		assertThat(verify().isOk()).isTrue();
	}

	@Test
	void 공격2_원장과_잔고를_함께_고치면_검산은_통과하지만_해시_체인이_잡아낸다() throws IOException {
		runScript("attack-2-dba-edit.sql");

		assertThat(myReconMatched()).isTrue();

		IntegrityReport report = verify();
		assertThat(report.isChainOk()).isFalse();
		assertThat(report.firstBreak().getLedgerId()).isEqualTo(targetLedgerId);
	}

	@Test
	void 공격3_체인까지_다시_계산하면_체인은_통과하지만_마감_앵커가_잡아낸다() throws IOException {
		runScript("attack-2-dba-edit.sql");
		runScript("attack-3-dba-rehash.sql");

		assertThat(myReconMatched()).isTrue();

		IntegrityReport report = verify();
		assertThat(report.isChainOk()).isTrue();
		assertThat(report.isAnchorsOk()).isFalse();
	}

	@Test
	void 재계산_스크립트는_애플리케이션과_같은_해시를_만든다() throws IOException {
		List<String> before = jdbc.queryForList("SELECT row_hash FROM ledger ORDER BY ledger_id", String.class);

		runScript("attack-3-dba-rehash.sql");

		assertThat(jdbc.queryForList("SELECT row_hash FROM ledger ORDER BY ledger_id", String.class))
				.isEqualTo(before);
	}

	/** 이번 테스트 계좌의 검산 결과만 봅니다 (로컬 DB에 다른 계좌의 불일치가 남아 있을 수 있음) */
	private boolean myReconMatched() {
		reconService.run(closedDate);
		List<ReconResult> mine = reconMapper.findResults(reconMapper.findLatestSummary(closedDate).getRunAt(), false)
				.stream().filter(r -> r.getAccountId() == accountId).toList();
		assertThat(mine).isNotEmpty();
		return mine.stream().allMatch(ReconResult::isMatched);
	}

	private IntegrityReport verify() {
		return ChainVerifier.verify(ledgerMapper.findAllForChain(), anchors, List.of(closedDate));
	}

	private void runScript(String name) throws IOException {
		jdbc.execute(Files.readString(Path.of("demo", name), StandardCharsets.UTF_8));
	}

}
