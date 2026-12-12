package kr.ac.hufs.ledgerlab.integrity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

/**
 * 애플리케이션 계정(ledgerlab_app) 권한 확인. 계정이 탈취돼도 원장을 고치거나 보호 장치를 끌 수 없어야 합니다.
 * 테스트 전체는 테이블 소유자로 돌기 때문에 여기서만 애플리케이션 계정으로 따로 접속합니다. 모든 문장은 롤백됩니다.
 */
class DbRoleTest {

	Connection conn;

	@BeforeEach
	void connect() throws SQLException {
		String url = System.getenv().getOrDefault("DB_URL", "jdbc:postgresql://localhost:5432/ledgerlab");
		conn = DriverManager.getConnection(url, "ledgerlab_app", "ledgerlab_app");
		conn.setAutoCommit(false);
	}

	@AfterEach
	void close() throws SQLException {
		conn.rollback();
		conn.close();
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"UPDATE ledger SET amount = amount WHERE ledger_id = 0",
			"DELETE FROM ledger WHERE ledger_id = 0",
			"TRUNCATE ledger",
			"UPDATE daily_balance SET quantity = quantity WHERE account_id = 0",
			"DELETE FROM daily_balance WHERE account_id = 0",
			"DELETE FROM recon_result WHERE recon_id = 0",
	})
	void 원장과_마감_기록은_고치거나_지울_권한이_없다(String sql) {
		assertThatThrownBy(() -> execute(sql)).isInstanceOf(SQLException.class)
				.hasMessageContaining("permission denied");
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"ALTER TABLE ledger DISABLE TRIGGER trg_ledger_no_update_delete",
			"DROP TRIGGER trg_ledger_no_update_delete ON ledger",
			"ALTER TABLE ledger DROP COLUMN row_hash",
	})
	void 원장_보호_장치는_테이블_소유자만_바꿀_수_있다(String sql) {
		assertThatThrownBy(() -> execute(sql)).isInstanceOf(SQLException.class)
				.hasMessageContaining("must be owner");
	}

	@Test
	void 원장_조회와_마감_잠금은_할_수_있다() throws SQLException {
		execute("SELECT count(*) FROM ledger");
		execute("LOCK TABLE account, holding IN SHARE ROW EXCLUSIVE MODE");
		assertThat(conn.isClosed()).isFalse();
	}

	private void execute(String sql) throws SQLException {
		try (Statement st = conn.createStatement()) {
			st.execute(sql);
		} catch (SQLException e) {
			conn.rollback();
			throw e;
		}
	}

}
