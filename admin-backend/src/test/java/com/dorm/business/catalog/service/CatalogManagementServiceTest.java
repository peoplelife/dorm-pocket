package com.dorm.business.catalog.service;

import static org.assertj.core.api.Assertions.*;

import com.dorm.business.catalog.mapper.CatalogManagementMapper;
import com.dorm.business.catalog.model.CatalogManagementModels.VariantCreate;
import com.dorm.business.catalog.model.CatalogManagementModels.VariantUpdate;
import com.dorm.business.error.BusinessException;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

class CatalogManagementServiceTest {
    private static final Instant VERSION = Instant.parse("2026-12-14T00:00:00Z");
    private SqlSession session;
    private CatalogManagementService service;

    @BeforeEach
    void database() throws Exception {
        var source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:catalog-management-" + UUID.randomUUID()
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        var configuration = new Configuration(new Environment("catalog-management", new JdbcTransactionFactory(), source));
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setArgNameBasedConstructorAutoMapping(true);
        configuration.addMapper(CatalogManagementMapper.class);
        session = new SqlSessionFactoryBuilder().build(configuration).openSession();
        try (var sql = session.getConnection().createStatement()) {
            sql.execute("SET TIME ZONE 'UTC'");
            sql.execute("CREATE TABLE categories(id BIGINT AUTO_INCREMENT PRIMARY KEY,name VARCHAR(64),icon_url VARCHAR(2048),enabled BOOLEAN,sort_order INT,created_at TIMESTAMP(6),updated_at TIMESTAMP(6))");
            sql.execute("CREATE TABLE products(id BIGINT AUTO_INCREMENT PRIMARY KEY,category_id BIGINT,name VARCHAR(160),description TEXT,cover_image_url VARCHAR(2048),status VARCHAR(16),sort_order INT,created_at TIMESTAMP(6),updated_at TIMESTAMP(6))");
            sql.execute("CREATE TABLE product_variants(id BIGINT AUTO_INCREMENT PRIMARY KEY,product_id BIGINT,name VARCHAR(120),price_cents INT,group_price_cents INT,enabled BOOLEAN,on_hand_quantity INT,reserved_quantity INT,created_at TIMESTAMP(6),updated_at TIMESTAMP(6))");
            sql.execute("INSERT INTO categories VALUES(1,'零食',NULL,TRUE,0,TIMESTAMP '2026-12-14 00:00:00',TIMESTAMP '2026-12-14 00:00:00')");
            sql.execute("INSERT INTO products VALUES(1,1,'薯片',NULL,'https://cdn.example.test/chips.png','draft',0,TIMESTAMP '2026-12-14 00:00:00',TIMESTAMP '2026-12-14 00:00:00')");
            sql.execute("INSERT INTO product_variants VALUES(10,1,'原味',500,400,TRUE,0,0,TIMESTAMP '2026-12-14 00:00:00',TIMESTAMP '2026-12-14 00:00:00')");
        }
        service = new CatalogManagementService(session.getMapper(CatalogManagementMapper.class));
    }

    @AfterEach
    void close() {
        if (session != null) session.close();
    }

    @Test
    void zeroInventoryCanBePublishedAndDefaultVariantRemainsSmallestEnabledId() throws Exception {
        execute("INSERT INTO product_variants VALUES(11,1,'有货装',600,NULL,TRUE,9,0,TIMESTAMP '2026-12-14 00:00:00',TIMESTAMP '2026-12-14 00:00:00')");
        service.setProductStatus(1, "active", VERSION);
        assertThat(value("SELECT status FROM products WHERE id=1")).isEqualTo("active");
        assertThat(service.detail(1).defaultVariantId()).isEqualTo("10");
    }

    @Test
    void disabledCategoryMissingImageAndNoEnabledVariantEachPreventPublication() throws Exception {
        execute("UPDATE categories SET enabled=FALSE WHERE id=1");
        assertThatThrownBy(() -> publish()).isInstanceOf(BusinessException.class);
        execute("UPDATE categories SET enabled=TRUE WHERE id=1");
        execute("UPDATE products SET cover_image_url=NULL WHERE id=1");
        assertThatThrownBy(() -> publish()).isInstanceOf(BusinessException.class);
        execute("UPDATE products SET cover_image_url='javascript:alert(1)' WHERE id=1");
        assertThatThrownBy(() -> publish()).isInstanceOf(BusinessException.class);
        execute("UPDATE products SET cover_image_url='https://cdn.example.test/chips.png' WHERE id=1");
        execute("UPDATE product_variants SET enabled=FALSE WHERE id=10");
        assertThatThrownBy(() -> publish()).isInstanceOf(BusinessException.class);
        assertThat(value("SELECT status FROM products WHERE id=1")).isEqualTo("draft");
    }

    @Test
    void metadataSavePreservesStockAndRejectsStaleVersion() throws Exception {
        execute("UPDATE product_variants SET on_hand_quantity=12,reserved_quantity=4 WHERE id=10");
        var command = new VariantUpdate("新口味", 700, 650, VERSION);
        service.updateVariant(10, command);
        assertThat(value("SELECT on_hand_quantity FROM product_variants WHERE id=10")).isEqualTo(12);
        assertThat(value("SELECT reserved_quantity FROM product_variants WHERE id=10")).isEqualTo(4);
        assertThat(value("SELECT price_cents FROM product_variants WHERE id=10")).isEqualTo(700);
        assertThatThrownBy(() -> service.updateVariant(10, command))
                .isInstanceOf(BusinessException.class).hasMessageContaining("刷新");
    }

    @Test
    void newVariantStartsAtZeroAndInvalidGroupPriceIsRejected() throws Exception {
        var valid = new VariantCreate("家庭装", 1000, null, true);
        service.createVariant(1, valid);
        assertThat(value("SELECT on_hand_quantity FROM product_variants WHERE name='家庭装'")).isEqualTo(0);
        assertThat(value("SELECT reserved_quantity FROM product_variants WHERE name='家庭装'")).isEqualTo(0);
        var invalid = new VariantCreate("错误价格", 500, 600, true);
        assertThatThrownBy(() -> service.createVariant(1, invalid))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void bundledSeedImageCanBeKeptWhenPublishingAnExistingProduct() throws Exception {
        execute("UPDATE products SET cover_image_url='/static/home/sea-salt-chips.png' WHERE id=1");
        publish();
        assertThat(value("SELECT status FROM products WHERE id=1")).isEqualTo("active");
    }

    @Test
    void localImageReferencesRejectDecodedTraversalAndUnsupportedImageTypes() throws Exception {
        for (String image : new String[]{"/public/%2e%2e/private.png", "/public/example.svg", "/static/../private.png"}) {
            execute("UPDATE products SET cover_image_url='" + image + "' WHERE id=1");
            assertThatThrownBy(this::publish).isInstanceOf(BusinessException.class);
        }
    }

    private void publish() throws Exception {
        service.setProductStatus(1, "active", VERSION);
    }

    private void execute(String sql) throws Exception {
        try (var statement = session.getConnection().createStatement()) { statement.execute(sql); }
    }

    private Object value(String sql) throws Exception {
        try (var statement = session.getConnection().createStatement(); var result = statement.executeQuery(sql)) {
            result.next();
            return result.getObject(1);
        }
    }
}
