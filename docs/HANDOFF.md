# LedgerLab 인수인계 (회사 맥북 → 개인 맥미니)

작성일 2026-10-19. 이 문서는 맥미니에서 Claude Code 세션을 이어가기 위한 컨텍스트 정리입니다.

## 1. 프로젝트 개요

| 항목 | 내용 |
|---|---|
| 과제 | HUFS 캡스톤 26-2, 모의투자 기반 금융 원장·정산 시스템 (가칭 LedgerLab) |
| 팀 | 도원(설계·핵심 로직), 주현(조회·검산 쿼리) |
| 기간 | 2026-09-01 ~ 12-18. 실질 데드라인은 11/27 (2차 통합 테스트) |
| 핵심 메시지 | "기존 모의투자는 결과를 보여주고, 저희는 과정을 보여준다" |
| 데모 | ① 주문 → 원장 기록 ② 마감으로 잔고 확정 ③ DB 잔고를 일부러 틀어놓고 검산으로 불일치 검출 |

## 2. 링크

| 대상 | 위치 |
|---|---|
| GitHub | https://github.com/murung-dowon/ledgerlab (private, 주현 `rlawnh` 쓰기 권한 초대 완료) |
| Notion 캡스톤 페이지 | https://app.notion.com/p/murung/4-1-Capstone-3d89086d705d80c8a9badddff5caddce |
| [설계 1] 데이터 모델 | https://app.notion.com/p/3f69086d705d81348c56d78ff3161736 |
| [설계 2] API 명세 | https://app.notion.com/p/3f69086d705d8134aa01c3583874584e |
| [설계 3] 개발환경·프로젝트 구조 | https://app.notion.com/p/3f69086d705d81b49624e08b67c02782 |

Notion ID (MCP 작업용)

- 문서 목록 DB: `collection://3e79086d-705d-8042-8184-000bdae41ebf` (제목 속성 `문서명`)
- 티켓 DB: `collection://4795d51a-5b2f-4ba0-b027-7e4c48d82087` (속성: 티켓명, 구분, 담당[도원/주현/공통], Status[시작 전/진행중/완료], 기간, 설명)
- 인박스 DB: `collection://3e10c44b-6039-496e-970c-437ff4111292`
- 기획 문서: `3e79086d705d8090a359ceeadc58dd5f`

## 3. 맥미니 세팅 순서

```bash
brew install openjdk@17 gh git
brew install --cask docker          # 또는 colima + docker CLI
gh auth login -s workflow           # 개인 계정 murung-dowon, workflow 권한 필수 (Actions 파일 push용)
git clone https://github.com/murung-dowon/ledgerlab.git
cd ledgerlab
git config user.name "Dowon Kim"
git config user.email "nexussord@gmail.com"
docker compose up -d
./gradlew bootRun                   # http://localhost:8080 에 종목 10개가 보이면 정상
```

- Claude Code는 개인 Claude 계정으로 로그인합니다 (`/login`).
- Notion MCP는 개인 워크스페이스(murung, nexussord@gmail.com)로 연결합니다. 회사 계정으로 연결되면 위 DB들이 404로 보입니다.
- 회사 맥북에서는 회사 GitHub 자격증명이 키체인에 있어 저장소 단위로 분리해 두었습니다. 개인 맥미니에는 필요 없습니다.

## 4. 설계 확정 사항

### 원칙

- 원장(ledger)은 append-only입니다. 취소는 REVERSAL(반대 전표), 정정은 ADJUST로 새 행을 쌓습니다. DB 트리거로 UPDATE·DELETE·TRUNCATE를 차단합니다.
- 잔고는 두 군데에 있습니다.
  - 운영 잔고: `account.cash_balance`(예수금), `holding.quantity`(보유 수량). 거래마다 덮어씁니다.
  - 원장 합계: `SUM(ledger.amount)`를 자산(`asset_code` = 'KRW' 또는 종목코드)별로 집계합니다.
- 검산은 두 값을 비교만 하고 자동 보정하지 않습니다. 숫자만 맞추면 원인인 버그가 남기 때문입니다.
- holding은 주식의 운영 잔고이고, 검산 때 원장과 맞춰보는 대상입니다. 원장이 아닙니다. 기획 단계의 7개 테이블에 holding을 추가해 8개가 되었습니다.

### 테이블 8개 (`db/01_schema.sql`)

member, account, stock, holding, orders, ledger, daily_balance, recon_result

### 흐름

- 매수: account·holding `FOR UPDATE` → 잔고 확인 → 운영 잔고 갱신 → orders INSERT → ledger 2행(KRW −, 종목 +). 전부 `@Transactional` 하나로 묶습니다.
- 영업일: `MAX(daily_balance.business_date) + 1`입니다. 마감 이력이 없으면 설정값 `ledgerlab.initial-business-date`(2026-10-12)을 씁니다.
- 마감: account·holding을 daily_balance로 복사합니다.
- 검산: 해당 일자까지의 원장 합계와 daily_balance를 비교해 recon_result에 저장합니다 (`diff = snapshot_qty - ledger_qty`).

### 기술 스택

Java 17, Spring Boot 4.0.8 (MyBatis 스타터가 4.1 미지원), mybatis-spring-boot-starter 4.0.1, PostgreSQL 16, Thymeleaf + Bootstrap 5.3 CDN, spring-security-crypto(BCrypt만 사용, Spring Security 미사용), Gradle 9.7.1, GitHub Actions.
화면은 서버 렌더링 MVC + PRG 패턴입니다. 세션 키는 `LOGIN_MEMBER`이고, `/admin/**`는 ADMIN만 접근합니다.
운영자 계정은 `admin` / `admin1234`입니다 (`db/02_seed.sql`).

## 5. 진행 상황

### 완료

- 설계 문서 3개 (Notion 문서 목록에 등록)
- 티켓 완료 처리: ERD 작성, 테이블 8개 설계 + schema.sql, API 명세 작성
- 프로젝트 뼈대: 스키마·시드, docker-compose, 참고 코드(HomeController → StockMapper → StockMapper.xml), CI
- GitHub push, Actions 빌드 통과, 주현 초대

### 남은 정리

- Notion 티켓 "프로젝트 뼈대 + 도커 구성"을 완료로 변경해야 합니다 (회사 맥북에서 Notion 연결이 끊겨 미처리).
- 주현이 초대를 수락하고 로컬 실행에 성공했는지 확인이 필요합니다.

### 다음 개발 티켓 (도원)

| 티켓 | 기간 | 비고 |
|---|---|---|
| 원장 기록 구조 구현 | 10/12~10/16 | **지연 중.** 주현의 입금·출금(10/19~)이 이 패턴을 따라 만들어지므로 가장 먼저 처리합니다 |
| 매수·매도 주문 | 10/12~10/23 | 위 흐름대로 구현합니다 |
| 전문가 자문 1차 (원장 데이터 모델) | 10/12~10/16 | 진행 여부를 확인해야 합니다 |
| 1차 통합 테스트 (공통) | 10/26~10/30 | 가입 → 입금 → 매수 → 매도 → 잔고 조회. M1 완료 기준입니다 |

이후 일정은 Notion 티켓 DB를 기준으로 합니다.

## 6. 작업 방식 메모

- Claude가 설계 전반을 맡습니다. 산출물은 Notion 캡스톤 페이지의 문서 목록 DB 하위에 만듭니다.
- 문서는 '~입니다' 어투로 쓰고, 장황한 설명 없이 필요한 것만 정리합니다.
- 기능 추가 순서: Mapper XML → Mapper 인터페이스 → Service(`@Transactional`) → Controller → 템플릿.
- 협업 규칙: 브랜치 → PR, CI 통과 후 머지. 스키마를 바꾸면 `docker compose down -v` 후 재기동합니다.
