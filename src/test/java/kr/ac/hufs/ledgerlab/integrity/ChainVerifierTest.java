package kr.ac.hufs.ledgerlab.integrity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import kr.ac.hufs.ledgerlab.ledger.EntryType;
import kr.ac.hufs.ledgerlab.ledger.LedgerEntry;
import kr.ac.hufs.ledgerlab.ledger.LedgerHasher;

/**
 * 해시 체인·앵커 검증 로직 단위 테스트 (DB 없음).
 */
class ChainVerifierTest {

	static final LocalDate DAY1 = LocalDate.of(2026, 10, 12);
	static final LocalDate DAY2 = LocalDate.of(2026, 10, 13);

	List<LedgerEntry> chain;
	List<LedgerAnchor> anchors;

	@BeforeEach
	void setUp() {
		chain = new ArrayList<>();
		append(DAY1, EntryType.DEPOSIT, "KRW", 1_000_000, null);
		append(DAY1, EntryType.BUY, "KRW", -140_000, null);
		append(DAY1, EntryType.BUY, "005930", 2, null);
		// 마감 1일차: 3번 전표까지
		anchors = new ArrayList<>(List.of(anchorAt(DAY1, 2)));
		append(DAY2, EntryType.WITHDRAW, "KRW", -50_000, null);
		append(DAY2, EntryType.ADJUST, "KRW", 7, "보정; 구분자|포함 메모");
		anchors.add(anchorAt(DAY2, 4));
	}

	@Test
	void 손대지_않은_원장은_통과한다() {
		IntegrityReport report = ChainVerifier.verify(chain, anchors, List.of(DAY1, DAY2));

		assertThat(report.isOk()).isTrue();
		assertThat(report.checkedRows()).isEqualTo(5);
		assertThat(report.unanchoredDates()).isEmpty();
	}

	@Test
	void 전표_금액을_고치면_그_전표에서_체인이_끊어진다() {
		chain.get(1).setAmount(-14_000);

		IntegrityReport report = ChainVerifier.verify(chain, anchors, List.of());

		assertThat(report.isChainOk()).isFalse();
		assertThat(report.firstBreak().getLedgerId()).isEqualTo(2L);
		assertThat(report.breakReason()).contains("row_hash");
	}

	@Test
	void 중간_전표를_지우면_다음_전표에서_체인이_끊어진다() {
		chain.remove(2);

		IntegrityReport report = ChainVerifier.verify(chain, anchors, List.of());

		assertThat(report.isChainOk()).isFalse();
		assertThat(report.firstBreak().getLedgerId()).isEqualTo(4L);
		assertThat(report.breakReason()).contains("prev_hash");
	}

	@Test
	void 고친_뒤_체인을_전부_다시_계산하면_체인은_통과하지만_앵커가_잡아낸다() {
		chain.get(1).setAmount(-14_000);
		rehashAll();

		IntegrityReport report = ChainVerifier.verify(chain, anchors, List.of());

		assertThat(report.isChainOk()).isTrue();
		assertThat(report.isAnchorsOk()).isFalse();
		assertThat(report.anchorChecks()).extracting(IntegrityReport.AnchorCheck::ok).containsExactly(false, false);
	}

	@Test
	void 마지막_전표들을_지우면_체인은_통과하지만_앵커가_잡아낸다() {
		chain.remove(4);
		chain.remove(3);

		IntegrityReport report = ChainVerifier.verify(chain, anchors, List.of());

		assertThat(report.isChainOk()).isTrue();
		assertThat(report.anchorChecks().get(0).ok()).isTrue();
		assertThat(report.anchorChecks().get(1).ok()).isFalse();
		assertThat(report.anchorChecks().get(1).actualHash()).isNull();
	}

	@Test
	void 앵커가_없는_마감일을_알려준다() {
		IntegrityReport report = ChainVerifier.verify(chain, anchors.subList(0, 1), List.of(DAY1, DAY2));

		assertThat(report.isOk()).isTrue();
		assertThat(report.unanchoredDates()).containsExactly(DAY2);
	}

	@Test
	void 빈_원장도_통과한다() {
		IntegrityReport report = ChainVerifier.verify(List.of(),
				List.of(new LedgerAnchor(DAY1, 0, LedgerHasher.GENESIS, LocalDateTime.now())), List.of(DAY1));

		assertThat(report.isOk()).isTrue();
	}

	private void append(LocalDate date, EntryType type, String asset, long amount, String memo) {
		LedgerEntry e = new LedgerEntry();
		e.setLedgerId((long) chain.size() + 1);
		e.setTxId(chain.size() + 1);
		e.setAccountId(1);
		e.setBusinessDate(date);
		e.setEntryType(type);
		e.setAssetCode(asset);
		e.setAmount(amount);
		e.setMemo(memo);
		e.setPrevHash(chain.isEmpty() ? LedgerHasher.GENESIS : chain.get(chain.size() - 1).getRowHash());
		e.setRowHash(LedgerHasher.hash(e));
		chain.add(e);
	}

	private LedgerAnchor anchorAt(LocalDate date, int index) {
		LedgerEntry e = chain.get(index);
		return new LedgerAnchor(date, e.getLedgerId(), e.getRowHash(), LocalDateTime.now());
	}

	private void rehashAll() {
		String prev = LedgerHasher.GENESIS;
		for (LedgerEntry e : chain) {
			e.setPrevHash(prev);
			e.setRowHash(LedgerHasher.hash(e));
			prev = e.getRowHash();
		}
	}

}
