-- LedgerLab schema (PostgreSQL 16)
-- 금액 단위: 원(KRW), 정수. 수량 단위: 주.
-- docker-compose 최초 기동 시 자동 실행됩니다. 다시 적용하려면 `docker compose down -v` 후 재기동합니다.

-- 회원
CREATE TABLE member (
    member_id   BIGSERIAL    PRIMARY KEY,
    login_id    VARCHAR(30)  NOT NULL UNIQUE,
    password    VARCHAR(100) NOT NULL,                 -- BCrypt 해시
    name        VARCHAR(30)  NOT NULL,
    role        VARCHAR(10)  NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN')),
    created_at  TIMESTAMP    NOT NULL DEFAULT now()
);

-- 계좌 (회원당 1개). cash_balance = 운영 잔고(예수금)
CREATE TABLE account (
    account_id    BIGSERIAL   PRIMARY KEY,
    account_no    VARCHAR(20) NOT NULL UNIQUE,
    member_id     BIGINT      NOT NULL UNIQUE REFERENCES member (member_id),
    cash_balance  BIGINT      NOT NULL DEFAULT 0 CHECK (cash_balance >= 0),
    created_at    TIMESTAMP   NOT NULL DEFAULT now()
);

-- 종목 (고정 10개, 가격은 영업일마다 갱신)
CREATE TABLE stock (
    stock_code  VARCHAR(6)  PRIMARY KEY,
    stock_name  VARCHAR(50) NOT NULL,
    price       BIGINT      NOT NULL CHECK (price > 0),
    price_date  DATE        NOT NULL
);

-- 보유 종목. quantity = 운영 잔고(보유 수량)
CREATE TABLE holding (
    account_id  BIGINT     NOT NULL REFERENCES account (account_id),
    stock_code  VARCHAR(6) NOT NULL REFERENCES stock (stock_code),
    quantity    BIGINT     NOT NULL CHECK (quantity >= 0),
    updated_at  TIMESTAMP  NOT NULL DEFAULT now(),
    PRIMARY KEY (account_id, stock_code)
);

-- 주문 (ORDER는 예약어라 orders 사용). 시장가 즉시 체결만 지원합니다.
CREATE TABLE orders (
    order_id       BIGSERIAL   PRIMARY KEY,
    account_id     BIGINT      NOT NULL REFERENCES account (account_id),
    stock_code     VARCHAR(6)  NOT NULL REFERENCES stock (stock_code),
    side           VARCHAR(4)  NOT NULL CHECK (side IN ('BUY', 'SELL')),
    quantity       BIGINT      NOT NULL CHECK (quantity > 0),
    price          BIGINT      NOT NULL CHECK (price > 0),
    amount         BIGINT      NOT NULL CHECK (amount > 0),   -- quantity * price
    status         VARCHAR(10) NOT NULL DEFAULT 'FILLED' CHECK (status IN ('FILLED', 'CANCELED')),
    business_date  DATE        NOT NULL,
    created_at     TIMESTAMP   NOT NULL DEFAULT now()
);
CREATE INDEX ix_orders_account ON orders (account_id, created_at DESC);

-- 거래원장 (append-only). 잔고 변동은 전부 여기 한 줄씩 쌓입니다.
-- 전표마다 앞 전표의 해시를 이어 붙여(해시 체인) 중간 한 줄만 바뀌어도 그 뒤가 전부 어긋나게 합니다.
-- asset_code: 'KRW'(예수금) 또는 종목코드. amount: 부호 있는 증감(KRW는 원, 종목은 주).
CREATE SEQUENCE ledger_tx_seq;

CREATE TABLE ledger (
    ledger_id      BIGSERIAL    PRIMARY KEY,
    tx_id          BIGINT       NOT NULL,                  -- 한 거래로 생성된 전표 묶음 (nextval('ledger_tx_seq'))
    account_id     BIGINT       NOT NULL REFERENCES account (account_id),
    business_date  DATE         NOT NULL,
    entry_type     VARCHAR(10)  NOT NULL CHECK (entry_type IN ('DEPOSIT', 'WITHDRAW', 'BUY', 'SELL', 'REVERSAL', 'ADJUST')),
    asset_code     VARCHAR(6)   NOT NULL,
    amount         BIGINT       NOT NULL CHECK (amount <> 0),
    order_id       BIGINT       REFERENCES orders (order_id),
    reversal_of    BIGINT       UNIQUE REFERENCES ledger (ledger_id),  -- 취소 대상 전표. UNIQUE로 이중 취소 방지
    memo           VARCHAR(200),
    prev_hash      CHAR(64)     NOT NULL,                  -- 바로 앞 전표의 row_hash (첫 전표는 0 64개)
    row_hash       CHAR(64)     NOT NULL,                  -- SHA-256(이 전표 내용 + prev_hash). 계산 규칙은 LedgerHasher
    created_at     TIMESTAMP    NOT NULL DEFAULT now()
);
CREATE INDEX ix_ledger_account_asset ON ledger (account_id, asset_code, business_date);
CREATE INDEX ix_ledger_tx ON ledger (tx_id);

-- 원장 수정·삭제 차단 (DB 레벨에서 append-only 보장)
CREATE FUNCTION ledger_block_modify() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'ledger is append-only: % is not allowed', TG_OP;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_ledger_no_update_delete
    BEFORE UPDATE OR DELETE ON ledger
    FOR EACH ROW EXECUTE FUNCTION ledger_block_modify();

CREATE TRIGGER trg_ledger_no_truncate
    BEFORE TRUNCATE ON ledger
    FOR EACH STATEMENT EXECUTE FUNCTION ledger_block_modify();

-- 일별 확정 잔고 (마감 시 운영 잔고 account/holding을 복사)
-- 현재 영업일 = MAX(business_date) + 1 (없으면 설정값 ledgerlab.initial-business-date)
CREATE TABLE daily_balance (
    business_date  DATE       NOT NULL,
    account_id     BIGINT     NOT NULL REFERENCES account (account_id),
    asset_code     VARCHAR(6) NOT NULL,
    quantity       BIGINT     NOT NULL,
    created_at     TIMESTAMP  NOT NULL DEFAULT now(),
    PRIMARY KEY (business_date, account_id, asset_code)
);

-- 검산 결과 (원장 합계 vs 확정 잔고). 실행할 때마다 계좌·자산별 1행씩 쌓습니다.
CREATE TABLE recon_result (
    recon_id       BIGSERIAL  PRIMARY KEY,
    business_date  DATE       NOT NULL,
    account_id     BIGINT     NOT NULL REFERENCES account (account_id),
    asset_code     VARCHAR(6) NOT NULL,
    ledger_qty     BIGINT     NOT NULL,   -- 원장 합계
    snapshot_qty   BIGINT     NOT NULL,   -- daily_balance 저장값
    diff           BIGINT     NOT NULL,   -- snapshot_qty - ledger_qty
    matched        BOOLEAN    NOT NULL,
    run_at         TIMESTAMP  NOT NULL DEFAULT now()
);
CREATE INDEX ix_recon_date ON recon_result (business_date, matched);
