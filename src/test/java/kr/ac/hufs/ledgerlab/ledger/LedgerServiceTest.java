package kr.ac.hufs.ledgerlab.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * 원장 기록 패턴 검증. 테스트마다 롤백되므로 로컬 DB에 데이터가 남지 않습니다.
 */
@SpringBootTest
@Transactional
class LedgerServiceTest {

	@Autowired
	LedgerService ledgerService;

	@Autowired
	LedgerMapper ledgerMapper;

	@Autowired
	AccountMapper accountMapper;

	@Autowired
	BusinessDateService businessDateService;

	@Autowired
	JdbcTemplate jdbcTemplate;

	long accountId;

	@BeforeEach
	void setUp() {
		Long memberId = jdbcTemplate.queryForObject(
				"INSERT INTO member (login_id, password, name) VALUES ('ledger-test', 'x', '테스트') RETURNING member_id",
				Long.class);
		accountId = jdbcTemplate.queryForObject(
				"INSERT INTO account (account_no, member_id) VALUES ('999-000001', ?) RETURNING account_id",
				Long.class, memberId);
	}

	@Test
	void 전표_여러_줄은_같은_txId와_현재_영업일로_기록된다() {
		long txId = ledgerService.record(accountId, EntryType.ADJUST,
				Posting.cash(-140_000), Posting.stock("005930", 2));

		List<LedgerEntry> entries = ledgerMapper.findByTxId(txId);
		assertThat(entries).hasSize(2);
		assertThat(entries).allSatisfy(e -> {
			assertThat(e.getAccountId()).isEqualTo(accountId);
			assertThat(e.getEntryType()).isEqualTo(EntryType.ADJUST);
			assertThat(e.getBusinessDate()).isEqualTo(businessDateService.current());
		});
		assertThat(entries).extracting(LedgerEntry::getAssetCode).containsExactly("KRW", "005930");
		assertThat(entries).extracting(LedgerEntry::getAmount).containsExactly(-140_000L, 2L);
	}

	@Test
	void 운영_잔고와_원장_합계가_일치한다() {
		// 입금 100,000 → 출금 30,000 을 기준 패턴(잠금 → 운영 잔고 갱신 → 원장 기록)으로 처리
		accountMapper.findByIdForUpdate(accountId);
		accountMapper.addCash(accountId, 100_000);
		ledgerService.record(accountId, EntryType.DEPOSIT, Posting.cash(100_000));

		accountMapper.findByIdForUpdate(accountId);
		accountMapper.addCash(accountId, -30_000);
		ledgerService.record(accountId, EntryType.WITHDRAW, Posting.cash(-30_000));

		Account account = accountMapper.findByIdForUpdate(accountId);
		assertThat(account.getCashBalance()).isEqualTo(70_000);
		assertThat(ledgerMapper.sumByAccountAndAsset(accountId, Posting.KRW)).isEqualTo(70_000);
		assertThat(ledgerService.findRecent(accountId, 10))
				.extracting(LedgerEntry::getEntryType)
				.containsExactly(EntryType.WITHDRAW, EntryType.DEPOSIT);
	}

	@Test
	void 금액이_0인_전표는_만들_수_없다() {
		assertThatThrownBy(() -> Posting.cash(0)).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void 전표는_앞_전표의_해시를_이어받아_체인을_만든다() {
		long tx1 = ledgerService.record(accountId, EntryType.DEPOSIT, Posting.cash(100_000));
		long tx2 = ledgerService.record(accountId, EntryType.ADJUST, Posting.cash(-140_000), Posting.stock("005930", 2));

		List<LedgerEntry> entries = new java.util.ArrayList<>(ledgerMapper.findByTxId(tx1));
		entries.addAll(ledgerMapper.findByTxId(tx2));
		assertThat(entries).hasSize(3);
		for (int i = 1; i < entries.size(); i++) {
			assertThat(entries.get(i).getPrevHash()).isEqualTo(entries.get(i - 1).getRowHash());
		}
		assertThat(entries).allSatisfy(e -> assertThat(e.getRowHash()).isEqualTo(LedgerHasher.hash(e)));
		assertThat(ledgerMapper.findChainHead().rowHash()).isEqualTo(entries.get(2).getRowHash());
	}

	@Test
	void 원장은_수정할_수_없다() {
		long txId = ledgerService.record(accountId, EntryType.DEPOSIT, Posting.cash(1_000));

		assertThatThrownBy(() -> jdbcTemplate.update("UPDATE ledger SET amount = 999 WHERE tx_id = ?", txId))
				.isInstanceOf(DataAccessException.class)
				.hasMessageContaining("append-only");
	}

	@Test
	void 영업일은_마지막_마감일_다음날이다() {
		LocalDate initial = businessDateService.current();

		jdbcTemplate.update("INSERT INTO daily_balance (business_date, account_id, asset_code, quantity) VALUES (?, ?, 'KRW', 0)",
				initial, accountId);

		assertThat(businessDateService.lastClosed()).isEqualTo(initial);
		assertThat(businessDateService.current()).isEqualTo(initial.plusDays(1));
	}

}
