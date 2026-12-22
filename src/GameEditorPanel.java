import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

public class GameEditorPanel extends JPanel {
    private final JTextField titleField       = new JTextField();
    private final JTextField dateField        = new JTextField();
    private final JTextField developersField  = new JTextField();
    private final JTextField publishersField  = new JTextField();
    private final JTextField genresField      = new JTextField();
    private final JTextField platformsField   = new JTextField();
    private final JTextField ratingField      = new JTextField();
    private final JTextField imagePathField   = new JTextField();
    private final JTextField imageUrlField    = new JTextField();
    private final JComboBox<String> statusBox = new JComboBox<>(
        new String[] {"Backlog", "Playing", "Completed", "Dropped"});
    private final JTextArea descriptionArea  = new JTextArea(5, 20);
    private final JButton deleteButton       = new JButton("Delete");

    private final Consumer<Game> onSave;
    private final IntConsumer onDelete;
    private int currentId;

    public GameEditorPanel(Consumer<Game> onSave, IntConsumer onDelete) {
        this.onSave = onSave;
        this.onDelete = onDelete;

        setLayout(new BorderLayout(0, 10));
        setPreferredSize(new Dimension(330, 700));
        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 1, 0, 0,
                new java.awt.Color(65, 65, 75)),
            BorderFactory.createEmptyBorder(14, 16, 14, 8)
        ));

        JLabel heading = new JLabel("GAME DETAILS");
        heading.setFont(heading.getFont().deriveFont(java.awt.Font.BOLD, 15f));
        add(heading, BorderLayout.NORTH);

        JPanel fields = new JPanel();
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        fields.setBorder(BorderFactory.createEmptyBorder(4, 0, 8, 8));

        addField(fields, "Title *", titleField);
        addField(fields, "Release date (YYYY-MM-DD)", dateField);
        addField(fields, "Developer(s), comma-separated", developersField);
        addField(fields, "Publisher(s), comma-separated", publishersField);
        addField(fields, "Genres, comma-separated", genresField);
        addField(fields, "Platforms, comma-separated", platformsField);
        addField(fields, "Status", statusBox);
        addField(fields, "Your rating (0–10)", ratingField);
        addField(fields, "Local cover path", imagePathField);
        addField(fields, "Cover image URL", imageUrlField);

        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        addField(fields, "Description", new JScrollPane(descriptionArea));

        JScrollPane scrollPane = new JScrollPane(fields);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);

        JButton saveButton = new JButton("Save game");
        JButton clearButton = new JButton("Clear");

        saveButton.addActionListener(event -> saveGame());
        deleteButton.addActionListener(event -> {
            if (currentId != 0) {
                onDelete.accept(currentId);
            }
        });
        clearButton.addActionListener(event -> clear());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.add(clearButton);
        actions.add(deleteButton);
        actions.add(saveButton);
        add(actions, BorderLayout.SOUTH);

        setDeleteEnabled(false);
        clear();
    }

    public void setGame(Game game) {
        currentId = game.getId();
        titleField.setText(game.getTitle());
        dateField.setText(value(game.getReleaseDate()));
        developersField.setText(join(game.getDevelopers()));
        publishersField.setText(join(game.getPublishers()));
        genresField.setText(join(game.getGenres()));
        platformsField.setText(join(game.getPlatforms()));
        statusBox.setSelectedItem(game.getStatus());
        ratingField.setText(game.getRating() == null ? "" : game.getRating().toString());
        imagePathField.setText(value(game.getCoverImagePath()));
        imageUrlField.setText(value(game.getCoverImageUrl()));
        descriptionArea.setText(value(game.getDescription()));
        setDeleteEnabled(true);
    }

    public void clear() {
        currentId = 0;
        titleField.setText("");
        dateField.setText("");
        developersField.setText("");
        publishersField.setText("");
        genresField.setText("");
        platformsField.setText("");
        statusBox.setSelectedItem("Backlog");
        ratingField.setText("");
        imagePathField.setText("");
        imageUrlField.setText("");
        descriptionArea.setText("");
        setDeleteEnabled(false);
        titleField.requestFocusInWindow();
    }

    private void saveGame() {
        try {
            String dateText = dateField.getText().trim();
            String ratingText = ratingField.getText().trim();

            Game game = new Game(
                currentId,
                titleField.getText().trim(),
                dateText.isEmpty() ? null : java.time.LocalDate.parse(dateText),
                descriptionArea.getText().trim(),
                emptyToNull(imagePathField.getText()),
                emptyToNull(imageUrlField.getText()),
                ratingText.isEmpty() ? null : Double.parseDouble(ratingText),
                (String) statusBox.getSelectedItem(),
                null,
                parseNames(developersField.getText()),
                parseNames(publishersField.getText()),
                parseNames(genresField.getText()),
                parseNames(platformsField.getText())
            );

            onSave.accept(game);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                "Check game details", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void addField(JPanel parent, String label, JComponent component) {
        JPanel row = new JPanel(new BorderLayout(0, 4));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.add(new JLabel(label), BorderLayout.NORTH);
        row.add(component, BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE,
            component instanceof JScrollPane ? 145 : 62));
        parent.add(row);
        parent.add(Box.createVerticalStrut(7));
    }

    private void setDeleteEnabled(boolean enabled) {
        deleteButton.setEnabled(enabled);
    }

    private static List<String> parseNames(String text) {
        List<String> names = new ArrayList<>();

        for (String value : text.split(",")) {
            String name = value.trim();

            if (!name.isEmpty() && !names.contains(name)) {
                names.add(name);
            }
        }

        return names;
    }

    private static String join(List<String> values) {
        return String.join(", ", values);
    }

    private static String value(Object value) {
        return value == null ? "" : value.toString();
    }

    private static String emptyToNull(String value) {
        String cleaned = value == null ? "" : value.trim();
        return cleaned.isEmpty() ? null : cleaned;
    }
}
