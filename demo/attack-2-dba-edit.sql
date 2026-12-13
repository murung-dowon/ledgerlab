-- 공격 2: DB 관리자(테이블 소유자) 권한으로 원장을 고치고 흔적을 맞춘 경우
--
-- 실행: docker exec -i ledgerlab-db psql -U ledgerlab -d ledgerlab -1 < demo/attack-2-dba-edit.sql
--
-- 첫 입금 전표 금액을 100만 원 늘리고, 운영 잔고와 지난 확정 잔고(daily_balance)까지 같은 만큼 늘립니다.
-- 원장 합계 = 운영 잔고 = 확정 잔고가 그대로 맞기 때문에 검산은 전부 일치로 통과합니다.
-- 기대 결과: 운영자 화면 "무결성 검증"에서 해당 전표부터 해시 체인이 끊어진 것으로 검출

ALTER TABLE ledger DISABLE TRIGGER trg_ledger_no_update_delete;

UPDATE account
SET cash_balance = cash_balance + 1000000
WHERE account_id = (SELECT account_id FROM ledger
                    WHERE ledger_id = (SELECT min(ledger_id) FROM ledger WHERE entry_type = 'DEPOSIT'));

UPDATE daily_balance d
SET quantity = d.quantity + 1000000
FROM ledger l
WHERE l.ledger_id = (SELECT min(ledger_id) FROM ledger WHERE entry_type = 'DEPOSIT')
  AND d.account_id = l.account_id
  AND d.asset_code = 'KRW'
  AND d.business_date >= l.business_date;

UPDATE ledger
SET amount = amount + 1000000
WHERE ledger_id = (SELECT min(ledger_id) FROM ledger WHERE entry_type = 'DEPOSIT');

ALTER TABLE ledger ENABLE TRIGGER trg_ledger_no_update_delete;
