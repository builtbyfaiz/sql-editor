import java.util.List;

public class GameService {
    private final GameDAO gameDAO;

    public GameService(GameDAO gameDAO) {
        this.gameDAO = gameDAO;
    }

    public List<Game> findGames(String search, String status) {
        return gameDAO.findAll(search, status);
    }

    public void save(Game game) {
        if (game.getTitle() == null || game.getTitle().isBlank()) {
            throw new IllegalArgumentException("A game title is required.");
        }

        if (game.getRating() != null
                && (!Double.isFinite(game.getRating())
                    || game.getRating() < 0
                    || game.getRating() > 10)) {
            throw new IllegalArgumentException("Rating must be between 0 and 10.");
        }

        gameDAO.save(game);
    }

    public void delete(int gameId) {
        gameDAO.delete(gameId);
    }

    public void seedIfEmpty() {
        List<Game> sampleGames = SeedData.games();

        if (gameDAO.isEmpty()) {
            for (Game game : sampleGames) {
                gameDAO.save(game);
            }
        }

        // Add sample artwork to existing rows without replacing user-selected URLs.
        for (Game game : sampleGames) {
            gameDAO.addCoverUrlIfMissing(game.getTitle(), game.getCoverImageUrl());
        }
    }
}
