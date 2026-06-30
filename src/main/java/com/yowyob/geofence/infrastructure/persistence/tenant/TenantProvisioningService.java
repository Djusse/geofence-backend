package com.yowyob.geofence.infrastructure.persistence.tenant;

import lombok.extern.slf4j.Slf4j;
import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

@Slf4j
@Service
public class TenantProvisioningService {

    private final DataSource dataSource;

    @Autowired
    public TenantProvisioningService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Crée un nouveau schéma PostgreSQL pour une plateforme et applique
     * les migrations Flyway pour initialiser les structures d'objets et de mesures.
     *
     * @param tenantId Identifiant unique du tenant (ex: platform_12345)
     */
    public void provisionTenant(String tenantId) {
        log.info("Starting provisioning of new tenant schema: {}", tenantId);
        
        // Sécurité : s'assurer que le tenantId respecte le pattern pour éviter l'injection SQL
        if (tenantId == null || !tenantId.matches("^platform_[a-zA-Z0-9_-]+$")) {
            throw new IllegalArgumentException("Invalid tenant identifier. Must match platform_[a-zA-Z0-9_-]+");
        }

        // 1. Créer le schéma dans PostgreSQL si inexistant
        createSchema(tenantId);

        // 2. Instancier et configurer Flyway programmatiquement pour ce schéma
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .schemas(tenantId)
                .locations("classpath:db/migration/tenant_template")
                .baselineOnMigrate(true)
                .load();

        // 3. Exécuter les migrations (création des tables, hypertable, politiques)
        flyway.migrate();
        log.info("Tenant schema {} successfully provisioned and migrated.", tenantId);
    }

    private void createSchema(String schemaName) {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            
            log.debug("Creating schema: {}", schemaName);
            statement.execute("CREATE SCHEMA IF NOT EXISTS " + schemaName);
            
        } catch (SQLException e) {
            log.error("Failed to create database schema: {}", schemaName, e);
            throw new RuntimeException("Could not create tenant database schema", e);
        }
    }
}
