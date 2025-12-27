package org.example.inventario.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.example.inventario.models.Product;
import org.example.inventario.models.Sale;
import org.example.inventario.models.SaleItem;
import org.example.inventario.repository.ProductRepository;
import org.example.inventario.repository.SaleRepository;

import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class ReportService {
    private final SaleRepository saleRepository = new SaleRepository();
    private final ProductRepository productRepository = new ProductRepository();
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy_HH-mm-ss");

    /**
     * Genera un reporte de productos más vendidos en formato Excel
     * @param startDate Fecha inicial (opcional)
     * @param endDate Fecha final (opcional)
     * @param productId ID del producto (opcional)
     * @param productName Nombre del producto (opcional)
     * @return Ruta del archivo generado
     */
    public String generateSalesReport(LocalDate startDate, LocalDate endDate, Long productId, String productName) throws IOException {
        // Obtener todas las ventas con items y productos cargados (evitar LazyInitializationException)
        List<Sale> allSales = saleRepository.findAllWithItems();
        
        // Filtrar por rango de fechas
        if (startDate != null || endDate != null) {
            allSales = allSales.stream()
                .filter(sale -> {
                    LocalDateTime saleDateTime = sale.getDateTime();
                    boolean afterStart = startDate == null || !saleDateTime.toLocalDate().isBefore(startDate);
                    boolean beforeEnd = endDate == null || !saleDateTime.toLocalDate().isAfter(endDate);
                    return afterStart && beforeEnd;
                })
                .collect(Collectors.toList());
        }
        
        // Agrupar items por producto y sumar cantidades
        Map<Product, Integer> productSales = new HashMap<>();
        for (Sale sale : allSales) {
            if (sale.getItems() != null) {
                for (SaleItem item : sale.getItems()) {
                    Product product = item.getProduct();
                    
                    // Filtrar por ID de producto si se especificó
                    if (productId != null && !product.getId().equals(productId)) {
                        continue;
                    }
                    
                    // Filtrar por nombre de producto si se especificó
                    if (productName != null && !productName.trim().isEmpty() && 
                        !product.getName().toLowerCase().contains(productName.toLowerCase().trim())) {
                        continue;
                    }
                    
                    productSales.merge(product, item.getQuantity(), Integer::sum);
                }
            }
        }
        
        // Ordenar por cantidad vendida (mayor a menor)
        List<Map.Entry<Product, Integer>> sortedSales = productSales.entrySet().stream()
            .sorted(Map.Entry.<Product, Integer>comparingByValue().reversed())
            .collect(Collectors.toList());
        
        // Crear archivo Excel
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Productos Más Vendidos");
        
        // Crear estilos
        CellStyle headerStyle = createHeaderStyle(workbook);
        CellStyle dataStyle = createDataStyle(workbook);
        
        // Crear encabezados
        Row headerRow = sheet.createRow(0);
        String[] headers = {"Posición", "ID Producto", "Nombre", "Cantidad Vendida", "Total Generado"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
        
        // Llenar datos
        int rowNum = 1;
        int position = 1;
        for (Map.Entry<Product, Integer> entry : sortedSales) {
            Row row = sheet.createRow(rowNum++);
            Product product = entry.getKey();
            Integer qtySold = entry.getValue();
            
            // Calcular total generado sumando los precios de todas las ventas de este producto
            BigDecimal totalGenerated = BigDecimal.ZERO;
            for (Sale sale : allSales) {
                if (sale.getItems() != null) {
                    for (SaleItem item : sale.getItems()) {
                        if (item.getProduct().getId().equals(product.getId())) {
                            totalGenerated = totalGenerated.add(
                                item.getPriceAtSale().multiply(new BigDecimal(item.getQuantity()))
                            );
                        }
                    }
                }
            }
            
            row.createCell(0).setCellValue(position++);
            row.createCell(1).setCellValue(product.getId());
            row.createCell(2).setCellValue(product.getName());
            row.createCell(3).setCellValue(qtySold);
            row.createCell(4).setCellValue(totalGenerated.doubleValue());
            
            for (int i = 0; i < headers.length; i++) {
                row.getCell(i).setCellStyle(dataStyle);
            }
        }
        
        // Auto-ajustar columnas
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
        
        // Guardar archivo
        String fileName = "Reporte_Ventas_" + LocalDateTime.now().format(dateFormatter) + ".xlsx";
        String filePath = "D:/reportes_inventario/" + fileName;
        new java.io.File("D:/reportes_inventario/").mkdirs();
        
        try (FileOutputStream fileOut = new FileOutputStream(filePath)) {
            workbook.write(fileOut);
        }
        workbook.close();
        
        return filePath;
    }

    /**
     * Genera un reporte de productos ordenados por precio (mayor a menor)
     * @return Ruta del archivo generado
     */
    public String generatePriceReport() throws IOException {
        List<Product> allProducts = productRepository.findAll();
        
        // Ordenar por precio (mayor a menor)
        List<Product> sortedByPrice = allProducts.stream()
            .sorted((p1, p2) -> {
                if (p1.getPrice() == null && p2.getPrice() == null) return 0;
                if (p1.getPrice() == null) return 1;
                if (p2.getPrice() == null) return -1;
                return p2.getPrice().compareTo(p1.getPrice());
            })
            .collect(Collectors.toList());
        
        // Crear archivo Excel
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Productos por Precio");
        
        // Crear estilos
        CellStyle headerStyle = createHeaderStyle(workbook);
        CellStyle dataStyle = createDataStyle(workbook);
        
        // Crear encabezados
        Row headerRow = sheet.createRow(0);
        String[] headers = {"Posición", "ID", "Nombre", "Precio", "Stock Actual"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
        
        // Llenar datos
        int rowNum = 1;
        int position = 1;
        for (Product product : sortedByPrice) {
            Row row = sheet.createRow(rowNum++);
            
            row.createCell(0).setCellValue(position++);
            row.createCell(1).setCellValue(product.getId());
            row.createCell(2).setCellValue(product.getName());
            row.createCell(3).setCellValue(product.getPrice() != null ? product.getPrice().doubleValue() : 0);
            row.createCell(4).setCellValue(product.getQuantity() != null ? product.getQuantity() : 0);
            
            for (int i = 0; i < headers.length; i++) {
                row.getCell(i).setCellStyle(dataStyle);
            }
        }
        
        // Auto-ajustar columnas
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
        
        // Guardar archivo
        String fileName = "Reporte_Precios_" + LocalDateTime.now().format(dateFormatter) + ".xlsx";
        String filePath = "D:/reportes_inventario/" + fileName;
        new java.io.File("D:/reportes_inventario/").mkdirs();
        
        try (FileOutputStream fileOut = new FileOutputStream(filePath)) {
            workbook.write(fileOut);
        }
        workbook.close();
        
        return filePath;
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 12);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private CellStyle createDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }
}
