import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.Border;

public class LibraryPanel extends JPanel {
    private final JPanel cards = new JPanel(new GridLayout(0, 4, 14, 14));
    private final Consumer<Game> onSelect;
    private int selectedId;

    public LibraryPanel(Consumer<Game> onSelect) {
        this.onSelect = onSelect;
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 12));

        cards.setBackground(getBackground());
        cards.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

        JScrollPane scrollPane = new JScrollPane(cards);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        add(scrollPane, BorderLayout.CENTER);
    }

    public void setGames(List<Game> games) {
        cards.removeAll();

        if (games.isEmpty()) {
            JLabel empty = new JLabel("No games found. Add a game to get started.",
                                      SwingConstants.CENTER);
            empty.setFont(empty.getFont().deriveFont(15f));
            cards.setLayout(new BorderLayout());
            cards.add(empty, BorderLayout.CENTER);
        } else {
            cards.setLayout(new GridLayout(0, 4, 14, 14));

            for (Game game : games) {
                cards.add(new GameCard(game, game.getId() == selectedId));
            }
        }

        cards.revalidate();
        cards.repaint();
    }

    public void selectGame(int gameId) {
        selectedId = gameId;
    }

    private class GameCard extends JPanel {
        private final JLabel cover = new JLabel(initialsFor(""), SwingConstants.CENTER);
        private final Border normalBorder = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(65, 65, 75), 1),
            BorderFactory.createEmptyBorder(8, 8, 8, 8)
        );

        GameCard(Game game, boolean selected) {
            setLayout(new BorderLayout(0, 8));
            setBackground(new Color(39, 39, 46));
            setBorder(selected
                ? BorderFactory.createLineBorder(new Color(110, 150, 245), 2)
                : normalBorder);
            setPreferredSize(new Dimension(175, 275));

            cover.setText(initialsFor(game.getTitle()));
            cover.setOpaque(true);
            cover.setBackground(new Color(52, 52, 62));
            cover.setForeground(new Color(225, 225, 235));
            cover.setFont(cover.getFont().deriveFont(Font.BOLD, 38f));
            cover.setPreferredSize(new Dimension(150, 185));
            add(cover, BorderLayout.CENTER);

            JLabel title = new JLabel(game.getTitle());
            title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));

            String year = game.getReleaseDate() == null
                ? "Release date unknown"
                : game.getReleaseDate().format(DateTimeFormatter.ofPattern("yyyy"));

            JLabel details = new JLabel(year + "  •  " + firstGenre(game));
            details.setForeground(new Color(175, 175, 185));

            JLabel status = new JLabel(game.getStatus());
            status.setForeground(new Color(145, 180, 245));

            JPanel footer = new JPanel(new BorderLayout(0, 3));
            footer.setOpaque(false);
            footer.add(title, BorderLayout.NORTH);

            JPanel bottom = new JPanel(new BorderLayout());
            bottom.setOpaque(false);
            bottom.add(details, BorderLayout.NORTH);
            bottom.add(status, BorderLayout.SOUTH);
            footer.add(bottom, BorderLayout.CENTER);
            add(footer, BorderLayout.SOUTH);

            MouseAdapter click = new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent event) {
                    selectedId = game.getId();
                    onSelect.accept(game);
                }

                @Override
                public void mouseEntered(MouseEvent event) {
                    setCursor(java.awt.Cursor.getPredefinedCursor(
                        java.awt.Cursor.HAND_CURSOR));
                }

                @Override
                public void mouseExited(MouseEvent event) {
                    setCursor(java.awt.Cursor.getDefaultCursor());
                }
            };

            addMouseListener(click);
            cover.addMouseListener(click);
            title.addMouseListener(click);
            details.addMouseListener(click);
            status.addMouseListener(click);
            loadCover(game);
        }

        private void loadCover(Game game) {
            String localPath = game.getCoverImagePath();
            String imageUrl = game.getCoverImageUrl();

            if (localPath != null && !localPath.isBlank()
                    && new File(localPath).isFile()) {
                try {
                    Image image = ImageIO.read(new File(localPath));
                    if (image != null) {
                        setCover(image);
                        return;
                    }
                } catch (Exception ignored) {
                    // Try the URL fallback.
                }
            }

            if (imageUrl == null || imageUrl.isBlank()) {
                return;
            }

            new SwingWorker<Image, Void>() {
                @Override
                protected Image doInBackground() throws Exception {
                    URLConnection connection = URI.create(imageUrl).toURL().openConnection();
                    connection.setRequestProperty("User-Agent", "GamesLibrary/1.0");
                    connection.setConnectTimeout(8000);
                    connection.setReadTimeout(10000);

                    try (InputStream input = connection.getInputStream()) {
                        return ImageIO.read(input);
                    }
                }

                @Override
                protected void done() {
                    try {
                        setCover(get());
                    } catch (Exception ignored) {
                        // Keep the readable initials placeholder.
                    }
                }
            }.execute();
        }

        private void setCover(Image image) {
            if (image == null) {
                return;
            }

            int imageWidth = image.getWidth(null);
            int imageHeight = image.getHeight(null);

            if (imageWidth <= 0 || imageHeight <= 0) {
                return;
            }

            double scale = Math.min(150.0 / imageWidth, 185.0 / imageHeight);
            int width = (int) (imageWidth * scale);
            int height = (int) (imageHeight * scale);
            Image scaled = image.getScaledInstance(width, height, Image.SCALE_SMOOTH);

            cover.setText("");
            cover.setIcon(new ImageIcon(scaled));
        }

        private String initialsFor(String title) {
            return title == null || title.isBlank()
                ? "?"
                : title.substring(0, 1).toUpperCase();
        }

        private String firstGenre(Game game) {
            return game.getGenres().isEmpty() ? "Game" : game.getGenres().get(0);
        }
    }
}
