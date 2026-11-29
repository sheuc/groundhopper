import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/**
 * Plain-Java test suite for Groundhopper (no test framework needed).
 *
 * Run from the project root:
 *   javac -d out src/main/java/*.java src/test/java/*.java
 *   java -cp out TestRunner
 *
 * Every test works in a temporary folder, so your real data/ folder is never touched.
 */
public class TestRunner {
    // Test results always go to the real console, even while a test is capturing System.out.
    private static final PrintStream REAL_OUT = System.out;

    private static int passed = 0;
    private static int failed = 0;
    private static String currentTest = "";
    private static Path tempRoot;

    private interface Test {
        void run() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        tempRoot = Files.createTempDirectory("groundhopper-tests");
        try {
            runTest("Stadium validation", TestRunner::testStadiumValidation);
            runTest("Duplicate stadiums", TestRunner::testDuplicateStadiums);
            runTest("Visit validation", TestRunner::testVisitValidation);
            runTest("Unique IDs", TestRunner::testUniqueIds);
            runTest("CSV save and load round trip", TestRunner::testRoundTrip);
            runTest("Missing and empty files", TestRunner::testMissingAndEmptyFiles);
            runTest("Excel-style and blank-line files", TestRunner::testUnusualButValidFiles);
            runTest("Corrupt rows are skipped and backed up", TestRunner::testCorruptRows);
            runTest("Unwritable data folder", TestRunner::testUnwritableDataFolder);
            runTest("Autosave and reload", TestRunner::testAutosaveAndReload);
            runTest("Editing stadiums", TestRunner::testEditStadiums);
            runTest("Removing stadiums", TestRunner::testRemoveStadiums);
            runTest("Editing visits", TestRunner::testEditVisits);
            runTest("Removing visits", TestRunner::testRemoveVisits);
            runTest("Search, filters, and sorting", TestRunner::testSearchFilterSort);
            runTest("Statistics", TestRunner::testStatistics);
            runTest("Statistics with no data", TestRunner::testStatisticsEmpty);
            runTest("Achievements", TestRunner::testAchievements);
            runTest("Achievements with no data", TestRunner::testAchievementsEmpty);
            runTest("Full program: bad menu input", TestRunner::testProgramBadInput);
            runTest("Full program: input ends mid-prompt", TestRunner::testProgramEndOfInput);
            runTest("Full program: data survives a restart", TestRunner::testProgramRestart);
        } finally {
            deleteRecursively(tempRoot);
        }

        System.out.println();
        System.out.println(passed + " checks passed, " + failed + " failed.");
        System.exit(failed == 0 ? 0 : 1);
    }

    // ===============================================================
    // Stadium tests
    // ===============================================================

    private static void testStadiumValidation() {
        App app = new App(newDataDir());
        app.input.say("", "   ", "Camp Nou",          // name: blank, spaces only, valid
                "", "Barcelona",                      // city: blank, valid
                "", "Spain",                          // country: blank, valid
                "",                                   // home club is optional
                "abc", "-5", "1.5", "99999999999", "0"); // capacity: four invalid, then 0 (valid)
        String output = app.run(app.stadiums::addStadium);

        check(app.stadiums.getStadiums().size() == 1, "stadium was added after retries");
        check(count(output, "cannot be empty") == 4, "blank name, spaces-only name, city, and country are rejected");
        check(count(output, "0 or greater") == 4, "non-numeric, negative, decimal, and overflowing capacities are rejected");
        Stadium stadium = app.stadiums.getStadiums().get(0);
        check(stadium.getCapacity() == 0, "capacity 0 is accepted");
        check(stadium.getHomeClub().isEmpty(), "home club may be left blank");
        check(stadium.getName().equals("Camp Nou"), "name is stored trimmed");
    }

    private static void testDuplicateStadiums() {
        App app = new App(newDataDir());
        app.stadiums.loadStadiums(List.of(stadium(1, "Camp Nou", "Barcelona", "Spain", "FC Barcelona", 99000),
                stadium(2, "Bernabeu", "Madrid", "Spain", "", 81000)));

        app.input.say(" camp nou ", " BARCELONA");
        String output = app.run(app.stadiums::addStadium);
        check(app.stadiums.getStadiums().size() == 2, "same name and city (different case/spacing) is rejected");
        check(output.contains("already exists"), "user is told why");

        app.input.say("Camp Nou", "Madrid", "Spain", "", "1000");
        output = app.run(app.stadiums::addStadium);
        check(app.stadiums.getStadiums().size() == 3, "same name in a different city is allowed");
        check(output.contains("Added Camp Nou (ID 3)."), "confirmation message names the stadium with correct spacing");

        app.input.say("2", "camp nou", "BARCELONA"); // would make stadium 2 a duplicate of stadium 1
        output = app.run(app.stadiums::editStadium);
        check(output.contains("already exists"), "editing into a duplicate is rejected");
        check(app.stadiums.findById(2).getName().equals("Bernabeu") && app.stadiums.findById(2).getCity().equals("Madrid"),
                "rejected edit changes nothing");
    }

    private static void testEditStadiums() throws IOException {
        Path dir = newDataDir();
        App app = seededApp(dir);

        app.input.say("1", "", "", "", "", "");
        app.run(app.stadiums::editStadium);
        check(sameStadium(app.stadiums.findById(1), stadium(1, "Camp Nou", "Barcelona", "Spain", "FC Barcelona", 99354)),
                "pressing Enter everywhere changes nothing");

        app.input.say("1", "Camp Nou Reformed", "", "", "-", "12345");
        String editOutput = app.run(app.stadiums::editStadium);
        check(editOutput.contains("Updated Camp Nou Reformed."), "confirmation message names the stadium with correct spacing");
        Stadium edited = app.stadiums.findById(1);
        check(edited.getName().equals("Camp Nou Reformed") && edited.getCapacity() == 12345, "name and capacity are changed");
        check(edited.getHomeClub().isEmpty(), "'-' clears the home club");
        check(edited.getCity().equals("Barcelona") && edited.getCountry().equals("Spain"), "untouched fields stay the same");

        List<Stadium> reloaded = new FileManager(dir).loadStadiums();
        check(sameStadium(reloaded.get(0), edited), "edit was saved to disk");

        app.input.say("1", "", "", "", "", "x", "-1", "5000");
        String output = app.run(app.stadiums::editStadium);
        check(count(output, "0 or greater") == 2, "invalid capacity is rejected during edit");
        check(app.stadiums.findById(1).getCapacity() == 5000, "valid capacity is accepted after retries");

        app.input.say("99", "0");
        output = app.run(app.stadiums::editStadium);
        check(output.contains("No stadium has ID 99"), "unknown stadium ID is rejected");
        check(app.stadiums.findById(1).getCapacity() == 5000, "cancelled edit changes nothing");
    }

    private static void testRemoveStadiums() {
        Path dir = newDataDir();
        App app = seededApp(dir);

        app.input.say("1");
        String output = app.run(app.stadiums::removeStadium);
        check(output.contains("Cannot remove"), "stadium with visits cannot be removed");
        check(app.stadiums.findById(1) != null, "blocked stadium is still there");

        app.input.say("3", "maybe", "n");
        output = app.run(app.stadiums::removeStadium);
        check(app.stadiums.findById(3) != null, "answering no keeps the stadium");
        check(output.contains("Please answer y or n"), "unclear yes/no answer is re-asked");

        app.input.say("3", "y");
        output = app.run(app.stadiums::removeStadium);
        check(output.contains("Removed Wembley Stadium."), "removal message names the stadium with correct spacing");
        check(app.stadiums.findById(3) == null, "stadium without visits is removed after confirming");
        check(new FileManager(dir).loadStadiums().size() == 2, "removal was saved to disk");

        app.input.say("0");
        app.run(app.stadiums::removeStadium);
        check(app.stadiums.getStadiums().size() == 2, "cancelling removes nothing");
    }

    // ===============================================================
    // Visit tests
    // ===============================================================

    private static void testVisitValidation() {
        App empty = new App(newDataDir());
        String output = empty.run(empty.visits::recordVisit);
        check(output.contains("No stadiums recorded yet"), "cannot record a visit when no stadiums exist");
        check(empty.visits.getVisits().isEmpty(), "no visit created without a stadium");

        App app = new App(newDataDir());
        app.stadiums.loadStadiums(List.of(stadium(1, "Camp Nou", "Barcelona", "Spain", "", 99000),
                stadium(2, "Allianz Arena", "Munich", "Germany", "", 75000)));

        app.input.say("0");
        app.run(app.visits::recordVisit);
        check(app.visits.getVisits().isEmpty(), "cancelling at the stadium choice records nothing");

        app.input.say("abc", "99", "1",                                              // stadium: bad, nonexistent, valid
                "2026-02-30", "2026-13-01", "14/03/2026", "", "2026-1-5", "2026-03-14", // date: five bad, one good
                "Barca", "barca", "BARCA", "Sevilla",                                 // home, then away equal twice
                "", "La Liga",                                                        // competition: blank, valid
                "two-one", "2", "2-", "2:1",                                          // score: three bad, one good
                "0", "11", "-1", "abc", "", "9",                                      // atmosphere: five bad, one good
                "10", "1", "");                                                       // stadium rating, overall, notes
        output = app.run(app.visits::recordVisit);

        check(app.visits.getVisits().size() == 1, "visit was recorded after retries");
        check(output.contains("No stadium has ID 99"), "nonexistent stadium is rejected");
        check(count(output, "valid date") == 5, "impossible and malformed dates are rejected");
        check(count(output, "must be different") == 2, "same team (any case) on both sides is rejected");
        check(count(output, "two numbers") == 3, "invalid scores are rejected");
        check(count(output, "from 1 to 10") == 5, "ratings outside 1-10 and non-numbers are rejected");
        Visit visit = app.visits.getVisits().get(0);
        check(visit.getStadiumId() == 1, "visit is linked to the chosen stadium");
        check(visit.getMatchDate().equals(LocalDate.of(2026, 3, 14)), "date stored correctly");
        check(visit.getScore().equals("2-1"), "score 2:1 is stored as 2-1");
        check(visit.getAtmosphereRating() == 9 && visit.getStadiumRating() == 10 && visit.getOverallRating() == 1,
                "boundary ratings 1 and 10 are accepted");
        check(visit.getNotes().isEmpty(), "notes are optional");

        app.input.say("2", "2026-04-01", "Real", "Betis", "Cup", "2 - 1", "5", "6", "7", "He said \"hi\", twice");
        app.run(app.visits::recordVisit);
        check(app.visits.getVisits().get(1).getScore().equals("2-1"), "score '2 - 1' is normalized to 2-1");
        check(app.visits.getVisits().get(1).getNotes().equals("He said \"hi\", twice"), "notes keep commas and quotes");
    }

    private static void testUniqueIds() {
        App app = new App(newDataDir());
        app.stadiums.loadStadiums(List.of(stadium(1, "A", "B", "C", "", 1)));
        for (int i = 0; i < 3; i++) {
            app.input.say("1", "2026-01-0" + (i + 1), "H" + i, "A" + i, "Cup", "1-0", "5", "5", "5", "");
            app.run(app.visits::recordVisit);
        }
        Set<Integer> ids = new HashSet<>();
        for (Visit visit : app.visits.getVisits()) {
            ids.add(visit.getVisitId());
        }
        check(ids.size() == 3, "visit IDs are unique");

        app.visits.loadVisits(List.of(visit(7, 1, "2026-01-01", "H", "A", "Cup", "1-0", 5, 5, 5, "")));
        app.input.say("1", "2026-05-05", "A", "B", "C", "1-0", "5", "5", "5", "");
        app.run(app.visits::recordVisit);
        check(app.visits.getVisits().get(1).getVisitId() == 8, "new visit ID continues after the highest loaded ID");

        app.stadiums.loadStadiums(List.of(stadium(4, "A", "B", "C", "", 1), stadium(9, "D", "E", "F", "", 1)));
        app.input.say("New Ground", "Town", "Land", "", "10");
        app.run(app.stadiums::addStadium);
        check(app.stadiums.getStadiums().get(2).getStadiumId() == 10, "new stadium ID continues after the highest loaded ID");
    }

    private static void testEditVisits() {
        Path dir = newDataDir();
        App app = seededApp(dir);
        Visit original = visit(1, 1, "2026-03-14", "Barcelona", "Sevilla", "La Liga", "2-1", 9, 8, 10, "Great night");

        app.input.say("1", "n", "", "", "", "", "", "", "", "", "");
        app.run(app.visits::editVisit);
        check(sameVisit(app.visits.getVisits().get(0), original), "pressing Enter everywhere changes nothing");

        app.input.say("1", "y", "99", "2",             // change stadium: unknown ID, then valid
                "bad", "2026-04-01",                   // date
                "Real", "Real", "Betis",               // home; away same as home; away fixed
                "Cup",                                 // competition
                "x", "3:3",                            // score
                "0", "7",                              // atmosphere
                "8",                                   // stadium rating
                "11", "9",                             // overall
                "-");                                  // clear notes
        String output = app.run(app.visits::editVisit);
        Visit edited = app.visits.getVisits().get(0);
        check(output.contains("No stadium has ID 99"), "unknown stadium is rejected when moving a visit");
        check(edited.getStadiumId() == 2, "visit moved to the other stadium");
        check(edited.getMatchDate().equals(LocalDate.of(2026, 4, 1)), "date changed");
        check(edited.getHomeTeam().equals("Real") && edited.getAwayTeam().equals("Betis"), "teams changed");
        check(edited.getCompetition().equals("Cup") && edited.getScore().equals("3-3"), "competition and score changed");
        check(edited.getAtmosphereRating() == 7 && edited.getStadiumRating() == 8 && edited.getOverallRating() == 9,
                "ratings changed");
        check(edited.getNotes().isEmpty(), "'-' clears the notes");
        check(sameVisit(new FileManager(dir).loadVisits(Set.of(1, 2, 3)).get(0), edited), "edit was saved to disk");

        app.input.say("0");
        app.run(app.visits::editVisit);
        app.input.say("99", "0");
        output = app.run(app.visits::editVisit);
        check(output.contains("No visit has ID 99"), "unknown visit ID is rejected");
        check(sameVisit(app.visits.getVisits().get(0), edited), "cancelled edits change nothing");
    }

    private static void testRemoveVisits() {
        Path dir = newDataDir();
        App app = seededApp(dir);

        app.input.say("99", "1", "n");
        String output = app.run(app.visits::removeVisit);
        check(output.contains("No visit has ID 99"), "unknown visit ID is rejected");
        check(app.visits.getVisits().size() == 2, "answering no keeps the visit");

        app.input.say("1", "y");
        app.run(app.visits::removeVisit);
        check(app.visits.getVisits().size() == 1 && app.visits.getVisits().get(0).getVisitId() == 2, "visit removed");
        check(new FileManager(dir).loadVisits(Set.of(1, 2, 3)).size() == 1, "removal was saved to disk");

        app.input.say("1", "y");
        output = app.run(app.stadiums::removeStadium);
        check(app.stadiums.findById(1) == null, "a stadium becomes removable once its visits are gone");

        app.input.say("0");
        app.run(app.visits::removeVisit);
        check(app.visits.getVisits().size() == 1, "cancelling removes nothing");
    }

    private static void testSearchFilterSort() {
        App app = statsApp(newDataDir());

        app.input.say("sevilla");
        String output = app.run(app.visits::searchVisits);
        check(output.contains("1 match(es)") && output.contains("Barcelona vs Sevilla"), "search finds a team");

        app.input.say("LONDON");
        output = app.run(app.visits::searchVisits);
        check(output.contains("2 match(es)"), "search matches stadium city, ignoring case");

        app.input.say("allianz");
        output = app.run(app.visits::searchVisits);
        check(output.contains("1 match(es)") && output.contains("Bayern Munich"), "search matches stadium name");

        app.input.say("zzz");
        output = app.run(app.visits::searchVisits);
        check(output.contains("No visits match"), "search with no results says so");

        app.input.say("spain");
        output = app.run(app.visits::filterByCountry);
        check(output.contains("2 match(es)"), "country filter ignores case");
        app.input.say("France");
        output = app.run(app.visits::filterByCountry);
        check(output.contains("No visits found in France"), "country filter with no results says so");

        app.input.say("la liga");
        output = app.run(app.visits::filterByCompetition);
        check(output.contains("2 match(es)"), "competition filter ignores case");
        app.input.say("cup");
        output = app.run(app.visits::filterByCompetition);
        check(output.contains("No visits found for cup"), "competition filter with no results says so");

        app.input.say("1");
        output = app.run(app.visits::sortVisitsByDate);
        check(visitOrder(output).equals("4,2,1,5,3"), "sorted oldest first (same-day visits keep recorded order): " + visitOrder(output));
        app.input.say("2");
        output = app.run(app.visits::sortVisitsByDate);
        check(visitOrder(output).equals("3,1,5,2,4"), "sorted newest first: " + visitOrder(output));

        App none = new App(newDataDir());
        for (Runnable action : List.<Runnable>of(none.visits::displayAllVisits, none.visits::searchVisits,
                none.visits::filterByCountry, none.visits::filterByCompetition, none.visits::sortVisitsByDate,
                none.visits::editVisit, none.visits::removeVisit)) {
            check(none.run(action).contains("No visits recorded yet"), "empty visit list is handled");
        }
    }

    // ===============================================================
    // File tests
    // ===============================================================

    private static void testRoundTrip() throws IOException {
        Path dir = newDataDir();
        List<Stadium> stadiums = List.of(
                stadium(1, "Estadio Bernabéu, \"The Bernabéu\"", "Madrid", "Spain", "Real Madrid", 81044),
                stadium(2, "Plain Park", "Leeds", "England", "", 0),
                stadium(3, "İnönü, München", "Çukurova", "Türkiye", "\"Club\", FC", 42590));
        List<Visit> visits = List.of(
                visit(1, 1, "2026-03-14", "Real, Madrid", "Sevilla \"FC\"", "La Liga, Spain", "2-1", 9, 8, 10,
                        "Great night, loved the \"tifo\" éü"),
                visit(2, 2, "2026-04-01", "A", "B", "C", "0-0", 1, 1, 1, ""));

        FileManager writer = new FileManager(dir);
        check(writer.saveStadiums(stadiums), "stadiums saved");
        check(writer.saveVisits(visits), "visits saved");

        FileManager reader = new FileManager(dir);
        List<Stadium> loadedStadiums = reader.loadStadiums();
        List<Visit> loadedVisits = reader.loadVisits(Set.of(1, 2, 3));
        check(loadedStadiums.size() == 3 && loadedVisits.size() == 2, "all records come back");
        for (int i = 0; i < stadiums.size(); i++) {
            check(sameStadium(stadiums.get(i), loadedStadiums.get(i)), "stadium " + (i + 1) + " identical after reload");
        }
        for (int i = 0; i < visits.size(); i++) {
            check(sameVisit(visits.get(i), loadedVisits.get(i)), "visit " + (i + 1) + " identical after reload");
        }

        byte[] bytes = Files.readAllBytes(dir.resolve("stadiums.csv"));
        boolean utf8 = false;
        for (int i = 0; i + 1 < bytes.length; i++) {
            if ((bytes[i] & 0xFF) == 0xC3 && (bytes[i + 1] & 0xFF) == 0xA9) { // UTF-8 for the letter e-acute
                utf8 = true;
            }
        }
        check(utf8, "files are written as UTF-8");
        check(Files.readString(dir.resolve("stadiums.csv")).startsWith("stadiumId,name,city,country,homeClub,capacity"),
                "file starts with a header row");
        check(!Files.exists(dir.resolve("stadiums.csv.tmp")), "no temporary file left behind");
    }

    private static void testMissingAndEmptyFiles() throws IOException {
        Path missing = tempRoot.resolve("never-created");
        FileManager manager = new FileManager(missing);
        String output = capture(() -> {
            check(manager.loadStadiums().isEmpty(), "missing stadiums file gives an empty list");
            check(manager.loadVisits(Set.of()).isEmpty(), "missing visits file gives an empty list");
        });
        check(!output.contains("Warning"), "missing files are not an error");
        capture(manager::createFilesIfMissing);
        check(Files.readString(missing.resolve("visits.csv")).startsWith("visitId,stadiumId,matchDate"),
                "missing files are created with headers");

        Path empty = newDataDir();
        Files.write(empty.resolve("stadiums.csv"), new byte[0]);
        Files.write(empty.resolve("visits.csv"), new byte[0]);
        FileManager emptyManager = new FileManager(empty);
        output = capture(() -> {
            check(emptyManager.loadStadiums().isEmpty(), "0-byte stadiums file gives an empty list");
            check(emptyManager.loadVisits(Set.of(1)).isEmpty(), "0-byte visits file gives an empty list");
        });
        check(!output.contains("Warning"), "0-byte files are not an error");

        Path headerOnly = newDataDir();
        new FileManager(headerOnly).createFilesIfMissing();
        FileManager headerManager = new FileManager(headerOnly);
        check(headerManager.loadStadiums().isEmpty() && headerManager.loadVisits(Set.of()).isEmpty(),
                "header-only files give empty lists");
    }

    private static void testUnusualButValidFiles() throws IOException {
        Path dir = newDataDir();
        Files.writeString(dir.resolve("stadiums.csv"),
                "﻿stadiumId,name,city,country,homeClub,capacity\r\n\r\n1,\"Wembley\",\"London\",\"England\",\"\",90000\r\n\r\n");
        FileManager manager = new FileManager(dir);
        String output = capture(() -> check(manager.loadStadiums().size() == 1, "BOM, CRLF, blank lines, and quoted fields load"));
        check(!output.contains("Warning"), "Excel-style file produces no warnings");

        Path leadingBlank = newDataDir();
        Files.writeString(leadingBlank.resolve("stadiums.csv"),
                "\nstadiumId,name,city,country,homeClub,capacity\n1,Wembley,London,England,,90000\n");
        FileManager blankManager = new FileManager(leadingBlank);
        output = capture(() -> check(blankManager.loadStadiums().size() == 1, "header after a blank line is still the header"));
        check(!output.contains("Warning"), "header after a blank line produces no warning");

        Path noHeader = newDataDir();
        Files.writeString(noHeader.resolve("stadiums.csv"), "1,Wembley,London,England,,90000\n");
        FileManager noHeaderManager = new FileManager(noHeader);
        capture(() -> check(noHeaderManager.loadStadiums().size() == 1, "a file without a header row still loads"));
    }

    private static void testCorruptRows() throws IOException {
        Path dir = newDataDir();
        String stadiumsText = String.join("\n",
                "stadiumId,name,city,country,homeClub,capacity",
                "1,Good Ground,Leeds,England,,5000",
                "two,Bad Id,Leeds,England,,5000",
                "3,Negative Capacity,Leeds,England,,-5",
                "4,Too,Few",
                "5,\"Unclosed,Leeds,England,,5000",
                "1,Duplicate Id,Leeds,England,,5000",
                "6,,Leeds,England,,5000",
                "7,Second Good,York,England,York City,8000") + "\n";
        String visitsText = String.join("\n",
                "visitId,stadiumId,matchDate,homeTeam,awayTeam,competition,score,atmosphereRating,stadiumRating,overallRating,notes",
                "1,1,2026-01-10,A,B,League,1-0,5,5,5,fine",
                "2,99,2026-01-11,A,B,League,1-0,5,5,5,orphan stadium",
                "3,1,2026-02-30,A,B,League,1-0,5,5,5,bad date",
                "4,1,2026-01-12,A,B,League,1-0,11,5,5,rating too high",
                "5,7,2026-01-13,C,D,Cup,2-2,7,7,7,\"ok, with comma\"",
                "1,7,2026-01-14,E,F,Cup,0-0,5,5,5,duplicate visit id") + "\n";
        Files.writeString(dir.resolve("stadiums.csv"), stadiumsText);
        Files.writeString(dir.resolve("visits.csv"), visitsText);

        FileManager manager = new FileManager(dir);
        List<Stadium> loadedStadiums = new ArrayList<>();
        List<Visit> loadedVisits = new ArrayList<>();
        String output = capture(() -> {
            loadedStadiums.addAll(manager.loadStadiums());
            loadedVisits.addAll(manager.loadVisits(Set.of(1, 7)));
        });

        check(loadedStadiums.size() == 2, "only the 2 valid stadium rows load");
        check(loadedVisits.size() == 2, "only the 2 valid visit rows load (orphan, bad date, bad rating, duplicate skipped)");
        check(count(output, "Warning: skipped line") == 6 + 4, "each bad row gets one warning (6 stadium rows + 4 visit rows)");
        check(output.contains("does not exist"), "orphan visit is explained");
        check(output.contains("duplicate"), "duplicate IDs are explained");
        check(Files.readString(dir.resolve("stadiums.csv.bak")).equals(stadiumsText), "stadiums original is backed up unchanged");
        check(Files.readString(dir.resolve("visits.csv.bak")).equals(visitsText), "visits original is backed up unchanged");

        Path clean = newDataDir();
        FileManager cleanManager = new FileManager(clean);
        cleanManager.saveStadiums(List.of(stadium(1, "A", "B", "C", "", 1)));
        capture(() -> cleanManager.loadStadiums());
        check(!Files.exists(clean.resolve("stadiums.csv.bak")), "no backup is made when every row is valid");
    }

    private static void testUnwritableDataFolder() throws IOException {
        Path notAFolder = tempRoot.resolve("a-file-not-a-folder");
        Files.writeString(notAFolder, "hello");
        FileManager manager = new FileManager(notAFolder);
        String output = capture(manager::createFilesIfMissing);
        check(output.contains("Warning"), "creating files in an unusable location warns instead of crashing");
        boolean[] saved = new boolean[1];
        output = capture(() -> saved[0] = manager.saveStadiums(List.of(stadium(1, "A", "B", "C", "", 1))));
        check(!saved[0] && output.contains("Warning"), "a failed save reports false and warns");
        capture(() -> check(manager.loadStadiums().isEmpty(), "loading from an unusable location gives an empty list"));
    }

    private static void testAutosaveAndReload() throws IOException {
        Path dir = newDataDir();
        App first = new App(dir);
        first.input.say("Wembley", "London", "England", "", "90000");
        first.run(first.stadiums::addStadium);
        check(Files.readString(dir.resolve("stadiums.csv")).contains("Wembley"), "adding a stadium saves immediately");

        App second = new App(dir);
        check(second.stadiums.getStadiums().size() == 1, "restart loads the saved stadium");
        second.input.say("Emirates", "London", "England", "Arsenal", "60000");
        second.run(second.stadiums::addStadium);
        check(second.stadiums.getStadiums().get(1).getStadiumId() == 2, "IDs continue after a restart");

        second.input.say("1", "2026-03-14", "A", "B", "Cup", "1-0", "5", "6", "7", "note");
        second.run(second.visits::recordVisit);
        check(Files.readString(dir.resolve("visits.csv")).contains("2026-03-14"), "recording a visit saves immediately");

        App third = new App(dir);
        check(third.stadiums.getStadiums().size() == 2 && third.visits.getVisits().size() == 1,
                "restart loads stadiums and visits");
        check(third.visits.getVisits().get(0).getNotes().equals("note"), "visit details survive a restart");
    }

    // ===============================================================
    // Statistics tests
    // ===============================================================

    private static void testStatistics() {
        App app = statsApp(newDataDir());
        StatisticsManager stats = app.stats;

        check(stats.getTotalStadiumsVisited() == 4, "4 stadiums visited");
        check(stats.getTotalMatches() == 5, "5 matches attended");
        check(near(stats.getAverageAtmosphereRating(), 8.0), "average atmosphere is 8.0");
        check(near(stats.getAverageStadiumRating(), 8.4), "average stadium rating is 8.4");
        check(near(stats.getAverageOverallRating(), 8.6), "average overall rating is 8.6");

        List<StatisticsManager.StadiumRanking> rankings = stats.getStadiumRankings();
        List<String> names = new ArrayList<>();
        for (StatisticsManager.StadiumRanking ranking : rankings) {
            names.add(ranking.stadium().getName());
        }
        check(names.equals(List.of("Camp Nou", "Allianz Arena", "Emirates Stadium", "Wembley Stadium")),
                "ranking order (ties broken by name): " + names);
        check(rankings.get(0).visitCount() == 2 && near(rankings.get(0).averageOverall(), 10.0), "Camp Nou: 2 visits, 10.0");
        check(near(rankings.get(0).averageAtmosphere(), 9.5), "Camp Nou average atmosphere is 9.5");

        String output = app.run(stats::displayOverview);
        check(output.contains("17 (" + String.format("%.1f", 3.4) + " per match)"), "goals: 17 total, 3.4 per match");
        check(output.contains("2 / 3 / 0"), "results: 2 home wins, 3 draws, 0 away wins");
        check(output.contains("Barcelona vs Real Madrid at Camp Nou"), "best visit is the 10/10 with the better atmosphere");
        check(output.contains("Camp Nou (2 visits)"), "most visited stadium");
        check(output.contains("Barcelona (2 match(es))"), "most seen team");
        check(output.contains("Camp Nou (" + String.format("%,d", 99354) + ")"), "largest stadium visited");

        // Same average, different visit counts: more visits ranks higher.
        App ties = new App(newDataDir());
        ties.stadiums.loadStadiums(List.of(stadium(1, "Echo", "C", "X", "", 1), stadium(2, "Alpha", "C", "X", "", 1)));
        ties.visits.loadVisits(List.of(
                visit(1, 1, "2026-01-01", "H1", "A1", "C", "1-0", 8, 8, 8, ""),
                visit(2, 2, "2026-01-02", "H2", "A2", "C", "1-0", 8, 8, 8, ""),
                visit(3, 1, "2026-01-03", "H3", "A3", "C", "1-0", 8, 8, 8, "")));
        List<StatisticsManager.StadiumRanking> tied = ties.stats.getStadiumRankings();
        check(tied.get(0).stadium().getName().equals("Echo"), "with equal averages, the stadium with more visits ranks first");

        // Scores that aren't two numbers are ignored by goal statistics instead of causing an error.
        App odd = new App(newDataDir());
        odd.stadiums.loadStadiums(List.of(stadium(1, "A", "B", "C", "", 1)));
        odd.visits.loadVisits(List.of(
                visit(1, 1, "2026-01-01", "H1", "A1", "C", "abc", 8, 8, 8, ""),
                visit(2, 1, "2026-01-02", "H2", "A2", "C", "2-1", 8, 8, 8, "")));
        output = odd.run(odd.stats::displayOverview);
        check(output.contains("3 (" + String.format("%.1f", 3.0) + " per match)"), "unparseable scores are left out of goal statistics");
    }

    private static void testStatisticsEmpty() {
        App app = new App(newDataDir());
        check(app.stats.getTotalMatches() == 0 && app.stats.getTotalStadiumsVisited() == 0, "zero totals with no data");
        check(app.stats.getAverageOverallRating() == 0, "average is 0 (not an error) with no visits");
        check(app.stats.getStadiumRankings().isEmpty(), "no rankings with no visits");
        check(app.run(app.stats::displayOverview).contains("No visits recorded yet"), "overview explains there is no data");
        check(app.run(app.stats::displayStadiumRankings).contains("No visits recorded yet"), "rankings explain there is no data");

        app.stadiums.loadStadiums(List.of(stadium(1, "Solo", "B", "C", "", 1)));
        check(app.stats.getTotalStadiumsVisited() == 0, "a stadium with no visits does not count as visited");
    }

    // ===============================================================
    // Achievement tests
    // ===============================================================

    private static AchievementManager.Achievement achievement(AchievementManager manager, String name) {
        for (AchievementManager.Achievement achievement : manager.getAchievements()) {
            if (achievement.name().equals(name)) {
                return achievement;
            }
        }
        throw new IllegalStateException("no achievement called " + name);
    }

    private static void testAchievements() {
        // statsApp: 5 visits, 4 stadiums, 3 countries, 4 competitions, a 3-3 draw, a 10/10 rating, Camp Nou twice.
        App app = statsApp(newDataDir());
        AchievementManager manager = app.achievements;

        check(achievement(manager, "First Whistle").isEarned(), "First Whistle is earned with a visit");
        check(!achievement(manager, "Season Ticket").isEarned(), "Season Ticket needs 10 matches, only 5 recorded");
        check(achievement(manager, "Season Ticket").progress() == 5, "Season Ticket progress is 5");
        check(!achievement(manager, "Ground Collector").isEarned(), "Ground Collector needs 5 stadiums, only 4 visited");
        check(achievement(manager, "Ground Collector").progress() == 4, "Ground Collector progress is 4");
        check(achievement(manager, "Passport Stamp").isEarned(), "Passport Stamp is earned with 3 countries");
        check(achievement(manager, "Cup Hunter").isEarned(), "Cup Hunter is earned with 4 competitions");
        check(achievement(manager, "Welcome Back").isEarned(), "Welcome Back is earned (Camp Nou twice)");
        check(achievement(manager, "Goal Fest").isEarned(), "Goal Fest is earned by the 3-3 draw");
        check(achievement(manager, "Perfect Ten").isEarned(), "Perfect Ten is earned by a 10/10 visit");

        String output = app.run(manager::displayAchievements);
        check(output.contains("[x] First Whistle"), "earned achievements are ticked");
        check(output.contains("[ ] Ground Collector") && output.contains("(4/5)"), "locked achievements show progress");
        check(output.contains("6 of 9 achievements earned."), "summary counts earned achievements: " + output);

        // Removing the only visit to a stadium takes the achievement away again, because nothing is stored.
        app.visits.loadVisits(List.of(visit(1, 1, "2026-03-14", "Barcelona", "Sevilla", "La Liga", "0-0", 8, 8, 8, "")));
        check(!achievement(manager, "Welcome Back").isEarned(), "Welcome Back is lost when only one visit is left");
        check(!achievement(manager, "Goal Fest").isEarned(), "Goal Fest is lost without a high-scoring match");

        // Scores that aren't two numbers are ignored instead of causing an error.
        app.visits.loadVisits(List.of(visit(1, 1, "2026-03-14", "A", "B", "La Liga", "abc", 8, 8, 8, "")));
        check(achievement(manager, "Goal Fest").progress() == 0, "an unreadable score counts as no goals");

        // Same country and competition typed in different cases count once.
        App cases = new App(newDataDir());
        cases.stadiums.loadStadiums(List.of(stadium(1, "A", "X", "England", "", 1), stadium(2, "B", "Y", "england", "", 1)));
        cases.visits.loadVisits(List.of(
                visit(1, 1, "2026-01-01", "H1", "A1", "FA Cup", "1-0", 8, 8, 8, ""),
                visit(2, 2, "2026-01-02", "H2", "A2", "fa cup", "1-0", 8, 8, 8, "")));
        check(achievement(cases.achievements, "Passport Stamp").progress() == 1, "country names are compared ignoring case");
        check(achievement(cases.achievements, "Cup Hunter").progress() == 1, "competition names are compared ignoring case");
    }

    private static void testAchievementsEmpty() {
        App app = new App(newDataDir());
        for (AchievementManager.Achievement achievement : app.achievements.getAchievements()) {
            check(!achievement.isEarned() && achievement.progress() == 0, achievement.name() + " is locked with no visits");
        }
        String output = app.run(app.achievements::displayAchievements);
        check(output.contains("0 of 9 achievements earned."), "summary says none are earned");
    }

    // ===============================================================
    // Whole-program tests (runs the real Main in a separate process)
    // ===============================================================

    private static void testProgramBadInput() throws Exception {
        Path workDir = Files.createTempDirectory(tempRoot, "run");
        String longLine = "x".repeat(5000);
        String input = String.join("\n", "", "abc", "   ", "-1", "99999999999999999999", "1.5", "éü", longLine,
                "\t", "1", "x", "99", "", "0", "2", "9", "", "0", "3", "7", "0", "0") + "\n";
        Result result = runMain(workDir, input);
        check(result.exitCode == 0, "exit code is 0 after bad input");
        check(result.output.contains("Goodbye!"), "program exits cleanly");
        check(!result.output.contains("Exception") && !result.output.contains("\tat "), "no stack trace is ever shown");
        check(count(result.output, "Please enter a whole number") >= 8, "bad menu input is rejected with a message");
    }

    private static void testProgramEndOfInput() throws Exception {
        Path workDir = Files.createTempDirectory(tempRoot, "run");
        Result result = runMain(workDir, "1\n1\nCamp");  // input ends in the middle of adding a stadium
        check(result.exitCode == 0, "exit code is 0 when input ends");
        check(result.output.contains("Input closed"), "program says input closed");
        check(!result.output.contains("Exception"), "no stack trace when input ends");

        Result empty = runMain(Files.createTempDirectory(tempRoot, "run"), "");
        check(empty.exitCode == 0 && !empty.output.contains("Exception"), "completely empty input is handled");
        check(Files.exists(workDirData(workDir).resolve("stadiums.csv")), "data files are created on first run");
    }

    private static void testProgramRestart() throws Exception {
        Path workDir = Files.createTempDirectory(tempRoot, "run");
        String firstRun = String.join("\n",
                "1", "1", "Wembley", "London", "England", "", "90000", "0",
                "2", "1", "1", "2026-03-14", "Arsenal", "Chelsea", "Premier League", "1-0", "7", "8", "9", "nice, \"quoted\"", "0",
                "0") + "\n";
        Result first = runMain(workDir, firstRun);
        check(first.output.contains("Added Wembley") && first.output.contains("Recorded visit 1"), "first run records data");

        String secondRun = String.join("\n", "3", "1", "2", "0", "2", "2", "0", "0") + "\n";
        Result second = runMain(workDir, secondRun);
        check(second.output.contains("Loaded 1 stadium(s) and 1 visit(s)."), "second run loads the saved data");
        check(second.output.contains("Arsenal vs Chelsea"), "visit is shown after restart");
        check(second.output.contains("Notes: nice, \"quoted\""), "notes with commas and quotes survive a restart");
        check(second.output.contains("Wembley"), "stadium rankings show the saved stadium");
        check(second.exitCode == 0, "second run exits cleanly");
    }

    // ===============================================================
    // Test helpers
    // ===============================================================

    /** The managers wired together like Main does, but reading from a script and saving to a temp folder. */
    private static class App {
        final ScriptedInput input = new ScriptedInput();
        final FileManager files;
        final StadiumManager stadiums = new StadiumManager(input);
        final VisitManager visits = new VisitManager(input, stadiums);
        final StatisticsManager stats = new StatisticsManager(stadiums, visits);
        final AchievementManager achievements = new AchievementManager(stadiums, visits);

        App(Path dataDir) {
            files = new FileManager(dataDir);
            files.createFilesIfMissing();
            stadiums.setStadiumHasVisits(visits::hasVisitsForStadium);
            stadiums.loadStadiums(files.loadStadiums());
            Set<Integer> stadiumIds = new HashSet<>();
            for (Stadium stadium : stadiums.getStadiums()) {
                stadiumIds.add(stadium.getStadiumId());
            }
            visits.loadVisits(files.loadVisits(stadiumIds));
            stadiums.setOnChange(() -> files.saveStadiums(stadiums.getStadiums()));
            visits.setOnChange(() -> files.saveVisits(visits.getVisits()));
        }

        /** Runs an action with the scripted input, returns what it printed, and checks all input was used. */
        String run(Runnable action) {
            String output = capture(action);
            check(input.remaining() == 0, "every scripted input line was used (" + input.remaining() + " left over)");
            input.clear();
            return output;
        }
    }

    /** Stands in for the keyboard: hands out prepared lines and fails if the program asks for more. */
    private static class ScriptedInput extends InputHelper {
        private final Deque<String> lines = new ArrayDeque<>();

        ScriptedInput() {
            super(new Scanner(""));
        }

        void say(String... newLines) {
            lines.addAll(Arrays.asList(newLines));
        }

        int remaining() {
            return lines.size();
        }

        void clear() {
            lines.clear();
        }

        @Override
        public String readOptional(String prompt) {
            System.out.print(prompt);
            if (lines.isEmpty()) {
                throw new IllegalStateException("the program asked for more input than the test supplied, at: " + prompt);
            }
            return lines.removeFirst().trim();
        }
    }

    /** Stadiums 1-4 and five visits with hand-calculated statistics (see testStatistics). */
    private static App statsApp(Path dir) {
        App app = new App(dir);
        app.stadiums.loadStadiums(List.of(
                stadium(1, "Camp Nou", "Barcelona", "Spain", "FC Barcelona", 99354),
                stadium(2, "Allianz Arena", "Munich", "Germany", "Bayern Munich", 75000),
                stadium(3, "Wembley Stadium", "London", "England", "", 90000),
                stadium(4, "Emirates Stadium", "London", "England", "Arsenal", 60704)));
        app.visits.loadVisits(List.of(
                visit(1, 1, "2026-03-14", "Barcelona", "Sevilla", "La Liga", "2-1", 9, 8, 10, "Great night, loved the \"tifo\""),
                visit(2, 2, "2026-01-20", "Bayern Munich", "Dortmund", "Bundesliga", "4-0", 7, 9, 8, ""),
                visit(3, 3, "2026-06-01", "England", "Spain", "Friendly", "1-1", 6, 8, 7, ""),
                visit(4, 4, "2025-12-26", "Arsenal", "Chelsea", "Premier League", "1-1", 8, 9, 8, ""),
                visit(5, 1, "2026-03-14", "Barcelona", "Real Madrid", "La Liga", "3-3", 10, 8, 10, "")));
        return app;
    }

    /** Three stadiums (the third has no visits) and two visits, saved to disk. */
    private static App seededApp(Path dir) {
        App app = new App(dir);
        app.stadiums.loadStadiums(List.of(
                stadium(1, "Camp Nou", "Barcelona", "Spain", "FC Barcelona", 99354),
                stadium(2, "Allianz Arena", "Munich", "Germany", "Bayern Munich", 75000),
                stadium(3, "Wembley Stadium", "London", "England", "", 90000)));
        app.visits.loadVisits(List.of(
                visit(1, 1, "2026-03-14", "Barcelona", "Sevilla", "La Liga", "2-1", 9, 8, 10, "Great night"),
                visit(2, 2, "2026-01-20", "Bayern Munich", "Dortmund", "Bundesliga", "4-0", 7, 9, 8, "")));
        app.files.saveStadiums(app.stadiums.getStadiums());
        app.files.saveVisits(app.visits.getVisits());
        return app;
    }

    private static Stadium stadium(int id, String name, String city, String country, String club, int capacity) {
        return new Stadium(id, name, city, country, club, capacity);
    }

    private static Visit visit(int id, int stadiumId, String date, String home, String away, String competition,
                               String score, int atmosphere, int appearance, int overall, String notes) {
        return new Visit(id, stadiumId, LocalDate.parse(date), home, away, competition, score,
                atmosphere, appearance, overall, notes);
    }

    private static boolean sameStadium(Stadium a, Stadium b) {
        return a.getStadiumId() == b.getStadiumId() && a.getName().equals(b.getName())
                && a.getCity().equals(b.getCity()) && a.getCountry().equals(b.getCountry())
                && a.getHomeClub().equals(b.getHomeClub()) && a.getCapacity() == b.getCapacity();
    }

    private static boolean sameVisit(Visit a, Visit b) {
        return a.getVisitId() == b.getVisitId() && a.getStadiumId() == b.getStadiumId()
                && a.getMatchDate().equals(b.getMatchDate()) && a.getHomeTeam().equals(b.getHomeTeam())
                && a.getAwayTeam().equals(b.getAwayTeam()) && a.getCompetition().equals(b.getCompetition())
                && a.getScore().equals(b.getScore()) && a.getAtmosphereRating() == b.getAtmosphereRating()
                && a.getStadiumRating() == b.getStadiumRating() && a.getOverallRating() == b.getOverallRating()
                && a.getNotes().equals(b.getNotes());
    }

    /** The visit IDs in the order a table prints them, for example "4,2,1,5,3". */
    private static String visitOrder(String output) {
        List<String> ids = new ArrayList<>();
        for (String line : output.split("\\R")) {
            if (line.matches("^\\d+ +\\d{4}-\\d{2}-\\d{2} .*")) {
                ids.add(line.substring(0, line.indexOf(' ')));
            }
        }
        return String.join(",", ids);
    }

    private static boolean near(double actual, double expected) {
        return Math.abs(actual - expected) < 0.0001;
    }

    private static int count(String text, String part) {
        int found = 0;
        int index = 0;
        while ((index = text.indexOf(part, index)) >= 0) {
            found++;
            index += part.length();
        }
        return found;
    }

    private static void check(boolean condition, String description) {
        if (condition) {
            passed++;
        } else {
            failed++;
            REAL_OUT.println("  FAIL [" + currentTest + "]: " + description);
        }
    }

    private static void runTest(String name, Test test) {
        currentTest = name;
        int failedBefore = failed;
        try {
            test.run();
        } catch (Throwable error) {
            failed++;
            REAL_OUT.println("  FAIL [" + name + "]: unexpected " + error);
        }
        REAL_OUT.println((failed == failedBefore ? "PASS  " : "FAIL  ") + name);
    }

    /** Runs an action and returns everything it printed (instead of showing it). */
    private static String capture(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        Throwable error = null;
        try {
            action.run();
        } catch (Throwable thrown) {
            error = thrown;
        } finally {
            System.setOut(original);
        }
        check(error == null, "no unexpected exception" + (error == null ? "" : ": " + error));
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private static Path newDataDir() {
        try {
            return Files.createTempDirectory(tempRoot, "data");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Path workDirData(Path workDir) {
        return workDir.resolve("data");
    }

    private record Result(String output, int exitCode) {
    }

    /** Starts the real program in workDir (so it uses workDir/data), feeds it the input, and collects its output. */
    private static Result runMain(Path workDir, String input) throws Exception {
        List<String> classPath = new ArrayList<>();
        for (String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
            classPath.add(Path.of(entry).toAbsolutePath().toString());
        }
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Process process = new ProcessBuilder(java, "-cp", String.join(File.pathSeparator, classPath), "Main")
                .directory(workDir.toFile())
                .redirectErrorStream(true)
                .start();
        try (OutputStream stdin = process.getOutputStream()) {
            stdin.write(input.getBytes(StandardCharsets.UTF_8));
        }
        byte[] output = process.getInputStream().readAllBytes();
        if (!process.waitFor(30, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            return new Result("TIMED OUT", -1);
        }
        return new Result(new String(output, StandardCharsets.UTF_8), process.exitValue());
    }

    private static void deleteRecursively(Path root) throws IOException {
        try (Stream<Path> paths = Files.walk(root)) {
            paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        }
    }
}
