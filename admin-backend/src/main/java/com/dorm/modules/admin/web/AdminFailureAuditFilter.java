package com.dorm.modules.admin.web;

import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.Permission;
import com.dorm.common.web.TraceIdFilter;
import com.dorm.modules.admin.security.JwtAuthenticationFilter;
import com.dorm.modules.admin.service.management.audit.AdminAuditService;
import com.dorm.modules.admin.service.management.audit.AdminAuditContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.util.ContentCachingResponseWrapper;

/** Records failed write attempts after MVC and the business transaction have finished. */
@Component
public class AdminFailureAuditFilter extends OncePerRequestFilter {
    private static final Logger LOG = LoggerFactory.getLogger(AdminFailureAuditFilter.class);
    private static final Set<String> WRITES = Set.of("POST", "PUT", "PATCH", "DELETE");
    private static final Set<String> COMPOUND_WRITE_PERMISSIONS = Set.of(
            "finance:payment:reconcile", "finance:refund:review", "finance:refund:execute", "customer:status");
    private final AdminAuditService audit;
    private final ObjectMapper json;

    public AdminFailureAuditFilter(AdminAuditService audit, ObjectMapper json) {
        this.audit = audit;
        this.json = json;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!WRITES.contains(request.getMethod())) return true;
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return !(path.startsWith("/v1/admin/") || path.matches("/v1/(users|roles|menus)(/[^/]+)?"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var cached = new ContentCachingResponseWrapper(response);
        try {
            chain.doFilter(request, cached);
        } finally {
            try {
                recordFailure(request, cached);
            } catch (RuntimeException | IOException error) {
                // An unavailable audit database must not hide the original failure response.
                LOG.error("Failed-attempt audit unavailable type={} traceId={}",
                        error.getClass().getSimpleName(), request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME));
            } finally {
                cached.copyBodyToResponse();
            }
        }
    }

    private void recordFailure(HttpServletRequest request, ContentCachingResponseWrapper response) throws IOException {
        if (!(request.getAttribute(JwtAuthenticationFilter.USER_ATTRIBUTE) instanceof AuthenticatedUser actor)) return;
        if (!(request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE) instanceof HandlerMethod handler)) return;
        Permission permission = handler.getMethodAnnotation(Permission.class);
        if (permission == null) permission = handler.getBeanType().getAnnotation(Permission.class);
        if (permission == null || permission.value().length == 0) return;
        boolean failed = response.getStatus() >= 400;
        String category = "http." + response.getStatus();
        if (response.getContentAsByteArray().length > 0) {
            var result = json.readTree(response.getContentAsByteArray());
            if (result.path("success").isBoolean()) failed = !result.path("success").booleanValue();
            if (failed && result.path("code").isIntegralNumber()) category = "result." + result.path("code").intValue();
        }
        if (!failed) return;
        String permissionCode = permission.value()[0];
        for (String candidate : permission.value()) {
            if (COMPOUND_WRITE_PERMISSIONS.contains(candidate)) {
                permissionCode = candidate;
                break;
            }
        }
        String action = switch (permissionCode) {
            case "inventory:stock:adjust" -> "inventory.adjust";
            case "shop:settings:update" -> "shop.update";
            case "catalog:variant:status" -> "catalog.variant.enabled";
            case "orders:close" -> "orders.close";
            case "delivery:start" -> "delivery.start";
            case "delivery:complete" -> "delivery.complete";
            default -> permissionCode.replace(':', '.');
        };
        String type = switch (permissionCode.split(":")[0]) {
            case "catalog" -> permissionCode.contains(":variant:") ? "variant"
                    : permissionCode.contains(":category:") ? "category" : "product";
            case "inventory" -> "variant";
            case "shop" -> "shop";
            case "orders", "delivery" -> "order";
            case "finance" -> switch (permissionCode) {
                case "finance:payment:reconcile" -> "payment";
                case "finance:refund:review", "finance:refund:execute" -> "refund_request";
                default -> "finance";
            };
            case "system" -> permissionCode.contains(":user:") ? "admin_user"
                    : permissionCode.contains(":role:") ? "admin_role" : "admin_menu";
            default -> permissionCode.split(":")[0];
        };
        String id = "shop".equals(type) ? "1" : null;
        if (request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE) instanceof Map<?, ?> variables) {
            // A productId on a variant-create URI identifies its parent, never the new variant.
            for (String key : new String[] { "id", "orderId" }) {
                Object value = variables.get(key);
                if (value instanceof String text && AdminAuditContext.isSafeObjectId(text)) { id = text; break; }
            }
        }
        if (request.getAttribute(AdminAuditContext.ATTRIBUTE) instanceof AdminAuditContext.Target target) {
            action = target.action();
            type = target.objectType();
            id = target.objectId();
        }
        audit.failed(actor, action, type, id, "操作未成功，请查询原对象核对当前状态", category);
    }
}
