import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.Set;

public class Main {
    private final InputHelper input;
    private final StadiumManager stadiumManager;
    private final VisitManager visitManager;
    private final StatisticsManager statisticsManager;
    private final AchievementManager achievementManager;

    public Main(InputHelper input, StadiumManager stadiumManager, VisitManager visitManager,
                StatisticsManager statisticsManager, AchievementManager achievementManager) {
        this.input = input;
        this.stadiumManager = stadiumManager;
        this.visitManager = visitManager;
        this.statisticsManager = statisticsManager;
        this.achievementManager = achievementManager;
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in, inputCharset());
        InputHelper input = new InputHelper(scanner);
        StadiumManager stadiumManager = new StadiumManager(input);
        VisitManager visitManager = new VisitManager(input, stadiumManager);
        // A stadium with recorded visits can't be removed.
        stadiumManager.setStadiumHasVisits(visitManager::hasVisitsForStadium);

        // Load saved data (the data folder is relative to where the program is run).
        FileManager fileManager = new FileManager(Path.of("data"));
        fileManager.createFilesIfMissing();
        stadiumManager.loadStadiums(fileManager.loadStadiums());
        Set<Integer> stadiumIds = new HashSet<>();
        for (Stadium stadium : stadiumManager.getStadiums()) {
            stadiumIds.add(stadium.getStadiumId());
        }
        visitManager.loadVisits(fileManager.loadVisits(stadiumIds));

        // Save after every change so nothing is lost if the program closes unexpectedly.
        stadiumManager.setOnChange(() -> fileManager.saveStadiums(stadiumManager.getStadiums()));
        visitManager.setOnChange(() -> fileManager.saveVisits(visitManager.getVisits()));

        StatisticsManager statisticsManager = new StatisticsManager(stadiumManager, visitManager);
        AchievementManager achievementManager = new AchievementManager(stadiumManager, visitManager);
        Main app = new Main(input, stadiumManager, visitManager, statisticsManager, achievementManager);
        try {
            app.run();
        } catch (NoSuchElementException e) {
            // Input stream closed (for example Ctrl+D or piped input ended).
            System.out.println();
            System.out.println("Input closed. Goodbye!");
        }
    }

    /**
     * Uses the terminal's own input encoding so accented letters typed on Windows
     * are read correctly. Falls back to the Java default if it isn't available.
     */
    private static Charset inputCharset() {
        String name = System.getProperty("stdin.encoding");
        if (name != null) {
            try {
                return Charset.forName(name);
            } catch (IllegalArgumentException e) {
                // Unknown encoding name: use the default below.
            }
        }
        return Charset.defaultCharset();
    }

    private void run() {
        System.out.println("=================================");
        System.out.println("   GROUNDHOPPER");
        System.out.println("   Football stadium tracker");
        System.out.println("=================================");
        System.out.println("Loaded " + stadiumManager.getStadiums().size() + " stadium(s) and "
                + visitManager.getVisits().size() + " visit(s).");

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
                case 3 -> statisticsMenu();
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
            System.out.println("3. Search visits by team or stadium");
            System.out.println("4. Filter visits by country");
            System.out.println("5. Filter visits by competition");
            System.out.println("6. Sort visits by date");
            System.out.println("7. Edit a visit");
            System.out.println("8. Remove a visit");
            System.out.println("0. Back to main menu");

            int choice = input.readIntInRange("Choose an option: ", 0, 8);
            switch (choice) {
                case 1 -> visitManager.recordVisit();
                case 2 -> visitManager.displayAllVisits();
                case 3 -> visitManager.searchVisits();
                case 4 -> visitManager.filterByCountry();
                case 5 -> visitManager.filterByCompetition();
                case 6 -> visitManager.sortVisitsByDate();
                case 7 -> visitManager.editVisit();
                case 8 -> visitManager.removeVisit();
                case 0 -> inMenu = false;
            }
        }
    }

    private void statisticsMenu() {
        boolean inMenu = true;
        while (inMenu) {
            System.out.println();
            System.out.println("--- Statistics ---");
            System.out.println("1. Overview");
            System.out.println("2. Stadium rankings");
            System.out.println("3. Achievements");
            System.out.println("0. Back to main menu");

            int choice = input.readIntInRange("Choose an option: ", 0, 3);
            switch (choice) {
                case 1 -> statisticsManager.displayOverview();
                case 2 -> statisticsManager.displayStadiumRankings();
                case 3 -> achievementManager.displayAchievements();
                case 0 -> inMenu = false;
            }
        }
    }
}
