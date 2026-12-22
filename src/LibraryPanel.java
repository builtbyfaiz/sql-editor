import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.Border;

public class LibraryPanel extends JPanel {
    private final JPanel cards = new JPanel(new java.awt.GridBagLayout());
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
            cards.setLayout(new java.awt.GridBagLayout());
            for (int i = 0; i < games.size(); i++) {
                java.awt.GridBagConstraints constraints = new java.awt.GridBagConstraints();
                constraints.gridx = i % 4;
                constraints.gridy = i / 4;
                constraints.weightx = 1.0;
                constraints.weighty = 0.0;
                constraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
                constraints.anchor = java.awt.GridBagConstraints.NORTH;
                constraints.insets = new java.awt.Insets(7, 7, 7, 7);
                Game game = games.get(i);
                cards.add(new GameCard(game, game.getId() == selectedId), constraints);
            }
        }

        cards.revalidate();
        cards.repaint();
    }

    public void selectGame(int gameId) {
        selectedId = gameId;
    }

    private class GameCard extends JPanel {
        private final Game game;
        private final CoverView cover;
        private boolean coverRequested;
        private final JPanel footer = new JPanel(new BorderLayout(0, 4));
        private final Border normalBorder = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(65, 65, 75), 1),
            BorderFactory.createEmptyBorder(7, 7, 7, 7)
        );

        GameCard(Game game, boolean selected) {
            this.game = game;
            setLayout(null);
            setBackground(new Color(39, 39, 46));
            setBorder(selected
                ? BorderFactory.createLineBorder(new Color(110, 150, 245), 2)
                : normalBorder);

            cover = new CoverView(initialsFor(game.getTitle()));
            cover.setBackground(new Color(52, 52, 62));
            add(cover);

            JLabel title = new JLabel(game.getTitle());
            title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));

            String year = game.getReleaseDate() == null
                ? "Release date unknown"
                : game.getReleaseDate().format(DateTimeFormatter.ofPattern("yyyy"));

            JLabel details = new JLabel(year + "  •  " + firstGenre(game));
            details.setForeground(new Color(175, 175, 185));

            JLabel status = new JLabel(game.getStatus());
            status.setForeground(new Color(145, 180, 245));

            JPanel bottom = new JPanel(new BorderLayout(0, 2));
            bottom.setOpaque(false);
            bottom.add(details, BorderLayout.NORTH);
            bottom.add(status, BorderLayout.SOUTH);

            footer.setOpaque(false);
            footer.add(title, BorderLayout.NORTH);
            footer.add(bottom, BorderLayout.CENTER);
            add(footer);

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
            footer.addMouseListener(click);
            title.addMouseListener(click);
            details.addMouseListener(click);
            status.addMouseListener(click);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (!coverRequested && !getVisibleRect().isEmpty()) {
                coverRequested = true;
                loadCover(game);
            }
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(230, 224);
        }

        @Override
        public void doLayout() {
            Insets insets = getInsets();
            int x = insets.left + 8;
            int y = insets.top + 8;
            int contentWidth = Math.max(90, getWidth() - insets.left - insets.right - 16);
            int coverHeight = (int) Math.round(contentWidth * 9.0 / 16.0);

            cover.setBounds(x, y, contentWidth, coverHeight);
            footer.setBounds(x, y + coverHeight + 8, contentWidth, 62);
        }

        private void loadCover(Game game) {
            String localPath = game.getCoverImagePath();
            if (localPath == null || localPath.isBlank()) {
                return;
            }

            File imageFile = new File(localPath);
            if (!imageFile.isFile()) {
                return;
            }

            // Covers are cached locally; the UI never requests artwork over the network.
            new SwingWorker<BufferedImage, Void>() {
                @Override
                protected BufferedImage doInBackground() throws Exception {
                    return ImageIO.read(imageFile);
                }

                @Override
                protected void done() {
                    try {
                        cover.setImage(get());
                    } catch (Exception ignored) {
                        // Keep the readable initials placeholder when a local image is invalid.
                    }
                }
            }.execute();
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

    /**
     * Fixed 16:9 cover viewport. Artwork is scaled proportionally to fit,
     * preserving the complete image while keeping every card the same height.
     */
    private static class CoverView extends JPanel {
        private final String placeholder;
        private BufferedImage image;

        CoverView(String placeholder) {
            this.placeholder = placeholder;
            setOpaque(true);
            setBackground(new Color(24, 24, 28));
        }

        void setImage(BufferedImage image) {
            this.image = image;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                                   RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g.setRenderingHint(RenderingHints.KEY_RENDERING,
                                   RenderingHints.VALUE_RENDER_QUALITY);

                int width = getWidth();
                int height = getHeight();

                if (image == null) {
                    g.setColor(new Color(225, 225, 235));
                    g.setFont(getFont().deriveFont(Font.BOLD, 38f));
                    java.awt.FontMetrics metrics = g.getFontMetrics();
                    int textWidth = metrics.stringWidth(placeholder);
                    g.drawString(placeholder, (width - textWidth) / 2,
                        (height - metrics.getHeight()) / 2 + metrics.getAscent());
                    return;
                }

                double scale = Math.min(
                    width / (double) image.getWidth(),
                    height / (double) image.getHeight()
                );
                int drawWidth = (int) Math.ceil(image.getWidth() * scale);
                int drawHeight = (int) Math.ceil(image.getHeight() * scale);
                int drawX = (width - drawWidth) / 2;
                int drawY = (height - drawHeight) / 2;
                g.drawImage(image, drawX, drawY, drawWidth, drawHeight, null);
            } finally {
                g.dispose();
            }
        }
    }
}
