package org.example.inventario.service;

import org.example.inventario.models.Product;
import org.example.inventario.repository.ProductRepository;
import org.example.inventario.ExcelImporter;

import java.io.File;
import java.math.BigDecimal;
import java.util.List;

public class InventoryService {
    private final ProductRepository repo = new ProductRepository();

    // Existing convenience method used by importer
    public Product addOrUpdateProduct(String name, Integer qty, BigDecimal price) {
        Product p = new Product();
        p.setName(name);
        p.setQuantity(qty == null ? 0 : qty);
        p.setPrice(price);
        return repo.save(p);
    }

    // --- New wrapper methods expected by controllers ---
    public java.util.List<Product> findAll() {
        return repo.findAll();
    }

    public java.util.Optional<Product> findById(Long id) {
        return repo.findById(id);
    }

    public java.util.List<Product> findByName(String name) {
        if (name == null || name.trim().isEmpty()) return repo.findAll();
        // repo.search accepts ID or name; we'll reuse it for name searches
        return repo.search(name);
    }

    public Product save(Product product) {
        return repo.save(product);
    }

    public Product update(Product product) {
        return repo.save(product); // repo.save merges when id present
    }

    public void delete(Product product) {
        if (product != null && product.getId() != null) repo.delete(product.getId());
    }

    // Existing helpers
    public java.util.List<Product> listAll() {
        return repo.findAll();
    }

    public java.util.List<Product> search(String query) {
        if (query == null || query.trim().isEmpty()) {
            return listAll();
        }
        return repo.search(query);
    }

    public void delete(Long id) {
        repo.delete(id);
    }

    public void importFromExcel(File file) throws Exception {
        // Excel importer will call addOrUpdateProduct for each row
        ExcelImporter importer = new ExcelImporter();
        importer.importProducts(file, this);
    }
}
