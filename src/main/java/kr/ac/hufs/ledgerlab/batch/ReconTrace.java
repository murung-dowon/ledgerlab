package kr.ac.hufs.ledgerlab.batch;

import java.time.LocalDate;
import java.util.List;

/**
 * 원인 추적 한 줄: 계좌·자산 하나를 마감일 하루 단위로 다시 맞춰 본 결과.
 * dayDiff = snapshotQty - (prevSnapshotQty + ledgerDelta). 0이 아닌 첫 날이 잔고가 처음 어긋난 날입니다.
 * cumulativeDiff = snapshotQty - ledgerQty. 검산 결과(recon_result)의 diff와 같은 값입니다.
 */
public class ReconTrace {

    private LocalDate businessDate;
    private long prevSnapshotQty;
    private long ledgerDelta;
    private long entryCount;
    private long snapshotQty;
    private long dayDiff;
    private long ledgerQty;
    private long cumulativeDiff;

    /** 그날 새로 생긴 차이가 있는지 */
    public boolean isBroken() {
        return dayDiff != 0;
    }

    /**
     * 지금 남아 있는 차이가 시작된 날. 마지막 마감일에 누적 차이가 없으면 null입니다.
     * 과거에 어긋났다가 보정된 날은 건너뜁니다.
     *
     * @param traces 오래된 날부터 정렬된 추적 결과
     */
    public static ReconTrace findOpenBreak(List<ReconTrace> traces) {
        ReconTrace open = null;
        for (ReconTrace trace : traces) {
            if (trace.cumulativeDiff == 0) {
                open = null;
            } else if (open == null) {
                open = trace;
            }
        }
        return open;
    }

    public LocalDate getBusinessDate() {
        return businessDate;
    }

    public void setBusinessDate(LocalDate businessDate) {
        this.businessDate = businessDate;
    }

    public long getPrevSnapshotQty() {
        return prevSnapshotQty;
    }

    public void setPrevSnapshotQty(long prevSnapshotQty) {
        this.prevSnapshotQty = prevSnapshotQty;
    }

    public long getLedgerDelta() {
        return ledgerDelta;
    }

    public void setLedgerDelta(long ledgerDelta) {
        this.ledgerDelta = ledgerDelta;
    }

    public long getEntryCount() {
        return entryCount;
    }

    public void setEntryCount(long entryCount) {
        this.entryCount = entryCount;
    }

    public long getSnapshotQty() {
        return snapshotQty;
    }

    public void setSnapshotQty(long snapshotQty) {
        this.snapshotQty = snapshotQty;
    }

    public long getDayDiff() {
        return dayDiff;
    }

    public void setDayDiff(long dayDiff) {
        this.dayDiff = dayDiff;
    }

    public long getLedgerQty() {
        return ledgerQty;
    }

    public void setLedgerQty(long ledgerQty) {
        this.ledgerQty = ledgerQty;
    }

    public long getCumulativeDiff() {
        return cumulativeDiff;
    }

    public void setCumulativeDiff(long cumulativeDiff) {
        this.cumulativeDiff = cumulativeDiff;
    }

}