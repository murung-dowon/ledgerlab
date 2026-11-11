package kr.ac.hufs.ledgerlab.ledger;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * 잔고 조회(보유 종목)와 거래내역 조회 쿼리 검증. 테스트마다 롤백됩니다.
 */
@SpringBootTest
@Transactional
class BalanceQueryTest {

    @Autowired
    MemberService memberService;

    @Autowired
    CashService cashService;

    @Autowired
    OrderService orderService;

    @Autowired
    HoldingMapper holdingMapper;

    @Autowired
    LedgerMapper ledgerMapper;

    @Autowired
    AccountMapper accountMapper;

    @Autowired
    StockMapper stockMapper;

    long accountId;

    @BeforeEach
    void setUp() {
        memberService.signup("balance-test", "password123", "테스트");
        accountId = memberService.login("balance-test", "password123").accountId();
        cashService.deposit(accountId, 1_000_000);
    }

    @Test
    void 보유_종목은_종목명과_평가금액을_함께_보여준다() {
        orderService.place(accountId, "005930", OrderSide.BUY, 3);
        long price = stockMapper.findByCode("005930").getPrice();

        List<HoldingView> holdings = holdingMapper.findByAccount(accountId);

        assertThat(holdings).hasSize(1);
        HoldingView h = holdings.get(0);
        assertThat(h.getStockName()).isEqualTo("삼성전자");
        assertThat(h.getQuantity()).isEqualTo(3);
        assertThat(h.getEvalAmount()).isEqualTo(price * 3);
    }

    @Test
    void 전량_매도한_종목은_보유_목록에서_빠진다() {
        orderService.place(accountId, "005930", OrderSide.BUY, 1);
        orderService.place(accountId, "005930", OrderSide.SELL, 1);

        assertThat(holdingMapper.findByAccount(accountId)).isEmpty();
    }

    @Test
    void 거래내역은_전표를_거래_단위로_묶어_최신순으로_보여준다() {
        orderService.place(accountId, "005930", OrderSide.BUY, 2);
        Order sell = orderService.place(accountId, "005930", OrderSide.SELL, 1);

        List<TradeHistory> histories = ledgerMapper.findHistoryByAccount(accountId, 100);

        assertThat(histories).extracting(TradeHistory::getEntryType)
                .containsExactly(EntryType.SELL, EntryType.BUY, EntryType.DEPOSIT);

        TradeHistory latest = histories.get(0);
        assertThat(latest.getStockName()).isEqualTo("삼성전자");
        assertThat(latest.getQuantity()).isEqualTo(-1);
        assertThat(latest.getCashAmount()).isEqualTo(sell.getAmount());
        assertThat(latest.getPrice()).isEqualTo(sell.getPrice());

        TradeHistory deposit = histories.get(2);
        assertThat(deposit.getStockCode()).isNull();
        assertThat(deposit.getQuantity()).isNull();
        assertThat(deposit.getCashAmount()).isEqualTo(1_000_000);
    }

    @Test
    void 거래내역의_예수금_변동_합계는_현재_예수금과_같다() {
        orderService.place(accountId, "005930", OrderSide.BUY, 2);
        cashService.withdraw(accountId, 50_000);

        long sum = ledgerMapper.findHistoryByAccount(accountId, 100).stream()
                .mapToLong(TradeHistory::getCashAmount).sum();

        assertThat(sum).isEqualTo(accountMapper.findByIdForUpdate(accountId).getCashBalance());
    }

}