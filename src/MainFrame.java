import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class MainFrame extends JFrame {
    private final GameController controller;
    private final LibraryPanel libraryPanel;
    private final GameEditorPanel editorPanel;
    private final JTextField searchField = new JTextField(24);
    private final JComboBox<String> statusFilter = new JComboBox<>(
        new String[] {"All", "Backlog", "Playing", "Completed", "Dropped"});

    public MainFrame(GameController controller) {
        this.controller = controller;
        this.libraryPanel = new LibraryPanel(this::selectGame);
        this.editorPanel = new GameEditorPanel(this::saveGame, this::deleteGame);

        setTitle("Games Library");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1050, 680));
        setSize(1400, 850);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(12, 12));
        getRootPane().setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        add(createTopBar(), BorderLayout.NORTH);

        JSplitPane splitPane = new JSplitPane(
            JSplitPane.HORIZONTAL_SPLIT, libraryPanel, editorPanel);
        splitPane.setResizeWeight(0.73);
        splitPane.setDividerLocation(980);
        splitPane.setBorder(BorderFactory.createEmptyBorder());
        add(splitPane, BorderLayout.CENTER);

        loadGames();
    }

    private JPanel createTopBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));

        JLabel title = new JLabel("GAMES LIBRARY");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 16));

        searchField.setToolTipText("Search games, developers, genres or platforms");
        statusFilter.setSelectedItem("All");

        JButton addButton = new JButton("+ Add game");
        addButton.addActionListener(event -> editorPanel.clear());
        addButton.setFocusable(false);

        bar.add(title);
        bar.add(new JLabel("Search"));
        bar.add(searchField);
        bar.add(new JLabel("Status"));
        bar.add(statusFilter);
        bar.add(addButton);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) { loadGames(); }
            @Override
            public void removeUpdate(DocumentEvent event) { loadGames(); }
            @Override
            public void changedUpdate(DocumentEvent event) { loadGames(); }
        });

        statusFilter.addActionListener(event -> loadGames());
        return bar;
    }

    private void loadGames() {
        String search = searchField.getText();
        String status = (String) statusFilter.getSelectedItem();
        List<Game> games = controller.findGames(search, status);
        libraryPanel.setGames(games);
    }

    private void selectGame(Game game) {
        libraryPanel.selectGame(game.getId());
        editorPanel.setGame(game);
        loadGames();
    }

    private void saveGame(Game game) {
        try {
            controller.save(game);
            libraryPanel.selectGame(game.getId());
            editorPanel.setGame(game);
            loadGames();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, rootMessage(e),
                "Could not save game", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteGame(int gameId) {
        int choice = JOptionPane.showConfirmDialog(
            this,
            "Delete this game from your library?",
            "Confirm deletion",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            controller.delete(gameId);
            editorPanel.clear();
            loadGames();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, rootMessage(e),
                "Could not delete game", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String rootMessage(Throwable error) {
        Throwable current = error;
        while (current.getCause() != null) {
            current = current.getCause();
        }

        return current.getMessage() == null
            ? "An unexpected error occurred."
            : current.getMessage();
    }
}
