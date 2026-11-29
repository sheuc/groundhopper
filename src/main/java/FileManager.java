import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Loads and saves stadiums and visits as CSV files (UTF-8).
 *
 * Loading never crashes the program: missing or empty files give empty lists,
 * and bad rows are skipped with a warning. Because the next save would erase a
 * skipped row, the original file is first copied to a .bak file.
 */
public class FileManager {
    private static final String STADIUM_HEADER = "stadiumId,name,city,country,homeClub,capacity";
    private static final String VISIT_HEADER = "visitId,stadiumId,matchDate,homeTeam,awayTeam,"
            + "competition,score,atmosphereRating,stadiumRating,overallRating,notes";
    private static final int STADIUM_COLUMNS = 6;
    private static final int VISIT_COLUMNS = 11;

    private final Path dataDirectory;
    private final Path stadiumsFile;
    private final Path visitsFile;

    public FileManager(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
        this.stadiumsFile = dataDirectory.resolve("stadiums.csv");
        this.visitsFile = dataDirectory.resolve("visits.csv");
    }

    /** Creates the data folder and header-only CSV files if they don't exist yet. */
    public void createFilesIfMissing() {
        try {
            Files.createDirectories(dataDirectory);
            if (Files.notExists(stadiumsFile)) {
                Files.write(stadiumsFile, List.of(STADIUM_HEADER), StandardCharsets.UTF_8);
            }
            if (Files.notExists(visitsFile)) {
                Files.write(visitsFile, List.of(VISIT_HEADER), StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            System.out.println("Warning: could not create the data files in " + dataDirectory
                    + " (" + e.getMessage() + ").");
        }
    }

    // ---------------------------------------------------------------
    // Loading
    // ---------------------------------------------------------------

    public List<Stadium> loadStadiums() {
        List<Stadium> stadiums = new ArrayList<>();
        Set<Integer> usedIds = new HashSet<>();
        List<String> lines = readLines(stadiumsFile);
        int skipped = 0;
        boolean headerChecked = false;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            if (!headerChecked) { // The first non-blank line is the header row.
                headerChecked = true;
                if (line.startsWith("stadiumId")) {
                    continue;
                }
            }
            try {
                Stadium stadium = parseStadium(parseCsvLine(line));
                if (!usedIds.add(stadium.getStadiumId())) {
                    throw new IllegalArgumentException("duplicate stadium ID " + stadium.getStadiumId());
                }
                stadiums.add(stadium);
            } catch (IllegalArgumentException e) {
                reportSkippedRow(stadiumsFile, i + 1, e.getMessage());
                skipped++;
            }
        }
        if (skipped > 0) {
            backUp(stadiumsFile);
        }
        return stadiums;
    }

    /** Loads visits, skipping any that reference a stadium ID not in knownStadiumIds. */
    public List<Visit> loadVisits(Set<Integer> knownStadiumIds) {
        List<Visit> visits = new ArrayList<>();
        Set<Integer> usedIds = new HashSet<>();
        List<String> lines = readLines(visitsFile);
        int skipped = 0;
        boolean headerChecked = false;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            if (!headerChecked) { // The first non-blank line is the header row.
                headerChecked = true;
                if (line.startsWith("visitId")) {
                    continue;
                }
            }
            try {
                Visit visit = parseVisit(parseCsvLine(line), knownStadiumIds);
                if (!usedIds.add(visit.getVisitId())) {
                    throw new IllegalArgumentException("duplicate visit ID " + visit.getVisitId());
                }
                visits.add(visit);
            } catch (IllegalArgumentException e) {
                reportSkippedRow(visitsFile, i + 1, e.getMessage());
                skipped++;
            }
        }
        if (skipped > 0) {
            backUp(visitsFile);
        }
        return visits;
    }

    // ---------------------------------------------------------------
    // Saving
    // ---------------------------------------------------------------

    /** Returns true if the file was written successfully. */
    public boolean saveStadiums(List<Stadium> stadiums) {
        List<String> lines = new ArrayList<>();
        lines.add(STADIUM_HEADER);
        for (Stadium stadium : stadiums) {
            lines.add(formatCsvLine(List.of(
                    String.valueOf(stadium.getStadiumId()),
                    stadium.getName(),
                    stadium.getCity(),
                    stadium.getCountry(),
                    stadium.getHomeClub(),
                    String.valueOf(stadium.getCapacity()))));
        }
        return writeLines(stadiumsFile, lines);
    }

    /** Returns true if the file was written successfully. */
    public boolean saveVisits(List<Visit> visits) {
        List<String> lines = new ArrayList<>();
        lines.add(VISIT_HEADER);
        for (Visit visit : visits) {
            lines.add(formatCsvLine(List.of(
                    String.valueOf(visit.getVisitId()),
                    String.valueOf(visit.getStadiumId()),
                    visit.getMatchDate().toString(),
                    visit.getHomeTeam(),
                    visit.getAwayTeam(),
                    visit.getCompetition(),
                    visit.getScore(),
                    String.valueOf(visit.getAtmosphereRating()),
                    String.valueOf(visit.getStadiumRating()),
                    String.valueOf(visit.getOverallRating()),
                    visit.getNotes())));
        }
        return writeLines(visitsFile, lines);
    }

    // ---------------------------------------------------------------
    // Row parsing and validation
    // ---------------------------------------------------------------

    private Stadium parseStadium(List<String> fields) {
        if (fields.size() != STADIUM_COLUMNS) {
            throw new IllegalArgumentException("expected " + STADIUM_COLUMNS + " columns but found " + fields.size());
        }
        int stadiumId = positiveInt(fields.get(0), "stadium ID");
        String name = requiredText(fields.get(1), "name");
        String city = requiredText(fields.get(2), "city");
        String country = requiredText(fields.get(3), "country");
        String homeClub = fields.get(4).trim();
        int capacity = intInRange(fields.get(5), "capacity", 0, Integer.MAX_VALUE);
        return new Stadium(stadiumId, name, city, country, homeClub, capacity);
    }

    private Visit parseVisit(List<String> fields, Set<Integer> knownStadiumIds) {
        if (fields.size() != VISIT_COLUMNS) {
            throw new IllegalArgumentException("expected " + VISIT_COLUMNS + " columns but found " + fields.size());
        }
        int visitId = positiveInt(fields.get(0), "visit ID");
        int stadiumId = positiveInt(fields.get(1), "stadium ID");
        if (!knownStadiumIds.contains(stadiumId)) {
            throw new IllegalArgumentException("visit " + visitId + " references stadium " + stadiumId
                    + ", which does not exist");
        }
        LocalDate matchDate;
        try {
            matchDate = LocalDate.parse(fields.get(2).trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("match date \"" + fields.get(2) + "\" is not a valid yyyy-MM-dd date");
        }
        String homeTeam = requiredText(fields.get(3), "home team");
        String awayTeam = requiredText(fields.get(4), "away team");
        String competition = requiredText(fields.get(5), "competition");
        String score = requiredText(fields.get(6), "score");
        int atmosphereRating = intInRange(fields.get(7), "atmosphere rating", 1, 10);
        int stadiumRating = intInRange(fields.get(8), "stadium rating", 1, 10);
        int overallRating = intInRange(fields.get(9), "overall rating", 1, 10);
        String notes = fields.get(10).trim();
        return new Visit(visitId, stadiumId, matchDate, homeTeam, awayTeam, competition, score,
                atmosphereRating, stadiumRating, overallRating, notes);
    }

    private int positiveInt(String value, String fieldName) {
        return intInRange(value, fieldName, 1, Integer.MAX_VALUE);
    }

    private int intInRange(String value, String fieldName, int min, int max) {
        try {
            int number = Integer.parseInt(value.trim());
            if (number >= min && number <= max) {
                return number;
            }
        } catch (NumberFormatException e) {
            // Falls through to the error below.
        }
        String range = max == Integer.MAX_VALUE ? min + " or greater" : "from " + min + " to " + max;
        throw new IllegalArgumentException(fieldName + " \"" + value + "\" must be a whole number " + range);
    }

    private String requiredText(String value, String fieldName) {
        if (value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is empty");
        }
        return value.trim();
    }

    // ---------------------------------------------------------------
    // CSV text handling
    // ---------------------------------------------------------------

    /**
     * Splits one CSV line into fields. Fields may be wrapped in double quotes,
     * in which case they can contain commas, and a doubled quote ("") stands
     * for one quote character.
     */
    static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (inQuotes) {
            throw new IllegalArgumentException("a quoted value is missing its closing quote");
        }
        fields.add(current.toString());
        return fields;
    }

    /** Joins fields into one CSV line, quoting any field that needs it. */
    static String formatCsvLine(List<String> fields) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                line.append(',');
            }
            line.append(escapeField(fields.get(i)));
        }
        return line.toString();
    }

    private static String escapeField(String value) {
        // Line breaks would split one record across several lines, so flatten them.
        String text = value.replace("\r", " ").replace("\n", " ");
        if (text.contains(",") || text.contains("\"")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    // ---------------------------------------------------------------
    // File helpers
    // ---------------------------------------------------------------

    /** Returns the file's lines, or an empty list if it is missing, empty, or unreadable. */
    private List<String> readLines(Path file) {
        if (Files.notExists(file)) {
            return new ArrayList<>();
        }
        try {
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            if (text.startsWith("\uFEFF")) {
                text = text.substring(1); // Excel adds a byte-order mark to "CSV UTF-8" files.
            }
            return text.lines().toList();
        } catch (IOException e) {
            System.out.println("Warning: could not read " + file + " (" + e.getMessage() + ").");
            backUp(file);
            return new ArrayList<>();
        }
    }

    private boolean writeLines(Path file, List<String> lines) {
        try {
            Files.createDirectories(dataDirectory);
            // Write to a temporary file first so a failure can't leave a half-written CSV.
            Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(temporary, lines, StandardCharsets.UTF_8);
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            System.out.println("Warning: could not save " + file + " (" + e.getMessage()
                    + "). Your latest changes may not be stored.");
            return false;
        }
    }

    private void reportSkippedRow(Path file, int lineNumber, String reason) {
        System.out.println("Warning: skipped line " + lineNumber + " of " + file + ": " + reason + ".");
    }

    private void backUp(Path file) {
        Path backup = file.resolveSibling(file.getFileName() + ".bak");
        try {
            Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("A copy of the original " + file.getFileName() + " was saved as " + backup + ".");
        } catch (IOException e) {
            System.out.println("Warning: could not back up " + file + " (" + e.getMessage() + ").");
        }
    }
}
