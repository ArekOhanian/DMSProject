package edu.SmartHomeHub;

import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.sql.*;

public class CustomerPane extends BorderPane {
    private final Connection conn;
    private final TableView<ObservableList<String>> table = new TableView<>();
    private final TextField name = new TextField();
    private final TextField address = new TextField();
    private final TextField email = new TextField();
    private final TextField location = new TextField();
    private final ComboBox<String> plan = new ComboBox<>();

    private String view = "customers"; 
    private Integer selectedCid = null;
    private Integer selectedHid = null;

    public CustomerPane(Connection conn) {
        this.conn = conn;

        name.setPromptText("Customer name");
        address.setPromptText("Address");
        email.setPromptText("Email");
        location.setPromptText("Hub location");
        plan.setPromptText("Plan");
        loadPlans();

        Button add = new Button("Add");
        Button update = new Button("Update");
        Button remove = new Button("Remove");
        Button showCustomers = new Button("Show Customers");
        Button status = new Button("Customer Status");
        Button subsSel = new Button("Subscriptions (selected)");
        Button subsAll = new Button("All Subscriptions");
        Button newSub = new Button("Add Subscription");
        Button changePlan = new Button("Change Plan");
        Button cancelSub = new Button("Cancel Subscription");

        HBox row1 = new HBox(8, name, address, email, add, update, remove);
        HBox row2 = new HBox(8, showCustomers, status, subsSel, subsAll);
        HBox row3 = new HBox(8, new Label("Subscription:"), location, plan, newSub, changePlan, cancelSub);
        row1.setPadding(new Insets(10, 10, 5, 10));
        row2.setPadding(new Insets(0, 10, 5, 10));
        row3.setPadding(new Insets(0, 10, 10, 10));
        setTop(new VBox(row1, row2, row3));
        setCenter(table);
        table.setPlaceholder(new Label("No rows to show"));

        add.setOnAction(e -> addCustomer());
        update.setOnAction(e -> updateCustomer());
        remove.setOnAction(e -> removeCustomer());
        showCustomers.setOnAction(e -> loadCustomers());
        status.setOnAction(e -> loadStatus());
        subsSel.setOnAction(e -> loadSubs(true));
        subsAll.setOnAction(e -> loadSubs(false));
        newSub.setOnAction(e -> addSubscription());
        changePlan.setOnAction(e -> changePlan());
        cancelSub.setOnAction(e -> cancelSubscription());

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, row) -> {
            if (row == null) return;
            switch (view) {
                case "customers" -> {
                    selectedCid = Integer.parseInt(row.get(0));
                    name.setText(nz(row.get(1)));
                    address.setText(nz(row.get(2)));
                    email.setText(nz(row.get(3)));
                }
                case "status" -> selectedCid = Integer.parseInt(row.get(0));
                case "subs" -> {
                    selectedHid = Integer.parseInt(row.get(0));
                    selectedCid = Integer.parseInt(row.get(1));
                    location.setText(nz(row.get(3)));
                }
                default -> { }
            }
        });

        loadCustomers();
    }

    private static String nz(String s) { return s == null ? "" : s; }


    private void loadCustomers() {
        view = "customers";
        run("SELECT CID, NAME, ADDRESS, EMAIL FROM CUSTOMER ORDER BY CID", null);
    }

    private void loadStatus() {
        view = "status";
        run("SELECT c.CID, c.NAME, " +
            "COUNT(DISTINCT h.HID) AS HUBS, " +
            "COUNT(DISTINCT CASE WHEN h.PID IS NOT NULL THEN h.HID END) AS SUBSCRIPTIONS, " +
            "COUNT(DISTINCT d.DID) AS DEVICES, " +
            "COUNT(DISTINCT CASE WHEN d.STATUS = 'online' THEN d.DID END) AS ONLINE, " +
            "COUNT(DISTINCT CASE WHEN d.STATUS = 'offline' THEN d.DID END) AS OFFLINE, " +
            "CASE WHEN COUNT(DISTINCT CASE WHEN h.PID IS NOT NULL THEN h.HID END) > 0 " +
            "THEN 'active' ELSE 'inactive' END AS STATUS " +
            "FROM CUSTOMER c " +
            "LEFT JOIN HUB h ON h.CID = c.CID " +
            "LEFT JOIN DEVICE d ON d.HID = h.HID " +
            "GROUP BY c.CID, c.NAME ORDER BY c.CID", null);
    }

    private void loadSubs(boolean selectedOnly) {
        if (selectedOnly && selectedCid == null) {
            Util.error("Click 'Show Customers' and select a customer first.");
            return;
        }
        view = "subs";
        String sql = "SELECT h.HID, c.CID, c.NAME, h.LOCATION, p.PNAME, p.COST, h.`DATE` " +
                     "FROM HUB h JOIN CUSTOMER c ON h.CID = c.CID " +
                     "LEFT JOIN PLAN p ON h.PID = p.PID " +
                     (selectedOnly ? "WHERE c.CID = ? " : "") +
                     "ORDER BY c.CID, h.HID";
        run(sql, selectedOnly ? selectedCid : null);
    }

    private void run(String sql, Integer param) {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                Util.fill(table, rs);
            }
        } catch (SQLException ex) {
            Util.error(ex.getMessage());
        }
    }


    private void addCustomer() {
        if (name.getText().trim().isEmpty()) { Util.error("Enter a name."); return; }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO CUSTOMER (CID, NAME, ADDRESS, EMAIL) VALUES (?,?,?,?)")) {
            ps.setInt(1, Util.nextId(conn, "CUSTOMER", "CID"));
            ps.setString(2, name.getText().trim());
            ps.setString(3, address.getText().trim());
            ps.setString(4, email.getText().trim());
            ps.executeUpdate();
            loadCustomers();
        } catch (SQLException ex) {
            Util.error(ex.getMessage());
        }
    }

    private void updateCustomer() {
        if (selectedCid == null) { Util.error("Select a customer first."); return; }
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE CUSTOMER SET NAME=?, ADDRESS=?, EMAIL=? WHERE CID=?")) {
            ps.setString(1, name.getText().trim());
            ps.setString(2, address.getText().trim());
            ps.setString(3, email.getText().trim());
            ps.setInt(4, selectedCid);
            ps.executeUpdate();
            loadCustomers();
        } catch (SQLException ex) {
            Util.error(ex.getMessage());
        }
    }

    private void removeCustomer() {
        if (selectedCid == null) { Util.error("Select a customer first."); return; }
        int cid = selectedCid;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete customer " + cid + " and all of their hubs, devices, rules and events?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        String hubs  = "(SELECT HID FROM HUB WHERE CID=?)";
        String devs  = "(SELECT DID FROM DEVICE WHERE HID IN " + hubs + ")";
        String rules = "(SELECT RID FROM `RULE` WHERE HID IN " + hubs + ")";
        String[] deletes = {
            "DELETE FROM EXECUTES WHERE RID IN " + rules,
            "DELETE FROM `IS_ACTIVATED-BY` WHERE RID IN " + rules,
            "DELETE FROM EXECUTES WHERE AID IN (SELECT AID FROM `ACTION` WHERE DID IN " + devs + ")",
            "DELETE FROM `IS_ACTIVATED-BY` WHERE TID IN (SELECT TID FROM `TRIGGER` WHERE DID IN " + devs + ")",
            "DELETE FROM `RULE` WHERE HID IN " + hubs,
            "DELETE FROM `ACTION` WHERE DID IN " + devs,
            "DELETE FROM `TRIGGER` WHERE DID IN " + devs,
            "DELETE FROM READING WHERE DID IN " + devs,
            "DELETE FROM EVENT WHERE DID IN " + devs,
            "DELETE FROM S_CAMERA WHERE SCID IN " + devs,
            "DELETE FROM S_LOCK WHERE SLID IN " + devs,
            "DELETE FROM THERMOSTAT WHERE THID IN " + devs,
            "DELETE FROM DEVICE WHERE HID IN " + hubs,
            "DELETE FROM HUB WHERE CID=?",
            "DELETE FROM CUSTOMER WHERE CID=?"
        };
        try {
            conn.setAutoCommit(false);
            for (String sql : deletes) {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, cid);
                    ps.executeUpdate();
                }
            }
            conn.commit();
            selectedCid = null;
            selectedHid = null;
            loadCustomers();
        } catch (SQLException ex) {
            try { conn.rollback(); } catch (SQLException ignored) { }
            Util.error(ex.getMessage());
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) { }
        }
    }


    private void loadPlans() {
        plan.getItems().clear();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT PID, PNAME, COST FROM PLAN ORDER BY PID")) {
            while (rs.next()) {
                plan.getItems().add(rs.getInt(1) + " - " + rs.getString(2) + " ($" + rs.getBigDecimal(3) + ")");
            }
        } catch (SQLException ex) {
            Util.error(ex.getMessage());
        }
    }

    private Integer planId() {
        String v = plan.getValue();
        if (v == null) return null;
        return Integer.parseInt(v.split(" - ")[0].trim());
    }

    private void addSubscription() {
        if (selectedCid == null) { Util.error("Select a customer first."); return; }
        Integer pid = planId();
        if (pid == null) { Util.error("Choose a plan."); return; }
        if (location.getText().trim().isEmpty()) { Util.error("Enter a hub location."); return; }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO HUB (HID, LOCATION, `DATE`, PID, CID) VALUES (?,?,CURDATE(),?,?)")) {
            ps.setInt(1, Util.nextId(conn, "HUB", "HID"));
            ps.setString(2, location.getText().trim());
            ps.setInt(3, pid);
            ps.setInt(4, selectedCid);
            ps.executeUpdate();
            loadSubs(true);
        } catch (SQLException ex) {
            Util.error(ex.getMessage());
        }
    }

    private void changePlan() {
        if (selectedHid == null || !view.equals("subs")) {
            Util.error("Click 'Subscriptions', then select a hub row first.");
            return;
        }
        Integer pid = planId();
        if (pid == null) { Util.error("Choose a plan."); return; }
        try (PreparedStatement ps = conn.prepareStatement("UPDATE HUB SET PID=? WHERE HID=?")) {
            ps.setInt(1, pid);
            ps.setInt(2, selectedHid);
            ps.executeUpdate();
            loadSubs(true);
        } catch (SQLException ex) {
            Util.error(ex.getMessage());
        }
    }

    private void cancelSubscription() {
        if (selectedHid == null || !view.equals("subs")) {
            Util.error("Click 'Subscriptions', then select a hub row first.");
            return;
        }
        try (PreparedStatement ps = conn.prepareStatement("UPDATE HUB SET PID=NULL WHERE HID=?")) {
            ps.setInt(1, selectedHid);
            ps.executeUpdate();
            loadSubs(true);
        } catch (SQLException ex) {
            Util.error(ex.getMessage());
        }
    }
}