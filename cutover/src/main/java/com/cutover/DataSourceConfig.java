package com.cutover;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

/**
 * DataSources.
 * - spring.datasource : this app's own H2 DB (primary; used by BoardRepository, @Transactional)
 * - datasource.alm       : ALM DB       → @Qualifier("almJdbcTemplate") / @Qualifier("almDataSource")
 * - datasource.scheduler : Scheduler DB → @Qualifier("schedulerJdbcTemplate") / @Qualifier("schedulerDataSource")
 *   Each is created only when its url is set (connection info in ./db.yml; temporary H2 memory DB until replaced).
 * To add another DB, copy the three alm methods and change "alm" to the new name.
 */
@Configuration
public class DataSourceConfig {

    // ---- this app (H2) ----
    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource")
    public DataSourceProperties appDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    @Primary
    public DataSource dataSource(@Qualifier("appDataSourceProperties") DataSourceProperties p) {
        return p.initializeDataSourceBuilder().build();
    }

    @Bean
    @Primary
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    // ---- ALM (WBS, program progress, defects) ----
    @Bean
    @ConfigurationProperties("datasource.alm")
    @ConditionalOnProperty("datasource.alm.url")
    public DataSourceProperties almDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    @ConditionalOnProperty("datasource.alm.url")
    public DataSource almDataSource(@Qualifier("almDataSourceProperties") DataSourceProperties p) {
        return p.initializeDataSourceBuilder().build();
    }

    @Bean
    @ConditionalOnProperty("datasource.alm.url")
    public JdbcTemplate almJdbcTemplate(@Qualifier("almDataSource") DataSource ds) {
        return new JdbcTemplate(ds);
    }

    // ---- Job scheduler ----
    @Bean
    @ConfigurationProperties("datasource.scheduler")
    @ConditionalOnProperty("datasource.scheduler.url")
    public DataSourceProperties schedulerDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    @ConditionalOnProperty("datasource.scheduler.url")
    public DataSource schedulerDataSource(@Qualifier("schedulerDataSourceProperties") DataSourceProperties p) {
        return p.initializeDataSourceBuilder().build();
    }

    @Bean
    @ConditionalOnProperty("datasource.scheduler.url")
    public JdbcTemplate schedulerJdbcTemplate(@Qualifier("schedulerDataSource") DataSource ds) {
        return new JdbcTemplate(ds);
    }
}
