package com.dorm.business.catalog.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import java.util.UUID;

class CatalogMapperSearchTest {
    @Test
    void productSearchMatchesEnabledVariantNamesButIgnoresDisabledVariants() throws Exception {
        var dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:catalog-search-" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE");
        var configuration = new Configuration(new Environment("catalog-search", new JdbcTransactionFactory(), dataSource));
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setArgNameBasedConstructorAutoMapping(true);
        configuration.addMapper(CatalogMapper.class);

        try (var session = new SqlSessionFactoryBuilder().build(configuration).openSession()) {
            var connection = session.getConnection();
            try (var sql = connection.createStatement()) {
                sql.execute("CREATE TABLE categories(id BIGINT PRIMARY KEY,enabled INT NOT NULL)");
                sql.execute("CREATE TABLE products(id BIGINT PRIMARY KEY,category_id BIGINT,name VARCHAR(100),description VARCHAR(200),cover_image_url VARCHAR(200),status VARCHAR(20),sort_order INT)");
                sql.execute("CREATE TABLE product_variants(id BIGINT PRIMARY KEY,product_id BIGINT,name VARCHAR(100),enabled INT NOT NULL)");
                sql.execute("INSERT INTO categories VALUES(1,1)");
                sql.execute("INSERT INTO products VALUES(1,1,'咔滋原切薯片',NULL,'/chips.png','active',1),(2,1,'坚果礼包',NULL,'/nuts.png','active',2)");
                sql.execute("INSERT INTO product_variants VALUES(10,1,'经典海盐味',1),(20,2,'经典装',1),(21,2,'海盐口味',0)");
            }

            var mapper = session.getMapper(CatalogMapper.class);
            assertThat(mapper.products(null, "薯片", "default", 20, 0)).extracting(row -> row.id()).containsExactly(1L);
            assertThat(mapper.products(null, "海盐", "default", 20, 0)).extracting(row -> row.id()).containsExactly(1L);
            assertThat(mapper.count(null, "海盐")).isEqualTo(1);
            assertThat(mapper.products(null, "海盐口味", "default", 20, 0)).isEmpty();
        }
    }
}
