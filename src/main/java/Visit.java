import java.time.LocalDate;

public class Visit {
    private final int visitId;
    private int stadiumId;
    private LocalDate matchDate;
    private String homeTeam;
    private String awayTeam;
    private String competition;
    private String score;
    private int atmosphereRating;
    private int stadiumRating;
    private int overallRating;
    private String notes;

    public Visit(int visitId, int stadiumId, LocalDate matchDate,
                 String homeTeam, String awayTeam, String competition,
                 String score, int atmosphereRating, int stadiumRating,
                 int overallRating, String notes) {
        this.visitId = visitId;
        this.stadiumId = stadiumId;
        this.matchDate = matchDate;
        this.homeTeam = homeTeam;
        this.awayTeam = awayTeam;
        this.competition = competition;
        this.score = score;
        this.atmosphereRating = atmosphereRating;
        this.stadiumRating = stadiumRating;
        this.overallRating = overallRating;
        this.notes = notes;
    }

    public int getVisitId() {
        return visitId;
    }

    public int getStadiumId() {
        return stadiumId;
    }

    public LocalDate getMatchDate() {
        return matchDate;
    }

    public String getHomeTeam() {
        return homeTeam;
    }

    public String getAwayTeam() {
        return awayTeam;
    }

    public String getCompetition() {
        return competition;
    }

    public String getScore() {
        return score;
    }

    public int getAtmosphereRating() {
        return atmosphereRating;
    }

    public int getStadiumRating() {
        return stadiumRating;
    }

    public int getOverallRating() {
        return overallRating;
    }

    public String getNotes() {
        return notes;
    }

    // Setters are used when editing a visit. The visit ID never changes.

    public void setStadiumId(int stadiumId) {
        this.stadiumId = stadiumId;
    }

    public void setMatchDate(LocalDate matchDate) {
        this.matchDate = matchDate;
    }

    public void setHomeTeam(String homeTeam) {
        this.homeTeam = homeTeam;
    }

    public void setAwayTeam(String awayTeam) {
        this.awayTeam = awayTeam;
    }

    public void setCompetition(String competition) {
        this.competition = competition;
    }

    public void setScore(String score) {
        this.score = score;
    }

    public void setAtmosphereRating(int atmosphereRating) {
        this.atmosphereRating = atmosphereRating;
    }

    public void setStadiumRating(int stadiumRating) {
        this.stadiumRating = stadiumRating;
    }

    public void setOverallRating(int overallRating) {
        this.overallRating = overallRating;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
