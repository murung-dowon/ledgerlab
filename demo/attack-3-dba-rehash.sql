-- 공격 3: 공격 2에 이어, DB 관리자가 해시 체인 전체를 다시 계산해 덮어쓴 경우
--
-- 실행: docker exec -i ledgerlab-db psql -U ledgerlab -d ledgerlab -1 < demo/attack-3-dba-rehash.sql
--
-- 해시 계산 규칙(LedgerHasher)을 SQL로 똑같이 옮겨 모든 전표의 prev_hash·row_hash를 새로 씁니다.
-- 체인 자체는 다시 정상이 됩니다.
-- 기대 결과: "무결성 검증"의 마감 앵커 대조에서, 고친 전표 이후에 마감한 날의 앵커가 불일치로 검출

CREATE OR REPLACE FUNCTION pg_temp.hash_field(v text) RETURNS text
LANGUAGE sql IMMUTABLE AS $$ SELECT coalesce(length(v) || ':' || v, '~') || ';' $$;

ALTER TABLE ledger DISABLE TRIGGER trg_ledger_no_update_delete;

DO $$
DECLARE
    r    record;
    prev text := repeat('0', 64);
    h    text;
BEGIN
    FOR r IN SELECT * FROM ledger ORDER BY ledger_id LOOP
        h := encode(sha256(convert_to(
                 pg_temp.hash_field(r.ledger_id::text)
              || pg_temp.hash_field(r.tx_id::text)
              || pg_temp.hash_field(r.account_id::text)
              || pg_temp.hash_field(to_char(r.business_date, 'YYYY-MM-DD'))
              || pg_temp.hash_field(r.entry_type)
              || pg_temp.hash_field(r.asset_code)
              || pg_temp.hash_field(r.amount::text)
              || pg_temp.hash_field(r.order_id::text)
              || pg_temp.hash_field(r.reversal_of::text)
              || pg_temp.hash_field(r.memo)
              || pg_temp.hash_field(prev), 'UTF8')), 'hex');
        UPDATE ledger SET prev_hash = prev, row_hash = h WHERE ledger_id = r.ledger_id;
        prev := h;
    END LOOP;
END
$$;

ALTER TABLE ledger ENABLE TRIGGER trg_ledger_no_update_delete;
