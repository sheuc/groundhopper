import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.ToIntFunction;

/**
 * Calculates and displays statistics about the user's visits.
 * "Stadiums visited" means stadiums with at least one recorded visit.
 */
public class StatisticsManager {

    /** One stadium's place in the rankings, based on all visits to it. */
    public record StadiumRanking(Stadium stadium, int visitCount, double averageOverall,
                                 double averageAtmosphere, double averageAppearance) {
    }

    private final StadiumManager stadiumManager;
    private final VisitManager visitManager;

    public StatisticsManager(StadiumManager stadiumManager, VisitManager visitManager) {
        this.stadiumManager = stadiumManager;
        this.visitManager = visitManager;
    }

    // ---------------------------------------------------------------
    // Calculations
    // ---------------------------------------------------------------

    public int getTotalMatches() {
        return visitManager.getVisits().size();
    }

    public int getTotalStadiumsVisited() {
        Set<Integer> stadiumIds = new HashSet<>();
        for (Visit visit : visitManager.getVisits()) {
            stadiumIds.add(visit.getStadiumId());
        }
        return stadiumIds.size();
    }

    /** Average ratings return 0 when there are no visits. */
    public double getAverageAtmosphereRating() {
        return average(visitManager.getVisits(), Visit::getAtmosphereRating);
    }

    public double getAverageStadiumRating() {
        return average(visitManager.getVisits(), Visit::getStadiumRating);
    }

    public double getAverageOverallRating() {
        return average(visitManager.getVisits(), Visit::getOverallRating);
    }

    /**
     * Ranks every visited stadium by its average overall rating. Ties are broken by
     * number of visits (more first), then by name.
     */
    public List<StadiumRanking> getStadiumRankings() {
        Map<Integer, List<Visit>> visitsByStadium = new LinkedHashMap<>();
        for (Visit visit : visitManager.getVisits()) {
            if (stadiumManager.findById(visit.getStadiumId()) != null) {
                visitsByStadium.computeIfAbsent(visit.getStadiumId(), id -> new ArrayList<>()).add(visit);
            }
        }

        List<StadiumRanking> rankings = new ArrayList<>();
        for (Map.Entry<Integer, List<Visit>> entry : visitsByStadium.entrySet()) {
            List<Visit> stadiumVisits = entry.getValue();
            rankings.add(new StadiumRanking(
                    stadiumManager.findById(entry.getKey()),
                    stadiumVisits.size(),
                    average(stadiumVisits, Visit::getOverallRating),
                    average(stadiumVisits, Visit::getAtmosphereRating),
                    average(stadiumVisits, Visit::getStadiumRating)));
        }

        rankings.sort(Comparator.comparingDouble(StadiumRanking::averageOverall).reversed()
                .thenComparing(Comparator.comparingInt(StadiumRanking::visitCount).reversed())
                .thenComparing(ranking -> ranking.stadium().getName(), String.CASE_INSENSITIVE_ORDER));
        return rankings;
    }

    private double average(List<Visit> visits, ToIntFunction<Visit> rating) {
        if (visits.isEmpty()) {
            return 0;
        }
        long total = 0;
        for (Visit visit : visits) {
            total += rating.applyAsInt(visit);
        }
        return (double) total / visits.size();
    }

    // ---------------------------------------------------------------
    // Display
    // ---------------------------------------------------------------

    public void displayOverview() {
        System.out.println();
        System.out.println("--- Groundhopping Overview ---");
        List<Visit> visits = visitManager.getVisits();
        if (visits.isEmpty()) {
            System.out.println("No visits recorded yet. Record a visit to see your statistics.");
            return;
        }

        int stadiumsVisited = getTotalStadiumsVisited();
        int unvisited = stadiumManager.getStadiums().size() - stadiumsVisited;
        String stadiumsText = stadiumsVisited + (unvisited > 0 ? " (" + unvisited + " more in your database without visits)" : "");

        Map<String, Integer> countryCounts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Map<String, Integer> competitionCounts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Map<String, Integer> teamCounts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Map<Integer, Integer> yearCounts = new TreeMap<>();
        LocalDate first = null;
        LocalDate latest = null;
        int goals = 0;
        int scoredMatches = 0;
        int homeWins = 0;
        int draws = 0;
        int awayWins = 0;

        for (Visit visit : visits) {
            Stadium stadium = stadiumManager.findById(visit.getStadiumId());
            if (stadium != null) {
                countryCounts.merge(stadium.getCountry(), 1, Integer::sum);
            }
            competitionCounts.merge(visit.getCompetition(), 1, Integer::sum);
            teamCounts.merge(visit.getHomeTeam(), 1, Integer::sum);
            teamCounts.merge(visit.getAwayTeam(), 1, Integer::sum);
            yearCounts.merge(visit.getMatchDate().getYear(), 1, Integer::sum);

            LocalDate date = visit.getMatchDate();
            if (first == null || date.isBefore(first)) {
                first = date;
            }
            if (latest == null || date.isAfter(latest)) {
                latest = date;
            }

            int[] score = parseScore(visit.getScore());
            if (score != null) { // Scores that aren't "number-number" are left out of the goal stats.
                scoredMatches++;
                goals += score[0] + score[1];
                if (score[0] > score[1]) {
                    homeWins++;
                } else if (score[0] == score[1]) {
                    draws++;
                } else {
                    awayWins++;
                }
            }
        }

        printRow("Stadiums visited:", stadiumsText);
        printRow("Matches attended:", String.valueOf(visits.size()));
        printRow("Countries visited:", String.valueOf(countryCounts.size()));
        printRow("Competitions seen:", String.valueOf(competitionCounts.size()));
        printRow("First match:", String.valueOf(first));
        printRow("Latest match:", String.valueOf(latest));

        System.out.println();
        System.out.println("Average ratings (out of 10)");
        printRow("  Atmosphere:", formatRating(getAverageAtmosphereRating()));
        printRow("  Stadium appearance:", formatRating(getAverageStadiumRating()));
        printRow("  Overall experience:", formatRating(getAverageOverallRating()));

        System.out.println();
        System.out.println("Highlights");
        Visit best = bestVisit(visits);
        printRow("  Best visit:", best.getHomeTeam() + " vs " + best.getAwayTeam() + " at "
                + stadiumName(best) + " (" + best.getMatchDate() + "), overall "
                + best.getOverallRating() + "/10");
        printRow("  Most visited stadium:", mostVisitedStadium());
        printRow("  Most seen team:", mostFrequent(teamCounts, "team", "match(es)"));
        printRow("  Largest stadium visited:", largestStadiumVisited());

        if (scoredMatches > 0) {
            System.out.println();
            System.out.println("Goals and results");
            printRow("  Goals seen:", goals + " (" + String.format("%.1f", (double) goals / scoredMatches)
                    + " per match)");
            printRow("  Home wins / draws / away wins:", homeWins + " / " + draws + " / " + awayWins);
        }

        System.out.println();
        System.out.println("Matches by country");
        for (Map.Entry<String, Integer> entry : sortedByCount(countryCounts)) {
            printRow("  " + entry.getKey() + ":", String.valueOf(entry.getValue()));
        }

        System.out.println();
        System.out.println("Matches by year");
        for (Map.Entry<Integer, Integer> entry : yearCounts.entrySet()) {
            printRow("  " + entry.getKey() + ":", String.valueOf(entry.getValue()));
        }
    }

    public void displayStadiumRankings() {
        System.out.println();
        System.out.println("--- Stadium Rankings ---");
        List<StadiumRanking> rankings = getStadiumRankings();
        if (rankings.isEmpty()) {
            System.out.println("No visits recorded yet. Record a visit to rank your stadiums.");
            return;
        }

        int nameWidth = "Stadium".length();
        int cityWidth = "City".length();
        int countryWidth = "Country".length();
        for (StadiumRanking ranking : rankings) {
            nameWidth = Math.max(nameWidth, ranking.stadium().getName().length());
            cityWidth = Math.max(cityWidth, ranking.stadium().getCity().length());
            countryWidth = Math.max(countryWidth, ranking.stadium().getCountry().length());
        }

        String format = "%-4s %-" + nameWidth + "s  %-" + cityWidth + "s  %-" + countryWidth
                + "s  %6s  %7s  %10s  %10s%n";
        System.out.printf(format, "Rank", "Stadium", "City", "Country", "Visits", "Overall", "Atmosphere", "Appearance");
        int rank = 1;
        for (StadiumRanking ranking : rankings) {
            System.out.printf(format, rank++, ranking.stadium().getName(), ranking.stadium().getCity(),
                    ranking.stadium().getCountry(), ranking.visitCount(),
                    formatRating(ranking.averageOverall()), formatRating(ranking.averageAtmosphere()),
                    formatRating(ranking.averageAppearance()));
        }
        System.out.println();
        System.out.println("Ranked by average overall rating across all visits. Ties go to the stadium with more visits.");
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    private void printRow(String label, String value) {
        System.out.printf("%-34s %s%n", label, value);
    }

    private String formatRating(double rating) {
        return String.format("%.1f", rating);
    }

    private String stadiumName(Visit visit) {
        Stadium stadium = stadiumManager.findById(visit.getStadiumId());
        return stadium == null ? "(unknown stadium)" : stadium.getName();
    }

    /** The highest overall rating; ties go to the better atmosphere, then the most recent match. */
    private Visit bestVisit(List<Visit> visits) {
        Comparator<Visit> byQuality = Comparator.comparingInt(Visit::getOverallRating)
                .thenComparingInt(Visit::getAtmosphereRating)
                .thenComparing(Visit::getMatchDate);
        Visit best = visits.get(0);
        for (Visit visit : visits) {
            if (byQuality.compare(visit, best) > 0) {
                best = visit;
            }
        }
        return best;
    }

    private String mostVisitedStadium() {
        List<StadiumRanking> rankings = getStadiumRankings();
        int mostVisits = 0;
        for (StadiumRanking ranking : rankings) {
            mostVisits = Math.max(mostVisits, ranking.visitCount());
        }
        if (mostVisits < 2) {
            return "none (each stadium visited once)";
        }
        List<String> names = new ArrayList<>();
        for (StadiumRanking ranking : rankings) {
            if (ranking.visitCount() == mostVisits) {
                names.add(ranking.stadium().getName());
            }
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return joinNames(names) + " (" + mostVisits + " visits)";
    }

    private String largestStadiumVisited() {
        Stadium largest = null;
        for (StadiumRanking ranking : getStadiumRankings()) {
            Stadium stadium = ranking.stadium();
            if (largest == null || stadium.getCapacity() > largest.getCapacity()) {
                largest = stadium;
            }
        }
        return largest == null ? "n/a" : largest.getName() + " (" + String.format("%,d", largest.getCapacity()) + ")";
    }

    /** Names the key with the highest count, or says there is none if everything appears once. */
    private String mostFrequent(Map<String, Integer> counts, String noun, String unit) {
        int most = 0;
        for (int count : counts.values()) {
            most = Math.max(most, count);
        }
        if (most < 2) {
            return "none (each " + noun + " seen once)";
        }
        List<String> names = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() == most) {
                names.add(entry.getKey());
            }
        }
        return joinNames(names) + " (" + most + " " + unit + ")";
    }

    /** Joins up to three names; longer lists end with "and N more". */
    private String joinNames(List<String> names) {
        if (names.size() <= 3) {
            return String.join(", ", names);
        }
        return String.join(", ", names.subList(0, 3)) + " and " + (names.size() - 3) + " more";
    }

    private List<Map.Entry<String, Integer>> sortedByCount(Map<String, Integer> counts) {
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(counts.entrySet());
        // The map is already alphabetical, and sort() is stable, so ties stay alphabetical.
        entries.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        return entries;
    }

    /** Turns "2-1" into {2, 1}. Returns null if the score isn't two whole numbers. */
    private int[] parseScore(String score) {
        String[] parts = score.trim().split("-");
        if (parts.length != 2) {
            return null;
        }
        try {
            int home = Integer.parseInt(parts[0].trim());
            int away = Integer.parseInt(parts[1].trim());
            return new int[] {home, away};
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
