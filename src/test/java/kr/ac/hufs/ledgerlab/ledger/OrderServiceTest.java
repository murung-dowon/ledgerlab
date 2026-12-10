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
 * 매수·매도 검증. 시드 가격 삼성전자(005930) 70,000원 기준입니다.
 */
@SpringBootTest
@Transactional
class OrderServiceTest {

	static final String SAMSUNG = "005930";
	static final long PRICE = 70_000;

	@Autowired
	OrderService orderService;

	@Autowired
	CashService cashService;

	@Autowired
	AccountMapper accountMapper;

	@Autowired
	HoldingMapper holdingMapper;

	@Autowired
	OrderMapper orderMapper;

	@Autowired
	LedgerMapper ledgerMapper;

	@Autowired
	JdbcTemplate jdbcTemplate;

	long accountId;

	@BeforeEach
	void setUp() {
		// 로컬 DB에서 가격을 갱신했어도 결과가 같도록 시드 가격으로 맞춥니다 (롤백됨)
		jdbcTemplate.update("UPDATE stock SET price = ? WHERE stock_code = ?", PRICE, SAMSUNG);
		jdbcTemplate.update("UPDATE stock SET price = 40000 WHERE stock_code = '035720'");
		Long memberId = jdbcTemplate.queryForObject(
				"INSERT INTO member (login_id, password, name) VALUES ('order-test', 'x', '테스트') RETURNING member_id",
				Long.class);
		accountId = jdbcTemplate.queryForObject(
				"INSERT INTO account (account_no, member_id) VALUES ('999-000003', ?) RETURNING account_id",
				Long.class, memberId);
		cashService.deposit(accountId, 1_000_000);
	}

	@Test
	void 매수하면_예수금이_줄고_보유가_늘고_주문과_원장_2줄이_남는다() {
		Order order = orderService.place(accountId, SAMSUNG, OrderSide.BUY, 3);

		assertThat(cash()).isEqualTo(1_000_000 - 3 * PRICE);
		assertThat(holdingMapper.findQuantity(accountId, SAMSUNG)).isEqualTo(3);

		Order saved = orderMapper.findById(order.getOrderId());
		assertThat(saved.getSide()).isEqualTo(OrderSide.BUY);
		assertThat(saved.getPrice()).isEqualTo(PRICE);
		assertThat(saved.getAmount()).isEqualTo(3 * PRICE);
		assertThat(saved.getStatus()).isEqualTo("FILLED");

		List<LedgerEntry> entries = ledgerOf(order);
		assertThat(entries).hasSize(2);
		assertThat(entries).allSatisfy(e -> assertThat(e.getEntryType()).isEqualTo(EntryType.BUY));
		assertThat(entries).extracting(LedgerEntry::getTxId).containsOnly(entries.get(0).getTxId());
		assertThat(entries).extracting(LedgerEntry::getAssetCode).containsExactly(Posting.KRW, SAMSUNG);
		assertThat(entries).extracting(LedgerEntry::getAmount).containsExactly(-3 * PRICE, 3L);
	}

	@Test
	void 매도하면_보유가_줄고_예수금이_늘고_원장_2줄이_남는다() {
		orderService.place(accountId, SAMSUNG, OrderSide.BUY, 5);

		Order order = orderService.place(accountId, SAMSUNG, OrderSide.SELL, 2);

		assertThat(holdingMapper.findQuantity(accountId, SAMSUNG)).isEqualTo(3);
		assertThat(cash()).isEqualTo(1_000_000 - 5 * PRICE + 2 * PRICE);
		List<LedgerEntry> entries = ledgerOf(order);
		assertThat(entries).allSatisfy(e -> assertThat(e.getEntryType()).isEqualTo(EntryType.SELL));
		assertThat(entries).extracting(LedgerEntry::getAssetCode).containsExactly(SAMSUNG, Posting.KRW);
		assertThat(entries).extracting(LedgerEntry::getAmount).containsExactly(-2L, 2 * PRICE);
	}

	@Test
	void 예수금보다_많이_사면_INSUFFICIENT_CASH_이고_아무것도_바뀌지_않는다() {
		assertThatThrownBy(() -> orderService.place(accountId, SAMSUNG, OrderSide.BUY, 15))
				.isInstanceOf(BusinessException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.INSUFFICIENT_CASH);

		assertThat(cash()).isEqualTo(1_000_000);
		assertThat(holdingMapper.findQuantity(accountId, SAMSUNG)).isZero();
		assertThat(ledgerMapper.sumByAccountAndAsset(accountId, SAMSUNG)).isZero();
	}

	@Test
	void 보유보다_많이_팔면_INSUFFICIENT_QUANTITY() {
		orderService.place(accountId, SAMSUNG, OrderSide.BUY, 1);

		assertThatThrownBy(() -> orderService.place(accountId, SAMSUNG, OrderSide.SELL, 2))
				.isInstanceOf(BusinessException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.INSUFFICIENT_QUANTITY);

		assertThat(holdingMapper.findQuantity(accountId, SAMSUNG)).isEqualTo(1);
	}

	@Test
	void 산_적_없는_종목을_팔면_INSUFFICIENT_QUANTITY() {
		assertThatThrownBy(() -> orderService.place(accountId, "000660", OrderSide.SELL, 1))
				.extracting("errorCode").isEqualTo(ErrorCode.INSUFFICIENT_QUANTITY);
	}

	@Test
	void 잘못된_입력은_INVALID_INPUT_없는_종목은_STOCK_NOT_FOUND() {
		assertThatThrownBy(() -> orderService.place(accountId, SAMSUNG, OrderSide.BUY, 0))
				.extracting("errorCode").isEqualTo(ErrorCode.INVALID_INPUT);
		assertThatThrownBy(() -> orderService.place(accountId, SAMSUNG, OrderSide.BUY, Long.MAX_VALUE))
				.extracting("errorCode").isEqualTo(ErrorCode.INVALID_INPUT);
		assertThatThrownBy(() -> orderService.place(accountId, "999999", OrderSide.BUY, 1))
				.extracting("errorCode").isEqualTo(ErrorCode.STOCK_NOT_FOUND);
	}

	@Test
	void 사고팔기를_반복해도_운영_잔고와_원장_합계가_같다() {
		orderService.place(accountId, SAMSUNG, OrderSide.BUY, 4);
		orderService.place(accountId, "035720", OrderSide.BUY, 10);
		orderService.place(accountId, SAMSUNG, OrderSide.SELL, 1);
		orderService.place(accountId, "035720", OrderSide.SELL, 10);
		cashService.withdraw(accountId, 100_000);

		assertThat(ledgerMapper.sumByAccountAndAsset(accountId, Posting.KRW)).isEqualTo(cash());
		assertThat(ledgerMapper.sumByAccountAndAsset(accountId, SAMSUNG))
				.isEqualTo(holdingMapper.findQuantity(accountId, SAMSUNG)).isEqualTo(3);
		assertThat(ledgerMapper.sumByAccountAndAsset(accountId, "035720"))
				.isEqualTo(holdingMapper.findQuantity(accountId, "035720")).isZero();
	}

	private long cash() {
		return accountMapper.findByIdForUpdate(accountId).getCashBalance();
	}

	private List<LedgerEntry> ledgerOf(Order order) {
		Long txId = jdbcTemplate.queryForObject("SELECT DISTINCT tx_id FROM ledger WHERE order_id = ?", Long.class,
				order.getOrderId());
		return ledgerMapper.findByTxId(txId);
	}

}
