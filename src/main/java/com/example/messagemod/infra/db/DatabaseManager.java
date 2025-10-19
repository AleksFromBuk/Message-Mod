package com.example.messagemod.infra.db;

import com.example.messagemod.MessageMod;
import com.example.messagemod.infra.db.entity.MessageEntity;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import liquibase.Liquibase;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.cfg.Configuration;
import org.hibernate.tool.schema.Action;

import java.sql.DriverManager;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class DatabaseManager {
    private static HikariDataSource dataSource;
    private static SessionFactory sessionFactory;

    private DatabaseManager() {
    }

    public static void init() {
        // env/system props
        String url = prop("DB_URL", "jdbc:postgresql://localhost:5432/minecraft_db");
        String user = prop("DB_USERNAME", "minecraft_user");
        String pass = prop("DB_PASSWORD", "minecraft_password");

        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(url);
        hc.setUsername(user);
        hc.setPassword(pass);
        hc.setMaximumPoolSize(10);

        dataSource = new HikariDataSource(hc);

        Properties props = new Properties();
        props.put(AvailableSettings.DATASOURCE, dataSource);
        props.put(AvailableSettings.HBM2DDL_AUTO, Action.VALIDATE); // схему создаём Liquibase
        props.put(AvailableSettings.SHOW_SQL, "false");
        props.put(AvailableSettings.DIALECT, "org.hibernate.dialect.PostgreSQLDialect");

        Configuration cfg = new Configuration();
        cfg.addAnnotatedClass(MessageEntity.class);
        cfg.addProperties(props);

        sessionFactory = cfg.buildSessionFactory();

        applyLiquibase(url, user, pass);
    }

    private static void applyLiquibase(String url, String user, String pass) {
        try {
            try (var conn = DriverManager.getConnection(url, user, pass)) {
                var database = DatabaseFactory.getInstance()
                        .findCorrectDatabaseImplementation(new JdbcConnection(conn));
                var liqui = new Liquibase(
                        "db/changelog/changelog-master.xml",
                        new ClassLoaderResourceAccessor(),
                        database
                );
                liqui.update((String) null);
                MessageMod.LOGGER.info("Liquibase migrations applied");
            }
        } catch (Exception e) {
            MessageMod.LOGGER.error("Liquibase failed", e);
            throw new RuntimeException(e);
        }
    }

    public static void close() {
        if (sessionFactory != null) sessionFactory.close();
        if (dataSource != null) dataSource.close();
    }

    private static String prop(String key, String def) {
        String v = System.getProperty(key);
        if (v != null && !v.isBlank()) return v;
        v = System.getenv(key);
        if (v != null && !v.isBlank()) return v;
        return def;
    }

    public static CompletableFuture<Void> saveMessageAsync(UUID uuid, String text) {
        return CompletableFuture.runAsync(() -> saveMessage(uuid, text));
    }

    public static void saveMessage(UUID uuid, String text) {
        try (var session = sessionFactory.openSession()) {
            var tx = session.beginTransaction();
            session.persist(new MessageEntity(uuid, text));
            tx.commit();
        }
    }
}
