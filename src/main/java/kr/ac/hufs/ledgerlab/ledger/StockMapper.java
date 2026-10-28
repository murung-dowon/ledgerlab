package kr.ac.hufs.ledgerlab.ledger;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StockMapper {

	List<Stock> findAll();

	/** 종목 코드로 조회. 없으면 null. */
	Stock findByCode(String stockCode);
}
