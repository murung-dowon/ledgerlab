package kr.ac.hufs.ledgerlab.ledger;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 예수금 입금·출금. README "거래 기능 추가 패턴"(잠금 → 검증 → 운영 잔고 갱신 → 원장 기록)을 따름.
 */
@Service
public class CashService {

    /** 1회 입금·출금 한도 (모의투자용) */
    public static final long MAX_AMOUNT = 100_000_000L;

    private final AccountMapper accountMapper;
    private final LedgerService ledgerService;

    public CashService(AccountMapper accountMapper, LedgerService ledgerService) {
        this.accountMapper = accountMapper;
        this.ledgerService = ledgerService;
    }

    /**
     * 예수금을 입금합니다.
     *
     * @return 전표 묶음 번호(tx_id)
     * @throws BusinessException INVALID_INPUT: 금액이 0 이하이거나 한도 초과
     */
    @Transactional
    public long deposit(long accountId, long amount) {
        validateAmount(amount);
        accountMapper.findByIdForUpdate(accountId);
        accountMapper.addCash(accountId, amount);
        return ledgerService.record(accountId, EntryType.DEPOSIT, Posting.cash(amount));
    }

    /**
     * 예수금을 출금합니다.
     *
     * @return 전표 묶음 번호(tx_id)
     * @throws BusinessException INVALID_INPUT, INSUFFICIENT_CASH: 잔고 부족
     */
    @Transactional
    public long withdraw(long accountId, long amount) {
        validateAmount(amount);
        Account account = accountMapper.findByIdForUpdate(accountId);
        if (account.getCashBalance() < amount) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_CASH);
        }
        accountMapper.addCash(accountId, -amount);
        return ledgerService.record(accountId, EntryType.WITHDRAW, Posting.cash(-amount));
    }

    private void validateAmount(long amount) {
        if (amount <= 0 || amount > MAX_AMOUNT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

}