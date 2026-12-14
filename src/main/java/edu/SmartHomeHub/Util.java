package edu.SmartHomeHub;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Alert;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.sql.*;

public class Util {
    
    //this is to fill a table with the result set
    public static void fill(TableView<ObservableList<String>> table, ResultSet rs) throws SQLException{
        table.getColumns().clear();
        table.getItems().clear();
        ResultSetMetaData md = rs.getMetaData();
        int n = md.getColumnCount();

        for(int i = 0; i < n; i++){
            final int index = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(md.getColumnLabel(i + 1)); 
            col.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().get(index)));
            table.getColumns().add(col);
        }
        while(rs.next()){
            ObservableList<String> row = FXCollections.observableArrayList();
            for(int i = 1; i <= n; i++){
                row.add(rs.getString(i));
            }
            table.getItems().add(row);
        }
    }

    public static void error(String msg){
        new Alert(Alert.AlertType.ERROR, msg).showAndWait();
    }

    public static void info(String msg){
        new Alert(Alert.AlertType.INFORMATION, msg).showAndWait();
    }

    //Since we did not Auto increment the ID's I need to do it here
    public static int nextId(Connection c, String table, String col) throws SQLException{
        try(Statement st = c.createStatement();
            ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(" + col + "),0)+1 FROM " + table) ){
            rs.next();
            return rs.getInt(1);
        }

    }
}
