package kr.ac.hufs.ledgerlab.integrity;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 마감 앵커 파일. DB 계정과 상관없이 애플리케이션 서버 파일에 덧붙이기만 합니다.
 *
 * DB 관리자가 원장을 고친 뒤 해시 체인 전체를 다시 계산해도, 이 파일에 남은 그날의 마지막 해시와는 달라집니다.
 * 시연에서는 로컬 파일이지만, 실제로는 DB 관리자가 손댈 수 없는 곳(별도 서버, 수정 불가 저장소, 외부 기관)에 둡니다.
 */
@Component
public class AnchorStore {

	private final Path file;

	public AnchorStore(@Value("${ledgerlab.anchor.file:anchors/ledger-anchors.tsv}") String file) {
		this.file = Path.of(file).toAbsolutePath();
	}

	public Path getFile() {
		return file;
	}

	public synchronized void append(LedgerAnchor anchor) {
		try {
			if (file.getParent() != null) {
				Files.createDirectories(file.getParent());
			}
			Files.writeString(file, anchor.toLine() + System.lineSeparator(), StandardCharsets.UTF_8,
					StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** 기록된 앵커 전체 (기록 순). 파일이 없으면 빈 목록 */
	public List<LedgerAnchor> readAll() {
		if (!Files.exists(file)) {
			return List.of();
		}
		try {
			List<LedgerAnchor> anchors = new ArrayList<>();
			for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
				if (!line.isBlank()) {
					anchors.add(LedgerAnchor.parse(line.strip()));
				}
			}
			return anchors;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

}
