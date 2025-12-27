package org.example.inventario.controller;

import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.example.inventario.service.ReportService;

import java.io.IOException;
import java.time.LocalDate;

public class ReportsController {
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private TextField productIdField;
    @FXML private TextField productNameField;
    @FXML private Label statusLabel;
    
    private final ReportService reportService = new ReportService();

    @FXML
    protected void onGenerateSalesReport() {
        try {
            LocalDate startDate = startDatePicker.getValue();
            LocalDate endDate = endDatePicker.getValue();
            Long productId = null;
            if (productIdField.getText() != null && !productIdField.getText().trim().isEmpty()) {
                try {
                    productId = Long.parseLong(productIdField.getText().trim());
                } catch (NumberFormatException e) {
                    showError("Error", "ID de producto inválido");
                    return;
                }
            }
            String productName = productNameField.getText();
            if (productName != null && productName.trim().isEmpty()) {
                productName = null;
            } else if (productName != null) {
                productName = productName.trim();
            }
            
            String filePath = reportService.generateSalesReport(startDate, endDate, productId, productName);
            statusLabel.setText("Reporte generado: " + filePath);
            showInfo("Éxito", "Reporte generado exitosamente en:\n" + filePath);
        } catch (Exception e) {
            e.printStackTrace();
            showError("Error", "No se pudo generar el reporte: " + e.getMessage());
            statusLabel.setText("Error al generar reporte");
        }
    }

    @FXML
    protected void onBack() {
        try {
            Stage stage = (Stage) statusLabel.getScene().getWindow();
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
