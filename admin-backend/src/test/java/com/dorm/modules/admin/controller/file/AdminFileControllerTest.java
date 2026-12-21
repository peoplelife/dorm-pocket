package com.dorm.modules.admin.controller.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dorm.DormApplication;
import com.dorm.modules.admin.security.JwtService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.nio.file.Path;
import java.nio.file.Files;
import java.util.List;

@SpringBootTest(classes = DormApplication.class)
@ActiveProfiles({"test", "unit-test"})
@AutoConfigureMockMvc
class AdminFileControllerTest {
    @TempDir static Path publicDirectory;

    @DynamicPropertySource
    static void uploadDirectory(DynamicPropertyRegistry registry) {
        registry.add("app.upload.directory", () -> publicDirectory.resolve("public").toString());
    }

    @Autowired private MockMvc mockMvc;

    @Autowired private RequestMappingHandlerMapping handlerMapping;

    @Autowired private JwtService jwtService;

    @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @org.springframework.boot.test.mock.mockito.MockBean
    private com.dorm.modules.admin.mapper.UserMapper authenticationUsers;

    @org.springframework.boot.test.mock.mockito.MockBean
    private com.dorm.modules.admin.mapper.UserRoleMapper userRoles;

    @org.springframework.boot.test.mock.mockito.MockBean
    private com.dorm.modules.admin.mapper.MenuMapper menus;

    @org.junit.jupiter.api.BeforeEach
    void setUpAuthenticationAccount() {
        jdbc.execute("CREATE TABLE IF NOT EXISTS categories(id BIGINT PRIMARY KEY,icon_url VARCHAR(2048))");
        jdbc.execute("CREATE TABLE IF NOT EXISTS products(id BIGINT PRIMARY KEY,cover_image_url VARCHAR(2048))");
        jdbc.execute("CREATE TABLE IF NOT EXISTS order_items(id BIGINT PRIMARY KEY,cover_image_url VARCHAR(2048))");
        jdbc.update("DELETE FROM categories");
        jdbc.update("DELETE FROM products");
        jdbc.update("DELETE FROM order_items");
        org.mockito.Mockito.when(userRoles.selectActiveRolesByUserId(7L))
                .thenReturn(
                        List.of(
                                new com.dorm.modules.admin.model.security.ActiveRole(
                                        3L, "file_manager", "File manager")));
        org.mockito.Mockito.when(menus.selectActivePermissionsForRoleIds(List.of(3L)))
                .thenReturn(
                        List.of(
                                new com.dorm.modules.admin.model.security.MenuPermission(
                                        "file-write", "system:file:manage")));
        org.mockito.Mockito.when(
                        authenticationUsers.selectById(org.mockito.ArgumentMatchers.anyLong()))
                .thenAnswer(
                        invocation -> {
                            var user = new com.dorm.modules.admin.entity.UserEntity();
                            user.id = invocation.getArgument(0);
                            user.status = true;
                            return user;
                        });
    }

    @Test
    void requiresAuthenticationForSingleFileUpload() throws Exception {
        mockMvc.perform(post("/v1/files"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(110005));
    }

    @Test
    void rejectsMissingSingleAndBatchUploadsWithSourceValidationEnvelope() throws Exception {
        String token = jwtService.createToken(7L, "uploader", List.of("operator"));

        for (String path : new String[] {"/v1/files", "/v1/files/batch"}) {
            mockMvc.perform(multipart(path).header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(100001))
                    .andExpect(jsonPath("$.message").value("请选择要上传的文件"))
                    .andExpect(jsonPath("$.details").value(nullValue()));
        }
    }

    @Test
    void uploadsAnAllowedZeroByteFile() throws Exception {
        String token = jwtService.createToken(7L, "uploader", List.of("operator"));
        MockMultipartFile file =
                new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);

        mockMvc.perform(
                        multipart("/v1/files")
                                .file(file)
                                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.size").value(0))
                .andExpect(jsonPath("$.data.mimetype").value("image/png"));
    }

    @Test
    void rejectsMultipleFilesOnTheSingleUploadRoute() throws Exception {
        String token = jwtService.createToken(7L, "uploader", List.of("operator"));
        MockMultipartFile first =
                new MockMultipartFile("file", "first.png", "image/png", new byte[] {1});
        MockMultipartFile second =
                new MockMultipartFile("file", "second.png", "image/png", new byte[] {2});

        mockMvc.perform(
                        multipart("/v1/files")
                                .file(first)
                                .file(second)
                                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(100001))
                .andExpect(jsonPath("$.message").value("文件数量超过限制（最多10个）"));
    }

    @Test
    void rejectsMoreThanTenBatchFilesUsingTheSourceCountError() throws Exception {
        String token = jwtService.createToken(7L, "uploader", List.of("operator"));
        MockMultipartHttpServletRequestBuilder request = multipart("/v1/files/batch");
        for (int index = 0; index < 11; index++) {
            request.file(
                    new MockMultipartFile(
                            "files", "photo-" + index + ".png", "image/png", new byte[] {1}));
        }
        request.header("Authorization", "Bearer " + token);

        mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("文件数量超过限制（最多10个）"));
    }

    @Test
    void referencedCatalogueAndHistoricalImagesCannotBeDeletedThroughPathAliases() throws Exception {
        String token = jwtService.createToken(7L, "uploader", List.of("operator"));
        Files.createDirectories(publicDirectory.resolve("public/uploads"));
        Path image = publicDirectory.resolve("public/uploads/retained.png");
        Files.writeString(image, "retained-image");
        for (String reference : List.of("categories:icon_url", "products:cover_image_url", "order_items:cover_image_url")) {
            String[] target = reference.split(":");
            jdbc.update("INSERT INTO " + target[0] + "(id," + target[1] + ") VALUES(1,?)", "/public/uploads/retained.png");
            for (String alias : List.of("/public/uploads/retained.png", "uploads/retained.png", "/public/uploads/./retained.png")) {
                mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/v1/files")
                                .contentType("application/json").content("{\"filePath\":\"" + alias + "\"}")
                                .header("Authorization", "Bearer " + token))
                        .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(100001));
                assertThat(image).hasContent("retained-image");
            }
            jdbc.update("DELETE FROM " + target[0]);
        }
    }

    @Test
    void encodedAndAbsoluteReferencesAlsoRetainTheUnderlyingLocalImage() throws Exception {
        String token = jwtService.createToken(7L, "uploader", List.of("operator"));
        Files.createDirectories(publicDirectory.resolve("public/uploads"));
        Path image = publicDirectory.resolve("public/uploads/retained.png");
        Files.writeString(image, "retained-image");
        for (String url : List.of("/public/uploads/%72etained.png", "https://shop.example.test/public/uploads/retained.png?version=1")) {
            jdbc.update("INSERT INTO categories(id,icon_url) VALUES(1,?)", url);
            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/v1/files")
                            .contentType("application/json").content("{\"filePath\":\"/public/uploads/retained.png\"}")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(100001));
            assertThat(image).hasContent("retained-image");
            jdbc.update("DELETE FROM categories");
        }
    }

    @Test
    void registersUploadAndDeleteRoutes() {
        assertThat(
                        handlerMapping.getHandlerMethods().keySet().stream()
                                .flatMap(info -> info.getPatternValues().stream())
                                .toList())
                .contains("/v1/files", "/v1/files/batch");
    }
}
