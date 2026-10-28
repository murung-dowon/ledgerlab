package kr.ac.hufs.ledgerlab.ledger;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 종목 조회 검증. 시드 데이터(db/02_seed.sql의 10종목)를 기준으로 함.
 */
@SpringBootTest
class StockMapperTest {

    @Autowired
    StockMapper stockMapper;

    @Test
    void 고정_10종목을_코드순으로_조회한다() {
        List<Stock> stocks = stockMapper.findAll();

        assertThat(stocks).hasSize(10);
        assertThat(stocks).extracting(Stock::getStockCode).isSorted();
    }

    @Test
    void 종목_코드로_상세를_조회한다() {
        Stock stock = stockMapper.findByCode("005930");

        assertThat(stock.getStockName()).isEqualTo("삼성전자");
        assertThat(stock.getPrice()).isPositive();
        assertThat(stock.getPriceDate()).isNotNull();
    }

    @Test
    void 없는_종목_코드는_null() {
        assertThat(stockMapper.findByCode("999999")).isNull();
    }

}