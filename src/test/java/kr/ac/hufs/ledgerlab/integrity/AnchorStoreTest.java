package kr.ac.hufs.ledgerlab.integrity;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AnchorStoreTest {

	@TempDir
	Path dir;

	@Test
	void 앵커를_덧붙이고_순서대로_읽는다() {
		AnchorStore store = new AnchorStore(dir.resolve("sub/anchors.tsv").toString());
		assertThat(store.readAll()).isEmpty();

		LedgerAnchor first = new LedgerAnchor(LocalDate.of(2026, 10, 12), 3, "a".repeat(64),
				LocalDateTime.of(2026, 10, 12, 18, 0, 1));
		LedgerAnchor second = new LedgerAnchor(LocalDate.of(2026, 10, 13), 9, "b".repeat(64),
				LocalDateTime.of(2026, 10, 13, 18, 0, 2));
		store.append(first);
		store.append(second);

		assertThat(store.readAll()).containsExactly(first, second);
	}

}
