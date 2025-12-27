package org.example.inventario.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class JPAUtil {
    private static final EntityManagerFactory emf = buildEntityManagerFactory();

    private static EntityManagerFactory buildEntityManagerFactory() {
        Properties props = new Properties();
        java.io.File configFile = new java.io.File("C:/db.properties");
        
        // Si el archivo externo existe, usarlo
        if (configFile.exists()) {
            try (java.io.FileInputStream fis = new java.io.FileInputStream(configFile)) {
                props.load(fis);
            } catch (IOException e) {
                throw new RuntimeException("Error al leer C:/db.properties: " + e.getMessage(), e);
            }
        } else {
            // Si no existe, intentar cargar desde classpath (para desarrollo)
            try (InputStream in = JPAUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
                if (in != null) {
                    props.load(in);
                } else {
                    throw new RuntimeException("db.properties no encontrado. Cree el archivo en C:/db.properties");
                }
            } catch (IOException e) {
                throw new RuntimeException("Error al cargar db.properties", e);
            }
        }
        
        try {
                Map<String, String> map = new HashMap<>();
                
                // JDBC properties
                map.put("jakarta.persistence.jdbc.url", props.getProperty("jdbc.url"));
                map.put("jakarta.persistence.jdbc.user", props.getProperty("jdbc.user"));
                map.put("jakarta.persistence.jdbc.password", props.getProperty("jdbc.password"));
                map.put("jakarta.persistence.jdbc.driver", props.getProperty("jdbc.driver"));
                
                // Hibernate properties
                map.put("hibernate.dialect", props.getProperty("hibernate.dialect"));
                map.put("hibernate.hbm2ddl.auto", "update"); // Force update to create tables
                map.put("hibernate.show_sql", "true"); // Show SQL for debugging
                map.put("hibernate.format_sql", "true");
                
            return Persistence.createEntityManagerFactory("inventarioPU", map);
        } catch (Exception e) {
            throw new RuntimeException("Error al construir EntityManagerFactory: " + e.getMessage(), e);
        }
    }

    public static EntityManager getEntityManager() {
        return emf.createEntityManager();
    }

    public static void close() {
        emf.close();
    }
}
