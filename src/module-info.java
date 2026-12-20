module Retea_Socializare {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    opens app to javafx.fxml;
    opens ui.controller to javafx.fxml;
    opens domain to javafx.base;
    opens domain.reports to javafx.base;
    opens Service;

    exports domain;
    exports domain.Exceptions;
    exports Service;
    exports Repository;
    exports utils.observer;
    exports util.paging;
    exports ui.controller;
    exports app;
    exports domain.reports;
}