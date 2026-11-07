public class Stadium {
    private int stadiumId;
    private String name;
    private String city;
    private String country;
    private String homeClub;
    private int capacity;

    public Stadium(int stadiumId, String name, String city, String country, String homeClub, int capacity) {
        this.stadiumId = stadiumId;
        this.name = name;
        this.city = city;
        this.country = country;
        this.homeClub = homeClub;
        this.capacity = capacity;
    }

    public int getStadiumId() {
        return stadiumId;
    }

    public String getName() {
        return name;
    }

    public String getCity() {
        return city;
    }

    public String getCountry() {
        return country;
    }

    public String getHomeClub() {
        return homeClub;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public void setHomeClub(String homeClub) {
        this.homeClub = homeClub;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }
}