package org.example.inventario.util;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.util.IOUtils;
import org.example.inventario.models.Sale;
import org.example.inventario.models.SaleItem;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;

public class InvoiceGenerator {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    public static void generateInvoice(Sale sale, String basePath) throws IOException {
        // Ensure directory exists
        Path dirPath = Path.of(basePath);
        Files.createDirectories(dirPath);
        
        // Create invoice file
        String fileName = String.format("factura_%d_%s.xlsx", 
            sale.getId(),
            sale.getDateTime().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")));
        File invoiceFile = new File(dirPath.toFile(), fileName);
        
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Factura");
            
            // Add logo
            try {
                InputStream logoStream = InvoiceGenerator.class.getResourceAsStream("/org/example/inventario/construyaLogo.png");
                if (logoStream != null) {
                    byte[] logoBytes = IOUtils.toByteArray(logoStream);
                    int pictureIdx = workbook.addPicture(logoBytes, Workbook.PICTURE_TYPE_PNG);
                    logoStream.close();
                    
                    CreationHelper helper = workbook.getCreationHelper();
                    Drawing<?> drawing = sheet.createDrawingPatriarch();
                    ClientAnchor anchor = helper.createClientAnchor();
                    
                    // Position logo in top-left corner
                    anchor.setCol1(0);  // Start column
                    anchor.setRow1(0);  // Start row
                    anchor.setCol2(2);  // End column
                    anchor.setRow2(2);  // End row
                    anchor.setAnchorType(ClientAnchor.AnchorType.DONT_MOVE_AND_RESIZE);
                    
                    Picture picture = drawing.createPicture(anchor, pictureIdx);
                    // Don't call resize() to maintain custom size
                    System.out.println("Logo agregado correctamente a la factura");
                } else {
                    System.err.println("No se encontró el archivo del logo");
                }
            } catch (Exception e) {
                System.err.println("Error al agregar el logo a la factura: " + e.getMessage());
                e.printStackTrace();
            }
            
            // Styles
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setFontHeightInPoints((short) 14);
            headerStyle.setFont(headerFont);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            
            CellStyle titleStyle = workbook.createCellStyle();
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleStyle.setFont(titleFont);
            
            CellStyle currencyStyle = workbook.createCellStyle();
            currencyStyle.setDataFormat(workbook.createDataFormat().getFormat("$#,##0.00"));
            
            // Header (moved down to row 2 to make room for logo)
            Row headerRow = sheet.createRow(2);
            Cell headerCell = headerRow.createCell(2);
            headerCell.setCellValue("FACTURA");
            headerCell.setCellStyle(headerStyle);
            sheet.addMergedRegion(new CellRangeAddress(2, 2, 2, 4));
            
            // Sale info (adjusted row numbers for logo)
            Row infoRow1 = sheet.createRow(4);
            infoRow1.createCell(0).setCellValue("No. Venta:");
            infoRow1.createCell(1).setCellValue(sale.getId());
            
            Row infoRow2 = sheet.createRow(5);
            infoRow2.createCell(0).setCellValue("Fecha:");
            infoRow2.createCell(1).setCellValue(sale.getDateTime().format(DATE_FORMAT));
            
            // Table headers
            Row tableHeader = sheet.createRow(7);
            tableHeader.createCell(0).setCellValue("PRODUCTO");
            tableHeader.createCell(1).setCellValue("CANTIDAD");
            tableHeader.createCell(2).setCellValue("PRECIO UNIT.");
            tableHeader.createCell(3).setCellValue("TOTAL");
            
            for (Cell cell : tableHeader) {
                cell.setCellStyle(titleStyle);
            }
            
            // Items
            int rowNum = 8;
            for (SaleItem item : sale.getItems()) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(item.getProduct().getName());
                row.createCell(1).setCellValue(item.getQuantity());
                
                Cell priceCell = row.createCell(2);
                priceCell.setCellValue(item.getPriceAtSale().doubleValue());
                priceCell.setCellStyle(currencyStyle);
                
                Cell totalCell = row.createCell(3);
                totalCell.setCellValue(item.getPriceAtSale()
                    .multiply(new BigDecimal(item.getQuantity())).doubleValue());
                totalCell.setCellStyle(currencyStyle);
            }
            
            // Total
            Row totalRow = sheet.createRow(rowNum + 1);
            totalRow.createCell(2).setCellValue("TOTAL:");
            Cell grandTotalCell = totalRow.createCell(3);
            grandTotalCell.setCellValue(sale.getTotal().doubleValue());
            grandTotalCell.setCellStyle(currencyStyle);
            
            // Auto-size columns
            for (int i = 0; i < 4; i++) {
                sheet.autoSizeColumn(i);
            }
            
            // Write to file
            try (FileOutputStream fileOut = new FileOutputStream(invoiceFile)) {
                workbook.write(fileOut);
            }
        }
    }
}