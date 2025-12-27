package org.example.inventario.repository;

import org.example.inventario.models.Product;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

import java.util.List;
import java.util.Optional;

public class ProductRepository {

    public Product save(Product p) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            if (p.getId() == null) em.persist(p);
            else p = em.merge(p);
            em.getTransaction().commit();
            return p;
        } finally {
            em.close();
        }
    }

    public Optional<Product> findById(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return Optional.ofNullable(em.find(Product.class, id));
        } finally {
            em.close();
        }
    }

    public Optional<Product> findBySku(String sku) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Product> q = em.createQuery("SELECT p FROM Product p WHERE p.sku = :sku", Product.class);
            q.setParameter("sku", sku);
            List<Product> list = q.getResultList();
            return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
        } finally {
            em.close();
        }
    }

    public List<Product> findAll() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Product> q = em.createQuery("SELECT p FROM Product p ORDER BY p.name", Product.class);
            return q.getResultList();
        } finally {
            em.close();
        }
    }

    public List<Product> search(String query) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            // Intenta convertir a ID si es un número
            Long id = null;
            try {
                id = Long.parseLong(query);
            } catch (NumberFormatException ignored) {}

            // Búsqueda por ID o nombre
            String jpql = "SELECT p FROM Product p WHERE 1=0 ";
            if (id != null) {
                jpql += "OR p.id = :id ";
            }
            if (query != null && !query.trim().isEmpty()) {
                jpql += "OR LOWER(p.name) LIKE LOWER(:name) ";
            }
            jpql += "ORDER BY p.name";

            TypedQuery<Product> q = em.createQuery(jpql, Product.class);
            if (id != null) {
                q.setParameter("id", id);
            }
            if (query != null && !query.trim().isEmpty()) {
                q.setParameter("name", "%" + query.trim() + "%");
            }
            return q.getResultList();
        } finally {
            em.close();
        }
    }

    public void delete(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Product p = em.find(Product.class, id);
            if (p != null) em.remove(p);
            em.getTransaction().commit();
        } finally {
            em.close();
        }
    }
}
