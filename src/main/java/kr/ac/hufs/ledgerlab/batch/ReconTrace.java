package kr.ac.hufs.ledgerlab.batch;

import java.time.LocalDate;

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