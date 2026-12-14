package edu.SmartHomeHub;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
public class Db{
    private static final 

    public static Connection get() throws SQLException{
        return DriverManager.getConnection(URL, USER, Password);
    }
}