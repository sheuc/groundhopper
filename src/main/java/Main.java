import java.util.NoSuchElementException;
import java.util.Scanner;

public class Main {
    private final InputHelper input;
    private final StadiumManager stadiumManager;
    private final VisitManager visitManager;

    public Main(InputHelper input, StadiumManager stadiumManager, VisitManager visitManager) {
        this.input = input;
        this.stadiumManager = stadiumManager;
        this.visitManager = visitManager;
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        InputHelper input = new InputHelper(scanner);
        StadiumManager stadiumManager = new StadiumManager(input);
        VisitManager visitManager = new VisitManager(input, stadiumManager);
        // A stadium with recorded visits can't be removed.
        stadiumManager.setStadiumHasVisits(visitManager::hasVisitsForStadium);
        Main app = new Main(input, stadiumManager, visitManager);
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
                case 1 -> stadiumManager.addStadium();
                case 2 -> stadiumManager.displayAllStadiums();
                case 3 -> stadiumManager.searchStadiums();
                case 4 -> stadiumManager.editStadium();
                case 5 -> stadiumManager.removeStadium();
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
                case 1 -> visitManager.recordVisit();
                case 2 -> visitManager.displayAllVisits();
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
