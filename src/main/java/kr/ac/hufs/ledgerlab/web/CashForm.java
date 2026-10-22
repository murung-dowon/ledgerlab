package kr.ac.hufs.ledgerlab.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import kr.ac.hufs.ledgerlab.ledger.CashService;

public class CashForm {

    @NotNull @Positive @Max(CashService.MAX_AMOUNT)
    private Long amount;

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }
}
