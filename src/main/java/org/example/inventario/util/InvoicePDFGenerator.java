package org.example.inventario.util;

import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import org.example.inventario.models.Sale;
import org.example.inventario.models.SaleItem;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

public class InvoicePDFGenerator {
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final DeviceRgb RED_COLOR = new DeviceRgb(220, 20, 60); // DC143C
    
    public static String generateInvoice(Sale sale, String clientName, String docType, String docNumber) throws IOException {
        // Crear directorio si no existe
        File directory = new File("D:/facturas_inventario");
        if (!directory.exists()) {
            directory.mkdirs();
        }
        
        String fileName = "D:/facturas_inventario/Factura_" + sale.getId() + ".pdf";
        
        // Crear documento PDF
        PdfWriter writer = new PdfWriter(new FileOutputStream(fileName));
        PdfDocument pdfDoc = new PdfDocument(writer);
        Document document = new Document(pdfDoc);
        
        try {
            // Agregar logo
            try {
                InputStream logoStream = InvoicePDFGenerator.class.getResourceAsStream("/org/example/inventario/construyaLogo.png");
                if (logoStream != null) {
                    byte[] logoBytes = logoStream.readAllBytes();
                    Image logo = new Image(ImageDataFactory.create(logoBytes));
                    logo.setWidth(100);
                    logo.setHeight(100);
                    logo.setHorizontalAlignment(com.itextpdf.layout.properties.HorizontalAlignment.CENTER);
                    document.add(logo);
                    logoStream.close();
                    System.out.println("Logo agregado correctamente a la factura");
                } else {
                    System.err.println("No se encontró el archivo del logo");
                }
            } catch (Exception e) {
                System.err.println("Error al agregar logo: " + e.getMessage());
                e.printStackTrace();
            }
            
            // Información de la empresa
            Paragraph companyInfo = new Paragraph()
                .add("NIT: 901590944-6\n")
                .add("Dirección: Cra. 12 #5a-19, Villavicencio, Meta")
                .setTextAlignment(TextAlignment.CENTER)
                .setFontSize(10);
            document.add(companyInfo);
            
            // Espacio
            document.add(new Paragraph("\n"));
            
            // Información de la factura
            Paragraph invoiceInfo = new Paragraph()
                .add("Cliente: " + clientName + "\n")
                .add(docType + ": " + docNumber + "\n")
                .add("Fecha: " + sale.getDateTime().format(DATE_FORMATTER) + "\n")
                .add("Factura No: " + sale.getId())
                .setFontSize(11)
                .setBold();
            document.add(invoiceInfo);
            
            // Espacio
            document.add(new Paragraph("\n"));
            
            // Tabla de productos
            float[] columnWidths = {4, 1, 2, 2};
            Table table = new Table(UnitValue.createPercentArray(columnWidths));
            table.setWidth(UnitValue.createPercentValue(100));
            
            // Encabezados
            table.addHeaderCell(createHeaderCell("Producto"));
            table.addHeaderCell(createHeaderCell("Cantidad"));
            table.addHeaderCell(createHeaderCell("Precio Unit."));
            table.addHeaderCell(createHeaderCell("Subtotal"));
            
            // Items
            BigDecimal total = BigDecimal.ZERO;
            for (SaleItem item : sale.getItems()) {
                BigDecimal subtotal = item.getPriceAtSale().multiply(new BigDecimal(item.getQuantity()));
                total = total.add(subtotal);
                
                table.addCell(createCell(item.getProduct().getName()));
                table.addCell(createCell(String.valueOf(item.getQuantity())));
                table.addCell(createCell("$" + String.format("%.2f", item.getPriceAtSale())));
                table.addCell(createCell("$" + String.format("%.2f", subtotal)));
            }
            
            document.add(table);
            
            // Espacio
            document.add(new Paragraph("\n"));
            
            // Total
            Paragraph totalPara = new Paragraph("TOTAL: $" + String.format("%.2f", total))
                .setTextAlignment(TextAlignment.RIGHT)
                .setFontSize(16)
                .setBold()
                .setFontColor(RED_COLOR);
            document.add(totalPara);
            
            // Espacio
            document.add(new Paragraph("\n\n"));
            
            // Pie de página
            Paragraph footer = new Paragraph("¡Gracias por su compra!")
                .setTextAlignment(TextAlignment.CENTER)
                .setFontSize(12)
                .setBold()
                .setFontColor(RED_COLOR);
            document.add(footer);
            
        } finally {
            document.close();
        }
        
        return fileName;
    }
    
    private static Cell createHeaderCell(String text) {
        return new Cell()
            .add(new Paragraph(text).setBold().setFontColor(ColorConstants.WHITE))
            .setBackgroundColor(RED_COLOR)
            .setTextAlignment(TextAlignment.CENTER);
    }
    
    private static Cell createCell(String text) {
        return new Cell()
            .add(new Paragraph(text))
            .setTextAlignment(TextAlignment.CENTER);
    }
}

