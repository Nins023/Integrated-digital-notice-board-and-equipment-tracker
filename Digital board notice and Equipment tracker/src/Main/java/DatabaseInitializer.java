
package src.Main.java;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.nio.file.Files;
import java.nio.file.Path;

public class DatabaseInitializer {

    private static final String SERVER_URL =
        "jdbc:mysql://localhost:3306/";

    private static final String DATABASE_NAME =
        "digital_notice_board_db";

    private static final String USER =
        System.getenv("DB_USER");

    private static final String PASSWORD =
        System.getenv("DB_PASSWORD");

    public static void initialize() {

        try {

            // 1. Validate credentials
            if (USER == null || PASSWORD == null) {
                throw new Exception(
                    "Database credentials are not configured."
                );
            }

            // 2. Connect to MySQL server
            System.out.println("Connecting to MySQL...");

            try (Connection conn =
                    DriverManager.getConnection(
                        SERVER_URL, USER, PASSWORD
                    );
                 Statement stmt = conn.createStatement()) {

                // 3. Automatically create database
                stmt.executeUpdate(
                    "CREATE DATABASE IF NOT EXISTS "
                    + DATABASE_NAME
                );

                System.out.println("Database is ready!");
            }

            // 4. Connect to the created database
            try (Connection conn =
                    DriverManager.getConnection(
                        SERVER_URL + DATABASE_NAME,
                        USER,
                        PASSWORD
                    )) {

                // 5. Execute schema.sql
                executeSQLFile(
                    conn,
                    "resources/database/schema.sql"
                );

                System.out.println(
                    "Database tables initialized!"
                );

                // 6. Execute seed.sql
                executeSQLFile(
                    conn,
                    "resources/database/seed.sql"
                );

                System.out.println(
                    "Initial data checked successfully!"
                );
            }

            System.out.println(
                "Database initialization completed!"
            );

        } catch (Exception e) {

            System.out.println(
                "Database initialization failed!"
            );

            e.printStackTrace();

            throw new RuntimeException(
                "Cannot start application without database.",
                e
            );
        }
    }

    private static void executeSQLFile(
        Connection conn,
        String filePath
    ) throws Exception {

        Path path = Path.of(filePath);

        if (!Files.exists(path)) {
            throw new Exception(
                "SQL file not found: " + filePath
            );
        }

        String sql = Files.readString(path);

        if (sql.trim().isEmpty()) {
            System.out.println(
                filePath + " is empty. Skipping."
            );
            return;
        }

        try (Statement stmt = conn.createStatement()) {

            String[] queries = sql.split(";");

            for (String query : queries) {

                query = query.trim();

                if (!query.isEmpty()) {
                    stmt.execute(query);
                }
            }
        }

        System.out.println(
            "Executed: " + filePath
        );
    }
}
