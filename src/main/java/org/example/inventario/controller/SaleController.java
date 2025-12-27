package org.example.inventario.controller;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.example.inventario.models.Product;
import org.example.inventario.models.Sale;
import org.example.inventario.models.SaleItem;
import org.example.inventario.service.InventoryService;
import org.example.inventario.service.SalesService;
import org.example.inventario.util.InvoiceGenerator;
import org.example.inventario.util.InvoicePDFGenerator;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class SaleController {
    @FXML private TableView<Product> productsTable;
    @FXML private TableColumn<Product, Long> colId;
    @FXML private TableColumn<Product, String> colName;
    @FXML private TableColumn<Product, Integer> colStock;
    @FXML private TableColumn<Product, BigDecimal> colPrice;
    
    @FXML private TableView<SaleItem> saleItemsTable;
    @FXML private TableColumn<SaleItem, String> colItemName;
    @FXML private TableColumn<SaleItem, Integer> colItemQty;
    @FXML private TableColumn<SaleItem, BigDecimal> colItemPrice;
    @FXML private TableColumn<SaleItem, BigDecimal> colItemTotal;
    
    @FXML private TextField qtyField;
    @FXML private TextField unitPriceField;
    @FXML private TextField searchProductIdField;
    @FXML private TextField searchProductNameField;
    @FXML private Label totalLabel;
    
    private final InventoryService inventoryService = new InventoryService();
    private final SalesService salesService = new SalesService();
    private final List<SaleItem> saleItems = new ArrayList<>();
    private Properties props;

    @FXML
    public void initialize() {
        setupProductsTable();
        setupSaleItemsTable();
        loadProperties();
        refreshProducts();
        
        // Configurar búsqueda en tiempo real
        searchProductIdField.textProperty().addListener((obs, old, newVal) -> performSearch());
        searchProductNameField.textProperty().addListener((obs, old, newVal) -> performSearch());
        
        // Cargar precio del producto seleccionado automáticamente
        productsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null && newSelection.getPrice() != null) {
                unitPriceField.setText(newSelection.getPrice().toString());
            }
        });
    }

    private void setupProductsTable() {
        colId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getId()));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colStock.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getQuantity()));
        colPrice.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPrice()));
        
        // Configurar que la tabla use todo el ancho disponible
        productsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void setupSaleItemsTable() {
        colItemName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getProduct().getName()));
        colItemQty.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getQuantity()));
        colItemPrice.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPriceAtSale()));
        colItemTotal.setCellValueFactory(c -> new SimpleObjectProperty<>(
            c.getValue().getPriceAtSale().multiply(new BigDecimal(c.getValue().getQuantity()))
        ));
        
        // Configurar que la tabla use todo el ancho disponible
        saleItemsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void loadProperties() {
        props = new Properties();
        java.io.File configFile = new java.io.File("C:/db.properties");
        
        try {
            if (configFile.exists()) {
                props.load(new java.io.FileInputStream(configFile));
            } else {
                // Cargar desde classpath como fallback
                props.load(getClass().getClassLoader().getResourceAsStream("db.properties"));
            }
        } catch (IOException e) {
            e.printStackTrace();
            showError("Error", "No se pudo cargar la configuración");
        }
    }

    private void refreshProducts() {
        productsTable.setItems(FXCollections.observableArrayList(inventoryService.listAll()));
    }

    private void performSearch() {
        String idText = searchProductIdField.getText();
        String name = searchProductNameField.getText();
        
        if ((idText == null || idText.trim().isEmpty()) && (name == null || name.trim().isEmpty())) {
            refreshProducts();
            return;
        }
        
        if (idText != null && !idText.trim().isEmpty()) {
            try {
                Long id = Long.parseLong(idText.trim());
                productsTable.setItems(FXCollections.observableArrayList(
                    inventoryService.listAll().stream()
                        .filter(p -> p.getId().equals(id))
                        .collect(java.util.stream.Collectors.toList())
                ));
                return;
            } catch (NumberFormatException e) {
                // Si no es un número válido, buscar por nombre
            }
        }
        
        productsTable.setItems(FXCollections.observableArrayList(
            inventoryService.search(name != null ? name : "")
        ));
    }

    private void refreshSaleItems() {
        saleItemsTable.setItems(FXCollections.observableArrayList(saleItems));
        updateTotal();
    }

    private void updateTotal() {
        BigDecimal total = saleItems.stream()
            .map(item -> item.getPriceAtSale().multiply(new BigDecimal(item.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        totalLabel.setText(String.format("$%.2f", total));
    }

    @FXML
    protected void onBack() {
        Stage stage = (Stage) productsTable.getScene().getWindow();
        try {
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
            showError("Error", "No se pudo volver a la vista principal");
        }
    }

    @FXML
    protected void onAddToSale() {
        Product selected = productsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Error", "Seleccione un producto");
            return;
        }

        try {
            int qty = Integer.parseInt(qtyField.getText());
            if (qty <= 0) throw new NumberFormatException();
            
            // Si el precio unitario está vacío, usar el precio del producto
            BigDecimal unitPrice;
            String priceText = unitPriceField.getText();
            if (priceText == null || priceText.trim().isEmpty()) {
                unitPrice = selected.getPrice();
                if (unitPrice == null) {
                    showError("Error", "El producto no tiene precio definido. Ingrese un precio unitario.");
                    return;
                }
            } else {
                unitPrice = new BigDecimal(priceText);
                if (unitPrice.compareTo(BigDecimal.ZERO) <= 0) throw new NumberFormatException();
            }

            // Sumar cantidad ya agregada de este producto en la venta
            int alreadyAdded = saleItems.stream()
                .filter(item -> item.getProduct().getId().equals(selected.getId()))
                .mapToInt(SaleItem::getQuantity)
                .sum();
            if (qty + alreadyAdded > selected.getQuantity()) {
                showError("Error", "No hay suficiente stock disponible para agregar esta cantidad. Stock actual: " + selected.getQuantity() + ", ya agregado: " + alreadyAdded);
                return;
            }

            SaleItem item = new SaleItem(selected, qty, unitPrice);
            saleItems.add(item);
            qtyField.clear();
            unitPriceField.clear();
            refreshSaleItems();
        } catch (NumberFormatException e) {
            showError("Error", "Ingrese una cantidad válida y un precio unitario válido (o déjelo vacío para usar el precio del producto)");
        }
    }

    @FXML
    protected void onFinishSale() {
        if (saleItems.isEmpty()) {
            showError("Error", "Agregue productos a la venta");
            return;
        }

        try {
            Sale sale = salesService.createSale(saleItems);
        //showInfo("Éxito", "Venta realizada correctamente");
            
            // Preguntar si desea generar factura
            Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
            confirmAlert.setTitle("Generar Factura");
            confirmAlert.setHeaderText("Venta registrada exitosamente");
            confirmAlert.setContentText("¿Desea generar una factura para esta venta?");
            
            Optional<ButtonType> result = confirmAlert.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                generateInvoiceForSale(sale);
            } else {
                onBack();
            }
        } catch (Exception e) {
            e.printStackTrace();
            showError("Error", "No se pudo completar la venta: " + e.getMessage());
        }
    }
    
    private void generateInvoiceForSale(Sale sale) {
        // Crear diálogo personalizado para solicitar datos del cliente (opcionales)
        Dialog<javafx.util.Pair<String, javafx.util.Pair<String, String>>> dialog = new Dialog<>();
        dialog.setTitle("Generar Factura");
        dialog.setHeaderText("Factura para la venta #" + sale.getId() + "\n(Los datos son opcionales)");
        
        // Botones
        ButtonType okButtonType = new ButtonType("Generar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(okButtonType, ButtonType.CANCEL);
        
        // Campos del formulario
        javafx.scene.layout.GridPane grid = new javafx.scene.layout.GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20, 150, 10, 10));
        
        TextField nameField = new TextField();
        nameField.setPromptText("Nombre del cliente (opcional)");
        ComboBox<String> docTypeCombo = new ComboBox<>();
        docTypeCombo.getItems().addAll("C.C.", "C.E.", "NIT", "Pasaporte", "T.I.");
        docTypeCombo.setValue("C.C.");
        TextField docNumberField = new TextField();
        docNumberField.setPromptText("Número de documento (opcional)");
        
        grid.add(new Label("Nombre:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Tipo de documento:"), 0, 1);
        grid.add(docTypeCombo, 1, 1);
        grid.add(new Label("Número de documento:"), 0, 2);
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
        
        Optional<javafx.util.Pair<String, javafx.util.Pair<String, String>>> dialogResult = dialog.showAndWait();
        if (dialogResult.isPresent()) {
            try {
                javafx.util.Pair<String, javafx.util.Pair<String, String>> data = dialogResult.get();
                String clientName = data.getKey().trim();
                String docType = data.getValue().getKey();
                String docNumber = data.getValue().getValue().trim();
                
                // Si no hay nombre, usar "Cliente"
                if (clientName.isEmpty()) {
                    clientName = "Cliente";
                }
                // Si no hay número de documento, usar cadena vacía
                if (docNumber.isEmpty()) {
                    docNumber = "N/A";
                }
                
                String filePath = InvoicePDFGenerator.generateInvoice(sale, clientName, docType, docNumber);
                
                // Mostrar opciones para ver o guardar
                showInvoiceOptions(filePath);
                
            } catch (IOException e) {
                showError("Error", "No se pudo generar el archivo: " + e.getMessage());
                e.printStackTrace();
            }
        } else {
            onBack();
        }
    }
    
    private void showInvoiceOptions(String filePath) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Factura Generada");
        alert.setHeaderText("La factura se ha generado correctamente");
        alert.setContentText("¿Qué desea hacer con la factura?");
        
        ButtonType viewButton = new ButtonType("Ver Factura");
        ButtonType saveButton = new ButtonType("Guardar en...");
        ButtonType closeButton = new ButtonType("Cerrar", ButtonBar.ButtonData.CANCEL_CLOSE);
        
        alert.getButtonTypes().setAll(viewButton, saveButton, closeButton);
        
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent()) {
            if (result.get() == viewButton) {
                openPDF(filePath);
                // Volver a mostrar opciones después de ver
                showInvoiceOptions(filePath);
            } else if (result.get() == saveButton) {
                savePDFToLocation(filePath);
                // Volver a mostrar opciones después de guardar
                showInvoiceOptions(filePath);
            } else {
                onBack();
            }
        } else {
            onBack();
        }
    }
    
    private void openPDF(String filePath) {
        try {
            File pdfFile = new File(filePath);
            if (pdfFile.exists()) {
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(pdfFile);
                } else {
                    showError("Error", "No se puede abrir el archivo en este sistema");
                }
            } else {
                showError("Error", "El archivo no existe");
            }
        } catch (IOException e) {
            showError("Error", "No se pudo abrir el archivo: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void savePDFToLocation(String filePath) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Guardar Factura");
        fileChooser.setInitialFileName("Factura_" + System.currentTimeMillis() + ".pdf");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("PDF Files", "*.pdf")
        );
        
        Stage stage = (Stage) productsTable.getScene().getWindow();
        File selectedFile = fileChooser.showSaveDialog(stage);
        
        if (selectedFile != null) {
            try {
                Files.copy(new File(filePath).toPath(), selectedFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                showInfo("Éxito", "Factura guardada en:\n" + selectedFile.getAbsolutePath());
            } catch (IOException e) {
                showError("Error", "No se pudo guardar el archivo: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
    
    private void printPDF(String filePath) {
        try {
            File pdfFile = new File(filePath);
            if (pdfFile.exists()) {
                if (Desktop.isDesktopSupported()) {
                    // Abrir el PDF para que el usuario imprima desde el visor
                    Desktop.getDesktop().open(pdfFile);
                    
                    Alert infoAlert = new Alert(Alert.AlertType.INFORMATION);
                    infoAlert.setTitle("Imprimir");
                    infoAlert.setHeaderText("Factura abierta");
                    infoAlert.setContentText("La factura se ha abierto en el visor de PDF.\nUse Ctrl+P o el botón de imprimir para enviar a la impresora.");
                    infoAlert.showAndWait();
                } else {
                    showError("Error", "No se puede abrir el archivo en este sistema");
                }
            } else {
                showError("Error", "El archivo no existe");
            }
        } catch (IOException e) {
            showError("Error", "No se pudo abrir el archivo: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}