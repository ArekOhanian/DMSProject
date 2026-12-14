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

    //this is for the devices
    private final TextField name = new TextField();
    private final TextField hub = new TextField();
    private final ComboBox<String> status = new ComboBox<>();
    private final ComboBox<String> category = new ComboBox<>();

    //this is for the events
    private final TextField eventTime = new TextField();
    private final TextField eventDesc = new TextField();

    private String view = "devices";
    private Integer selectedDid = null;
    private Integer selectedEid= null;

    public DevicePane(Connection conn){
        this.conn = conn;

        name.setPromptText("Device Name");
        category.setPromptText("Category");
        category.getItems().addAll("CAMERA", "SMART_LOCK", "THERMOSTAT");
        hub.setPromptText("Hub ID");
        status.getItems().addAll("ONLINE", "OFFLINE");
        status.setValue("OFFLINE");

        eventTime.setPromptText("yyyy-MM-dd HH:mn:ss (blank = now)");
        eventTime.setPrefWidth(250);
        eventDesc.setPromptText("Event description");
        eventDesc.setPrefWidth(250);

        Button add = new Button("Add");
        Button update = new Button("Update");
        Button remove = new Button("Remove");
        Button showAll = new Button("Show Devices");
        Button events = new Button("Events(Selected)");
        Button allEvents = new Button("All Events");
        Button addEvent = new Button("Add Event");
        Button updateEvent = new Button("Update Event");
        Button removeEvent = new Button("Remove Event");

        FlowPane form = new FlowPane(8, 8, name, category, hub, status, add, update, remove);
        FlowPane views = new FlowPane(8, 8, showAll, events, allEvents);
        FlowPane evForm = new FlowPane(8, 8, new Label("Event:"), eventTime, eventDesc, addEvent, updateEvent, removeEvent);
        form.setPadding(new Insets(10, 10, 4, 10));
        views.setPadding(new Insets(0, 10, 4, 10));
        evForm.setPadding(new Insets(0, 10, 10, 10));
        setTop(new VBox(form, views, evForm));
        setCenter(table);
        table.setPlaceholder(new Label("No rows to show"));

        add.setOnAction(e -> addDevice());
        update.setOnAction(e -> updateDevice());
        remove.setOnAction(e -> removeDevice());
        showAll.setOnAction(e -> loadDevices());
        events.setOnAction(e -> {
            if (selectedDid == null) {
                Util.error("Please select a device first");
                return;
            }
            loadEvents(selectedDid);
        });
        allEvents.setOnAction(e -> loadEvents(null));
        addEvent.setOnAction(e -> addEvent());
        updateEvent.setOnAction(e -> updateEvent());
        removeEvent.setOnAction(e -> removeEvent());

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, row) -> {
            if(row == null) return;
            if(view.equals("devices") && row.size() >= 6){
                selectedDid = Integer.parseInt(row.get(0));
                name.setText(nz(row.get(1)));
                status.setValue(row.get(2));
                category.setValue(row.get(3));
                hub.setText(nz(row.get(4)));
            } else if (view.equals("events") && row.size() >= 5){
                selectedEid = Integer.parseInt(row.get(0));
                selectedDid = Integer.parseInt(row.get(1));
                eventTime.setText(nz(row.get(3)).replaceAll("\\.0+$", ""));
                eventDesc.setText(nz(row.get(4)));
            }
        });

        loadDevices();
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private void loadDevices(){
        view = "devices";
        selectedDid = null;
        selectedEid = null;
        String sql ="SELECT d.DID, d.DEVNAME, d.STATUS, d.CATEGORY, h.HID, h.LOCATION " +
                    "FROM DEVICE d JOIN HUB h ON d.HID = h.HID ORDER BY d.DID";
        try(Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)){
            Util.fill(table, rs);
        } catch (SQLException ex) {
            Util.error(ex.getMessage());
        }
    }

    private void loadEvents(Integer did){
        view = "events";
        selectedEid = null;
        String sql = "SELECT e.EID, d.DID, d.DEVNAME, e.`TIMESTAMP`, e.DESCRIPTION " +
                    "FROM EVENT e JOIN DEVICE d ON e.DID = d.DID " +
                    (did != null ? "WHERE d.DID = ? " : "") +
                    "ORDER BY e.`TIMESTAMP` DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)){
            if (did != null) ps.setInt(1, did);
            try (ResultSet rs = ps.executeQuery()){
                Util.fill(table, rs);
            }
            table.setPlaceholder(new Label(did != null ? "No events recorded for this device " + did : "No events recorded"));
        } catch (SQLException ex){
            Util.error(ex.getMessage());
        }
    }

    private void addEvent(){
        if (selectedDid == null){
            Util.error("Select a device (or one of its events) first");
            return;
        }
        if (eventDesc.getText().trim().isEmpty()){
            Util.error("Enter an event description");
            return;
        }
        try{
            Timestamp ts = parseTime();
            int eid;

            try(PreparedStatement ps = conn.prepareStatement(
            "SELECT COALESCE(MAX(EID),0)+1 FROM EVENT WHERE DID=?")){
                ps.setInt(1, selectedDid);
                    try(ResultSet rs = ps.executeQuery()){
                        rs.next();
                        eid = rs.getInt(1);
                    }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO EVENT (EID, DID, `TIMESTAMP`, DESCRIPTION) VALUES (?,?,?,?)")){
                    ps.setInt(1, eid);
                    ps.setInt(2, selectedDid);
                    ps.setTimestamp(3, ts);
                    ps.setString(4, eventDesc.getText().trim());
                    ps.executeUpdate();
                }
            loadEvents(selectedDid);    
        } catch (SQLException | IllegalArgumentException ex){
            Util.error(ex.getMessage());
        }
    }

    private void updateEvent(){
        if(!view.equals("events") || selectedEid == null || selectedDid == null){
            Util.error("Please select an event");
            return;
        }
        if (eventDesc.getText().trim().isEmpty()){
            Util.error("Please enter an event description");
            return;
        }
        try {
            Timestamp ts = parseTime();
            try(PreparedStatement ps = conn.prepareStatement(
                "UPDATE EVENT SET `TIMESTAMP`=?, DESCRIPTION=? WHERE EID=? AND DID=?"
            )) {
                ps.setTimestamp(1, ts);
                ps.setString(2, eventDesc.getText().trim());
                ps.setInt(3, selectedEid);
                ps.setInt(4, selectedDid);
                ps.executeUpdate();
            }
            loadEvents(selectedDid);

        } catch (SQLException | IllegalArgumentException ex){
            Util.error(ex.getMessage());
        }
    }
    
    private void removeEvent() {
        if(!view.equals("events") || selectedEid == null || selectedDid == null){
            Util.error("Please select an event");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete event" + selectedEid + " of device " + selectedDid + "?");
        if(confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try(PreparedStatement ps = conn.prepareStatement(
            "DELETE FROM EVENT WHERE EID=? AND DID=?")){
                ps.setInt(1, selectedEid);
                ps.setInt(2, selectedDid);
                ps.executeUpdate();
                loadEvents(selectedDid);
            } catch (SQLException ex) {
                Util.error(ex.getMessage());
            }

    }
    private Timestamp parseTime() {
        String t = eventTime.getText().trim();
        if (t.isEmpty()) return new Timestamp(System.currentTimeMillis());
        try {
            return Timestamp.valueOf(t);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Timestamp must look like 2026-12-10 22:00:00");
        }
    }

    private void addDevice(){
        if(category.getValue() == null){
            Util.error("Please Choose a category");
            return;
        }
        String cat = category.getValue().toLowerCase();
        try{
            conn.setAutoCommit(false);
            int id = Util.nextId(conn, "DEVICE", "DID");

            try(PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO DEVICE (DID, STATUS, CATEGORY, DEVNAME, HID) VALUES (?,?,?,?,?)")) {
                ps.setInt(1, id);
                ps.setString(2, status.getValue());
                ps.setString(3, category.getValue());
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
                case "smart_lock" -> {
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
