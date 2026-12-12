-- 애플리케이션 전용 DB 계정 (최소 권한)
--
-- 테이블 소유자(ledgerlab)와 애플리케이션 접속 계정(ledgerlab_app)을 나눕니다.
-- 애플리케이션 계정이 탈취되어도 원장은 추가(INSERT)와 조회(SELECT)만 할 수 있고,
-- 트리거를 끄거나 지우는 일은 테이블 소유자만 할 수 있습니다.
--
-- 비밀번호는 로컬 개발용입니다. 운영 환경에서는 환경 변수(DB_PASSWORD)로 바꿉니다.

CREATE ROLE ledgerlab_app LOGIN PASSWORD 'ledgerlab_app';

GRANT CONNECT ON DATABASE ledgerlab TO ledgerlab_app;
GRANT USAGE ON SCHEMA public TO ledgerlab_app;

-- 원장: 추가·조회만. UPDATE·DELETE·TRUNCATE 권한이 없어 트리거보다 먼저 권한 검사에서 거절됩니다
GRANT SELECT, INSERT ON ledger TO ledgerlab_app;

-- 마감·검산 결과: 추가·조회만
GRANT SELECT, INSERT ON daily_balance, recon_result TO ledgerlab_app;

-- 운영 테이블: 거래 처리에 필요한 만큼
GRANT SELECT, INSERT, UPDATE ON member, account, holding, orders TO ledgerlab_app;
GRANT SELECT, UPDATE ON stock TO ledgerlab_app;

-- 일마감의 LOCK TABLE ... IN SHARE ROW EXCLUSIVE MODE는 UPDATE 또는 INSERT 권한이 있으면 실행할 수 있습니다

GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO ledgerlab_app;
