package kr.ac.hufs.ledgerlab.ledger;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.IllegalTransactionStateException;

/**
 * 트랜잭션 없이 원장을 기록하려 하면 막히는지 확인합니다. (클래스에 @Transactional이 없어야 하므로 분리)
 */
@SpringBootTest
class LedgerServiceTransactionTest {

	@Autowired
	LedgerService ledgerService;

	@Test
	void 트랜잭션_밖에서_호출하면_예외() {
		assertThatThrownBy(() -> ledgerService.record(1L, EntryType.DEPOSIT, Posting.cash(1_000)))
				.isInstanceOf(IllegalTransactionStateException.class);
	}

}
