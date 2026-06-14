package splitter;

import java.time.LocalDate;

public class Transaction {

    private final LocalDate date;
    private final String debtor;
    private final String creditor;
    private final long amount;

    public Transaction(LocalDate date, String debtor, String creditor, long amount) {
        this.date = date;
        this.debtor = debtor;
        this.creditor = creditor;
        this.amount = amount;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getDebtor() {
        return debtor;
    }

    public String getCreditor() {
        return creditor;
    }

    public long getAmount() {
        return amount;
    }
}
