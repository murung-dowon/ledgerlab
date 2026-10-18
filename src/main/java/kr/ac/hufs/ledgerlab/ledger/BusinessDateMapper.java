package kr.ac.hufs.ledgerlab.ledger;

import java.time.LocalDate;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BusinessDateMapper {

	/** 마지막 마감일. 마감 이력이 없으면 null */
	LocalDate findLastClosedDate();

}
