package splitter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Scanner;
import java.util.regex.Pattern;

public class App {

    private static final String UNKNOWN_COMMAND = "Unknown command. Print help to show commands list";
    private static final String ILLEGAL_ARGUMENTS = "Illegal command arguments";
    private static final Pattern DATE_PATTERN = Pattern.compile("\\d{4}\\.\\d{2}\\.\\d{2}");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private final Ledger ledger = new Ledger();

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

        long amount;
        try {
            amount = Long.parseLong(args[2]);
        } catch (NumberFormatException e) {
            return ILLEGAL_ARGUMENTS;
        }

        ledger.add(date, args[0], args[1], amount);
        return "";
    }

    private String repay(LocalDate date, String[] args) {
        if (args.length != 3) {
            return ILLEGAL_ARGUMENTS;
        }

        long amount;
        try {
            amount = Long.parseLong(args[2]);
        } catch (NumberFormatException e) {
            return ILLEGAL_ARGUMENTS;
        }

        ledger.add(date, args[0], args[1], -amount);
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
}
