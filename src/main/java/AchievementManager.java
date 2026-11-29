import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Works out which groundhopping achievements the user has earned.
 *
 * Nothing is stored: achievements are recalculated from the visit list every time,
 * so they can never get out of sync if a visit is edited or removed.
 */
public class AchievementManager {

    /** One goal, such as "visit 5 stadiums". It is earned once progress reaches the target. */
    public record Achievement(String name, String description, int progress, int target) {
        public boolean isEarned() {
            return progress >= target;
        }
    }

    private final StadiumManager stadiumManager;
    private final VisitManager visitManager;

    public AchievementManager(StadiumManager stadiumManager, VisitManager visitManager) {
        this.stadiumManager = stadiumManager;
        this.visitManager = visitManager;
    }

    public List<Achievement> getAchievements() {
        List<Visit> visits = visitManager.getVisits();

        Set<Integer> stadiumIds = new HashSet<>();
        Set<String> countries = new HashSet<>();
        Set<String> competitions = new HashSet<>();
        Map<Integer, Integer> visitsPerStadium = new HashMap<>();
        int mostGoals = 0;
        int bestRating = 0;

        for (Visit visit : visits) {
            stadiumIds.add(visit.getStadiumId());
            visitsPerStadium.merge(visit.getStadiumId(), 1, Integer::sum);
            // Lowercased so "England" and "england" count as one country.
            competitions.add(visit.getCompetition().toLowerCase());
            Stadium stadium = stadiumManager.findById(visit.getStadiumId());
            if (stadium != null) {
                countries.add(stadium.getCountry().toLowerCase());
            }
            int[] score = StatisticsManager.parseScore(visit.getScore());
            if (score != null) {
                mostGoals = Math.max(mostGoals, score[0] + score[1]);
            }
            bestRating = Math.max(bestRating, visit.getOverallRating());
        }
        int mostVisitsToOneStadium = 0;
        for (int count : visitsPerStadium.values()) {
            mostVisitsToOneStadium = Math.max(mostVisitsToOneStadium, count);
        }

        List<Achievement> achievements = new ArrayList<>();
        achievements.add(new Achievement("First Whistle", "Record your first match", visits.size(), 1));
        achievements.add(new Achievement("Season Ticket", "Attend 10 matches", visits.size(), 10));
        achievements.add(new Achievement("Ground Collector", "Visit 5 different stadiums", stadiumIds.size(), 5));
        achievements.add(new Achievement("Stadium Hopper", "Visit 10 different stadiums", stadiumIds.size(), 10));
        achievements.add(new Achievement("Passport Stamp", "Watch football in 3 countries", countries.size(), 3));
        achievements.add(new Achievement("Cup Hunter", "See 3 different competitions", competitions.size(), 3));
        achievements.add(new Achievement("Welcome Back", "Visit the same stadium twice", mostVisitsToOneStadium, 2));
        achievements.add(new Achievement("Goal Fest", "See a match with 5 or more goals", mostGoals, 5));
        achievements.add(new Achievement("Perfect Ten", "Give a visit an overall rating of 10", bestRating, 10));
        return achievements;
    }

    public void displayAchievements() {
        System.out.println();
        System.out.println("--- Achievements ---");
        List<Achievement> achievements = getAchievements();

        int earned = 0;
        for (Achievement achievement : achievements) {
            if (achievement.isEarned()) {
                earned++;
                System.out.printf("[x] %-17s %s%n", achievement.name(), achievement.description());
            } else {
                // Locked ones show how close you are, which is more useful than just "not yet".
                System.out.printf("[ ] %-17s %s (%d/%d)%n", achievement.name(), achievement.description(),
                        achievement.progress(), achievement.target());
            }
        }
        System.out.println();
        System.out.println(earned + " of " + achievements.size() + " achievements earned.");
    }
}
