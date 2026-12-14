package edu.SmartHomeHub;

import java.sql.Connection;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;

public class App extends Application {
    private Connection conn;

    @Override
    public void start(Stage stage) throws Exception{
        conn = Db.get();

        TabPane tabs = new TabPane();
        tabs.getTabs().addAll(
            new Tab("Devices & Events", new DevicePane(conn)),
            new Tab("Rules & Automation", new RulePane(conn)),
            new Tab("Customers & Subscriptions", new CustomerPane(conn)),
            new Tab("Reporting", new ReportPane(conn)));

        stage.setTitle("SmartHomeHub");
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        double w = Math.min(1100, screen.getWidth() * 0.95);
        double h = Math.min(650, screen.getHeight() * 0.90);

        stage.setScene(new Scene(tabs, w, h));
        stage.setX(screen.getMinX() + (screen.getWidth() - w) / 2);
        stage.setY(screen.getMinY() + (screen.getHeight() - h) / 2);
        stage.show();
    }

    @Override
    public void stop() throws Exception{
        if (conn != null) conn.close();
    }
}

