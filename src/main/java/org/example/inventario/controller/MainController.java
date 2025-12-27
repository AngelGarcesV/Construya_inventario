package org.example.inventario.controller;
import javafx.scene.layout.VBox;
import javafx.scene.layout.BorderPane;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.example.inventario.models.Product;
import org.example.inventario.service.InventoryService;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import javafx.stage.Stage;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;

public class MainController {
    private void showTableView() {
        contentArea.getChildren().clear();
        // El VBox que contiene la tabla es el primer hijo de contentArea en el FXML original
        // Lo reconstruimos aquí para mostrar la tabla y los filtros
        VBox tableBox = new VBox();
        tableBox.setSpacing(10);
        // Filtros y título
        VBox filters = new VBox();
        filters.setSpacing(5);
        javafx.scene.layout.HBox searchBox = new javafx.scene.layout.HBox(10);
        searchBox.getChildren().addAll(
            new javafx.scene.control.Label("Buscar por ID:"),
            searchIdField,
            new javafx.scene.control.Label("Buscar por nombre:"),
            searchNameField
        );
        filters.getChildren().addAll(
            new javafx.scene.control.Label("Lista de Productos"),
            searchBox
        );
        tableBox.getChildren().add(filters);
        tableBox.getChildren().add(productTable);
        contentArea.getChildren().add(tableBox);
    }
    @FXML
    private VBox contentArea;
    @FXML
    private TableView<Product> productTable;
    @FXML
    private TableColumn<Product, Long> colId;
    @FXML
    private TableColumn<Product, String> colName;
    @FXML
    private TableColumn<Product, Integer> colQty;
    @FXML
    private TableColumn<Product, BigDecimal> colPrice;
    @FXML
    private TextField searchNameField;
    @FXML
    private TextField searchIdField;

    private final InventoryService inventoryService = new InventoryService();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getId()));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colQty.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getQuantity()));
        colPrice.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPrice()));
        
        // Configurar que la tabla use todo el ancho disponible
        productTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        // Configurar búsqueda en tiempo real
        searchNameField.textProperty().addListener((observable, oldValue, newValue) -> {
            performSearch();
        });
        searchIdField.textProperty().addListener((observable, oldValue, newValue) -> {
            performSearch();
        });
        showTableView();
        refreshTable();
    }

    private void performSearch() {
        String name = searchNameField.getText();
        String idText = searchIdField.getText();
        
        if ((name == null || name.trim().isEmpty()) && (idText == null || idText.trim().isEmpty())) {
            refreshTable();
            return;
        }
        
        if (idText != null && !idText.trim().isEmpty()) {
            try {
                Long id = Long.parseLong(idText.trim());
                productTable.setItems(FXCollections.observableArrayList(
                    inventoryService.listAll().stream()
                        .filter(p -> p.getId().equals(id))
                        .collect(java.util.stream.Collectors.toList())
                ));
                return;
            } catch (NumberFormatException e) {
                // Si no es un número válido, ignorar y buscar por nombre
            }
        }
        
        productTable.setItems(FXCollections.observableArrayList(
            inventoryService.search(name != null ? name : "")
        ));
    }

    private void refreshTable() {
    productTable.setItems(FXCollections.observableArrayList(inventoryService.listAll()));
    }

    private void showError(String title, String message) {

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    protected void onImportExcel(ActionEvent e) {
        Window w = productTable.getScene().getWindow();
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel files", "*.xlsx", "*.xls"));
        File f = fc.showOpenDialog(w);
        if (f != null) {
            try {
                inventoryService.importFromExcel(f);
                refreshTable();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    @FXML
    protected void onNewProduct(ActionEvent e) {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/org/example/inventario/product-form.fxml"));
            BorderPane form = loader.load();
            ProductFormController controller = loader.getController();
            controller.setOnClose(() -> {
                showTableView();
                refreshTable();
            });
            contentArea.getChildren().clear();
            contentArea.getChildren().add(form);
        } catch (Exception ex) {
            ex.printStackTrace();
            showError("Error", "No se pudo abrir el formulario de producto");
        }
    }

    @FXML
    protected void onEditProduct(ActionEvent e) {
        Product sel = productTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showError("Advertencia", "Debe de seleccionar un producto");
            return;
        }
        
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/org/example/inventario/product-form.fxml"));
            BorderPane form = loader.load();
            ProductFormController controller = loader.getController();
            controller.setProduct(sel);
            controller.setOnClose(() -> {
                showTableView();
                refreshTable();
            });
            contentArea.getChildren().clear();
            contentArea.getChildren().add(form);
        } catch (Exception ex) {
            ex.printStackTrace();
            showError("Error", "No se pudo abrir el formulario de producto");
        }
    }

    @FXML
    protected void onDeleteProduct(ActionEvent e) {
        Product sel = productTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showError("Advertencia", "Debe de seleccionar un producto");
            return;
        }
        
        // Confirmación antes de eliminar
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirmar eliminación");
        confirmAlert.setHeaderText(null);
        confirmAlert.setContentText("¿Está seguro que desea eliminar el producto '" + sel.getName() + "'?\nEsta acción no se puede deshacer.");
        
        if (confirmAlert.showAndWait().orElse(javafx.scene.control.ButtonType.CANCEL) != javafx.scene.control.ButtonType.OK) {
            return;
        }
        
        inventoryService.delete(sel.getId());
        refreshTable();
    }

    @FXML
    protected void onCreateSale(ActionEvent e) {
        try {
            Stage stage = (Stage) productTable.getScene().getWindow();
            boolean wasFullScreen = stage.isFullScreen();
            javafx.scene.Parent root = new javafx.fxml.FXMLLoader(
                getClass().getResource("/org/example/inventario/sale-view.fxml")).load();
            Scene scene = stage.getScene();
            scene.setRoot(root);
            if (wasFullScreen) {
                javafx.application.Platform.runLater(() -> stage.setFullScreen(true));
            }
        } catch (IOException ex) {
            ex.printStackTrace();
            showError("Error", "No se pudo abrir la vista de ventas");
        }
    }

    @FXML
    protected void onViewSales(ActionEvent e) {
        try {
            Stage stage = (Stage) productTable.getScene().getWindow();
            boolean wasFullScreen = stage.isFullScreen();
            javafx.scene.Parent root = new javafx.fxml.FXMLLoader(
                getClass().getResource("/org/example/inventario/sales-history-view.fxml")).load();
            Scene scene = stage.getScene();
            scene.setRoot(root);
            if (wasFullScreen) {
                javafx.application.Platform.runLater(() -> stage.setFullScreen(true));
            }
        } catch (IOException ex) {
            ex.printStackTrace();
            showError("Error", "No se pudo abrir el historial de ventas");
        }
    }

    @FXML
    protected void onShowReports(ActionEvent e) {
        try {
            Stage stage = (Stage) productTable.getScene().getWindow();
            boolean wasFullScreen = stage.isFullScreen();
            javafx.scene.Parent root = new javafx.fxml.FXMLLoader(
                getClass().getResource("/org/example/inventario/reports-view.fxml")).load();
            Scene scene = stage.getScene();
            scene.setRoot(root);
            if (wasFullScreen) {
                javafx.application.Platform.runLater(() -> stage.setFullScreen(true));
            }
        } catch (IOException ex) {
            ex.printStackTrace();
            showError("Error", "No se pudo abrir la vista de reportes");
        }
    }
}
