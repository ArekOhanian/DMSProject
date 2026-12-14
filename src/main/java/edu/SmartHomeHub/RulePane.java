package edu.SmartHomeHub;

import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RulePane extends BorderPane {
    private final Connection conn;
    private final TableView<ObservableList<String>> table = new TableView<>();

    private final TextField ruleName = new TextField();
    private final TextField ruleHub = new TextField();
    private final ComboBox<String> customer = new ComboBox<>();
    private final TextField trigCond = new TextField();
    private final TextField trigDev = new TextField();
    private final TextField actType = new TextField();
    private final TextField actDev = new TextField();
    private final Label context = new Label("Select a rule to manage its triggers and actions.");

    private String view = "rules";
    private Integer currentRid = null;
    private Integer selectedTid = null;
    private Integer selectedAid = null;

    public RulePane(Connection conn) {
        this.conn = conn;

        ruleName.setPromptText("Rule name");
        ruleHub.setPromptText("Hub ID");
        customer.setPromptText("Customer");
        trigCond.setPromptText("Condition (e.g. Motion detected)");
        trigDev.setPromptText("Device ID (optional)");
        actType.setPromptText("Action (e.g. Lock door)");
        actDev.setPromptText("Device ID (optional)");
        loadCustomers();

        Button addRule = new Button("Add Rule");
        Button updateRule = new Button("Update Rule");
        Button removeRule = new Button("Remove Rule");
        Button allRules = new Button("Show All Rules");
        Button custRules = new Button("Rules for Customer");
        Button showTrig = new Button("Triggers (selected rule)");
        Button showAct = new Button("Actions (selected rule)");
        Button addTrig = new Button("Add Trigger");
        Button removeTrig = new Button("Remove Trigger");
        Button addAct = new Button("Add Action");
        Button removeAct = new Button("Remove Action");

        FlowPane row1 = new FlowPane(8, 8, ruleName, ruleHub, addRule, updateRule, removeRule);
        FlowPane row2 = new FlowPane(8, 8, allRules, customer, custRules, showTrig, showAct);
        FlowPane row3 = new FlowPane(8, 8, new Label("Trigger:"), trigCond, trigDev, addTrig, removeTrig);
        FlowPane row4 = new FlowPane(8, 8, new Label("Action:"), actType, actDev, addAct, removeAct);
        row1.setPadding(new Insets(10, 10, 4, 10));
        row2.setPadding(new Insets(0, 10, 4, 10));
        row3.setPadding(new Insets(0, 10, 4, 10));
        row4.setPadding(new Insets(0, 10, 4, 10));
        context.setPadding(new Insets(0, 10, 8, 10));
        setTop(new VBox(row1, row2, row3, row4, context));
        setCenter(table);
        table.setPlaceholder(new Label("No rows to show"));

        addRule.setOnAction(e -> addRule());
        updateRule.setOnAction(e -> updateRule());
        removeRule.setOnAction(e -> removeRule());
        allRules.setOnAction(e -> loadRules(null));
        custRules.setOnAction(e -> {
            Integer cid = customerId();
            if (cid == null) { Util.error("Choose a customer first."); return; }
            loadRules(cid);
        });
        showTrig.setOnAction(e -> loadTriggers());
        showAct.setOnAction(e -> loadActions());
        addTrig.setOnAction(e -> addTrigger());
        removeTrig.setOnAction(e -> removeTrigger());
        addAct.setOnAction(e -> addAction());
        removeAct.setOnAction(e -> removeAction());

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, row) -> {
            if (row == null) return;
            switch (view) {
                case "rules" -> {
                    currentRid = Integer.parseInt(row.get(0));
                    ruleName.setText(nz(row.get(1)));
                    ruleHub.setText(nz(row.get(2)));
                    context.setText("Selected rule " + currentRid + ": " + nz(row.get(1)));
                }
                case "triggers" -> selectedTid = Integer.parseInt(row.get(0));
                case "actions" -> selectedAid = Integer.parseInt(row.get(0));
                default -> { }
            }
        });

        loadRules(null);
    }

    private static String nz(String s) { return s == null ? "" : s; }


    private void loadRules(Integer cid) {
        view = "rules";
        String sql = "SELECT r.RID, r.RNAME, h.HID, h.LOCATION, c.CID, c.NAME AS CUSTOMER " +
                     "FROM `RULE` r JOIN HUB h ON r.HID = h.HID " +
                     "JOIN CUSTOMER c ON h.CID = c.CID " +
                     (cid != null ? "WHERE c.CID = ? " : "") +
                     "ORDER BY r.RID";
        run(sql, cid);
    }

    private void loadTriggers() {
        if (currentRid == null) { Util.error("Show rules and select a rule first."); return; }
        view = "triggers";
        selectedTid = null;
        context.setText("Triggers of rule " + currentRid);
        run("SELECT t.TID, t.`CONDITION`, t.DID, d.DEVNAME " +
            "FROM `TRIGGER` t JOIN `IS_ACTIVATED-BY` ia ON ia.TID = t.TID " +
            "LEFT JOIN DEVICE d ON d.DID = t.DID " +
            "WHERE ia.RID = ? ORDER BY t.TID", currentRid);
    }

    private void loadActions() {
        if (currentRid == null) { Util.error("Show rules and select a rule first."); return; }
        view = "actions";
        selectedAid = null;
        context.setText("Actions of rule " + currentRid);
        run("SELECT a.AID, a.ACTIONTYPE, a.DID, d.DEVNAME " +
            "FROM `ACTION` a JOIN EXECUTES x ON x.AID = a.AID " +
            "LEFT JOIN DEVICE d ON d.DID = a.DID " +
            "WHERE x.RID = ? ORDER BY a.AID", currentRid);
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


    private void loadCustomers() {
        customer.getItems().clear();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT CID, NAME FROM CUSTOMER ORDER BY CID")) {
            while (rs.next()) customer.getItems().add(rs.getInt(1) + " - " + rs.getString(2));
        } catch (SQLException ex) {
            Util.error(ex.getMessage());
        }
    }

    private Integer customerId() {
        String v = customer.getValue();
        return v == null ? null : Integer.parseInt(v.split(" - ")[0].trim());
    }


    private void addRule() {
        if (ruleName.getText().trim().isEmpty()) { Util.error("Enter a rule name."); return; }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO `RULE` (RID, RNAME, HID) VALUES (?,?,?)")) {
            ps.setInt(1, Util.nextId(conn, "`RULE`", "RID"));
            ps.setString(2, ruleName.getText().trim());
            ps.setInt(3, Integer.parseInt(ruleHub.getText().trim()));
            ps.executeUpdate();
            loadRules(null);
        } catch (SQLException | NumberFormatException ex) {
            Util.error(ex.getMessage());
        }
    }

    private void updateRule() {
        if (currentRid == null) { Util.error("Select a rule first."); return; }
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE `RULE` SET RNAME=?, HID=? WHERE RID=?")) {
            ps.setString(1, ruleName.getText().trim());
            ps.setInt(2, Integer.parseInt(ruleHub.getText().trim()));
            ps.setInt(3, currentRid);
            ps.executeUpdate();
            loadRules(null);
        } catch (SQLException | NumberFormatException ex) {
            Util.error(ex.getMessage());
        }
    }

    private void removeRule() {
        if (currentRid == null) { Util.error("Select a rule first."); return; }
        int rid = currentRid;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete rule " + rid + " and its triggers and actions?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try {
            conn.setAutoCommit(false);
            List<Integer> tids = ids("SELECT TID FROM `IS_ACTIVATED-BY` WHERE RID=?", rid);
            List<Integer> aids = ids("SELECT AID FROM EXECUTES WHERE RID=?", rid);
            exec("DELETE FROM `IS_ACTIVATED-BY` WHERE RID=?", rid);
            exec("DELETE FROM EXECUTES WHERE RID=?", rid);
            exec("DELETE FROM `RULE` WHERE RID=?", rid);
            for (int t : tids) dropTriggerIfOrphan(t);
            for (int a : aids) dropActionIfOrphan(a);
            conn.commit();
            currentRid = null;
            context.setText("Select a rule to manage its triggers and actions.");
            loadRules(null);
        } catch (SQLException ex) {
            rollback();
            Util.error(ex.getMessage());
        } finally {
            autoCommitOn();
        }
    }


    private void addTrigger() {
        if (currentRid == null) { Util.error("Show rules and select a rule first."); return; }
        if (trigCond.getText().trim().isEmpty()) { Util.error("Enter a condition."); return; }
        try {
            conn.setAutoCommit(false);
            int tid = Util.nextId(conn, "`TRIGGER`", "TID");
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO `TRIGGER` (TID, `CONDITION`, DID) VALUES (?,?,?)")) {
                ps.setInt(1, tid);
                ps.setString(2, trigCond.getText().trim());
                Integer did = optionalInt(trigDev.getText());
                if (did == null) ps.setNull(3, Types.INTEGER); else ps.setInt(3, did);
                ps.executeUpdate();
            }
            exec("INSERT INTO `IS_ACTIVATED-BY` (TID, RID) VALUES (?,?)", tid, currentRid);
            conn.commit();
            loadTriggers();
        } catch (SQLException | NumberFormatException ex) {
            rollback();
            Util.error(ex.getMessage());
        } finally {
            autoCommitOn();
        }
    }

    private void removeTrigger() {
        if (!view.equals("triggers") || selectedTid == null || currentRid == null) {
            Util.error("Click 'Triggers (selected rule)', then select a trigger row.");
            return;
        }
        try {
            conn.setAutoCommit(false);
            exec("DELETE FROM `IS_ACTIVATED-BY` WHERE TID=? AND RID=?", selectedTid, currentRid);
            dropTriggerIfOrphan(selectedTid);
            conn.commit();
            loadTriggers();
        } catch (SQLException ex) {
            rollback();
            Util.error(ex.getMessage());
        } finally {
            autoCommitOn();
        }
    }



    private void addAction() {
        if (currentRid == null) { Util.error("Show rules and select a rule first."); return; }
        if (actType.getText().trim().isEmpty()) { Util.error("Enter an action."); return; }
        try {
            conn.setAutoCommit(false);
            int aid = Util.nextId(conn, "`ACTION`", "AID");
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO `ACTION` (AID, ACTIONTYPE, DID) VALUES (?,?,?)")) {
                ps.setInt(1, aid);
                ps.setString(2, actType.getText().trim());
                Integer did = optionalInt(actDev.getText());
                if (did == null) ps.setNull(3, Types.INTEGER); else ps.setInt(3, did);
                ps.executeUpdate();
            }
            exec("INSERT INTO EXECUTES (AID, RID) VALUES (?,?)", aid, currentRid);
            conn.commit();
            loadActions();
        } catch (SQLException | NumberFormatException ex) {
            rollback();
            Util.error(ex.getMessage());
        } finally {
            autoCommitOn();
        }
    }

    private void removeAction() {
        if (!view.equals("actions") || selectedAid == null || currentRid == null) {
            Util.error("Click 'Actions (selected rule)', then select an action row.");
            return;
        }
        try {
            conn.setAutoCommit(false);
            exec("DELETE FROM EXECUTES WHERE AID=? AND RID=?", selectedAid, currentRid);
            dropActionIfOrphan(selectedAid);
            conn.commit();
            loadActions();
        } catch (SQLException ex) {
            rollback();
            Util.error(ex.getMessage());
        } finally {
            autoCommitOn();
        }
    }


    private void dropTriggerIfOrphan(int tid) throws SQLException {
        exec("DELETE FROM `TRIGGER` WHERE TID=? AND NOT EXISTS " +
             "(SELECT 1 FROM `IS_ACTIVATED-BY` WHERE TID=?)", tid, tid);
    }

    private void dropActionIfOrphan(int aid) throws SQLException {
        exec("DELETE FROM `ACTION` WHERE AID=? AND NOT EXISTS " +
             "(SELECT 1 FROM EXECUTES WHERE AID=?)", aid, aid);
    }

    private int exec(String sql, int... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setInt(i + 1, params[i]);
            return ps.executeUpdate();
        }
    }

    private List<Integer> ids(String sql, int param) throws SQLException {
        List<Integer> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(rs.getInt(1));
            }
        }
        return list;
    }

    private Integer optionalInt(String s) {
        return s.trim().isEmpty() ? null : Integer.parseInt(s.trim());
    }

    private void rollback() {
        try { conn.rollback(); } catch (SQLException ignored) { }
    }

    private void autoCommitOn() {
        try { conn.setAutoCommit(true); } catch (SQLException ignored) { }
    }
}