package com.dorm.testsupport;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.mysql.cj.jdbc.MysqlDataSource;

import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.UUID;

import javax.sql.DataSource;

/** Creates/drops only an unpredictable test schema on an explicitly provided disposable server. */
public final class MySqlTestSupport implements AutoCloseable {
    public final JdbcTemplate jdbc;
    public final PlatformTransactionManager transactions;
    public final DataSource dataSource;
    private final SqlSessionTemplate sessions;
    private final String schema = "dorm_test_" + UUID.randomUUID().toString().replace("-", "");
    private final String rootUrl;
    private final String username;
    private final String password;

    public MySqlTestSupport() throws Exception {
        this(true);
    }

    public MySqlTestSupport(boolean initializeSchema) throws Exception {
        rootUrl = System.getenv("DORM_TEST_JDBC_URL");
        if (rootUrl == null
                || !rootUrl.matches("jdbc:mysql://(?:127\\.0\\.0\\.1|localhost):[0-9]+/"))
            throw new IllegalStateException(
                    "Tests require explicit disposable localhost MySQL URL without a database");
        username = System.getenv().getOrDefault("DORM_TEST_DB_USER", "root");
        password = System.getenv().getOrDefault("DORM_TEST_DB_PASSWORD", "");
        try (var connection = DriverManager.getConnection(rootUrl, username, password);
                var statement = connection.createStatement()) {
            statement.execute(
                    "CREATE DATABASE "
                            + schema
                            + " CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci");
        }
        var mysql = new MysqlDataSource();
        mysql.setUrl(
                rootUrl
                        + schema
                        + "?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true&allowPublicKeyRetrieval=true&useSSL=false");
        mysql.setUser(username);
        mysql.setPassword(password);
        dataSource = mysql;
        jdbc = new JdbcTemplate(dataSource);
        transactions = new DataSourceTransactionManager(dataSource);
        if (initializeSchema) {
            try {
                executeSqlScript("schema.sql");
            } catch (Exception failure) {
                try {
                    close();
                } catch (Exception cleanupFailure) {
                    failure.addSuppressed(cleanupFailure);
                }
                throw failure;
            }
        }
        var config = new MybatisConfiguration();
        config.setMapUnderscoreToCamelCase(true);
        config.setArgNameBasedConstructorAutoMapping(true);
        for (String domain :
                new String[] {
                    "account",
                    "shop",
                    "address",
                    "catalog",
                    "cart",
                    "group",
                    "order",
                    "inventory",
                    "payment",
                    "refund",
                    "delivery"
                }) {
            config.addMappers("com.dorm.business." + domain + ".mapper");
        }
        config.addMappers("com.dorm.modules.admin.mapper");
        var factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setConfiguration(config);
        sessions = new SqlSessionTemplate(factory.getObject());
    }

    public <T> T mapper(Class<T> type) {
        return sessions.getMapper(type);
    }

    /** Runs the production scripts against this isolated schema, stopping and closing on failure. */
    public void executeSqlScript(String file) throws Exception {
        String sql = Files.readString(Path.of("sql", file), StandardCharsets.UTF_8);
        if (file.equals("schema.sql")) sql = sql.replaceAll("(?im)^\\s*CREATE DATABASE[^;]+;\\s*", "");
        sql = sql.replaceAll("(?im)^\\s*USE\\s+`?dorm_pocket`?\\s*;\\s*", "");
        try (var connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection, new ByteArrayResource(sql.getBytes(StandardCharsets.UTF_8)));
        }
    }

    public void tx(Runnable body) {
        new TransactionTemplate(transactions).executeWithoutResult(s -> body.run());
    }

    @Override
    public void close() throws Exception {
        if (!schema.matches("dorm_test_[0-9a-f]{32}"))
            throw new IllegalStateException("Unexpected test schema");
        try (var connection = DriverManager.getConnection(rootUrl, username, password);
                var statement = connection.createStatement()) {
            statement.execute("DROP DATABASE " + schema);
        }
    }
}
