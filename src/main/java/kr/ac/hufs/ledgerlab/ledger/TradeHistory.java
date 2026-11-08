package kr.ac.hufs.ledgerlab.ledger;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 거래내역 한 줄. 원장 전표를 tx_id로 묶어 거래 하나를 한 줄로 만든 조회 결과임.
 * 입금·출금이면 stockCode·quantity·price가 null임.
 */
public class TradeHistory {

    private long txId;
    private LocalDate businessDate;
    private EntryType entryType;
    private Long orderId;
    private LocalDateTime createdAt;
    private long cashAmount;   // 예수금 증감 (부호 있음)
    private String stockCode;
    private String stockName;
    private Long quantity;     // 보유 수량 증감 (부호 있음)

    public Long getPrice() {
        return price;
    }

    public void setPrice(Long price) {
        this.price = price;
    }

    public Long getQuantity() {
        return quantity;
    }

    public void setQuantity(Long quantity) {
        this.quantity = quantity;
    }

    public String getStockName() {
        return stockName;
    }

    public void setStockName(String stockName) {
        this.stockName = stockName;
    }

    public String getStockCode() {
        return stockCode;
    }

    public void setStockCode(String stockCode) {
        this.stockCode = stockCode;
    }

    public long getCashAmount() {
        return cashAmount;
    }

    public void setCashAmount(long cashAmount) {
        this.cashAmount = cashAmount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public EntryType getEntryType() {
        return entryType;
    }

    public void setEntryType(EntryType entryType) {
        this.entryType = entryType;
    }

    public LocalDate getBusinessDate() {
        return businessDate;
    }

    public void setBusinessDate(LocalDate businessDate) {
        this.businessDate = businessDate;
    }

    public long getTxId() {
        return txId;
    }

    public void setTxId(long txId) {
        this.txId = txId;
    }

    private Long price;        // 체결가 (orders.price)
}
