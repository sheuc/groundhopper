import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * Keeps track of all matches the user has attended and handles recording
 * and displaying them. Every visit is linked to a stadium by stadium ID.
 */
public class VisitManager {
    private final List<Visit> visits = new ArrayList<>();
    private final InputHelper input;
    private final StadiumManager stadiumManager;
    private int nextVisitId = 1;

    // Runs after every change to the visit list. Main uses it to save to disk.
    private Runnable onChange = () -> { };

    public VisitManager(InputHelper input, StadiumManager stadiumManager) {
        this.input = input;
        this.stadiumManager = stadiumManager;
    }

    public void setOnChange(Runnable onChange) {
        this.onChange = onChange;
    }

    /** Replaces all visits with previously saved ones. New IDs continue after the highest loaded ID. */
    public void loadVisits(List<Visit> loadedVisits) {
        visits.clear();
        visits.addAll(loadedVisits);
        nextVisitId = 1;
        for (Visit visit : visits) {
            nextVisitId = Math.max(nextVisitId, visit.getVisitId() + 1);
        }
    }

    public List<Visit> getVisits() {
        return Collections.unmodifiableList(visits);
    }

    public boolean hasVisitsForStadium(int stadiumId) {
        for (Visit visit : visits) {
            if (visit.getStadiumId() == stadiumId) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------
    // Menu actions
    // ---------------------------------------------------------------

    public void recordVisit() {
        System.out.println();
        System.out.println("--- Record a Visit ---");

        Stadium stadium = stadiumManager.selectStadium("record a visit for");
        if (stadium == null) {
            return;
        }
        System.out.println("Recording a visit to " + stadium.getName() + ", " + stadium.getCity() + ".");

        LocalDate matchDate = input.readDate("Match date (yyyy-MM-dd): ");
        String homeTeam = input.readRequired("Home team: ");
        String awayTeam = input.readRequired("Away team: ");
        while (homeTeam.equalsIgnoreCase(awayTeam)) {
            System.out.println("The home and away teams must be different.");
            awayTeam = input.readRequired("Away team: ");
        }
        String competition = input.readRequired("Competition: ");
        String score = readScore("Final score (home-away, for example 2-1): ");

        System.out.println("Rate this visit from 1 (poor) to 10 (excellent).");
        int atmosphereRating = input.readIntInRange("Atmosphere rating (1-10): ", 1, 10);
        int stadiumRating = input.readIntInRange("Stadium appearance rating (1-10): ", 1, 10);
        int overallRating = input.readIntInRange("Overall experience rating (1-10): ", 1, 10);
        String notes = input.readOptional("Personal notes (optional): ");

        Visit visit = new Visit(nextVisitId++, stadium.getStadiumId(), matchDate, homeTeam, awayTeam,
                competition, score, atmosphereRating, stadiumRating, overallRating, notes);
        visits.add(visit);
        onChange.run();
        System.out.println("Recorded visit " + visit.getVisitId() + ": " + homeTeam + " vs " + awayTeam
                + " at " + stadium.getName() + ".");
    }

    public void displayAllVisits() {
        System.out.println();
        System.out.println("--- All Visits ---");
        if (visits.isEmpty()) {
            System.out.println("No visits recorded yet.");
            return;
        }
        printTable(visits);
        System.out.println(visits.size() + " visit(s) total.");
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    /** Reads a score like "2-1" or "2:1" and returns it as "2-1". */
    private String readScore(String prompt) {
        while (true) {
            String value = input.readRequired(prompt);
            if (value.matches("\\d+\\s*[-:]\\s*\\d+")) {
                String[] goals = value.split("\\s*[-:]\\s*");
                return goals[0] + "-" + goals[1];
            }
            System.out.println("Please enter the score as two numbers, for example 2-1.");
        }
    }

    private String stadiumNameFor(Visit visit) {
        Stadium stadium = stadiumManager.findById(visit.getStadiumId());
        return stadium == null ? "(unknown stadium)" : stadium.getName();
    }

    private void printTable(List<Visit> list) {
        Function<Visit, String> match = visit -> visit.getHomeTeam() + " vs " + visit.getAwayTeam();
        int stadiumWidth = columnWidth("Stadium", list, this::stadiumNameFor);
        int matchWidth = columnWidth("Match", list, match);
        int competitionWidth = columnWidth("Competition", list, Visit::getCompetition);

        String format = "%-4s %-10s  %-" + stadiumWidth + "s  %-" + matchWidth + "s  %-5s  %-"
                + competitionWidth + "s  %3s  %3s  %3s%n";
        System.out.printf(format, "ID", "Date", "Stadium", "Match", "Score", "Competition", "Atm", "Stad", "Ovr");
        for (Visit visit : list) {
            System.out.printf(format, visit.getVisitId(), visit.getMatchDate(), stadiumNameFor(visit),
                    match.apply(visit), visit.getScore(), visit.getCompetition(),
                    visit.getAtmosphereRating(), visit.getStadiumRating(), visit.getOverallRating());
            if (!visit.getNotes().isEmpty()) {
                System.out.println("     Notes: " + visit.getNotes());
            }
        }
    }

    private int columnWidth(String header, List<Visit> list, Function<Visit, String> column) {
        int width = header.length();
        for (Visit visit : list) {
            width = Math.max(width, column.apply(visit).length());
        }
        return width;
    }
}
