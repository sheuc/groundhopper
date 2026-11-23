import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

/**
 * Reads and validates user input from the terminal.
 * Every prompt keeps asking until the user enters something valid.
 * If the input stream closes, Scanner throws NoSuchElementException;
 * Main catches that and exits cleanly.
 */
public class InputHelper {
    private final Scanner scanner;

    public InputHelper(Scanner scanner) {
        this.scanner = scanner;
    }

    /** Reads a line of text, trimmed. May be empty. */
    public String readOptional(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    /** Reads a line of text that cannot be empty. */
    public String readRequired(String prompt) {
        while (true) {
            String value = readOptional(prompt);
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("This field cannot be empty. Please try again.");
        }
    }

    /** Reads a whole number between min and max (inclusive). */
    public int readIntInRange(String prompt, int min, int max) {
        while (true) {
            String value = readOptional(prompt);
            try {
                int number = Integer.parseInt(value);
                if (number >= min && number <= max) {
                    return number;
                }
            } catch (NumberFormatException e) {
                // Falls through to the error message below.
            }
            System.out.println("Please enter a whole number from " + min + " to " + max + ".");
        }
    }

    /** Reads a whole number that is zero or greater. */
    public int readNonNegativeInt(String prompt) {
        while (true) {
            Integer number = parseNonNegative(readOptional(prompt));
            if (number != null) {
                return number;
            }
            System.out.println("Please enter a whole number that is 0 or greater.");
        }
    }

    /** Returns the number if the text is a whole number that is 0 or greater, otherwise null. */
    private Integer parseNonNegative(String text) {
        try {
            int number = Integer.parseInt(text);
            return number >= 0 ? number : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Asks a yes/no question. Returns true for yes. */
    public boolean readYesNo(String prompt) {
        while (true) {
            String value = readOptional(prompt + " (y/n): ").toLowerCase();
            if (value.equals("y") || value.equals("yes")) {
                return true;
            }
            if (value.equals("n") || value.equals("no")) {
                return false;
            }
            System.out.println("Please answer y or n.");
        }
    }

    /** Reads text; pressing Enter without typing keeps the current value. */
    public String readTextOrKeep(String label, String currentValue) {
        String value = readOptional(label + " [" + currentValue + "]: ");
        return value.isEmpty() ? currentValue : value;
    }

    /** Reads a nonnegative number; pressing Enter without typing keeps the current value. */
    public int readNonNegativeIntOrKeep(String label, int currentValue) {
        while (true) {
            String value = readOptional(label + " [" + currentValue + "]: ");
            if (value.isEmpty()) {
                return currentValue;
            }
            Integer number = parseNonNegative(value);
            if (number != null) {
                return number;
            }
            System.out.println("Please enter a whole number that is 0 or greater.");
        }
    }

    /** Reads a whole number in a range; pressing Enter without typing keeps the current value. */
    public int readIntInRangeOrKeep(String label, int currentValue, int min, int max) {
        while (true) {
            String value = readOptional(label + " [" + currentValue + "]: ");
            if (value.isEmpty()) {
                return currentValue;
            }
            try {
                int number = Integer.parseInt(value);
                if (number >= min && number <= max) {
                    return number;
                }
            } catch (NumberFormatException e) {
                // Falls through to the error message below.
            }
            System.out.println("Please enter a whole number from " + min + " to " + max + ".");
        }
    }

    /** Reads a yyyy-MM-dd date; pressing Enter without typing keeps the current date. */
    public LocalDate readDateOrKeep(String label, LocalDate currentValue) {
        while (true) {
            String value = readOptional(label + " [" + currentValue + "] (yyyy-MM-dd): ");
            if (value.isEmpty()) {
                return currentValue;
            }
            try {
                return LocalDate.parse(value);
            } catch (DateTimeParseException e) {
                System.out.println("Please enter a valid date as yyyy-MM-dd (for example 2026-03-14).");
            }
        }
    }

    /** Reads a date in yyyy-MM-dd format. Rejects impossible dates like 2026-02-30. */
    public LocalDate readDate(String prompt) {
        while (true) {
            String value = readOptional(prompt);
            try {
                return LocalDate.parse(value);
            } catch (DateTimeParseException e) {
                System.out.println("Please enter a valid date as yyyy-MM-dd (for example 2026-03-14).");
            }
        }
    }
}
