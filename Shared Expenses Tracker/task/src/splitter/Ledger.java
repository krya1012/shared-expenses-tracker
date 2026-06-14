package splitter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Ledger {

    public enum BalanceType {
        OPEN, CLOSE
    }

    private final List<Transaction> transactions = new ArrayList<>();

    public void add(LocalDate date, String debtor, String creditor, long amount) {
        transactions.add(new Transaction(date, debtor, creditor, amount));
    }

    public String balance(LocalDate date, BalanceType type) {
        LocalDate cutoff = type == BalanceType.OPEN ? date.withDayOfMonth(1) : date.plusDays(1);

        Map<String, Long> net = new HashMap<>();
        for (Transaction transaction : transactions) {
            if (!transaction.getDate().isBefore(cutoff)) {
                continue;
            }

            String debtor = transaction.getDebtor();
            String creditor = transaction.getCreditor();
            String first = debtor.compareTo(creditor) <= 0 ? debtor : creditor;
            String second = debtor.compareTo(creditor) <= 0 ? creditor : debtor;
            long delta = debtor.equals(first) ? transaction.getAmount() : -transaction.getAmount();

            net.merge(first + " " + second, delta, Long::sum);
        }

        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Long> entry : net.entrySet()) {
            long value = entry.getValue();
            if (value == 0) {
                continue;
            }
            String[] pair = entry.getKey().split(" ");
            if (value > 0) {
                lines.add(pair[0] + " owes " + pair[1] + " " + value);
            } else {
                lines.add(pair[1] + " owes " + pair[0] + " " + (-value));
            }
        }

        if (lines.isEmpty()) {
            return "No repayments";
        }

        lines.sort(String::compareTo);
        return String.join("\n", lines);
    }
}
