import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Game {
    private int          id;
    private String       title;
    private LocalDate    releaseDate;
    private String       description;
    private String       coverImagePath;
    private String       coverImageUrl;
    private Double       rating;
    private String       status;
    private LocalDate    dateAdded;
    private List<String> developers;
    private List<String> publishers;
    private List<String> genres;
    private List<String> platforms;

    public Game(
            int id,
            String title,
            LocalDate releaseDate,
            String description,
            String coverImagePath,
            String coverImageUrl,
            Double rating,
            String status,
            LocalDate dateAdded,
            List<String> developers,
            List<String> publishers,
            List<String> genres,
            List<String> platforms) {

        this.id             = id;
        this.title          = title;
        this.releaseDate    = releaseDate;
        this.description    = description;
        this.coverImagePath = coverImagePath;
        this.coverImageUrl  = coverImageUrl;
        this.rating         = rating;
        this.status         = status;
        this.dateAdded      = dateAdded;
        this.developers     = copy(developers);
        this.publishers     = copy(publishers);
        this.genres         = copy(genres);
        this.platforms      = copy(platforms);
    }

    private static List<String> copy(List<String> values) {
        return values == null ? new ArrayList<>() : new ArrayList<>(values);
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    public String getDescription() {
        return description;
    }

    public String getCoverImagePath() {
        return coverImagePath;
    }

    public String getCoverImageUrl() {
        return coverImageUrl;
    }

    public Double getRating() {
        return rating;
    }

    public String getStatus() {
        return status;
    }

    public LocalDate getDateAdded() {
        return dateAdded;
    }

    public List<String> getDevelopers() {
        return new ArrayList<>(developers);
    }

    public List<String> getPublishers() {
        return new ArrayList<>(publishers);
    }

    public List<String> getGenres() {
        return new ArrayList<>(genres);
    }

    public List<String> getPlatforms() {
        return new ArrayList<>(platforms);
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setDateAdded(LocalDate dateAdded) {
        this.dateAdded = dateAdded;
    }
}
