-- 초기 데이터: 종목 10개 + 운영자 계정 (admin / admin1234)

INSERT INTO stock (stock_code, stock_name, price, price_date) VALUES
    ('005930', '삼성전자',     70000, DATE '2026-10-12'),
    ('000660', 'SK하이닉스',  180000, DATE '2026-10-12'),
    ('005380', '현대차',      230000, DATE '2026-10-12'),
    ('035420', 'NAVER',       190000, DATE '2026-10-12'),
    ('035720', '카카오',       40000, DATE '2026-10-12'),
    ('051910', 'LG화학',      300000, DATE '2026-10-12'),
    ('006400', '삼성SDI',     250000, DATE '2026-10-12'),
    ('105560', 'KB금융',       80000, DATE '2026-10-12'),
    ('055550', '신한지주',     50000, DATE '2026-10-12'),
    ('068270', '셀트리온',    180000, DATE '2026-10-12');

INSERT INTO member (login_id, password, name, role) VALUES
    ('admin', '$2y$10$xml/fDPuvPc0Pfwqcov/WuASUj9F2L71B3MHTiboRNkEfCNHQmYQ6', '운영자', 'ADMIN');

INSERT INTO account (account_no, member_id)
SELECT '100-000001', member_id FROM member WHERE login_id = 'admin';
