import java.util.List;

public class GameController {
    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    public List<Game> findGames(String search, String status) {
        return gameService.findGames(search, status);
    }

    public void save(Game game) {
        gameService.save(game);
    }

    public void delete(int gameId) {
        gameService.delete(gameId);
    }
}
