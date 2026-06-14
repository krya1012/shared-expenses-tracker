package splitter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Scanner;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

public class App {

    private static final String UNKNOWN_COMMAND = "Unknown command. Print help to show commands list";
    private static final String ILLEGAL_ARGUMENTS = "Illegal command arguments";
    private static final String UNKNOWN_GROUP = "Unknown group";
    private static final Pattern DATE_PATTERN = Pattern.compile("\\d{4}\\.\\d{2}\\.\\d{2}");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private final Ledger ledger = new Ledger();
    private final GroupRegistry groups = new GroupRegistry();

    public void run() {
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
            case group:
                return group(args);
            case purchase:
                return purchase(date, args);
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

        return ledger.balance(date, type);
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
                return "Group is empty";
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
            return "Group is empty";
        }

        BigDecimal count = BigDecimal.valueOf(members.size());
        BigDecimal baseShare = amount.divide(count, 2, RoundingMode.FLOOR);
        BigDecimal remainder = amount.subtract(baseShare.multiply(count));
        int remainderCents = remainder.movePointRight(2).intValueExact();

        int i = 0;
        for (String member : members) {
            BigDecimal share = i < remainderCents ? baseShare.add(new BigDecimal("0.01")) : baseShare;
            if (!member.equals(person)) {
                ledger.add(date, member, person, share);
            }
            i++;
        }

        return "";
    }

    private BigDecimal parseAmount(String value) {
        try {
            return new BigDecimal(value).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
