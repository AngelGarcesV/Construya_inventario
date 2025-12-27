module org.example.inventario {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.base;
    requires transitive javafx.graphics;
    requires java.sql;
    requires transitive jakarta.persistence;
    requires org.hibernate.orm.core;
    requires org.apache.poi.ooxml;
    requires org.apache.logging.log4j;
    requires org.kordamp.bootstrapfx.core;
    requires io;
    requires kernel;
    requires layout;
    requires java.desktop;

    opens org.example.inventario to javafx.fxml;
    opens org.example.inventario.controller to javafx.fxml;
    opens org.example.inventario.models to org.hibernate.orm.core;
    opens org.example.inventario.repository;
    opens org.example.inventario.service;

    exports org.example.inventario;
    exports org.example.inventario.controller;
    exports org.example.inventario.models;
    exports org.example.inventario.repository;
    exports org.example.inventario.service;
}
