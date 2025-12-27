package org.example.inventario;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.example.inventario.service.InventoryService;

import java.io.File;
import java.io.FileInputStream;
import java.math.BigDecimal;
import java.util.Iterator;

/**
 * Simple Excel importer that expects the first sheet to have headers in the first row.
 * Expected columns (in order): QUANTITY, NAME, PRICE
 * Rows with empty names are skipped.
 */
public class ExcelImporter {
    public void importProducts(File file, InventoryService service) throws Exception {
        try (FileInputStream fis = new FileInputStream(file);
             Workbook wb = new XSSFWorkbook(fis)) {
            Sheet sheet = wb.getSheetAt(0);
            Iterator<Row> rows = sheet.iterator();
            if (!rows.hasNext()) return; // empty
            // skip header
            rows.next();
            while (rows.hasNext()) {
                Row r = rows.next();
                Cell qtyCell = r.getCell(0);
                Cell nameCell = r.getCell(1);
                Cell priceCell = r.getCell(2);

                String name = nameCell == null ? "" : nameCell.toString().trim();
                if (name.isEmpty()) continue; // Skip rows with no name

                Integer qty = 0;
                if (qtyCell != null) {
                    try {
                        double d = qtyCell.getNumericCellValue();
                        qty = (int) d;
                    } catch (Exception ex) {
                        try { qty = Integer.parseInt(qtyCell.toString()); } catch (Exception e) { qty = 0; }
                    }
                }

                BigDecimal price = null;
                if (priceCell != null) {
                    try {
                        double pd = priceCell.getNumericCellValue();
                        price = BigDecimal.valueOf(pd);
                    } catch (Exception ex) {
                        try { price = new BigDecimal(priceCell.toString()); } catch (Exception e) { price = null; }
                    }
                }

                service.addOrUpdateProduct(name, qty, price);
            }
        }
    }
}
