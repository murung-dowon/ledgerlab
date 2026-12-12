package kr.ac.hufs.ledgerlab.ledger;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 원장 기록. 모든 거래 기능은 운영 잔고를 바꾼 뒤 같은 트랜잭션 안에서 이 서비스로 전표를 남깁니다.
 *
 * <pre>
 * 1. accountMapper.findByIdForUpdate()  계좌 잠금
 * 2. 잔고 검증                            부족하면 BusinessException
 * 3. 운영 잔고 갱신                        account.cash_balance, holding.quantity
 * 4. ledgerService.record()             전표 기록
 * </pre>
 *
 * MANDATORY라서 호출하는 쪽 메서드에 @Transactional이 없으면 예외가 납니다.
 * 운영 잔고만 바뀌고 원장이 빠지는(또는 그 반대) 상황을 막기 위해서입니다.
 */
@Service
public class LedgerService {

	private final LedgerMapper ledgerMapper;
	private final BusinessDateService businessDateService;

	public LedgerService(LedgerMapper ledgerMapper, BusinessDateService businessDateService) {
		this.ledgerMapper = ledgerMapper;
		this.businessDateService = businessDateService;
	}

	/**
	 * 주문과 무관한 거래(입금·출금 등)를 기록합니다.
	 *
	 * @return 전표 묶음 번호(tx_id)
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public long record(long accountId, EntryType entryType, Posting... postings) {
		return insert(accountId, entryType, null, null, postings);
	}

	/**
	 * 주문으로 생긴 거래를 기록합니다.
	 * 예) 매수: recordOrder(accountId, BUY, orderId, Posting.cash(-금액), Posting.stock(종목코드, 수량))
	 *
	 * @return 전표 묶음 번호(tx_id)
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public long recordOrder(long accountId, EntryType entryType, long orderId, Posting... postings) {
		return insert(accountId, entryType, orderId, null, postings);
	}

	/**
	 * 보정 전표를 기록합니다. 운영 잔고는 바꾸지 않고 원장에 빠진 만큼만 추가합니다.
	 *
	 * @param memo 보정 사유
	 * @return 전표 묶음 번호(tx_id)
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public long recordAdjust(long accountId, Posting posting, String memo) {
		return insert(accountId, EntryType.ADJUST, null, memo, posting);
	}

	public List<LedgerEntry> findRecent(long accountId, int limit) {
		return ledgerMapper.findRecentByAccount(accountId, limit);
	}

	/**
	 * 거래 하나를 전표 여러 줄로 기록합니다. 모든 줄은 같은 tx_id와 현재 영업일을 가집니다.
	 * 각 줄은 바로 앞 전표의 row_hash를 prev_hash로 받아 해시 체인을 잇습니다.
	 */
	private long insert(long accountId, EntryType entryType, Long orderId, String memo, Posting... postings) {
		if (postings.length == 0) {
			throw new IllegalArgumentException("at least one posting is required");
		}

		ledgerMapper.lockChain();
		ChainHead head = ledgerMapper.findChainHead();
		String prevHash = head == null ? LedgerHasher.GENESIS : head.rowHash();

		long txId = ledgerMapper.nextTxId();
		LocalDate businessDate = businessDateService.current();

		for (Posting posting : postings) {
			LedgerEntry entry = new LedgerEntry();
			entry.setTxId(txId);
			entry.setAccountId(accountId);
			entry.setBusinessDate(businessDate);
			entry.setEntryType(entryType);
			entry.setAssetCode(posting.assetCode());
			entry.setAmount(posting.amount());
			entry.setOrderId(orderId);
			entry.setMemo(memo);
			entry.setLedgerId(ledgerMapper.nextLedgerId());
			entry.setPrevHash(prevHash);
			entry.setRowHash(LedgerHasher.hash(entry));
			ledgerMapper.insert(entry);
			prevHash = entry.getRowHash();
		}
		return txId;
	}

}
