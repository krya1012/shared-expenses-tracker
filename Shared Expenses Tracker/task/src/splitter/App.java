package splitter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;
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

            List<String> members = parseMembers(args);
            if (members.isEmpty()) {
                return ILLEGAL_ARGUMENTS;
            }

            groups.create(groupName, members);
            return "";
        }

        if (subcommand.equalsIgnoreCase("show")) {
            if (!groups.exists(groupName)) {
                return UNKNOWN_GROUP;
            }
            return String.join("\n", groups.get(groupName));
        }

        return ILLEGAL_ARGUMENTS;
    }

    private List<String> parseMembers(String[] args) {
        if (args.length < 3) {
            return List.of();
        }

        String joined = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        joined = joined.replace("(", "").replace(")", "");

        List<String> members = new ArrayList<>();
        for (String name : joined.split(",")) {
            String trimmed = name.trim();
            if (!trimmed.isEmpty()) {
                members.add(trimmed);
            }
        }
        return members;
    }

    private String purchase(LocalDate date, String[] args) {
        if (args.length != 4) {
            return ILLEGAL_ARGUMENTS;
        }

        String person = args[0];
        BigDecimal amount = parseAmount(args[2]);
        if (amount == null) {
            return ILLEGAL_ARGUMENTS;
        }

        String groupToken = args[3];
        if (!groupToken.startsWith("(") || !groupToken.endsWith(")")) {
            return ILLEGAL_ARGUMENTS;
        }
        String groupName = groupToken.substring(1, groupToken.length() - 1);

        if (!groups.exists(groupName)) {
            return UNKNOWN_GROUP;
        }

        List<String> members = groups.get(groupName);
        BigDecimal count = BigDecimal.valueOf(members.size());
        BigDecimal baseShare = amount.divide(count, 2, RoundingMode.FLOOR);
        BigDecimal remainder = amount.subtract(baseShare.multiply(count));
        int remainderCents = remainder.movePointRight(2).intValueExact();

        for (int i = 0; i < members.size(); i++) {
            String member = members.get(i);
            BigDecimal share = i < remainderCents ? baseShare.add(new BigDecimal("0.01")) : baseShare;
            if (!member.equals(person)) {
                ledger.add(date, member, person, share);
            }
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
