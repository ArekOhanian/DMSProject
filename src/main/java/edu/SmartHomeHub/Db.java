package edu.SmartHomeHub;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
public class Db{
    private static final Properties porp = new Properties();

    static {
        try (InputStream in = Db.class.getResourceAsStream("/db.properties")){
            if(in == null){
                throw new IllegalStateException("db.properties not found. Copy db.properties.example to" + 
                "src/main/resources/db.propertires and fill in your MySQL deatails");
            }
            porp.load(in);
        }catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static Connection get() throws SQLException{
        return DriverManager.getConnection(
            porp.getProperty("url"),
            porp.getProperty("user"),
            porp.getProperty("password")
        );
    }
}