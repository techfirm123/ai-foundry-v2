package com.techfirm.foundry.runtime.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.DataSourceInitializer;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

@Configuration
public class SqliteDataSourceConfiguration {

  @Bean(destroyMethod = "close")
  public HikariDataSource dataSource(@Value("${foundry.data-directory}") String dataDirectory)
      throws IOException {

    Path directory = Path.of(dataDirectory).toAbsolutePath().normalize();
    Files.createDirectories(directory);

    Path databaseFile = directory.resolve("foundry.sqlite3");

    HikariConfig config = new HikariConfig();
    config.setPoolName("foundry-sqlite-pool");
    config.setDriverClassName("org.sqlite.JDBC");
    config.setJdbcUrl("jdbc:sqlite:" + databaseFile);
    config.setMaximumPoolSize(4);
    config.setMinimumIdle(1);
    config.setConnectionTimeout(10_000);
    config.setConnectionInitSql("PRAGMA busy_timeout = 5000");

    return new HikariDataSource(config);
  }

  @Bean
  public DataSourceInitializer dataSourceInitializer(HikariDataSource dataSource) {
    ResourceDatabasePopulator populator =
        new ResourceDatabasePopulator(new ClassPathResource("db/schema.sql"));

    DataSourceInitializer initializer = new DataSourceInitializer();
    initializer.setDataSource(dataSource);
    initializer.setDatabasePopulator(populator);
    initializer.setEnabled(true);

    return initializer;
  }
}
