package com.dorm.business.group.mapper;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.dorm.business.address.service.AddressService;
import com.dorm.business.catalog.service.CatalogService;
import com.dorm.business.group.model.GroupModels;
import com.dorm.business.group.service.GroupInvitationRateLimiter;
import com.dorm.business.group.service.GroupService;
import com.dorm.business.shop.entity.ShopSettings;
import com.dorm.business.shop.service.ShopService;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

/** Isolated SQL mapping test; does not assert MySQL locking or contact a business database. */
class GroupPageMapperTest {
    @Test
    void membershipScopePaginationAndBatchPricesUseTheActualMappedSql() throws Exception {
        var ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:group-page-" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE");
        var config = new Configuration(new Environment("group-page", new JdbcTransactionFactory(), ds));
        config.setMapUnderscoreToCamelCase(true);
        config.setArgNameBasedConstructorAutoMapping(true);
        config.addMapper(GroupMapper.class);
        try (var session = new SqlSessionFactoryBuilder().build(config).openSession()) {
            var connection = session.getConnection();
            try (var sql = connection.createStatement()) {
                sql.execute("CREATE TABLE customers(id BIGINT PRIMARY KEY,nickname VARCHAR(50))");
                sql.execute("CREATE TABLE shopping_groups(id BIGINT PRIMARY KEY,host_customer_id BIGINT,invitation_code VARCHAR(32),status VARCHAR(20),version BIGINT,min_members INT,max_members INT,expires_at TIMESTAMP,building_name VARCHAR(100),room VARCHAR(50),recipient_name VARCHAR(50),recipient_phone VARCHAR(20),created_at TIMESTAMP,updated_at TIMESTAMP)");
                sql.execute("CREATE TABLE shopping_group_members(id BIGINT AUTO_INCREMENT PRIMARY KEY,group_id BIGINT,customer_id BIGINT,joined_at TIMESTAMP,left_at TIMESTAMP,created_at TIMESTAMP,updated_at TIMESTAMP,UNIQUE(group_id,customer_id))");
                sql.execute("CREATE TABLE orders(id BIGINT PRIMARY KEY,group_id BIGINT UNIQUE)");
                sql.execute("CREATE TABLE categories(id BIGINT PRIMARY KEY,enabled BOOLEAN)");
                sql.execute("CREATE TABLE products(id BIGINT PRIMARY KEY,category_id BIGINT,name VARCHAR(100),cover_image_url VARCHAR(200),status VARCHAR(20))");
                sql.execute("CREATE TABLE product_variants(id BIGINT PRIMARY KEY,product_id BIGINT,name VARCHAR(100),price_cents INT,group_price_cents INT,on_hand_quantity INT,reserved_quantity INT,enabled BOOLEAN)");
                sql.execute("CREATE TABLE shopping_group_items(id BIGINT PRIMARY KEY,group_id BIGINT,member_id BIGINT,variant_id BIGINT,quantity INT)");
                sql.execute("INSERT INTO customers VALUES(10,'host'),(20,'member'),(21,'former'),(30,'outsider')");
                sql.execute("INSERT INTO categories VALUES(1,TRUE)");
                sql.execute("INSERT INTO products VALUES(1,1,'chips','/chips.png','active')");
                sql.execute("INSERT INTO product_variants VALUES(30,1,'original',600,500,10,0,TRUE)");
            }
            var now = LocalDateTime.now(ZoneOffset.UTC);
            var mapper = session.getMapper(GroupMapper.class);
            var states = List.of("open", "open", "cancelled", "completed", "locked", "locked", "open", "open");
            for (int id = 1; id <= states.size(); id++) {
                try (var insert = connection.prepareStatement("INSERT INTO shopping_groups VALUES(?,10,? ,?,1,3,4,?,'building','302','name','13800138000',?,?)")) {
                    insert.setLong(1, id); insert.setString(2, String.format("%032d", id)); insert.setString(3, states.get(id - 1));
                    insert.setObject(4, List.of(2, 4, 6).contains(id) ? now.minusDays(1) : now.plusDays(1));
                    insert.setObject(5, now); insert.setObject(6, now); insert.executeUpdate();
                }
                mapper.addMember(id, id == 7 ? 30 : 20, now);
            }
            var left = mapper.membership(8, 20);
            mapper.leave(left.id(), now);
            mapper.addMember(1, 10, now);
            mapper.addMember(1, 21, now);
            var former = mapper.membership(1, 21);
            mapper.leave(former.id(), now);
            try (var sql = connection.createStatement()) {
                var member = mapper.membership(1, 20);
                var host = mapper.membership(1, 10);
                sql.execute("INSERT INTO shopping_group_items VALUES(1,1," + member.id() + ",30,2),(2,1," + host.id() + ",30,1),(3,1," + former.id() + ",30,99)");
                sql.execute("INSERT INTO orders VALUES(900,5)");
            }
            assertThat(mapper.countMine(20, "current", now)).isEqualTo(2);
            assertThat(mapper.countMine(20, "history", now)).isEqualTo(4);
            assertThat(mapper.countMine(99, "current", now)).isZero();
            assertThat(mapper.pageMine(20, "current", now, 1, 1)).extracting(row -> row.id()).containsExactly(1L);
            assertThat(mapper.pageMine(20, "history", now, 20, 0)).extracting(row -> row.id()).containsExactly(6L, 4L, 3L, 2L);
            assertThat(mapper.pageOverviews(List.of(1L, 5L))).filteredOn(row -> row.groupId() == 5).first().extracting(GroupModels.Overview::orderId).isEqualTo(900L);
            assertThat(mapper.pageItems(List.of(1L))).hasSize(2);
            // The same ItemView mapping continues to serve GR02.
            assertThat(mapper.items(1)).hasSize(2);
            var shop = mock(ShopService.class);
            when(shop.settings()).thenReturn(new ShopSettings(1,"shop",200,1900,15,30,15,3,4,15,null,null,null,null));
            var service = new GroupService(mapper, mock(AddressService.class), shop, mock(CatalogService.class), new GroupInvitationRateLimiter(), "");
            var page = service.page(20, "current", 1, 20);
            var group = page.items().stream().filter(row -> row.id().equals("1")).findFirst().orElseThrow();
            assertThat(group.room()).isNull();
            assertThat(group.memberCount()).isEqualTo(2);
            assertThat(group.itemCount()).isEqualTo(3);
            assertThat(group.previewImageUrls()).containsExactly("/chips.png");
            assertThat(group.money()).isEqualTo(new GroupModels.Money(1800,300,200,1700));
            assertThat(service.page(10,"current",1,20).items().getFirst().room()).isEqualTo("302");
        }
    }
}
