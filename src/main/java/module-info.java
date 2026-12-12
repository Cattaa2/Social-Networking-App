module socialnetwork {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.postgresql.jdbc;

    opens gui to javafx.fxml;
    opens domain to javafx.base;
    opens Service;

    exports gui;
}