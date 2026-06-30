package com.yowyob.geofence.infrastructure.persistence.tenant;

import lombok.extern.slf4j.Slf4j;
import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

@Slf4j
@Component
public class SchemaMultiTenantConnectionProvider implements MultiTenantConnectionProvider<String> {

    private final DataSource dataSource;

    public SchemaMultiTenantConnectionProvider(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Connection getAnyConnection() throws SQLException {
        return dataSource.getConnection();
    }

    @Override
    public void releaseAnyConnection(Connection connection) throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
    }

    @Override
    public Connection getConnection(String tenantIdentifier) throws SQLException {
        log.trace("Acquiring connection for tenant: {}", tenantIdentifier);
        Connection connection = getAnyConnection();
        try {
            // Validation de sécurité basique pour éviter les injections SQL
            if (tenantIdentifier != null && tenantIdentifier.matches("^[a-zA-Z0-9_]+$")) {
                connection.createStatement().execute("SET search_path TO " + tenantIdentifier);
            } else {
                connection.createStatement().execute("SET search_path TO " + TenantContext.DEFAULT_TENANT);
            }
        } catch (SQLException e) {
            log.error("Failed to set schema search_path to: {}", tenantIdentifier, e);
            connection.close();
            throw e;
        }
        return connection;
    }

    @Override
    public void releaseConnection(String tenantIdentifier, Connection connection) throws SQLException {
        log.trace("Releasing connection for tenant: {}", tenantIdentifier);
        try {
            if (connection != null && !connection.isClosed()) {
                connection.createStatement().execute("SET search_path TO " + TenantContext.DEFAULT_TENANT);
            }
        } catch (SQLException e) {
            log.warn("Failed to reset schema search_path to default tenant on connection release", e);
        } finally {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        }
    }

    @Override
    public boolean supportsAggressiveRelease() {
        return true;
    }

    @Override
    public boolean isUnwrappableAs(Class<?> unwrapType) {
        return false;
    }

    @Override
    public <T> T unwrap(Class<T> unwrapType) {
        return null;
    }
}
