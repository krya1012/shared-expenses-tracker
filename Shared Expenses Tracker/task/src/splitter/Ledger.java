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

    public String balancePerfect(LocalDate date, BalanceType type) {
        Map<String, BigDecimal> net = netBalances(date, type);

        List<Balance> creditors = new ArrayList<>();
        List<Balance> debtors = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : net.entrySet()) {
            BigDecimal value = entry.getValue();
            if (value.compareTo(BigDecimal.ZERO) > 0) {
                creditors.add(new Balance(entry.getKey(), value));
            } else if (value.compareTo(BigDecimal.ZERO) < 0) {
                debtors.add(new Balance(entry.getKey(), value.negate()));
            }
        }

        creditors.sort((a, b) -> b.amount.compareTo(a.amount));
        debtors.sort((a, b) -> b.amount.compareTo(a.amount));

        List<String> lines = new ArrayList<>();
        int i = 0;
        int j = 0;
        while (i < debtors.size() && j < creditors.size()) {
            Balance debtor = debtors.get(i);
            Balance creditor = creditors.get(j);
            BigDecimal amount = debtor.amount.min(creditor.amount);

            lines.add(debtor.name + " owes " + creditor.name + " " + amount.toPlainString());

            debtor.amount = debtor.amount.subtract(amount);
            creditor.amount = creditor.amount.subtract(amount);

            if (debtor.amount.signum() == 0) {
                i++;
            }
            if (creditor.amount.signum() == 0) {
                j++;
            }
        }

        if (lines.isEmpty()) {
            return "No repayments";
        }

        lines.sort(String::compareTo);
        return String.join("\n", lines);
    }

    private Map<String, BigDecimal> netBalances(LocalDate date, BalanceType type) {
        LocalDate cutoff = type == BalanceType.OPEN ? date.withDayOfMonth(1) : date.plusDays(1);

        Map<String, BigDecimal> balances = new HashMap<>();
        for (Transaction transaction : repository.findAll()) {
            if (!transaction.getDate().isBefore(cutoff)) {
                continue;
            }

            balances.merge(transaction.getDebtor(), transaction.getAmount().negate(), BigDecimal::add);
            balances.merge(transaction.getCreditor(), transaction.getAmount(), BigDecimal::add);
        }

        return balances;
    }

    private static final class Balance {
        private final String name;
        private BigDecimal amount;

        private Balance(String name, BigDecimal amount) {
            this.name = name;
            this.amount = amount;
        }
    }
}
