package kr.ac.hufs.ledgerlab.batch;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import kr.ac.hufs.ledgerlab.ledger.Account;
import kr.ac.hufs.ledgerlab.ledger.AccountMapper;
import kr.ac.hufs.ledgerlab.ledger.BusinessException;
import kr.ac.hufs.ledgerlab.ledger.EntryType;
import kr.ac.hufs.ledgerlab.ledger.ErrorCode;
import kr.ac.hufs.ledgerlab.ledger.HoldingMapper;
import kr.ac.hufs.ledgerlab.ledger.LedgerMapper;
import kr.ac.hufs.ledgerlab.ledger.LedgerService;
import kr.ac.hufs.ledgerlab.ledger.Posting;
import kr.ac.hufs.ledgerlab.ledger.StockMapper;

/**
 * 보정 전표 등록 (기능 16). 운영자가 원인을 확인한 뒤, 원장에 빠진 만큼을 ADJUST 전표로 추가합니다.
 *
 * 운영 잔고와 이미 쌓인 원장은 바꾸지 않습니다. 전표는 현재 영업일로 기록하므로 지난 검산 결과도 그대로 남고,
 * 다음 마감 후 검산부터 일치합니다.
 */
@Service
public class AdjustService {

	private static final int MAX_MEMO = 200;

	private final AccountMapper accountMapper;
	private final HoldingMapper holdingMapper;
	private final StockMapper stockMapper;
	private final LedgerMapper ledgerMapper;
	private final LedgerService ledgerService;

	public AdjustService(AccountMapper accountMapper, HoldingMapper holdingMapper, StockMapper stockMapper,
			LedgerMapper ledgerMapper, LedgerService ledgerService) {
		this.accountMapper = accountMapper;
		this.holdingMapper = holdingMapper;
		this.stockMapper = stockMapper;
		this.ledgerMapper = ledgerMapper;
		this.ledgerService = ledgerService;
	}

	/** 'KRW' 또는 등록된 종목코드인지 */
	public boolean isValidAsset(String assetCode) {
		return Posting.KRW.equals(assetCode) || stockMapper.findByCode(assetCode) != null;
	}

	/** 지금 시점의 차이 = 운영 잔고 - 원장 합계. 0이면 보정할 것이 없습니다. */
	public long currentGap(Account account, String assetCode) {
		long balance = Posting.KRW.equals(assetCode)
				? account.getCashBalance()
				: holdingMapper.findQuantity(account.getAccountId(), assetCode);
		return balance - ledgerMapper.sumByAccountAndAsset(account.getAccountId(), assetCode);
	}

	/**
	 * 보정 전표를 등록합니다.
	 *
	 * @param amount 화면에서 확인한 차이. 현재 차이와 다르면 거절합니다 (버튼 두 번 클릭, 그사이 바뀐 잔고 방지)
	 * @param memo   보정 사유 (필수)
	 * @return 전표 묶음 번호(tx_id)
	 * @throws BusinessException INVALID_INPUT: 없는 계좌·자산, 사유 없음. ADJUST_AMOUNT_CHANGED: 현재 차이와 다름
	 */
	@Transactional
	public long adjust(String accountNo, String assetCode, long amount, String memo) {
		Account found = accountMapper.findByAccountNo(accountNo);
		if (found == null || !isValidAsset(assetCode) || amount == 0
				|| memo == null || memo.isBlank() || memo.trim().length() > MAX_MEMO) {
			throw new BusinessException(ErrorCode.INVALID_INPUT);
		}
		Account account = accountMapper.findByIdForUpdate(found.getAccountId());
		if (currentGap(account, assetCode) != amount) {
			throw new BusinessException(ErrorCode.ADJUST_AMOUNT_CHANGED);
		}
		return ledgerService.recordAdjust(account.getAccountId(), new Posting(assetCode, amount), memo.trim());
	}

}
