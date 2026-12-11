package kr.ac.hufs.ledgerlab.ledger;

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

/**
 * 종목 가격 갱신 검증. 테스트마다 롤백됩니다.
 */
@SpringBootTest
@Transactional
class PriceServiceTest {

	@Autowired
	PriceService priceService;

	@Autowired
	StockMapper stockMapper;

	@Autowired
	BusinessDateService businessDateService;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@BeforeEach
	void setUp() {
		jdbcTemplate.update("UPDATE stock SET price = 100000, price_date = ?", businessDateService.current().minusDays(1));
	}

	@Test
	void 모든_종목이_5퍼센트_안에서_바뀌고_기준일이_현재_영업일이_된다() {
		LocalDate today = businessDateService.current();

		assertThat(priceService.refresh()).isEqualTo(today);

		List<Stock> stocks = stockMapper.findAll();
		assertThat(stocks).allSatisfy(s -> {
			assertThat(s.getPrice()).isBetween(95_000L, 105_000L);
			assertThat(s.getPrice() % 100).isZero();
			assertThat(s.getPriceDate()).isEqualTo(today);
		});
		assertThat(stocks).extracting(Stock::getPrice).doesNotContainSequence(
				java.util.Collections.nCopies(stocks.size(), stocks.get(0).getPrice()));
	}

	@Test
	void 같은_영업일에_두_번_갱신하면_거절하고_가격은_그대로다() {
		priceService.refresh();
		List<Long> before = stockMapper.findAll().stream().map(Stock::getPrice).toList();

		assertThatThrownBy(() -> priceService.refresh())
				.extracting("errorCode").isEqualTo(ErrorCode.PRICE_ALREADY_UPDATED);
		assertThat(stockMapper.findAll()).extracting(Stock::getPrice).isEqualTo(before);
	}

}
