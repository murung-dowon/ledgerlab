package kr.ac.hufs.ledgerlab.batch;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import kr.ac.hufs.ledgerlab.ledger.AccountMapper;
import kr.ac.hufs.ledgerlab.ledger.BusinessDateService;
import kr.ac.hufs.ledgerlab.ledger.CashService;
import kr.ac.hufs.ledgerlab.ledger.LedgerEntry;
import kr.ac.hufs.ledgerlab.ledger.MemberService;
import kr.ac.hufs.ledgerlab.ledger.OrderService;
import kr.ac.hufs.ledgerlab.ledger.OrderSide;

/**
 * 원인 추적 쿼리 검증: 처음 어긋난 날을 찾고, 누적 차이가 검산 결과와 같은지 확인합니다. 테스트마다 롤백됩니다.
 */
@SpringBootTest
@Transactional
class ReconTraceTest {

    @Autowired
    ReconMapper reconMapper;

    @Autowired
    ReconService reconService;

    @Autowired
    CloseService closeService;

    @Autowired
    FaultInjectionService faultInjectionService;

    @Autowired
    BusinessDateService businessDateService;

    @Autowired
    MemberService memberService;

    @Autowired
    CashService cashService;

    @Autowired
    OrderService orderService;

    @Autowired
    AccountMapper accountMapper;

    long accountId;
    String accountNo;

    @BeforeEach
    void setUp() {
        memberService.signup("trace-test", "password123", "추적테스트");
        accountId = memberService.login("trace-test", "password123").accountId();
        accountNo = accountMapper.findByIdForUpdate(accountId).getAccountNo();
    }

    @Test
    void 처음_어긋난_날에만_일별_차이가_생기고_누적_차이는_검산_결과와_같다() {
        cashService.deposit(accountId, 1_000_000);
        LocalDate day1 = closeToday();
        faultInjectionService.corruptCash(accountNo, 10_000); // 원장 없이 +10,000
        cashService.deposit(accountId, 5_000);
        LocalDate day2 = closeToday();
        orderService.place(accountId, "005930", OrderSide.BUY, 1);
        LocalDate day3 = closeToday();

        List<ReconTrace> krw = reconMapper.findDailyTrace(accountId, "KRW");

        assertThat(krw).extracting(ReconTrace::getBusinessDate).containsExactly(day1, day2, day3);
        assertThat(krw).extracting(ReconTrace::getDayDiff).containsExactly(0L, 10_000L, 0L);
        assertThat(krw).extracting(ReconTrace::getCumulativeDiff).containsExactly(0L, 10_000L, 10_000L);

        ReconSummary summary = reconService.run(day3);
        ReconResult result = reconMapper.findResults(summary.getRunAt(), false).stream()
                .filter(r -> r.getAccountId() == accountId && r.getAssetCode().equals("KRW"))
                .findFirst().orElseThrow();
        assertThat(result.getDiff()).isEqualTo(krw.get(2).getCumulativeDiff());
    }

    @Test
    void 처음_어긋난_날의_원장에는_설명되지_않는_차이가_드러난다() {
        cashService.deposit(accountId, 1_000_000);
        closeToday();
        faultInjectionService.corruptCash(accountNo, 10_000);
        cashService.deposit(accountId, 5_000);
        LocalDate day2 = closeToday();

        ReconTrace broken = reconMapper.findDailyTrace(accountId, "KRW").stream()
                .filter(ReconTrace::isBroken).findFirst().orElseThrow();
        List<LedgerEntry> entries = reconMapper.findDayEntries(accountId, "KRW", day2);

        assertThat(broken.getBusinessDate()).isEqualTo(day2);
        assertThat(broken.getLedgerDelta()).isEqualTo(5_000);
        assertThat(broken.getSnapshotQty() - broken.getPrevSnapshotQty()).isEqualTo(15_000);
        assertThat(entries).extracting(LedgerEntry::getAmount).containsExactly(5_000L);
    }

    @Test
    void 정상_거래만_있으면_모든_마감일이_일치한다() {
        cashService.deposit(accountId, 1_000_000);
        closeToday();
        orderService.place(accountId, "005930", OrderSide.BUY, 2);
        closeToday();

        assertThat(reconMapper.findDailyTrace(accountId, "KRW")).hasSize(2).noneMatch(ReconTrace::isBroken);
        assertThat(reconMapper.findDailyTrace(accountId, "005930")).hasSize(1).noneMatch(ReconTrace::isBroken);
    }

    @Test
    void 거래가_없는_계좌는_추적할_행이_없다() {
        closeToday();

        assertThat(reconMapper.findDailyTrace(accountId, "KRW")).isEmpty();
    }

    private LocalDate closeToday() {
        return closeService.close(businessDateService.current()).closedDate();
    }

}