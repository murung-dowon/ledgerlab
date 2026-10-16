package kr.ac.hufs.ledgerlab.ledger;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StockMapper {

	List<Stock> findAll();

}
