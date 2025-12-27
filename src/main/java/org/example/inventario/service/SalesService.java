package org.example.inventario.service;

import org.example.inventario.models.Sale;
import org.example.inventario.models.SaleItem;
import org.example.inventario.models.Product;
import org.example.inventario.repository.SaleRepository;
import org.example.inventario.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;

public class SalesService {
    private final SaleRepository saleRepo = new SaleRepository();
    private final ProductRepository productRepo = new ProductRepository();

    public Sale createSale(List<SaleItem> items) {
        // adjust product quantities
        for (SaleItem it : items) {
            Product p = it.getProduct();
            int remaining = p.getQuantity() - it.getQuantity();
            p.setQuantity(Math.max(0, remaining));
            productRepo.save(p);
        }
        Sale s = new Sale();
        for (SaleItem it : items) s.addItem(it);
        return saleRepo.save(s);
    }

    public List<Sale> listSales() {
        return saleRepo.findAll();
    }
}
