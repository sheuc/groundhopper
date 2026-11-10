import java.util.NoSuchElementException;
import java.util.Scanner;

public class Main {
    private final InputHelper input;

    public Main(InputHelper input) {
        this.input = input;
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        Main app = new Main(new InputHelper(scanner));
        try {
            app.run();
        } catch (NoSuchElementException e) {
            // Input stream closed (for example Ctrl+D or piped input ended).
            System.out.println();
            System.out.println("Input closed. Goodbye!");
        }
    }

    private void run() {
        System.out.println("=================================");
        System.out.println("   GROUNDHOPPER");
        System.out.println("   Football stadium tracker");
        System.out.println("=================================");

        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("--- Main Menu ---");
            System.out.println("1. Manage stadiums");
            System.out.println("2. Manage visits");
            System.out.println("3. View statistics");
            System.out.println("0. Exit");

            int choice = input.readIntInRange("Choose an option: ", 0, 3);
            switch (choice) {
                case 1 -> stadiumMenu();
                case 2 -> visitMenu();
                case 3 -> showStatistics();
                case 0 -> running = false;
            }
        }
        System.out.println("Goodbye!");
    }

    private void stadiumMenu() {
        boolean inMenu = true;
        while (inMenu) {
            System.out.println();
            System.out.println("--- Stadiums ---");
            System.out.println("1. Add a stadium");
            System.out.println("2. View all stadiums");
            System.out.println("3. Search stadiums");
            System.out.println("4. Edit a stadium");
            System.out.println("5. Remove a stadium");
            System.out.println("0. Back to main menu");

            int choice = input.readIntInRange("Choose an option: ", 0, 5);
            switch (choice) {
                case 1, 2, 3, 4, 5 -> notYetAvailable();
                case 0 -> inMenu = false;
            }
        }
    }

    private void visitMenu() {
        boolean inMenu = true;
        while (inMenu) {
            System.out.println();
            System.out.println("--- Visits ---");
            System.out.println("1. Record a visit");
            System.out.println("2. View all visits");
            System.out.println("0. Back to main menu");

            int choice = input.readIntInRange("Choose an option: ", 0, 2);
            switch (choice) {
                case 1, 2 -> notYetAvailable();
                case 0 -> inMenu = false;
            }
        }
    }

    private void showStatistics() {
        notYetAvailable();
    }

    private void notYetAvailable() {
        System.out.println("This feature is not available yet.");
    }
}
