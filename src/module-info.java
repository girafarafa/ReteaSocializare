module Retea_Socializare {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    opens domain to javafx.base;
    opens ui.controller to javafx.fxml;
    opens app to javafx.graphics, javafx.fxml;

    exports domain;
    exports Service;
    exports Repository;
    exports utils.observer;
    exports util.paging;
    exports ui.controller;
    exports app;
}