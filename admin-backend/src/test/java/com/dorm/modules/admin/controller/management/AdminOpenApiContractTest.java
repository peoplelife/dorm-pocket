package com.dorm.modules.admin.controller.management;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dorm.DormApplication;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = DormApplication.class, properties = {
        "dorm.jobs.enabled=false", "dorm.payment.reconciliation-enabled=false"
})
@ActiveProfiles({"test", "unit-test"})
@AutoConfigureMockMvc
class AdminOpenApiContractTest {
    @TempDir static Path publicDirectory;

    @DynamicPropertySource
    static void uploadDirectory(DynamicPropertyRegistry registry) {
        registry.add("app.upload.directory", () -> publicDirectory.toString());
    }

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;

    @Test
    void keepsOrderSnapshotsSeparateFromCurrentGroupSelections() throws Exception {
        String json = mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode api = mapper.readTree(json);
        JsonNode schemas = api.path("components").path("schemas");
        JsonNode order = responseData(api, schemas, "/v1/admin/orders/{id}");
        JsonNode group = responseData(api, schemas, "/v1/admin/groups/{id}");
        JsonNode orderItems = order.path("properties").path("items").path("items");
        JsonNode groupItems = group.path("properties").path("items").path("items");

        assertThat(orderItems.path("$ref").asText()).isEqualTo("#/components/schemas/AdminOrderItem");
        assertThat(groupItems.path("$ref").asText()).isEqualTo("#/components/schemas/AdminGroupItem");
        JsonNode orderFields = resolve(schemas, orderItems).path("properties");
        JsonNode groupFields = resolve(schemas, groupItems).path("properties");
        assertThat(orderFields.has("selectedByCustomerId")).isTrue();
        assertThat(orderFields.has("payableUnitPriceCents")).isTrue();
        assertThat(orderFields.has("memberId")).isFalse();
        assertThat(groupFields.has("memberId")).isTrue();
        assertThat(groupFields.has("priceCents")).isTrue();
        assertThat(groupFields.has("payableUnitPriceCents")).isFalse();
        assertThat(api.path("paths").has("/v1/users")).isTrue();
        assertThat(api.path("paths").has("/v1/ai/evaluation-datasets")).isTrue();
        JsonNode movements = responseData(api, schemas, "/v1/admin/stock-movements");
        JsonNode movementFields = resolve(schemas, movements.path("properties").path("list").path("items")).path("properties");
        assertThat(movementFields.path("actorRef").path("type").asText()).isEqualTo("string");
        assertThat(movementFields.path("actorName").path("type").asText()).isEqualTo("string");

        String output = System.getProperty("openapi.output");
        if (output != null) Files.writeString(Path.of(output), json, StandardCharsets.UTF_8);
    }

    private static JsonNode responseData(JsonNode api, JsonNode schemas, String path) {
        JsonNode content = api.path("paths").path(path).path("get").path("responses").path("200").path("content");
        JsonNode envelope = resolve(schemas, content.elements().next().path("schema"));
        return resolve(schemas, envelope.path("properties").path("data"));
    }

    private static JsonNode resolve(JsonNode schemas, JsonNode schema) {
        return schema.has("$ref") ? schemas.path(schema.path("$ref").asText().substring("#/components/schemas/".length())) : schema;
    }
}
