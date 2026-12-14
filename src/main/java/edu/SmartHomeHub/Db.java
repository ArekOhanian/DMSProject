package edu.SmartHomeHub;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
public class Db{
    private static final String URL = "jdbc:mysql://localhost:3308/dbmsproject?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String USER = "root";
    private static final String Password = "Gaming";

    public static Connection get() throws SQLException{
        return DriverManager.getConnection(URL, USER, Password);
    }
}