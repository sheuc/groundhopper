import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Keeps track of all matches the user has attended and handles recording,
 * searching, filtering, sorting, editing, and removing them. Every visit is
 * linked to a stadium by stadium ID.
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
    // Recording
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

    // ---------------------------------------------------------------
    // Viewing, searching, filtering, and sorting
    // ---------------------------------------------------------------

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

    /** Finds visits where the search text appears in a team name, stadium name, or stadium city. */
    public void searchVisits() {
        System.out.println();
        System.out.println("--- Search Visits ---");
        if (visits.isEmpty()) {
            System.out.println("No visits recorded yet.");
            return;
        }
        String term = input.readRequired("Search by team or stadium: ").toLowerCase();

        showMatches(visit -> {
            Stadium stadium = stadiumManager.findById(visit.getStadiumId());
            return visit.getHomeTeam().toLowerCase().contains(term)
                    || visit.getAwayTeam().toLowerCase().contains(term)
                    || (stadium != null && (stadium.getName().toLowerCase().contains(term)
                            || stadium.getCity().toLowerCase().contains(term)));
        }, "No visits match \"" + term + "\".");
    }

    /** Shows only visits at stadiums in the chosen country. */
    public void filterByCountry() {
        System.out.println();
        System.out.println("--- Filter Visits by Country ---");
        if (visits.isEmpty()) {
            System.out.println("No visits recorded yet.");
            return;
        }
        Set<String> countries = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Visit visit : visits) {
            Stadium stadium = stadiumManager.findById(visit.getStadiumId());
            if (stadium != null) {
                countries.add(stadium.getCountry());
            }
        }
        System.out.println("Countries you have visited: " + String.join(", ", countries));
        String country = input.readRequired("Country: ");

        showMatches(visit -> {
            Stadium stadium = stadiumManager.findById(visit.getStadiumId());
            return stadium != null && stadium.getCountry().equalsIgnoreCase(country);
        }, "No visits found in " + country + ".");
    }

    /** Shows only visits from the chosen competition. */
    public void filterByCompetition() {
        System.out.println();
        System.out.println("--- Filter Visits by Competition ---");
        if (visits.isEmpty()) {
            System.out.println("No visits recorded yet.");
            return;
        }
        Set<String> competitions = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Visit visit : visits) {
            competitions.add(visit.getCompetition());
        }
        System.out.println("Competitions you have seen: " + String.join(", ", competitions));
        String competition = input.readRequired("Competition: ");

        showMatches(visit -> visit.getCompetition().equalsIgnoreCase(competition),
                "No visits found for " + competition + ".");
    }

    /** Shows all visits ordered by match date. */
    public void sortVisitsByDate() {
        System.out.println();
        System.out.println("--- Sort Visits by Date ---");
        if (visits.isEmpty()) {
            System.out.println("No visits recorded yet.");
            return;
        }
        System.out.println("1. Oldest first");
        System.out.println("2. Newest first");
        int choice = input.readIntInRange("Choose an option: ", 1, 2);

        Comparator<Visit> byDate = Comparator.comparing(Visit::getMatchDate);
        if (choice == 2) {
            byDate = byDate.reversed();
        }
        // Visits on the same day stay in the order they were recorded.
        List<Visit> sorted = new ArrayList<>(visits);
        sorted.sort(byDate.thenComparingInt(Visit::getVisitId));
        printTable(sorted);
        System.out.println(sorted.size() + " visit(s) total.");
    }

    // ---------------------------------------------------------------
    // Editing and removing
    // ---------------------------------------------------------------

    public void editVisit() {
        System.out.println();
        System.out.println("--- Edit a Visit ---");
        Visit visit = selectVisit("edit");
        if (visit == null) {
            return;
        }

        System.out.println("Press Enter to keep the current value.");

        int stadiumId = visit.getStadiumId();
        Stadium currentStadium = stadiumManager.findById(stadiumId);
        String stadiumLabel = currentStadium == null
                ? "unknown" : currentStadium.getName() + ", " + currentStadium.getCity();
        if (input.readYesNo("This visit is at " + stadiumLabel + ". Change the stadium?")) {
            Stadium chosen = stadiumManager.selectStadium("move this visit to");
            if (chosen != null) {
                stadiumId = chosen.getStadiumId();
            }
        }

        LocalDate matchDate = input.readDateOrKeep("Match date", visit.getMatchDate());
        String homeTeam = input.readTextOrKeep("Home team", visit.getHomeTeam());
        String awayTeam = input.readTextOrKeep("Away team", visit.getAwayTeam());
        while (homeTeam.equalsIgnoreCase(awayTeam)) {
            System.out.println("The home and away teams must be different.");
            awayTeam = input.readRequired("Away team: ");
        }
        String competition = input.readTextOrKeep("Competition", visit.getCompetition());
        String score = readScoreOrKeep(visit.getScore());
        int atmosphereRating = input.readIntInRangeOrKeep("Atmosphere rating (1-10)", visit.getAtmosphereRating(), 1, 10);
        int stadiumRating = input.readIntInRangeOrKeep("Stadium appearance rating (1-10)", visit.getStadiumRating(), 1, 10);
        int overallRating = input.readIntInRangeOrKeep("Overall experience rating (1-10)", visit.getOverallRating(), 1, 10);

        String notesLabel = visit.getNotes().isEmpty() ? "none" : visit.getNotes();
        String notesInput = input.readOptional("Personal notes [" + notesLabel + "] (Enter keeps, - clears): ");
        String notes = notesInput.isEmpty() ? visit.getNotes() : notesInput.equals("-") ? "" : notesInput;

        // Only apply the changes once every value has been validated.
        visit.setStadiumId(stadiumId);
        visit.setMatchDate(matchDate);
        visit.setHomeTeam(homeTeam);
        visit.setAwayTeam(awayTeam);
        visit.setCompetition(competition);
        visit.setScore(score);
        visit.setAtmosphereRating(atmosphereRating);
        visit.setStadiumRating(stadiumRating);
        visit.setOverallRating(overallRating);
        visit.setNotes(notes);
        onChange.run();
        System.out.println("Updated visit " + visit.getVisitId() + ".");
    }

    public void removeVisit() {
        System.out.println();
        System.out.println("--- Remove a Visit ---");
        Visit visit = selectVisit("remove");
        if (visit == null) {
            return;
        }

        if (input.readYesNo("Remove visit " + visit.getVisitId() + " (" + visit.getHomeTeam() + " vs "
                + visit.getAwayTeam() + ", " + visit.getMatchDate() + ")?")) {
            visits.remove(visit);
            onChange.run();
            System.out.println("Removed visit " + visit.getVisitId() + ".");
        } else {
            System.out.println("Cancelled. Nothing was removed.");
        }
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    /** Shows all visits and asks the user to pick one by ID. Returns null if the user enters 0 to cancel. */
    private Visit selectVisit(String action) {
        if (visits.isEmpty()) {
            System.out.println("No visits recorded yet.");
            return null;
        }

        printTable(visits);
        while (true) {
            int visitId = input.readNonNegativeInt("Enter the ID of the visit to " + action + " (0 to cancel): ");
            if (visitId == 0) {
                System.out.println("Cancelled.");
                return null;
            }
            for (Visit visit : visits) {
                if (visit.getVisitId() == visitId) {
                    return visit;
                }
            }
            System.out.println("No visit has ID " + visitId + ". Please choose an ID from the list.");
        }
    }

    private void showMatches(Predicate<Visit> filter, String noMatchesMessage) {
        List<Visit> matches = new ArrayList<>();
        for (Visit visit : visits) {
            if (filter.test(visit)) {
                matches.add(visit);
            }
        }
        if (matches.isEmpty()) {
            System.out.println(noMatchesMessage);
            return;
        }
        printTable(matches);
        System.out.println(matches.size() + " match(es).");
    }

    /** Turns "2-1", "2:1", or "2 - 1" into "2-1". Returns null if the text isn't a score. */
    private String normalizeScore(String value) {
        if (!value.matches("\\d+\\s*[-:]\\s*\\d+")) {
            return null;
        }
        String[] goals = value.split("\\s*[-:]\\s*");
        return goals[0] + "-" + goals[1];
    }

    private String readScore(String prompt) {
        while (true) {
            String score = normalizeScore(input.readRequired(prompt));
            if (score != null) {
                return score;
            }
            System.out.println("Please enter the score as two numbers, for example 2-1.");
        }
    }

    private String readScoreOrKeep(String currentScore) {
        while (true) {
            String value = input.readOptional("Final score [" + currentScore + "]: ");
            if (value.isEmpty()) {
                return currentScore;
            }
            String score = normalizeScore(value);
            if (score != null) {
                return score;
            }
            System.out.println("Please enter the score as two numbers, for example 2-1.");
        }
    }

    // Loading drops visits with a missing stadium, so null shouldn't happen; this just keeps the table from crashing.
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
                + competitionWidth + "s  %3s  %4s  %3s%n";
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
