package kr.ac.hufs.ledgerlab.ledger;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 현재 영업일 = 마지막 마감일 + 1. 마감 이력이 없으면 ledgerlab.initial-business-date를 씁니다.
 */
@Service
public class BusinessDateService {

	private final BusinessDateMapper businessDateMapper;
	private final LocalDate initialBusinessDate;

	public BusinessDateService(BusinessDateMapper businessDateMapper,
			@Value("${ledgerlab.initial-business-date}") String initialBusinessDate) {
		this.businessDateMapper = businessDateMapper;
		this.initialBusinessDate = LocalDate.parse(initialBusinessDate);
	}

	public LocalDate current() {
		LocalDate lastClosed = businessDateMapper.findLastClosedDate();
		return lastClosed == null ? initialBusinessDate : lastClosed.plusDays(1);
	}

	/** 마지막 마감일. 마감 이력이 없으면 null */
	public LocalDate lastClosed() {
		return businessDateMapper.findLastClosedDate();
	}

}
