package kr.ac.hufs.ledgerlab.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * 예수금 입금·출금 검증. 운영 잔고와 원장 합계가 항상 같은지 확인.
 */
@SpringBootTest
@Transactional
class CashServiceTest {

    @Autowired
    CashService cashService;

    @Autowired
    AccountMapper accountMapper;

    @Autowired
    LedgerMapper ledgerMapper;

    @Autowired
    JdbcTemplate jdbcTemplate;

    long accountId;

    @BeforeEach
    void setUp() {
        Long memberId = jdbcTemplate.queryForObject(
                "INSERT INTO member (login_id, password, name) VALUES ('cash-test', 'x', '테스트') RETURNING member_id",
                Long.class);
        accountId = jdbcTemplate.queryForObject(
                "INSERT INTO account (account_no, member_id) VALUES ('999-000002', ?) RETURNING account_id",
                Long.class, memberId);
    }

    @Test
    void 입금하면_예수금이_늘고_DEPOSIT_전표가_남음() {
        long txId = cashService.deposit(accountId, 100_000);

        assertThat(cashBalance()).isEqualTo(100_000);
        List<LedgerEntry> entries = ledgerMapper.findByTxId(txId);
        assertThat(entries).hasSize(1);
        assertThat(entries.get(0).getEntryType()).isEqualTo(EntryType.DEPOSIT);
        assertThat(entries.get(0).getAssetCode()).isEqualTo(Posting.KRW);
        assertThat(entries.get(0).getAmount()).isEqualTo(100_000);
    }

    @Test
    void 출금하면_예수금이_줄고_음수_WITHDRAW_전표가_남음() {
        cashService.deposit(accountId, 100_000);

        long txId = cashService.withdraw(accountId, 30_000);

        assertThat(cashBalance()).isEqualTo(70_000);
        LedgerEntry entry = ledgerMapper.findByTxId(txId).get(0);
        assertThat(entry.getEntryType()).isEqualTo(EntryType.WITHDRAW);
        assertThat(entry.getAmount()).isEqualTo(-30_000);
    }

    @Test
    void 잔고보다_많이_출금하면_INSUFFICIENT_CASH_이고_아무것도_바뀌지_않음() {
        cashService.deposit(accountId, 10_000);

        assertThatThrownBy(() -> cashService.withdraw(accountId, 10_001))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INSUFFICIENT_CASH);

        assertThat(cashBalance()).isEqualTo(10_000);
        assertThat(ledgerMapper.sumByAccountAndAsset(accountId, Posting.KRW)).isEqualTo(10_000);
    }

    @Test
    void 금액이_0_이하이거나_한도를_넘으면_INVALID_INPUT() {
        assertThatThrownBy(() -> cashService.deposit(accountId, 0))
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_INPUT);
        assertThatThrownBy(() -> cashService.withdraw(accountId, -1_000))
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_INPUT);
        assertThatThrownBy(() -> cashService.deposit(accountId, CashService.MAX_AMOUNT + 1))
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @Test
    void 입출금을_반복해도_운영_잔고와_원장_합계가_같음() {
        cashService.deposit(accountId, 500_000);
        cashService.withdraw(accountId, 120_000);
        cashService.deposit(accountId, 30_000);
        cashService.withdraw(accountId, 410_000);

        assertThat(cashBalance()).isZero();
        assertThat(ledgerMapper.sumByAccountAndAsset(accountId, Posting.KRW)).isEqualTo(cashBalance());
    }

    private long cashBalance() {
        return accountMapper.findByIdForUpdate(accountId).getCashBalance();
    }

}