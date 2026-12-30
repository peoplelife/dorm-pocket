package com.dorm.business.catalog.mapper;

import static org.assertj.core.api.Assertions.*;
import com.dorm.business.catalog.model.AssistantCatalogModels;
import com.dorm.business.catalog.service.AssistantCatalogService;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import java.util.*;

class AssistantCatalogQueryTest {
    @Test void searchesConcreteVariantsAndKeepsHiddenFactsPrivate() throws Exception {
        var source=new JdbcDataSource();
        source.setURL("jdbc:h2:mem:assistant-"+UUID.randomUUID()+";MODE=MySQL;DATABASE_TO_LOWER=TRUE");
        var config=new Configuration(new Environment("assistant",new JdbcTransactionFactory(),source));
        config.setMapUnderscoreToCamelCase(true); config.setArgNameBasedConstructorAutoMapping(true); config.addMapper(CatalogMapper.class);
        try(var session=new SqlSessionFactoryBuilder().build(config).openSession()) {
            try(var sql=session.getConnection().createStatement()) {
                sql.execute("CREATE TABLE categories(id BIGINT PRIMARY KEY,enabled INT)");
                sql.execute("CREATE TABLE products(id BIGINT PRIMARY KEY,category_id BIGINT,name VARCHAR(100),description VARCHAR(2000),cover_image_url VARCHAR(100),status VARCHAR(20),sort_order INT)");
                sql.execute("CREATE TABLE product_variants(id BIGINT PRIMARY KEY,product_id BIGINT,name VARCHAR(100),price_cents INT,on_hand_quantity INT,reserved_quantity INT,enabled INT)");
                sql.execute("INSERT INTO categories VALUES(1,1),(2,0)");
                sql.execute("INSERT INTO products VALUES(1,1,'薯片',REPEAT('公开描述',200),'cover','active',1),(2,2,'隐藏商品','私密','hidden','active',2),(3,1,'下架商品','私密','hidden','inactive',3)");
                sql.execute("INSERT INTO product_variants VALUES(10,1,'原味',100,20,2,1),(11,1,'海盐',300,20,2,1),(12,1,'海盐辣味',200,20,2,1),(13,1,'海盐',50,20,20,1),(14,1,'海盐',50,20,0,0),(20,2,'海盐',50,20,0,1),(30,3,'海盐',50,20,0,1)");
            }
            var service=new AssistantCatalogService(session.getMapper(CatalogMapper.class));
            var found=service.search(new AssistantCatalogModels.SearchInput("海盐","1",300,List.of("辣"),List.of()));
            assertThat(found.items()).singleElement().satisfies(v -> {
                assertThat(v.variantId()).isEqualTo("11");
                assertThat(v.priceCents()).isEqualTo(300);
                assertThat(v.availableQuantity()).isEqualTo(18);
                assertThat(v.description()).hasSize(500);
                assertThat(v.descriptionTruncated()).isTrue();
            });
            assertThat(service.search(new AssistantCatalogModels.SearchInput("海盐",null,299,List.of("辣"),List.of())).items()).isEmpty();
            var exclusions=java.util.stream.IntStream.range(0,21).mapToObj(i -> "未命中排除词"+i).toList();
            assertThat(service.search(new AssistantCatalogModels.SearchInput("海盐",null,300,exclusions,List.of())).items())
                    .extracting(AssistantCatalogModels.CandidateVariant::variantId).containsExactly("11","12");
            assertThat(service.search(new AssistantCatalogModels.SearchInput("海盐",null,null,List.of(),List.of("11","12"))).items()).isEmpty();
            assertThat(service.search(new AssistantCatalogModels.SearchInput("' OR 1=1 --",null,null,List.of(),List.of())).items()).isEmpty();
            var facts=service.facts(List.of("20","11","999","13"));
            assertThat(facts).extracting(AssistantCatalogModels.VariantFact::availability).containsExactly("unavailable","available","not_found","sold_out");
            assertThat(facts.getFirst().description()).isNull();
            assertThat(facts.getFirst().priceCents()).isNull();
            assertThat(facts.get(1).description()).hasSize(800);
        }
    }
}
