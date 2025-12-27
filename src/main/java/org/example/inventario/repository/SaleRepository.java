package org.example.inventario.repository;

import org.example.inventario.models.Sale;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

import java.util.List;
import java.util.Optional;

public class SaleRepository {

    public Sale save(Sale s) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            if (s.getId() == null) em.persist(s);
            else s = em.merge(s);
            em.getTransaction().commit();
            return s;
        } finally {
            em.close();
        }
    }

    public Optional<Sale> findById(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return Optional.ofNullable(em.find(Sale.class, id));
        } finally {
            em.close();
        }
    }

    public List<Sale> findAll() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Sale> q = em.createQuery(
                "SELECT DISTINCT s FROM Sale s LEFT JOIN FETCH s.items ORDER BY s.dateTime DESC", 
                Sale.class);
            return q.getResultList();
        } finally {
            em.close();
        }
    }
    
    public List<Sale> findAllWithItems() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Sale> q = em.createQuery(
                "SELECT DISTINCT s FROM Sale s LEFT JOIN FETCH s.items i LEFT JOIN FETCH i.product ORDER BY s.dateTime DESC", 
                Sale.class);
            return q.getResultList();
        } finally {
            em.close();
        }
    }
}
