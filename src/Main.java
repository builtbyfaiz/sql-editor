import com.formdev.flatlaf.FlatDarkLaf;
import java.awt.Font;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {
    public static void main(String[] args) {
        try {
            // Apply FlatLaf before any Swing component is constructed.
            FlatDarkLaf.setup();
            UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));
            UIManager.put("Component.arc", 8);
            UIManager.put("Button.arc", 8);
            UIManager.put("TextComponent.arc", 6);

            DatabaseManager.initialize();

            GameService gameService = new GameService(new GameDAO());
            gameService.seedIfEmpty();

            if (args.length > 0 && "--init-only".equals(args[0])) {
                System.out.println("Database ready. Games: "
                    + gameService.findGames("", "All").size());
                return;
            }

            System.out.println("Look and feel: "
                + UIManager.getLookAndFeel().getName());

            SwingUtilities.invokeLater(() ->
                new MainFrame(gameService).setVisible(true)
            );
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Could not start Games Library: " + e.getMessage());
        }
    }
}
