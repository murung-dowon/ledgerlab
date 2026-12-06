package kr.ac.hufs.ledgerlab.batch;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import kr.ac.hufs.ledgerlab.ledger.Account;
import kr.ac.hufs.ledgerlab.ledger.AccountMapper;
import kr.ac.hufs.ledgerlab.ledger.BusinessException;
import kr.ac.hufs.ledgerlab.ledger.ErrorCode;

/**
 * 시연용 장애 주입. 원장 기록 없이 운영 잔고(예수금)만 바꿔 "잔고 반영 버그"를 흉내 냅니다.
 * 이후 마감 → 검산을 돌리면 해당 계좌가 불일치로 검출됩니다.
 *
 * 거래 기능 패턴(잠금 → 검증 → 운영 잔고 → 원장)을 일부러 어기는 유일한 코드입니다.
 * ledgerlab.demo.fault-injection=false이면 동작하지 않습니다.
 */
@Service
public class FaultInjectionService {

	private final AccountMapper accountMapper;
	private final boolean enabled;

	public FaultInjectionService(AccountMapper accountMapper,
			@Value("${ledgerlab.demo.fault-injection:false}") boolean enabled) {
		this.accountMapper = accountMapper;
		this.enabled = enabled;
	}

	public boolean isEnabled() {
		return enabled;
	}

	/**
	 * 예수금을 원장 없이 delta만큼 바꿉니다.
	 *
	 * @throws BusinessException FORBIDDEN: 기능 꺼짐, INVALID_INPUT: 없는 계좌, delta 0, 잔고가 음수가 됨
	 */
	@Transactional
	public void corruptCash(String accountNo, long delta) {
		if (!enabled) {
			throw new BusinessException(ErrorCode.FORBIDDEN);
		}
		Account account = accountNo == null ? null : accountMapper.findByAccountNo(accountNo.trim());
		if (account == null || delta == 0) {
			throw new BusinessException(ErrorCode.INVALID_INPUT);
		}
		accountMapper.findByIdForUpdate(account.getAccountId());
		try {
			accountMapper.addCash(account.getAccountId(), delta);
		} catch (DataIntegrityViolationException e) {
			throw new BusinessException(ErrorCode.INVALID_INPUT);
		}
	}

}
