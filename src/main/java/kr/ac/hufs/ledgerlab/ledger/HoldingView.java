package kr.ac.hufs.ledgerlab.ledger;

public class HoldingView {

    private String stockCode;
    private String stockName;
    private long quantity;
    private long price;
    private long evalAmount;

    public String getStockCode() {
        return stockCode;
    }

    public void setStockCode(String stockCode) {
        this.stockCode = stockCode;
    }

    public String getStockName() {
        return stockName;
    }

    public void setStockName(String stockName) {
        this.stockName = stockName;
    }

    public long getQuantity() {
        return quantity;
    }

    public void setQuantity(long quantity) {
        this.quantity = quantity;
    }

    public long getPrice() {
        return price;
    }

    public void setPrice(long price) {
        this.price = price;
    }

    public long getEvalAmount() {
        return evalAmount;
    }

    public void setEvalAmount(long evalAmount) {
        this.evalAmount = evalAmount;
    }
}
