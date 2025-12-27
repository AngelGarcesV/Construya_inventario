package org.example.inventario.controller;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Stage;
import org.example.inventario.models.Sale;
import org.example.inventario.models.SaleItem;
import org.example.inventario.service.SalesService;
import org.example.inventario.util.InvoicePDFGenerator;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class SalesHistoryController {
    @FXML private TableView<Sale> salesTable;
    @FXML private TableColumn<Sale, Long> colSaleId;
    @FXML private TableColumn<Sale, String> colSaleDate;
    @FXML private TableColumn<Sale, BigDecimal> colSaleTotal;
    
    @FXML private TableView<SaleItem> detailsTable;
    @FXML private TableColumn<SaleItem, String> colDetailProduct;
    @FXML private TableColumn<SaleItem, Integer> colDetailQty;
    @FXML private TableColumn<SaleItem, BigDecimal> colDetailPrice;
    @FXML private TableColumn<SaleItem, BigDecimal> colDetailTotal;
    
    private final SalesService salesService = new SalesService();
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @FXML
    public void initialize() {
        setupSalesTable();
        setupDetailsTable();
        loadSales();
        
        // Listener para mostrar detalles al seleccionar una venta
        salesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                showSaleDetails(newSelection);
            }
        });
    }

    private void setupSalesTable() {
        colSaleId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getId()));
        colSaleDate.setCellValueFactory(c -> new SimpleStringProperty(
            c.getValue().getDateTime().format(dateFormatter)
        ));
        colSaleTotal.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTotal()));
        
        // Configurar que la tabla use todo el ancho disponible
        salesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void setupDetailsTable() {
        colDetailProduct.setCellValueFactory(c -> new SimpleStringProperty(
            c.getValue().getProduct().getName()
        ));
        colDetailQty.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getQuantity()));
        colDetailPrice.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPriceAtSale()));
        colDetailTotal.setCellValueFactory(c -> new SimpleObjectProperty<>(
            c.getValue().getPriceAtSale().multiply(new BigDecimal(c.getValue().getQuantity()))
        ));
        
        // Configurar que la tabla use todo el ancho disponible
        detailsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void loadSales() {
        List<Sale> sales = salesService.listSales();
        salesTable.setItems(FXCollections.observableArrayList(sales));
    }

    private void showSaleDetails(Sale sale) {
        detailsTable.setItems(FXCollections.observableArrayList(sale.getItems()));
    }

    @FXML
    protected void onBack() {
        try {
            Stage stage = (Stage) salesTable.getScene().getWindow();
            boolean wasFullScreen = stage.isFullScreen();
            javafx.scene.Parent root = new javafx.fxml.FXMLLoader(
                getClass().getResource("/org/example/inventario/main-view.fxml")).load();
            Scene scene = stage.getScene();
            scene.setRoot(root);
            if (wasFullScreen) {
                javafx.application.Platform.runLater(() -> stage.setFullScreen(true));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    @FXML
    protected void onGenerateInvoice() {
        Sale selectedSale = salesTable.getSelectionModel().getSelectedItem();
        
        if (selectedSale == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Advertencia");
            alert.setHeaderText("No hay venta seleccionada");
            alert.setContentText("Por favor, seleccione una venta de la tabla para generar la factura.");
            alert.showAndWait();
            return;
        }
        
        // Crear diálogo personalizado para solicitar datos del cliente
        javafx.scene.control.Dialog<javafx.util.Pair<String, javafx.util.Pair<String, String>>> dialog = new javafx.scene.control.Dialog<>();
        dialog.setTitle("Generar Factura");
        dialog.setHeaderText("Factura para la venta #" + selectedSale.getId());
        
        // Botones
        javafx.scene.control.ButtonType okButtonType = new javafx.scene.control.ButtonType("Generar", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(okButtonType, javafx.scene.control.ButtonType.CANCEL);
        
        // Campos del formulario
        javafx.scene.layout.GridPane grid = new javafx.scene.layout.GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20, 150, 10, 10));
        
        javafx.scene.control.TextField nameField = new javafx.scene.control.TextField();
        nameField.setPromptText("Nombre del cliente");
        javafx.scene.control.ComboBox<String> docTypeCombo = new javafx.scene.control.ComboBox<>();
        docTypeCombo.getItems().addAll("C.C.", "C.E.", "NIT", "Pasaporte", "T.I.");
        docTypeCombo.setValue("C.C.");
        javafx.scene.control.TextField docNumberField = new javafx.scene.control.TextField();
        docNumberField.setPromptText("Número de documento");
        
        grid.add(new javafx.scene.control.Label("Nombre:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new javafx.scene.control.Label("Tipo de documento:"), 0, 1);
        grid.add(docTypeCombo, 1, 1);
        grid.add(new javafx.scene.control.Label("Número de documento:"), 0, 2);
        grid.add(docNumberField, 1, 2);
        
        dialog.getDialogPane().setContent(grid);
        
        // Enfocar el campo de nombre
        javafx.application.Platform.runLater(() -> nameField.requestFocus());
        
        // Convertir resultado
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == okButtonType) {
                return new javafx.util.Pair<>(nameField.getText(), 
                    new javafx.util.Pair<>(docTypeCombo.getValue(), docNumberField.getText()));
            }
            return null;
        });
        
        Optional<javafx.util.Pair<String, javafx.util.Pair<String, String>>> result = dialog.showAndWait();
        result.ifPresent(data -> {
            String clientName = data.getKey().trim();
            String docType = data.getValue().getKey();
            String docNumber = data.getValue().getValue().trim();
            
            if (clientName.isEmpty() || docNumber.isEmpty()) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Advertencia");
                alert.setHeaderText("Datos incompletos");
                alert.setContentText("Debe ingresar el nombre y número de documento del cliente.");
                alert.showAndWait();
                return;
            }
            
            try {
                String filePath = InvoicePDFGenerator.generateInvoice(selectedSale, clientName, docType, docNumber);
                
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Éxito");
                alert.setHeaderText("Factura generada");
                alert.setContentText("La factura se ha generado correctamente en:\n" + filePath);
                alert.showAndWait();
            } catch (IOException e) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Error");
                alert.setHeaderText("Error al generar la factura");
                alert.setContentText("No se pudo generar el archivo: " + e.getMessage());
                alert.showAndWait();
                e.printStackTrace();
            }
        });
    }
}
