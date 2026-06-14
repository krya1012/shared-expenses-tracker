package splitter;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate date;
    private String debtor;
    private String creditor;
    private BigDecimal amount;

    protected Transaction() {
    }

    public Transaction(LocalDate date, String debtor, String creditor, BigDecimal amount) {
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

    public BigDecimal getAmount() {
        return amount;
    }
}
