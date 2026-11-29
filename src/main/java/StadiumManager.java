import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntPredicate;

/**
 * Keeps track of all stadiums and handles adding, viewing, searching,
 * editing, and removing them.
 */
public class StadiumManager {
    // Real IDs start at 1, so this means "don't exclude any stadium" in the duplicate check.
    private static final int NO_STADIUM_ID = -1;

    private final List<Stadium> stadiums = new ArrayList<>();
    private final InputHelper input;
    private int nextStadiumId = 1;

    // Answers "does this stadium ID have any visits?". Set by Main once the
    // VisitManager exists, so a stadium with visits can't be removed.
    private IntPredicate stadiumHasVisits = stadiumId -> false;

    // Runs after every add, edit, or remove. Main uses it to save to disk.
    private Runnable onChange = () -> { };

    public StadiumManager(InputHelper input) {
        this.input = input;
    }

    public void setStadiumHasVisits(IntPredicate stadiumHasVisits) {
        this.stadiumHasVisits = stadiumHasVisits;
    }

    public void setOnChange(Runnable onChange) {
        this.onChange = onChange;
    }

    /** Replaces all stadiums with previously saved ones. New IDs continue after the highest loaded ID. */
    public void loadStadiums(List<Stadium> loadedStadiums) {
        stadiums.clear();
        stadiums.addAll(loadedStadiums);
        nextStadiumId = 1;
        for (Stadium stadium : stadiums) {
            nextStadiumId = Math.max(nextStadiumId, stadium.getStadiumId() + 1);
        }
    }

    public List<Stadium> getStadiums() {
        return Collections.unmodifiableList(stadiums);
    }

    public Stadium findById(int stadiumId) {
        for (Stadium stadium : stadiums) {
            if (stadium.getStadiumId() == stadiumId) {
                return stadium;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------
    // Menu actions
    // ---------------------------------------------------------------

    public void addStadium() {
        System.out.println();
        System.out.println("--- Add a Stadium ---");
        String name = input.readRequired("Stadium name: ");
        String city = input.readRequired("City: ");

        if (isDuplicate(name, city, NO_STADIUM_ID)) {
            System.out.println("A stadium named \"" + name + "\" in " + city + " already exists. Nothing was added.");
            return;
        }

        String country = input.readRequired("Country: ");
        String homeClub = input.readOptional("Home club (optional): ");
        int capacity = input.readNonNegativeInt("Capacity: ");

        Stadium stadium = new Stadium(nextStadiumId++, name, city, country, homeClub, capacity);
        stadiums.add(stadium);
        onChange.run();
        System.out.println("Added " + stadium.getName() + " (ID " + stadium.getStadiumId() + ").");
    }

    public void displayAllStadiums() {
        System.out.println();
        System.out.println("--- All Stadiums ---");
        if (stadiums.isEmpty()) {
            System.out.println("No stadiums recorded yet.");
            return;
        }
        printTable(stadiums);
        System.out.println(stadiums.size() + " stadium(s) total.");
    }

    public void searchStadiums() {
        System.out.println();
        System.out.println("--- Search Stadiums ---");
        String term = input.readRequired("Search by name, city, country, or home club: ").toLowerCase();

        List<Stadium> matches = new ArrayList<>();
        for (Stadium stadium : stadiums) {
            if (stadium.getName().toLowerCase().contains(term)
                    || stadium.getCity().toLowerCase().contains(term)
                    || stadium.getCountry().toLowerCase().contains(term)
                    || stadium.getHomeClub().toLowerCase().contains(term)) {
                matches.add(stadium);
            }
        }

        if (matches.isEmpty()) {
            System.out.println("No stadiums match \"" + term + "\".");
            return;
        }
        printTable(matches);
        System.out.println(matches.size() + " match(es).");
    }

    public void editStadium() {
        System.out.println();
        System.out.println("--- Edit a Stadium ---");
        Stadium stadium = selectStadium("edit");
        if (stadium == null) {
            return;
        }

        System.out.println("Press Enter to keep the current value.");
        String name = input.readTextOrKeep("Stadium name", stadium.getName());
        String city = input.readTextOrKeep("City", stadium.getCity());

        if (isDuplicate(name, city, stadium.getStadiumId())) {
            System.out.println("Another stadium named \"" + name + "\" in " + city + " already exists. No changes were saved.");
            return;
        }

        String country = input.readTextOrKeep("Country", stadium.getCountry());
        String clubLabel = stadium.getHomeClub().isEmpty() ? "none" : stadium.getHomeClub();
        String clubInput = input.readOptional("Home club [" + clubLabel + "] (Enter keeps, - clears): ");
        String homeClub = clubInput.isEmpty() ? stadium.getHomeClub() : clubInput.equals("-") ? "" : clubInput;
        int capacity = input.readNonNegativeIntOrKeep("Capacity", stadium.getCapacity());

        // Only apply the changes once every value has been validated.
        stadium.setName(name);
        stadium.setCity(city);
        stadium.setCountry(country);
        stadium.setHomeClub(homeClub);
        stadium.setCapacity(capacity);
        onChange.run();
        System.out.println("Updated " + stadium.getName() + ".");
    }

    public void removeStadium() {
        System.out.println();
        System.out.println("--- Remove a Stadium ---");
        Stadium stadium = selectStadium("remove");
        if (stadium == null) {
            return;
        }

        if (stadiumHasVisits.test(stadium.getStadiumId())) {
            System.out.println("Cannot remove " + stadium.getName()
                    + " because it has recorded visits. Remove those visits first.");
            return;
        }

        if (input.readYesNo("Remove " + stadium.getName() + " (" + stadium.getCity() + ")?")) {
            stadiums.remove(stadium);
            onChange.run();
            System.out.println("Removed " + stadium.getName() + ".");
        } else {
            System.out.println("Cancelled. Nothing was removed.");
        }
    }

    // ---------------------------------------------------------------
    // Helpers (also used by VisitManager)
    // ---------------------------------------------------------------

    /**
     * Shows all stadiums and asks the user to pick one by ID.
     * Returns null if there are no stadiums or the user enters 0 to cancel.
     */
    public Stadium selectStadium(String action) {
        if (stadiums.isEmpty()) {
            System.out.println("No stadiums recorded yet. Add a stadium first.");
            return null;
        }

        printTable(stadiums);
        while (true) {
            int stadiumId = input.readNonNegativeInt("Enter the ID of the stadium to " + action + " (0 to cancel): ");
            if (stadiumId == 0) {
                System.out.println("Cancelled.");
                return null;
            }
            Stadium stadium = findById(stadiumId);
            if (stadium != null) {
                return stadium;
            }
            System.out.println("No stadium has ID " + stadiumId + ". Please choose an ID from the list.");
        }
    }

    /** Two stadiums are duplicates if they share a name and city, ignoring case. */
    private boolean isDuplicate(String name, String city, int ignoreStadiumId) {
        for (Stadium stadium : stadiums) {
            if (stadium.getStadiumId() != ignoreStadiumId
                    && stadium.getName().equalsIgnoreCase(name)
                    && stadium.getCity().equalsIgnoreCase(city)) {
                return true;
            }
        }
        return false;
    }

    private void printTable(List<Stadium> list) {
        int nameWidth = columnWidth("Name", list, Stadium::getName);
        int cityWidth = columnWidth("City", list, Stadium::getCity);
        int countryWidth = columnWidth("Country", list, Stadium::getCountry);
        int clubWidth = columnWidth("Home Club", list, Stadium::getHomeClub);

        String format = "%-4s %-" + nameWidth + "s  %-" + cityWidth + "s  %-" + countryWidth
                + "s  %-" + clubWidth + "s  %10s%n";
        System.out.printf(format, "ID", "Name", "City", "Country", "Home Club", "Capacity");
        for (Stadium stadium : list) {
            System.out.printf(format, stadium.getStadiumId(), stadium.getName(), stadium.getCity(),
                    stadium.getCountry(), stadium.getHomeClub(), String.format("%,d", stadium.getCapacity()));
        }
    }

    private int columnWidth(String header, List<Stadium> list, Function<Stadium, String> column) {
        int width = header.length();
        for (Stadium stadium : list) {
            width = Math.max(width, column.apply(stadium).length());
        }
        return width;
    }
}
