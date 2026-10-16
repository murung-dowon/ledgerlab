# LedgerLab

모의투자 기반 금융 원장·정산 시스템 (HUFS 캡스톤 26-2)

## 실행

필요: Java 17, Docker Desktop

```bash
docker compose up -d      # PostgreSQL 기동 + db/*.sql 자동 적용 (최초 1회)
./gradlew bootRun         # http://localhost:8080 → 종목 10개가 보이면 정상
```

스키마를 다시 적용하려면 `docker compose down -v && docker compose up -d` 를 실행합니다.
운영자 계정: `admin` / `admin1234`

## 구조

```
db/                         01_schema.sql, 02_seed.sql
src/main/java/kr/ac/hufs/ledgerlab/
  config/                   공통 설정 (로그인 인터셉터, 비밀번호 인코더)
  web/                      Controller
  ledger/                   회원·계좌·주문·원장 도메인 (Service, Mapper)
  batch/                    일마감·검산
src/main/resources/
  mapper/                   MyBatis XML
  templates/                Thymeleaf 화면
```

참고 패턴: `HomeController` → `StockMapper` → `mapper/StockMapper.xml`
