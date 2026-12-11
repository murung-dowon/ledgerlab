package kr.ac.hufs.ledgerlab.ledger;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StockMapper {

	List<Stock> findAll();

	/** 종목 코드로 조회. 없으면 null. */
	Stock findByCode(String stockCode);

	/** 기준일이 businessDate보다 이전인 종목의 가격을 ±5% 안에서 바꿉니다. 바뀐 종목 수를 돌려줍니다. */
	int refreshPrices(LocalDate businessDate);
}
