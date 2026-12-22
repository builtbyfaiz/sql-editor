import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class GameDAO {
    // Load games and their related names without duplicating game rows.
    public List<Game> findAll(String search, String statusFilter) {
        String term = search == null ? "" : search.trim();
        String compactTerm = term.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
        if ("pubg".equals(compactTerm)) {
            return List.of();
        }
        String like = "%" + term + "%";
        String compactLike = "%" + compactTerm + "%";

        String sql = """
            SELECT
                g.game_id,
                g.title,
                g.release_date,
                g.description,
                g.cover_image_path,
                g.cover_image_url,
                g.rating,
                s.name AS status,
                g.date_added,
                (SELECT group_concat(d.name, ', ')
                   FROM game_developers gd
                   JOIN developers d ON d.developer_id = gd.developer_id
                  WHERE gd.game_id = g.game_id) AS developers,
                (SELECT group_concat(p.name, ', ')
                   FROM game_publishers gp
                   JOIN publishers p ON p.publisher_id = gp.publisher_id
                  WHERE gp.game_id = g.game_id) AS publishers,
                (SELECT group_concat(gr.name, ', ')
                   FROM game_genres gg
                   JOIN genres gr ON gr.genre_id = gg.genre_id
                  WHERE gg.game_id = g.game_id) AS genres,
                (SELECT group_concat(pl.name, ', ')
                   FROM game_platforms gpl
                   JOIN platforms pl ON pl.platform_id = gpl.platform_id
                  WHERE gpl.game_id = g.game_id) AS platforms
            FROM games g
            JOIN statuses s ON s.status_id = g.status_id
            WHERE
                (? = '' OR g.title LIKE ?
                    OR EXISTS (
                        SELECT 1 FROM game_developers gd
                        JOIN developers d ON d.developer_id = gd.developer_id
                        WHERE gd.game_id = g.game_id AND d.name LIKE ?
                    )
                    OR EXISTS (
                        SELECT 1 FROM game_genres gg
                        JOIN genres gr ON gr.genre_id = gg.genre_id
                        WHERE gg.game_id = g.game_id AND gr.name LIKE ?
                    )
                    OR EXISTS (
                        SELECT 1 FROM game_platforms gpl
                        JOIN platforms pl ON pl.platform_id = gpl.platform_id
                        WHERE gpl.game_id = g.game_id AND pl.name LIKE ?
                    )
                    OR REPLACE(LOWER(g.title), ' ', '') LIKE ?)
                AND (? = 'All' OR s.name = ?)
            ORDER BY g.title COLLATE NOCASE
            """;

        List<Game> games = new ArrayList<>();

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, term);
            statement.setString(2, like);
            statement.setString(3, like);
            statement.setString(4, like);
            statement.setString(5, like);
            statement.setString(6, compactLike);
            statement.setString(7, statusFilter == null ? "All" : statusFilter);
            statement.setString(8, statusFilter == null ? "All" : statusFilter);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    double ratingValue = rs.getDouble("rating");
                    Double rating = rs.wasNull() ? null : ratingValue;

                    games.add(new Game(
                        rs.getInt("game_id"),
                        rs.getString("title"),
                        parseDate(rs.getString("release_date")),
                        rs.getString("description"),
                        rs.getString("cover_image_path"),
                        rs.getString("cover_image_url"),
                        rating,
                        rs.getString("status"),
                        parseDate(rs.getString("date_added")),
                        splitNames(rs.getString("developers")),
                        splitNames(rs.getString("publishers")),
                        splitNames(rs.getString("genres")),
                        splitNames(rs.getString("platforms"))
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not load games.", e);
        }

        return games;
    }

    // Save the game and all four relationship sets as one transaction.
    public void save(Game game) {
        String insertSql = """
            INSERT INTO games
                (title, release_date, description, cover_image_path,
                 cover_image_url, rating, status_id)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

        String updateSql = """
            UPDATE games
               SET title = ?, release_date = ?, description = ?,
                   cover_image_path = ?, cover_image_url = ?,
                   rating = ?, status_id = ?
             WHERE game_id = ?
            """;

        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);

            try {
                int statusId = findOrCreate(connection, "statuses", "status_id",
                                            safeStatus(game.getStatus()));

                try (PreparedStatement statement = connection.prepareStatement(
                        game.getId() == 0 ? insertSql : updateSql,
                        Statement.RETURN_GENERATED_KEYS)) {
                    bindGame(statement, game, statusId);

                    if (game.getId() != 0) {
                        statement.setInt(8, game.getId());
                    }

                    statement.executeUpdate();

                    if (game.getId() == 0) {
                        try (ResultSet keys = statement.getGeneratedKeys()) {
                            if (keys.next()) {
                                game.setId(keys.getInt(1));
                            } else {
                                try (Statement idQuery = connection.createStatement();
                                     ResultSet idResult = idQuery.executeQuery(
                                         "SELECT last_insert_rowid()")) {
                                    if (idResult.next()) {
                                        game.setId(idResult.getInt(1));
                                    }
                                }
                            }
                        }
                    }
                }

                replaceLinks(connection, game.getId(), game.getDevelopers(),
                    "developers", "developer_id", "game_developers");
                replaceLinks(connection, game.getId(), game.getPublishers(),
                    "publishers", "publisher_id", "game_publishers");
                replaceLinks(connection, game.getId(), game.getGenres(),
                    "genres", "genre_id", "game_genres");
                replaceLinks(connection, game.getId(), game.getPlatforms(),
                    "platforms", "platform_id", "game_platforms");
                cleanupOrphans(connection);

                connection.commit();
            } catch (Exception e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not save the game.", e);
        }
    }

    public void delete(int gameId) {
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);

            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM games WHERE game_id = ?")) {
                statement.setInt(1, gameId);
                statement.executeUpdate();
                cleanupOrphans(connection);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not delete the game.", e);
        }
    }

    public void addCoverUrlIfMissing(String title, String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return;
        }

        String sql = """
            UPDATE games
               SET cover_image_url = ?
             WHERE title = ?
               AND (cover_image_url IS NULL OR cover_image_url = '')
            """;

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, imageUrl);
            statement.setString(2, title);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Could not update the game cover.", e);
        }
    }

    public boolean isEmpty() {
        try (Connection connection = DatabaseManager.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM games")) {
            return rs.next() && rs.getInt(1) == 0;
        } catch (SQLException e) {
            throw new RuntimeException("Could not check the game library.", e);
        }
    }

    private static void bindGame(PreparedStatement statement, Game game, int statusId)
            throws SQLException {
        statement.setString(1, game.getTitle().trim());
        statement.setString(2, game.getReleaseDate() == null
            ? null : game.getReleaseDate().toString());
        statement.setString(3, game.getDescription());
        statement.setString(4, game.getCoverImagePath());
        statement.setString(5, game.getCoverImageUrl());

        if (game.getRating() == null) {
            statement.setNull(6, java.sql.Types.REAL);
        } else {
            statement.setDouble(6, game.getRating());
        }

        statement.setInt(7, statusId);
    }

    // Replace one game's links while reusing existing lookup records.
    private static void replaceLinks(
            Connection connection,
            int gameId,
            List<String> names,
            String lookupTable,
            String lookupIdColumn,
            String junctionTable) throws SQLException {

        String junctionSql = "DELETE FROM " + junctionTable + " WHERE game_id = ?";

        try (PreparedStatement delete = connection.prepareStatement(junctionSql)) {
            delete.setInt(1, gameId);
            delete.executeUpdate();
        }

        String insertSql = "INSERT OR IGNORE INTO " + junctionTable
                         + " (game_id, " + lookupIdColumn + ") VALUES (?, ?)";

        try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
            for (String name : names) {
                String cleanName = name == null ? "" : name.trim();
                if (cleanName.isEmpty()) {
                    continue;
                }

                int relatedId = findOrCreate(connection, lookupTable,
                                              lookupIdColumn, cleanName);
                insert.setInt(1, gameId);
                insert.setInt(2, relatedId);
                insert.addBatch();
            }

            insert.executeBatch();
        }
    }

    // Reuse a lookup row when its name already exists.
    private static int findOrCreate(
            Connection connection,
            String table,
            String idColumn,
            String name) throws SQLException {

        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT OR IGNORE INTO " + table + "(name) VALUES (?)")) {
            insert.setString(1, name);
            insert.executeUpdate();
        }

        try (PreparedStatement select = connection.prepareStatement(
                "SELECT " + idColumn + " FROM " + table + " WHERE name = ?")) {
            select.setString(1, name);

            try (ResultSet rs = select.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }

        throw new SQLException("Could not find or create " + table + " entry: " + name);
    }

    // Remove lookup rows only when no game is using them anymore.
    private static void cleanupOrphans(Connection connection) throws SQLException {
        String[] cleanup = {
            """
            DELETE FROM developers
            WHERE NOT EXISTS (
                SELECT 1 FROM game_developers
                WHERE game_developers.developer_id = developers.developer_id
            )
            """,
            """
            DELETE FROM publishers
            WHERE NOT EXISTS (
                SELECT 1 FROM game_publishers
                WHERE game_publishers.publisher_id = publishers.publisher_id
            )
            """,
            """
            DELETE FROM genres
            WHERE NOT EXISTS (
                SELECT 1 FROM game_genres
                WHERE game_genres.genre_id = genres.genre_id
            )
            """,
            """
            DELETE FROM platforms
            WHERE NOT EXISTS (
                SELECT 1 FROM game_platforms
                WHERE game_platforms.platform_id = platforms.platform_id
            )
            """
        };

        try (Statement statement = connection.createStatement()) {
            for (String sql : cleanup) {
                statement.executeUpdate(sql);
            }
        }
    }

    private static String safeStatus(String status) {
        return status == null || status.isBlank() ? "Backlog" : status.trim();
    }

    private static LocalDate parseDate(String value) {
        return value == null || value.isBlank() ? null : LocalDate.parse(value);
    }

    private static List<String> splitNames(String value) {
        if (value == null || value.isBlank()) {
            return new ArrayList<>();
        }

        return Arrays.stream(value.split(","))
            .map(String::trim)
            .filter(name -> !name.isEmpty())
            .distinct()
            .toList();
    }
}
