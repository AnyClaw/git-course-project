package edu.chronicle;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class ChronicleCli {
    private ChronicleCli() {}

    public static void main(String[] args) {
        try {
            run(args);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }

    static void run(String[] args) throws IOException {
        if (args.length == 0) {
            throw new IllegalArgumentException("Usage: add <text> | list [--limit N] | search <YYYY-MM-DD>");
        }

        Path path = Path.of(System.getProperty("chronicle.file", "journal.txt"));
        Journal journal = new Journal(path, Clock.systemUTC());

        switch (args[0]) {
            case "add":
                if (args.length < 2) {
                    throw new IllegalArgumentException("add requires text.");
                }
                journal.add(String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)));
                System.out.println("Entry added.");
                break;
            case "list":
                if (args.length == 1) {
                    journal.list().forEach(System.out::println);
                    return;
                }

                if (args.length == 3 && "--limit".equals(args[1])) {
                    try {
                        int limit = Integer.parseInt(args[2]);
                        if (limit <= 0) {
                            throw new IllegalArgumentException("Limit must be a positive integer.");
                        }
                        journal.list(limit).forEach(System.out::println);
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException("Limit value '" + args[2] + "' is not a valid number.");
                    }
                } else {
                    throw new IllegalArgumentException("Invalid arguments for list. Usage: list [--limit N]");
                }
                break;
            case "search":
                if (args.length != 2) {
                    throw new IllegalArgumentException("search requires a date in YYYY-MM-DD format.");
                }

                try {
                    LocalDate date = LocalDate.parse(args[1], DateTimeFormatter.ISO_LOCAL_DATE);
                    journal.search(date).forEach(System.out::println);
                } catch (DateTimeParseException e) {
                    throw new IllegalArgumentException("Invalid date format: " + args[1] + ". Expected YYYY-MM-DD.");
                }
                break;
            default:
                throw new IllegalArgumentException("Unknown command: " + args[0]);
        }
    }
}