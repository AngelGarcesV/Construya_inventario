package org.example.inventario.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.example.inventario.models.Product;
import org.example.inventario.service.InventoryService;

import java.math.BigDecimal;

public class ProductFormController {
    private Runnable onClose;

    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }
    @FXML
    private TextField idField;
    @FXML
    private TextField nameField;
    @FXML
    private TextField quantityField;
    @FXML
    private TextField priceField;

    private final InventoryService inventoryService = new InventoryService();
    private Product product;
    private boolean isEdit = false;

    public void initialize() {
        // id field should be read-only (auto-generated)
        if (idField != null) idField.setDisable(true);
    }

    public void setProduct(Product product) {
        this.product = product;
        this.isEdit = true;
        populateFields();
    }

    private void populateFields() {
        if (product == null) return;
        if (idField != null) idField.setText(product.getId() == null ? "" : product.getId().toString());
        nameField.setText(product.getName() == null ? "" : product.getName());
        quantityField.setText(product.getQuantity() == null ? "0" : product.getQuantity().toString());
        priceField.setText(product.getPrice() == null ? "" : product.getPrice().toString());
    }

    @FXML
    private void handleSave() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            showAlert("Validación", "El nombre es obligatorio.");
            return;
        }

        Integer qty = 0;
        String qtyText = quantityField.getText().trim();
        if (!qtyText.isEmpty()) {
            try {
                qty = Integer.parseInt(qtyText);
            } catch (NumberFormatException ex) {
                showAlert("Validación", "Cantidad inválida.");
                return;
            }
        }

        BigDecimal price = null;
        String priceText = priceField.getText().trim();
        if (!priceText.isEmpty()) {
            try {
                price = new BigDecimal(priceText);
            } catch (NumberFormatException ex) {
                showAlert("Validación", "Precio inválido.");
                return;
            }
        }

        // Confirmación solo antes de editar
        if (isEdit && product != null) {
            Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
            confirmAlert.setTitle("Confirmar");
            confirmAlert.setHeaderText(null);
            confirmAlert.setContentText("¿Está seguro que desea guardar los cambios en el producto '" + product.getName() + "'?");
            
            if (confirmAlert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
                return;
            }
        }

        if (isEdit && product != null) {
            product.setName(name);
            product.setQuantity(qty);
            product.setPrice(price);
            inventoryService.update(product);
        } else {
            Product p = new Product();
            p.setName(name);
            p.setQuantity(qty);
            p.setPrice(price);
            inventoryService.save(p);
        }

        closeWindow();
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    private void closeWindow() {
        if (onClose != null) {
            onClose.run();
        }
    }

    private void showAlert(String title, String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(null);
        a.showAndWait();
    }
}
