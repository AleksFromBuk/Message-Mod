package com.example.messagemod.db;

import com.example.messagemod.MessageMod;
import com.example.messagemod.db.entity.MessageEntity;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.hibernate.SessionFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.Environment;

import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class DatabaseManager {
    private static HikariDataSource dataSource;
    private static SessionFactory sessionFactory;
    private static ExecutorService dbExecutor;

    public static void init() {
        try {
            String url = getConfig("DB_URL", "jdbc:postgresql://localhost:5432/minecraft_db");
            String username = getConfig("DB_USERNAME", "minecraft_user");
            String password = getConfig("DB_PASSWORD", "minecraft_password");

            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(url);
            config.setUsername(username);
            config.setPassword(password);
            config.setDriverClassName("org.postgresql.Driver");
            config.setMaximumPoolSize(10);
            config.setMinimumIdle(2);
            config.setConnectionTimeout(30000);
            config.setIdleTimeout(600000);
            config.setMaxLifetime(1800000);

            dataSource = new HikariDataSource(config);
            dbExecutor = Executors.newFixedThreadPool(2);

            Properties settings = new Properties();
            settings.put(Environment.DATASOURCE, dataSource);
            settings.put(Environment.DIALECT, "org.hibernate.dialect.PostgreSQLDialect");
            settings.put(Environment.HBM2DDL_AUTO, "validate");
            settings.put(Environment.SHOW_SQL, "false");
            settings.put(Environment.FORMAT_SQL, "true");

            StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                    .applySettings(settings)
                    .build();

            sessionFactory = new MetadataSources(registry)
                    .addAnnotatedClass(MessageEntity.class)
                    .buildMetadata()
                    .buildSessionFactory();

            MessageMod.LOGGER.info("Подключение к базе данных установлено с HikariCP");
        } catch (Exception e) {
            MessageMod.LOGGER.error("Ошибка инициализации подключения к базе данных", e);
            throw new RuntimeException("Ошибка инициализации БД", e);
        }
    }

    private static String getConfig(String key, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            value = System.getenv(key);
        }
        return (value != null && !value.trim().isEmpty()) ? value.trim() : defaultValue;
    }

    public static void close() {
        if (dbExecutor != null) {
            dbExecutor.shutdown();
            try {
                if (!dbExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                    dbExecutor.shutdownNow();
                }
            } catch (InterruptedException e) {
                dbExecutor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }

        if (sessionFactory != null) {
            sessionFactory.close();
        }

        if (dataSource != null) {
            dataSource.close();
        }

        MessageMod.LOGGER.info("Ресурсы базы данных закрыты");
    }
}