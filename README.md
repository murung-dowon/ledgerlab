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

## 거래 기능 추가 패턴

잔고가 바뀌는 기능은 모두 아래 순서를 한 `@Transactional` 메서드 안에서 처리합니다.
`LedgerService.record()`는 트랜잭션 밖에서 부르면 예외가 납니다.

1. `accountMapper.findByIdForUpdate()`: 계좌를 잠급니다
2. 검증: 실패하면 `throw new BusinessException(ErrorCode.XXX)` (롤백됨)
3. 운영 잔고 갱신: `account.cash_balance`, `holding.quantity`
4. `ledgerService.record()`: 원장 전표 기록 (주문이면 `recordOrder()`)

```java
@Transactional
public void withdraw(long accountId, long amount) {
	if (amount <= 0) {
		throw new BusinessException(ErrorCode.INVALID_INPUT);
	}
	Account account = accountMapper.findByIdForUpdate(accountId);
	if (account.getCashBalance() < amount) {
		throw new BusinessException(ErrorCode.INSUFFICIENT_CASH);
	}
	accountMapper.addCash(accountId, -amount);
	ledgerService.record(accountId, EntryType.WITHDRAW, Posting.cash(-amount));
}
```

- 원장 금액은 부호가 있습니다. 입금 `+`, 출금 `-`. 매수는 `Posting.cash(-금액), Posting.stock(종목코드, +수량)` 두 줄입니다.
- 원장은 UPDATE·DELETE가 DB 트리거로 막혀 있습니다. 취소·정정도 새 전표로 쌓습니다.
- 계좌·자산별 `SUM(ledger.amount)`는 항상 운영 잔고와 같아야 합니다. 이걸 대조하는 게 검산입니다.
- 테스트 예시: `src/test/.../ledger/LedgerServiceTest.java` (`./gradlew test`, 로컬 DB 필요, 테스트 데이터는 롤백됨)
