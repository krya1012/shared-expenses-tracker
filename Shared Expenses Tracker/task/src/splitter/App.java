package splitter;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

@Component
public class App implements CommandLineRunner {

    private static final String UNKNOWN_COMMAND = "Unknown command. Print help to show commands list";
    private static final String ILLEGAL_ARGUMENTS = "Illegal command arguments";
    private static final String UNKNOWN_GROUP = "Unknown group";
    private static final String GROUP_IS_EMPTY = "Group is empty";
    private static final String GROUP_NOT_EXIST = "Group does not exist (Group is empty)";
    private static final Pattern DATE_PATTERN = Pattern.compile("\\d{4}\\.\\d{2}\\.\\d{2}");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private final Ledger ledger;
    private final GroupRegistry groups;

    public App(Ledger ledger, GroupRegistry groups) {
        this.ledger = ledger;
        this.groups = groups;
    }

    @Override
    public void run(String... args) {
        Scanner scanner = new Scanner(System.in);
        while (scanner.hasNextLine()) {
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) {
                continue;
            }

            String output = process(line);
            if (output == null) {
                break;
            }
            if (!output.isEmpty()) {
                System.out.println(output);
            }
        }
    }

    private String process(String line) {
        String[] tokens = line.split("\\s+");

        LocalDate date = LocalDate.now();
        int idx = 0;
        if (DATE_PATTERN.matcher(tokens[0]).matches()) {
            try {
                date = LocalDate.parse(tokens[0], DATE_FORMAT);
            } catch (DateTimeParseException e) {
                return ILLEGAL_ARGUMENTS;
            }
            idx = 1;
        }

        if (idx >= tokens.length) {
            return UNKNOWN_COMMAND;
        }

        Command command;
        try {
            command = Command.valueOf(tokens[idx].toLowerCase());
        } catch (IllegalArgumentException e) {
            return UNKNOWN_COMMAND;
        }

        String[] args = Arrays.copyOfRange(tokens, idx + 1, tokens.length);

        switch (command) {
            case help:
                return help();
            case exit:
                return null;
            case borrow:
                return borrow(date, args);
            case repay:
                return repay(date, args);
            case balance:
                return balance(date, args);
            case balanceperfect:
                return balancePerfect(date, args);
            case group:
                return group(args);
            case purchase:
                return purchase(date, args);
            case cashback:
                return cashBack(date, args);
            case secretsanta:
                return secretSanta(args);
            case writeoff:
                return writeOff(date, args);
            default:
                return UNKNOWN_COMMAND;
        }
    }

    private String help() {
        StringBuilder result = new StringBuilder();
        for (Command command : Command.values()) {
            if (result.length() > 0) {
                result.append("\n");
            }
            result.append(command.name());
        }
        return result.toString();
    }

    private String borrow(LocalDate date, String[] args) {
        if (args.length != 3) {
            return ILLEGAL_ARGUMENTS;
        }

        BigDecimal amount = parseAmount(args[2]);
        if (amount == null) {
            return ILLEGAL_ARGUMENTS;
        }

        ledger.add(date, args[0], args[1], amount);
        return "";
    }

    private String repay(LocalDate date, String[] args) {
        if (args.length != 3) {
            return ILLEGAL_ARGUMENTS;
        }

        BigDecimal amount = parseAmount(args[2]);
        if (amount == null) {
            return ILLEGAL_ARGUMENTS;
        }

        ledger.add(date, args[0], args[1], amount.negate());
        return "";
    }

    private String balance(LocalDate date, String[] args) {
        Ledger.BalanceType type = Ledger.BalanceType.CLOSE;
        int idx = 0;

        if (idx < args.length && args[idx].equalsIgnoreCase("open")) {
            type = Ledger.BalanceType.OPEN;
            idx++;
        } else if (idx < args.length && args[idx].equalsIgnoreCase("close")) {
            type = Ledger.BalanceType.CLOSE;
            idx++;
        }

        Set<String> filter = null;
        if (idx < args.length) {
            String error = checkGroupReferences(args, idx);
            if (error != null) {
                return error;
            }
            filter = evaluateExpression(args, idx);
            if (filter.isEmpty()) {
                return GROUP_IS_EMPTY;
            }
        }

        return ledger.balance(date, type, filter);
    }

    private String balancePerfect(LocalDate date, String[] args) {
        Ledger.BalanceType type = Ledger.BalanceType.CLOSE;

        if (args.length == 1) {
            if (args[0].equalsIgnoreCase("open")) {
                type = Ledger.BalanceType.OPEN;
            } else if (args[0].equalsIgnoreCase("close")) {
                type = Ledger.BalanceType.CLOSE;
            } else {
                return ILLEGAL_ARGUMENTS;
            }
        } else if (args.length > 1) {
            return ILLEGAL_ARGUMENTS;
        }

        return ledger.balancePerfect(date, type);
    }

    private String checkGroupReferences(String[] args, int startIndex) {
        String joined = String.join(" ", Arrays.copyOfRange(args, startIndex, args.length));
        joined = joined.replace("(", "").replace(")", "");

        for (String entry : joined.split(",")) {
            String trimmed = entry.trim();
            if (trimmed.isEmpty()) {
                continue;
            }

            if (trimmed.startsWith("+") || trimmed.startsWith("-")) {
                trimmed = trimmed.substring(1);
            }

            if (trimmed.equals(trimmed.toUpperCase()) && !groups.exists(trimmed)) {
                return GROUP_NOT_EXIST;
            }
        }

        return null;
    }

    private String group(String[] args) {
        if (args.length < 2) {
            return ILLEGAL_ARGUMENTS;
        }

        String subcommand = args[0];
        String groupName = args[1];

        if (subcommand.equalsIgnoreCase("create")) {
            if (!groupName.equals(groupName.toUpperCase())) {
                return ILLEGAL_ARGUMENTS;
            }

            groups.create(groupName, evaluateExpression(args, 2));
            return "";
        }

        if (subcommand.equalsIgnoreCase("add")) {
            if (!groups.exists(groupName)) {
                return UNKNOWN_GROUP;
            }
            groups.add(groupName, evaluateExpression(args, 2));
            return "";
        }

        if (subcommand.equalsIgnoreCase("remove")) {
            if (!groups.exists(groupName)) {
                return UNKNOWN_GROUP;
            }
            groups.remove(groupName, evaluateExpression(args, 2));
            return "";
        }

        if (subcommand.equalsIgnoreCase("show")) {
            if (!groups.exists(groupName)) {
                return UNKNOWN_GROUP;
            }
            Set<String> members = groups.get(groupName);
            if (members.isEmpty()) {
                return GROUP_IS_EMPTY;
            }
            return String.join("\n", members);
        }

        return ILLEGAL_ARGUMENTS;
    }

    private Set<String> evaluateExpression(String[] args, int startIndex) {
        Set<String> additions = new TreeSet<>();
        Set<String> removals = new TreeSet<>();

        if (startIndex >= args.length) {
            return additions;
        }

        String joined = String.join(" ", Arrays.copyOfRange(args, startIndex, args.length));
        joined = joined.replace("(", "").replace(")", "");

        for (String entry : joined.split(",")) {
            String trimmed = entry.trim();
            if (trimmed.isEmpty()) {
                continue;
            }

            boolean negative = trimmed.startsWith("-");
            if (negative || trimmed.startsWith("+")) {
                trimmed = trimmed.substring(1);
            }

            Collection<String> names = groups.exists(trimmed) ? groups.get(trimmed) : List.of(trimmed);

            if (negative) {
                removals.addAll(names);
            } else {
                additions.addAll(names);
            }
        }

        additions.removeAll(removals);
        return additions;
    }

    private String purchase(LocalDate date, String[] args) {
        if (args.length < 4) {
            return ILLEGAL_ARGUMENTS;
        }

        String person = args[0];
        BigDecimal amount = parseAmount(args[2]);
        if (amount == null) {
            return ILLEGAL_ARGUMENTS;
        }

        Set<String> members = evaluateExpression(args, 3);
        if (members.isEmpty()) {
            return GROUP_IS_EMPTY;
        }

        List<BigDecimal> shares = splitShares(amount, members.size());

        int i = 0;
        for (String member : members) {
            if (!member.equals(person)) {
                ledger.add(date, member, person, shares.get(i));
            }
            i++;
        }

        return "";
    }

    private String cashBack(LocalDate date, String[] args) {
        if (args.length < 4) {
            return ILLEGAL_ARGUMENTS;
        }

        String person = args[0];
        BigDecimal amount = parseAmount(args[2]);
        if (amount == null) {
            return ILLEGAL_ARGUMENTS;
        }

        Set<String> members = evaluateExpression(args, 3);
        if (members.isEmpty()) {
            return GROUP_IS_EMPTY;
        }

        List<BigDecimal> shares = splitShares(amount, members.size());

        int i = 0;
        for (String member : members) {
            if (!member.equals(person)) {
                ledger.add(date, person, member, shares.get(i));
            }
            i++;
        }

        return "";
    }

    private String secretSanta(String[] args) {
        if (args.length != 1) {
            return ILLEGAL_ARGUMENTS;
        }

        String groupName = args[0];
        if (!groups.exists(groupName)) {
            return UNKNOWN_GROUP;
        }

        List<String> members = new ArrayList<>(groups.get(groupName));
        if (members.isEmpty()) {
            return GROUP_IS_EMPTY;
        }

        Collections.shuffle(members);

        List<String> lines = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            lines.add(members.get(i) + " gift to " + members.get((i + 1) % members.size()));
        }

        lines.sort(String::compareTo);
        return String.join("\n", lines);
    }

    private String writeOff(LocalDate date, String[] args) {
        if (args.length != 0) {
            return ILLEGAL_ARGUMENTS;
        }

        ledger.writeOff(date);
        return "";
    }

    private List<BigDecimal> splitShares(BigDecimal amount, int count) {
        BigDecimal divisor = BigDecimal.valueOf(count);
        BigDecimal baseShare = amount.divide(divisor, 2, RoundingMode.FLOOR);
        BigDecimal remainder = amount.subtract(baseShare.multiply(divisor));
        int remainderCents = remainder.movePointRight(2).intValueExact();

        List<BigDecimal> shares = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            shares.add(i < remainderCents ? baseShare.add(new BigDecimal("0.01")) : baseShare);
        }
        return shares;
    }

    private BigDecimal parseAmount(String value) {
        try {
            return new BigDecimal(value).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
