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

DB 계정은 두 개입니다.

| 계정 | 용도 | 권한 |
|---|---|---|
| `ledgerlab` | 테이블 소유자 (스키마 적용, 테스트) | 전체 |
| `ledgerlab_app` | 애플리케이션 접속 (`bootRun` 기본값) | 원장·마감 기록은 추가·조회만, 운영 테이블은 거래에 필요한 만큼 (`db/03_roles.sql`) |

`ledgerlab_app`은 `03_roles.sql`에서 만듭니다. 이 파일이 추가되기 전에 만든 DB 볼륨에는 이 계정이 없으므로 `docker compose down -v`로 한 번 다시 만들어야 합니다.
`./gradlew test`는 데이터를 직접 바꿔 장애를 흉내 내야 해서 `ledgerlab` 계정으로 접속합니다.

## 구조

```
db/                         01_schema.sql, 02_seed.sql, 03_roles.sql
demo/                       공격 시연 SQL (원장 무결성 검증)
src/main/java/kr/ac/hufs/ledgerlab/
  config/                   공통 설정 (로그인 인터셉터, 비밀번호 인코더)
  web/                      Controller
  ledger/                   회원·계좌·주문·원장 도메인 (Service, Mapper)
  batch/                    일마감·검산
  integrity/                원장 무결성 검증 (해시 체인, 마감 앵커)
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

## 거래 화면

회원이 로그인하면 `/trade`로 이동합니다. 왼쪽에서 종목을 매수·매도하면 오른쪽 원장 패널에 방금 기록된 두 줄(예수금, 종목)이 노란색으로 표시됩니다.

종목 가격은 운영자 대시보드의 "가격 갱신"으로 바꿉니다. 직전 가격의 ±5% 안에서 바뀌고, 영업일마다 한 번만 실행됩니다.

## 마감 · 검산

운영자(`admin`)로 로그인하면 상단 메뉴에 "운영자"가 표시됩니다. 대시보드(`/admin`)에서 마감과 검산을 실행합니다.

| 단계 | URL | 처리 |
|---|---|---|
| 일마감 | `POST /admin/close` | 운영 잔고를 `daily_balance`에 저장하고 영업일을 하루 넘김 |
| 검산 | `POST /admin/recon` | 마감일까지의 원장 합계와 `daily_balance`를 계좌·자산별로 대조해 `recon_result`에 저장 |
| 검산 결과 | `GET /admin/recon?date=` | 불일치 계좌 목록 (전체 보기 가능) |
| 원인 추적 | `GET /admin/recon/trace?accountNo=&asset=` | 마감일별로 다시 대조해 지금 남은 차이가 시작된 날과 그날 원장을 표시 |
| 보정 전표 | `POST /admin/adjust` | 원장에 빠진 만큼을 `ADJUST` 전표로 추가 (사유 필수) |
| 가격 갱신 | `POST /admin/prices` | 종목 가격을 현재 영업일 기준으로 변경 |

- 마감은 `account`·`holding`을 잠근 상태로 실행합니다. 마감 중 들어온 거래는 마감이 끝난 뒤 다음 영업일로 기록됩니다.
- 검산은 불일치를 자동으로 고치지 않습니다. 운영자가 원인을 확인할 수 있도록 결과만 남깁니다.
- 보정은 운영 잔고와 기존 원장을 바꾸지 않습니다. 현재 영업일 전표로 추가하므로 지난 검산 결과는 남고, 다음 마감 후 검산부터 일치합니다.
- 화면에서 본 차이와 현재 차이가 다르면 보정을 거절합니다. 버튼을 두 번 눌러도 전표는 한 번만 등록됩니다.
- 검산 쿼리는 `mapper/ReconMapper.xml`의 `insertRecon`에 있습니다.

### 시연 순서

1. 회원으로 입금·매수합니다.
2. 운영자 대시보드에서 마감 후 검산을 실행합니다. 결과는 전체 일치입니다.
3. "시연용 장애 주입"에 회원 계좌번호와 금액(예: 10000)을 넣습니다. 원장 기록 없이 예수금만 바뀝니다.
4. 다시 마감 후 검산을 실행합니다. 해당 계좌의 KRW가 차액 +10,000으로 검출됩니다.
5. "원인 추적"을 눌러 어긋난 날을 확인하고, 사유를 입력해 보정 전표를 등록합니다.
6. 다시 마감 후 검산을 실행합니다. 결과는 전체 일치입니다.

이 순서는 `DemoScenarioTest`가 자동으로 검증합니다.

장애 주입은 `ledgerlab.demo.fault-injection: false`로 끕니다.

## 원장 무결성 검증

검산은 운영 잔고가 원장과 맞는지 확인합니다. 원장 자체가 고쳐지면 검산의 기준이 흔들리므로, 원장이 기록 당시 그대로인지는 따로 확인합니다.

| 장치 | 내용 | 막는 공격 |
|---|---|---|
| 앱 계정 분리 | 애플리케이션은 `ledgerlab_app`으로 접속. 원장 UPDATE·DELETE·TRUNCATE 권한 없음, 트리거 변경은 소유자만 가능 | 앱 계정 탈취·SQL 인젝션으로 원장 수정 |
| append-only 트리거 | 소유자 계정도 트리거를 끄지 않으면 원장을 고칠 수 없음 | 실수로 실행한 UPDATE·DELETE |
| 해시 체인 | 전표마다 `row_hash = SHA-256(전표 내용 + 앞 전표 row_hash)` 저장 (`LedgerHasher`) | 트리거를 끄고 원장 한 줄을 고치거나 지운 경우 탐지 |
| 마감 앵커 | 일마감 커밋 후 체인 끝(마지막 전표 번호·해시)을 DB 밖 파일에 덧붙임 (`ledgerlab.anchor.file`) | 원장을 고친 뒤 체인 전체를 다시 계산한 경우, 마지막 전표들을 지운 경우 탐지 |

- 운영자 대시보드의 "무결성 검증"(`GET /admin/integrity`)이 체인을 처음부터 다시 계산하고 앵커와 대조합니다. 조회만 합니다.
- 원장 쓰기는 advisory lock으로 한 줄로 세웁니다. 체인 끝을 읽고 INSERT하는 사이에 다른 거래가 끼어들지 않게 하기 위해서입니다.
- 앵커 파일은 기본값으로 실행 폴더의 `anchors/`에 생깁니다. 시연용 위치이며, 실제로는 DB 관리자가 손댈 수 없는 곳(별도 서버, 수정 불가 저장소)에 둡니다.
- 마지막 마감 이후에 쌓인 전표는 다음 마감 전까지 앵커로 보호되지 않습니다.

### 공격 시연 순서

1. 회원으로 입금·매수하고, 운영자로 마감 → 검산 → 무결성 검증을 실행합니다. 모두 통과합니다.
2. 앱 계정 탈취: `docker exec -i ledgerlab-db psql -U ledgerlab_app -d ledgerlab < demo/attack-1-app-account.sql`
   - 원장 수정·삭제·트리거 끄기는 모두 거절됩니다.
   - 예수금 직접 수정만 성공하고, 마감 → 검산에서 불일치로 검출됩니다.
3. DB 관리자 변조: `docker exec -i ledgerlab-db psql -U ledgerlab -d ledgerlab -1 < demo/attack-2-dba-edit.sql`
   - 원장·운영 잔고·확정 잔고를 같은 금액만큼 고쳐 검산은 통과합니다.
   - 무결성 검증에서 고친 전표부터 체인이 끊어진 것으로 검출됩니다.
4. DB 관리자 체인 재계산: `docker exec -i ledgerlab-db psql -U ledgerlab -d ledgerlab -1 < demo/attack-3-dba-rehash.sql`
   - 체인은 다시 정상이 됩니다.
   - 마감 앵커 대조에서 불일치로 검출됩니다.

공격 2·3은 `AttackScenarioTest`가 같은 스크립트로 검증하고, 앱 계정 권한은 `DbRoleTest`가 검증합니다.
시연 후에는 `docker compose down -v && docker compose up -d`와 앵커 파일 삭제(`rm -rf anchors`)로 처음 상태로 되돌립니다.
