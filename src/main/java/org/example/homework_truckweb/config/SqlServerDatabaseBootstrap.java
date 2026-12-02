package org.example.homework_truckweb.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

@Configuration
public class SqlServerDatabaseBootstrap {
  private static final Logger log = LoggerFactory.getLogger(SqlServerDatabaseBootstrap.class);
  private static final String SCHEMA_SCRIPT = "db/sqlserver/schema.sql";
  private static final String MIGRATION_SCRIPT = "db/sqlserver/migrations.sql";

  @Bean
  static BeanFactoryPostProcessor initializeDatabase(Environment environment) {
    return beanFactory -> {
      if (!environment.getProperty("app.database.initialize", Boolean.class, true)) {
        log.info("Database initialization is disabled.");
        return;
      }

      String url = environment.getRequiredProperty("spring.datasource.url");
      String username = environment.getRequiredProperty("spring.datasource.username");
      String password = environment.getRequiredProperty("spring.datasource.password");
      DatabaseConnection database = DatabaseConnection.from(url);

      createDatabaseIfMissing(database, username, password);
      initializeSchemaIfEmpty(url, username, password, database.name());
      executeMigrations(url, username, password, database.name());
    };
  }

  private static void createDatabaseIfMissing(
      DatabaseConnection database, String username, String password) {
    try (Connection connection =
            DriverManager.getConnection(database.masterUrl(), username, password);
        Statement statement = connection.createStatement()) {
      if (databaseExists(statement, database.name())) {
        log.info("SQL Server database '{}' already exists; creation is skipped.", database.name());
        return;
      }

      statement.execute("CREATE DATABASE [" + database.name() + "]");
      log.info("SQL Server database '{}' was created.", database.name());
    } catch (Exception exception) {
      throw new IllegalStateException(
          "Unable to create or verify SQL Server database '" + database.name() + "'", exception);
    }
  }

  private static void initializeSchemaIfEmpty(
      String url, String username, String password, String databaseName) {
    try (Connection connection = DriverManager.getConnection(url, username, password)) {
      if (!isEmpty(connection)) {
        log.info("Database '{}' contains user tables; schema script is skipped.", databaseName);
        return;
      }

      log.info("Database '{}' is empty; executing {}.", databaseName, SCHEMA_SCRIPT);
      ScriptUtils.executeSqlScript(connection, new ClassPathResource(SCHEMA_SCRIPT));
      log.info("Database '{}' schema was created successfully.", databaseName);
    } catch (Exception exception) {
      throw new IllegalStateException(
          "Unable to initialize schema for SQL Server database '" + databaseName + "'", exception);
    }
  }

  private static boolean databaseExists(Statement statement, String databaseName) throws Exception {
    try (ResultSet result = statement.executeQuery("SELECT DB_ID(N'" + databaseName + "')")) {
      return result.next() && result.getObject(1) != null;
    }
  }

  private static void executeMigrations(
      String url, String username, String password, String databaseName) {
    try (Connection connection = DriverManager.getConnection(url, username, password)) {
      ScriptUtils.executeSqlScript(connection, new ClassPathResource(MIGRATION_SCRIPT));
      log.info("Database migrations checked for '{}'.", databaseName);
    } catch (Exception exception) {
      throw new IllegalStateException(
          "Unable to apply database migrations for '" + databaseName + "'", exception);
    }
  }

  private static boolean isEmpty(Connection connection) throws Exception {
    String sql = "SELECT COUNT(*) FROM sys.tables WHERE is_ms_shipped = 0";
    try (Statement statement = connection.createStatement();
        ResultSet result = statement.executeQuery(sql)) {
      return result.next() && result.getInt(1) == 0;
    }
  }

  private record DatabaseConnection(String masterUrl, String name) {
    static DatabaseConnection from(String url) {
      String marker = ";databaseName=";
      int start = url.toLowerCase(Locale.ROOT).indexOf(marker.toLowerCase(Locale.ROOT));
      if (start < 0) {
        throw new IllegalArgumentException(
            "spring.datasource.url must include ';databaseName=TruckWeb'");
      }
      int nameStart = start + marker.length();
      int nameEnd = url.indexOf(';', nameStart);
      if (nameEnd < 0) nameEnd = url.length();
      String name = url.substring(nameStart, nameEnd);
      if (!name.matches("[A-Za-z0-9_]+")) {
        throw new IllegalArgumentException("Database name contains unsupported characters");
      }
      return new DatabaseConnection(
          url.substring(0, nameStart) + "master" + url.substring(nameEnd), name);
    }
  }
}
