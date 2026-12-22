import com.formdev.flatlaf.FlatDarkLaf;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {
    public static void main(String[] args) {
        try {
            DatabaseManager.initialize();

            GameService gameService = new GameService(new GameDAO());
            gameService.seedIfEmpty();

            if (args.length > 0 && "--init-only".equals(args[0])) {
                System.out.println("Database ready. Games: "
                    + gameService.findGames("", "All").size());
                return;
            }

            UIManager.setLookAndFeel(new FlatDarkLaf());
            SwingUtilities.invokeLater(() ->
                new MainFrame(gameService).setVisible(true)
            );
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Could not start Games Library: " + e.getMessage());
        }
    }
}
