package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConnectionFactory {

    // Dados do seu banco remoto no FreeSQLdatabase
    private static final String URL = "jdbc:mysql://sql10.freesqldatabase.com:3306/sql10841553";
    private static final String USER = "sql10841553";
    private static final String PASSWORD = "aXdYAtBSt7";

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(URL, USER, PASSWORD);
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver JDBC do MySQL não encontrado.", e);
        }
    }
}