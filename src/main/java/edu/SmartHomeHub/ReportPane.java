package edu.SmartHomeHub;

import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.sql.*;

public class ReportPane extends BorderPane{

    public final Connection conn;
    private final TableView<ObservableList<String>> table = new TableView<>();
    private final ComboBox<String> selector = new ComboBox<>();

    public static final String[] NAMES = {
        "Events per device category per month",
        "Readings per device",
        "Average readings per device (overall)",
        "Top 10 devices by events",
        "Customers by highest monthly cost",
        "Number of automation rules per customer"
    };

        private static final String[] QUERIES = {

        "SELECT d.CATEGORY, DATE_FORMAT(e.`TIMESTAMP`, '%Y-%m') AS EVENT_MONTH, COUNT(*) AS EVENTS " +
        "FROM EVENT e JOIN DEVICE d ON e.DID = d.DID " +
        "GROUP BY d.CATEGORY, EVENT_MONTH " +
        "ORDER BY EVENT_MONTH, d.CATEGORY",

        "SELECT d.DID, d.DEVNAME, COUNT(r.READID) AS READINGS " +
        "FROM DEVICE d LEFT JOIN READING r ON r.DID = d.DID " +
        "GROUP BY d.DID, d.DEVNAME " +
        "ORDER BY READINGS DESC",

        "SELECT ROUND(AVG(t.CNT), 2) AS AVG_READINGS_PER_DEVICE FROM (" +
        "  SELECT d.DID, COUNT(r.READID) AS CNT " +
        "  FROM DEVICE d LEFT JOIN READING r ON r.DID = d.DID " +
        "  GROUP BY d.DID) t",

        "SELECT d.DID, d.DEVNAME, d.CATEGORY, COUNT(*) AS EVENTS " +
        "FROM DEVICE d JOIN EVENT e ON e.DID = d.DID " +
        "GROUP BY d.DID, d.DEVNAME, d.CATEGORY " +
        "ORDER BY EVENTS DESC, d.DID " +
        "LIMIT 10",

        "SELECT c.CID, c.NAME, COUNT(h.HID) AS HUBS, COALESCE(SUM(p.COST), 0) AS MONTHLY_COST " +
        "FROM CUSTOMER c " +
        "LEFT JOIN HUB h ON h.CID = c.CID " +
        "LEFT JOIN PLAN p ON p.PID = h.PID " +
        "GROUP BY c.CID, c.NAME " +
        "ORDER BY MONTHLY_COST DESC",

        "SELECT c.CID, c.NAME, COUNT(r.RID) AS RULES " +
        "FROM CUSTOMER c " +
        "LEFT JOIN HUB h ON h.CID = c.CID " +
        "LEFT JOIN `RULE` r ON r.HID = h.HID " +
        "GROUP BY c.CID, c.NAME " +
        "ORDER BY RULES DESC"
    };

    public ReportPane(Connection conn) {
        this.conn = conn;

        selector.getItems().addAll(NAMES);
        selector.getSelectionModel().selectFirst();
        selector.setPrefWidth(340);

        Button run = new Button("Run Report");
        run.setOnAction(e -> runReport());

        HBox top = new HBox(8, new Label("Report:"), selector, run);
        top.setPadding(new Insets(10));
        setTop(top);
        setCenter(table);
        table.setPlaceholder(new Label("No rows to show"));

        runReport();
    }


    private void runReport() {
        int i = selector.getSelectionModel().getSelectedIndex();
        if (i < 0) return;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(QUERIES[i])) {
            Util.fill(table, rs);
        } catch (SQLException ex) {
            Util.error(ex.getMessage());
        }
    }
}
