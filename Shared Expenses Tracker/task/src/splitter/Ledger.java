package splitter;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class Ledger {

    public enum BalanceType {
        OPEN, CLOSE
    }

    private final TransactionRepository repository;

    public Ledger(TransactionRepository repository) {
        this.repository = repository;
    }

    public void add(LocalDate date, String debtor, String creditor, BigDecimal amount) {
        repository.save(new Transaction(date, debtor, creditor, amount));
    }

    @Transactional
    public void writeOff(LocalDate date) {
        repository.deleteByDateLessThanEqual(date);
    }

    public String balance(LocalDate date, BalanceType type, Set<String> filter) {
        LocalDate cutoff = type == BalanceType.OPEN ? date.withDayOfMonth(1) : date.plusDays(1);

        Map<String, BigDecimal> net = new HashMap<>();
        for (Transaction transaction : repository.findAll()) {
            if (!transaction.getDate().isBefore(cutoff)) {
                continue;
            }

            String debtor = transaction.getDebtor();
            String creditor = transaction.getCreditor();
            String first = debtor.compareTo(creditor) <= 0 ? debtor : creditor;
            String second = debtor.compareTo(creditor) <= 0 ? creditor : debtor;
            BigDecimal delta = debtor.equals(first) ? transaction.getAmount() : transaction.getAmount().negate();

            net.merge(first + " " + second, delta, BigDecimal::add);
        }

        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : net.entrySet()) {
            BigDecimal value = entry.getValue();
            if (value.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }
            String[] pair = entry.getKey().split(" ");
            if (filter != null && !(filter.contains(pair[0]) && filter.contains(pair[1]))) {
                continue;
            }
            if (value.compareTo(BigDecimal.ZERO) > 0) {
                lines.add(pair[0] + " owes " + pair[1] + " " + value.toPlainString());
            } else {
                lines.add(pair[1] + " owes " + pair[0] + " " + value.negate().toPlainString());
            }
        }

        if (lines.isEmpty()) {
            return "No repayments";
        }

        lines.sort(String::compareTo);
        return String.join("\n", lines);
    }
}
