package com.dorm.modules.app.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.*;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Set;

/** App-only documentation at /v3/api-docs/app; template documentation keeps its contract. */
@Configuration
public class AppOpenApiConfiguration {
    private static final Set<String> PUBLIC =
            Set.of(
                    "POST /v1/app/auth/register",
                    "POST /v1/app/auth/login",
                    "POST /v1/app/auth/logout",
                    "POST /v1/app/auth/sms-codes",
                    "POST /v1/app/auth/sms-login",
                    "POST /v1/app/auth/password-reset",
                    "POST /v1/app/variants/batch-query",
                    "GET /v1/app/shop",
                    "GET /v1/app/categories",
                    "GET /v1/app/products",
                    "GET /v1/app/products/{productId}",
                    "GET /v1/app/group-invitations/{invitationCode}");

    @Bean
    GroupedOpenApi dormAppOpenApi() {
        return GroupedOpenApi.builder()
                .group("app")
                .pathsToMatch("/v1/app/**")
                .addOpenApiCustomizer(
                        api -> {
                            if (api.getComponents() == null) api.setComponents(new Components());
                            api.getComponents()
                                    .addSecuritySchemes(
                                            "appSession",
                                            new SecurityScheme()
                                                    .type(SecurityScheme.Type.HTTP)
                                                    .scheme("bearer")
                                                    .bearerFormat("opaque")
                                                    .description(
                                                            "App数据库随机会话令牌；H5/iOS/Android统一Authorization: Bearer，不使用认证Cookie或后台JWT"));
                            api.getComponents().addSchemas("AppErrorResult", errorSchema());
                            api.getPaths()
                                    .forEach(
                                            (path, item) ->
                                                    item.readOperationsMap()
                                                            .forEach(
                                                                    (method, operation) -> {
                                                                        if (!PUBLIC.contains(
                                                                                method.name()
                                                                                        + " "
                                                                                        + path))
                                                                            operation.setSecurity(
                                                                                    List.of(
                                                                                            new SecurityRequirement()
                                                                                                    .addList(
                                                                                                            "appSession")));
                                                                        else if (path.equals(
                                                                                "/v1/app/auth/sms-codes"))
                                                                            operation.setSecurity(
                                                                                    List.of(
                                                                                            new SecurityRequirement(),
                                                                                            new SecurityRequirement()
                                                                                                    .addList(
                                                                                                            "appSession")));
                                                                        operation
                                                                                .getResponses()
                                                                                .values()
                                                                                .forEach(
                                                                                        response -> {
                                                                                            if (response
                                                                                                                    .getContent()
                                                                                                            != null
                                                                                                    && response.getContent()
                                                                                                            .containsKey(
                                                                                                                    "*/*"))
                                                                                                response
                                                                                                        .setContent(
                                                                                                                new Content()
                                                                                                                        .addMediaType(
                                                                                                                                "application/json",
                                                                                                                                response.getContent()
                                                                                                                                        .get(
                                                                                                                                                "*/*")));
                                                                                        });
                                                                        if (method.name()
                                                                                        .equals(
                                                                                                "POST")
                                                                                && (path.equals(
                                                                                                "/v1/app/orders")
                                                                                        || path
                                                                                                .equals(
                                                                                                        "/v1/app/orders/{orderId}/payments"))) {
                                                                            var success =
                                                                                    operation
                                                                                            .getResponses()
                                                                                            .get(
                                                                                                    "200");
                                                                            operation
                                                                                    .getResponses()
                                                                                    .addApiResponse(
                                                                                            "201",
                                                                                            new ApiResponse()
                                                                                                    .description(
                                                                                                            "新建资源")
                                                                                                    .content(
                                                                                                            success
                                                                                                                    .getContent()));
                                                                            success.setDescription(
                                                                                    "复用首次成功订单或原未决支付");
                                                                        }
                                                                        errors(operation);
                                                                    }));
                        })
                .build();
    }

    private static Schema<?> errorSchema() {
        return new ObjectSchema()
                .description("App失败统一响应；HTTP状态与独立数字结果码共同表达失败")
                .addProperty(
                        "code",
                        new IntegerSchema().description("独立数字错误码，例如40001、40101、40902、50302"))
                .addProperty("data", new Schema<>().nullable(true).description("失败时固定null"))
                .addProperty(
                        "message", new StringSchema().description("可直接Toast展示的中文说明，不含SQL或内部堆栈"))
                .addProperty(
                        "success", new BooleanSchema().description("失败时固定false")._default(false))
                .addProperty("traceId", new StringSchema().description("请求追踪ID，与X-Trace-Id一致"))
                .addProperty("timestamp", new DateTimeSchema().description("响应时间，UTC"))
                .addProperty(
                        "details",
                        new ObjectSchema()
                                .nullable(true)
                                .description("可空错误详情；字段错误以fields[].field和fields[].message列出"))
                .required(
                        List.of(
                                "code",
                                "data",
                                "message",
                                "success",
                                "traceId",
                                "timestamp",
                                "details"));
    }

    private static void errors(Operation operation) {
        if (operation.getResponses() == null) operation.setResponses(new ApiResponses());
        for (String[] error :
                List.of(
                        new String[] {"400", "参数或验证码无效：40001/40002"},
                        new String[] {"401", "会话失效或账号密码错误：40101/40102"},
                        new String[] {"403", "账户禁用或无操作权限：40301"},
                        new String[] {"404", "内容不存在或无权读取：40401"},
                        new String[] {"409", "价格/库存/拼单/订单/账号等业务冲突：409xx"},
                        new String[] {"429", "操作过于频繁：42901，Retry-After响应头为重试提示"},
                        new String[] {"406", "仅支持JSON响应：406"},
                        new String[] {"415", "请求正文须使用application/json：415"},
                        new String[] {"500", "未预期系统错误：50001"},
                        new String[] {"503", "依赖不可用50301或功能未配置50302"})) {
            operation
                    .getResponses()
                    .addApiResponse(
                            error[0],
                            new ApiResponse()
                                    .description(error[1])
                                    .content(
                                            new Content()
                                                    .addMediaType(
                                                            "application/json",
                                                            new MediaType()
                                                                    .schema(
                                                                            new Schema<>()
                                                                                    .$ref(
                                                                                            "#/components/schemas/AppErrorResult")))));
        }
    }
}
