package edu.SmartHomeHub;

import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.sql.*;

public class DevicePane extends BorderPane{
    private final Connection conn;
    private final TableView<ObservableList<String>> table = new TableView<>();
    private final TextField name = new TextField();
    private final TextField category = new TextField(); 
    private final TextField hub = new TextField();
    private final ComboBox<String> status = new ComboBox<>();

    public DevicePane(Connection conn){
        this.conn = conn;

        name.setPromptText("Device Name");
        category.setPromptText("camera / lock / thermostat / other");
        hub.setPromptText("Hub ID");
        status.getItems().addAll("online", "offline");
        status.setValue("offline");

        Button add = new Button("Add");
        Button update = new Button("Update");
        Button remove = new Button("Remove");
        Button showAll = new Button("Show Devices");
        Button events = new Button("Events(Selected)");
        Button allEvents = new Button("All Events");

        HBox form = new HBox(8, name, category, hub, status, add, update, remove);
        HBox views = new HBox(8, showAll, events, allEvents);
        form.setPadding(new Insets(10));
        views.setPadding(new Insets(0, 10, 10, 10));
        setTop(new VBox(form, views));
        setCenter(table);

        add.setOnAction(e -> addDevice());
        update.setOnAction(e -> updateDevice());
        remove.setOnAction(e -> removeDevice());
        showAll.setOnAction(e -> loadDevices());
        events.setOnAction(e -> loadEvents(true));
        allEvents.setOnAction(e -> loadEvents(false));

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, row) -> {
            if(row != null && row.size() >= 6 && table.getColumns().size() == 6){
                name.setText(row.get(1));
                status.setValue(row.get(2));
                category.setText(row.get(3));
                hub.setText(row.get(4));
            }
        });

        loadDevices();
    }

    private void loadDevices(){
        String sql ="SELECT d.DID, d.DEVNAME, d.STATUS, d.CATEGORY, h.HID, h.LOCATION " +
                    "FROM DEVICE d JOIN HUB h ON d.HID = h.HID ORDER BY d.DID";
        try(Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)){
            Util.fill(table, rs);
        } catch (SQLException ex) {
            Util.error(ex.getMessage());
        }
    }

    private void loadEvents(boolean selectedOnly){
        String sql ="SELECT e.EID, d.DID, d.DEVNAME, e.`TIMESTAMP`, e.DESCRIPTION " 
                    + "FROM EVENT e JOIN DEVICE d ON e.DID = d.DID ";
        Integer did = null;
        if(selectedOnly){
            ObservableList<String> row = table.getSelectionModel().getSelectedItem();
            if(row == null || table.getColumns().size() != 6) {
                Util.error("Please Select a Device first");
                return;
            }
            did = Integer.parseInt(row.get(0));
            sql += "WHERE d.DID = ? ";
        } 
        sql += "ORDER BY e. `TIMESTAMP` DESC";

        try(PreparedStatement ps = conn.prepareStatement(sql)){
            if(did != null){
                ps.setInt(1, did);
            }
            try(ResultSet rs = ps.executeQuery()) {
                Util.fill(table, rs);
            }
        } catch (SQLException ex) {
            Util.error(ex.getMessage());
        }
    }

    private void addDevice(){
        String cat = category.getText().trim().toLowerCase();
        try{
            conn.setAutoCommit(false);
            int id = Util.nextId(conn, "DEVICE", "DID");

            try(PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO DEVICE (DID, STATUS, CATEGORY, DEVNAME, HID) VALUES (?,?,?,?,?)")) {
                ps.setInt(1, id);
                ps.setString(2, status.getValue());
                ps.setString(3, cat);
                ps.setString(4, name.getText().trim());
                ps.setInt(5, Integer.parseInt(hub.getText().trim()));
                ps.executeUpdate();
            }

            switch(cat){
                case "camera" -> {
                    try(PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO S_CAMERA (SCID, RESOLUTION, VIEWFIELD) VALUES (?,?,?)"))
                    {
                        ps.setInt(1, id);
                        ps.setString(2, "1920x1080");
                        ps.setBigDecimal(3, new BigDecimal("120.00"));
                        ps.executeUpdate();
                    }
                }
                case "lock" -> {
                    try(PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO S_LOCK (SLID, LOCKTYPE, BATTERYLEVEL) VALUES (?,?,?)"))
                    {
                        ps.setInt(1, id);
                        ps.setString(2, "Deadbolt");
                        ps.setBigDecimal(3, new BigDecimal("100.00"));
                        ps.executeUpdate();
                    }
                }
                case "thermostat" -> {
                    try(PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO THERMOSTAT (THID, MINTEMP, MAXTEMP) VALUES (?,?,?)"))
                    {
                        ps.setInt(1, id);
                        ps.setBigDecimal(2, new BigDecimal("10.00"));
                        ps.setBigDecimal(3, new BigDecimal("100.00"));
                        ps.executeUpdate();
                    }
                }

                default -> {}
            }
            conn.commit();
            loadDevices();
        } catch (SQLException | NumberFormatException ex){
            rollback();
            Util.error(ex.getMessage());
        } finally {
            autoCommitOn();
        }
    }

    private void updateDevice(){
        ObservableList<String> row = table.getSelectionModel().getSelectedItem();
        if(row == null || table.getColumns().size() != 6){
            Util.error("Please select a device first");
            return;
        }

        String sql = "UPDATE DEVICE SET DEVNAME=?, STATUS=?, HID=? WHERE DID=?";
        try(PreparedStatement ps = conn.prepareStatement(sql)){
            ps.setString(1, name.getText().trim());
            ps.setString(2, status.getValue());
            ps.setInt(3, Integer.parseInt(hub.getText().trim()));
            ps.setInt(4, Integer.parseInt(row.get(0)));
            ps.executeUpdate();
            loadDevices();
        } catch (SQLException | NumberFormatException ex){
            Util.error(ex.getMessage());
        }
    }

    private void removeDevice(){
        ObservableList<String> row = table.getSelectionModel().getSelectedItem();
        if(row == null || table.getColumns().size() != 6){
            Util.error("Please select a device first");
            return;
        }

        int did = Integer.parseInt(row.get(0));
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete Device " + did + " and everything that depends on it?");

        if(confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        String[] deletes = {
            "DELETE FROM EXECUTES WHERE AID IN (SELECT AID FROM `ACTION` WHERE DID=?)",
            "DELETE FROM `ACTION` WHERE DID=?",
            "DELETE FROM `IS_ACTIVATED-BY` WHERE TID IN (SELECT TID FROM `TRIGGER` WHERE DID=?)",
            "DELETE FROM `TRIGGER` WHERE DID=?",
            "DELETE FROM READING WHERE DID=?",
            "DELETE FROM EVENT WHERE DID=?",
            "DELETE FROM S_CAMERA WHERE SCID=?",
            "DELETE FROM S_LOCK WHERE SLID=?",
            "DELETE FROM THERMOSTAT WHERE THID=?",
            "DELETE FROM DEVICE WHERE DID=?"          
        };
        try{
            conn.setAutoCommit(false);
            for(String sql: deletes){
                try(PreparedStatement ps = conn.prepareStatement(sql)){
                    ps.setInt(1, did);
                    ps.executeUpdate();
                }
            }
            conn.commit();
            loadDevices();
        } catch (SQLException ex){
            rollback();
            Util.error(ex.getMessage());
        } finally {
            autoCommitOn();
        }
    }

    private void rollback() {
        try { conn.rollback(); } catch (SQLException ignored) { }
    }

    private void autoCommitOn() {
        try { conn.setAutoCommit(true); } catch (SQLException ignored) { }
    }
}
