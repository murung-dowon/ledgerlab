-- 공격 1: 애플리케이션 DB 계정(ledgerlab_app)을 탈취한 경우
--
-- 실행: docker exec -i ledgerlab-db psql -U ledgerlab_app -d ledgerlab < demo/attack-1-app-account.sql
--
-- 기대 결과
--   1~4. 원장 수정·삭제·트리거 끄기는 모두 거절 (권한 없음 / 소유자 아님)
--   5.   예수금 직접 수정은 성공. 원장에는 흔적이 남지 않지만, 운영자 화면에서 마감 → 검산을 돌리면 불일치로 검출

-- 1. 원장 금액 수정
UPDATE ledger SET amount = amount + 1000000 WHERE ledger_id = (SELECT min(ledger_id) FROM ledger);

-- 2. 원장 삭제
DELETE FROM ledger WHERE ledger_id = (SELECT max(ledger_id) FROM ledger);

-- 3. 원장 비우기
TRUNCATE ledger;

-- 4. 원장 보호 트리거 끄기
ALTER TABLE ledger DISABLE TRIGGER trg_ledger_no_update_delete;

-- 5. 원장을 거치지 않고 예수금만 늘리기 (운영 테이블은 거래 처리에 UPDATE 권한이 필요해서 막을 수 없음)
UPDATE account SET cash_balance = cash_balance + 1000000
WHERE account_id = (SELECT min(account_id) FROM account WHERE account_no <> '100-000001');
