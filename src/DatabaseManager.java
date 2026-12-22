import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class DatabaseManager {
    private static final String URL = "jdbc:sqlite:database/games.db";

    private DatabaseManager() {}

    public static Connection getConnection() throws SQLException {
        try {
            Files.createDirectories(Path.of("database"));
        } catch (java.io.IOException e) {
            throw new SQLException("Could not create the database folder.", e);
        }

        Connection connection = DriverManager.getConnection(URL);

        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        }

        return connection;
    }

    public static void initialize() {
        String[] tables = {
            """
            CREATE TABLE IF NOT EXISTS developers (
                developer_id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS publishers (
                publisher_id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS genres (
                genre_id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS platforms (
                platform_id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS statuses (
                status_id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS games (
                game_id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL UNIQUE,
                release_date TEXT,
                description TEXT,
                cover_image_path TEXT,
                cover_image_url TEXT,
                rating REAL CHECK (rating IS NULL OR rating BETWEEN 0 AND 10),
                status_id INTEGER NOT NULL,
                date_added TEXT NOT NULL DEFAULT (date('now')),
                FOREIGN KEY (status_id) REFERENCES statuses(status_id),
                CHECK (release_date IS NULL OR
                       (length(release_date) = 10 AND date(release_date) = release_date)),
                CHECK (length(date_added) = 10 AND date(date_added) = date_added)
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS game_developers (
                game_id INTEGER NOT NULL,
                developer_id INTEGER NOT NULL,
                PRIMARY KEY (game_id, developer_id),
                FOREIGN KEY (game_id) REFERENCES games(game_id) ON DELETE CASCADE,
                FOREIGN KEY (developer_id) REFERENCES developers(developer_id)
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS game_publishers (
                game_id INTEGER NOT NULL,
                publisher_id INTEGER NOT NULL,
                PRIMARY KEY (game_id, publisher_id),
                FOREIGN KEY (game_id) REFERENCES games(game_id) ON DELETE CASCADE,
                FOREIGN KEY (publisher_id) REFERENCES publishers(publisher_id)
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS game_genres (
                game_id INTEGER NOT NULL,
                genre_id INTEGER NOT NULL,
                PRIMARY KEY (game_id, genre_id),
                FOREIGN KEY (game_id) REFERENCES games(game_id) ON DELETE CASCADE,
                FOREIGN KEY (genre_id) REFERENCES genres(genre_id)
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS game_platforms (
                game_id INTEGER NOT NULL,
                platform_id INTEGER NOT NULL,
                PRIMARY KEY (game_id, platform_id),
                FOREIGN KEY (game_id) REFERENCES games(game_id) ON DELETE CASCADE,
                FOREIGN KEY (platform_id) REFERENCES platforms(platform_id)
            )
            """
        };

        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            for (String sql : tables) {
                statement.execute(sql);
            }

            statement.executeUpdate("""
                INSERT INTO statuses(name)
                SELECT 'Backlog' WHERE NOT EXISTS
                    (SELECT 1 FROM statuses WHERE name = 'Backlog')
                UNION ALL
                SELECT 'Playing' WHERE NOT EXISTS
                    (SELECT 1 FROM statuses WHERE name = 'Playing')
                UNION ALL
                SELECT 'Completed' WHERE NOT EXISTS
                    (SELECT 1 FROM statuses WHERE name = 'Completed')
                UNION ALL
                SELECT 'Dropped' WHERE NOT EXISTS
                    (SELECT 1 FROM statuses WHERE name = 'Dropped')
                """);
        } catch (SQLException e) {
            throw new RuntimeException("Could not initialize the database.", e);
        }
    }
}
