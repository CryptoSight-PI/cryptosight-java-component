package school.sptech.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Mysql {

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                Config.get("DB_URL"),
                Config.get("DB_USER"),
                Config.get("DB_PASSWORD")
        );
    }
}
