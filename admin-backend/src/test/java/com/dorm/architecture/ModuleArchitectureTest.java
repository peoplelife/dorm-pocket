package com.dorm.architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Keeps client contracts out of shared business and persistence code. */
class ModuleArchitectureTest {
    private static final Path SOURCE = Path.of("src/main/java/com/dorm");

    @Test
    void businessWritesStayWithTheirOwningDomain() throws IOException {
        Map<String, String> owners =
                Map.ofEntries(
                        Map.entry("customers", "account"),
                        Map.entry("customer_sessions", "account"),
                        Map.entry("shop_settings", "shop"),
                        Map.entry("customer_addresses", "address"),
                        Map.entry("categories", "catalog"),
                        Map.entry("products", "catalog"),
                        Map.entry("customer_carts", "cart"),
                        Map.entry("cart_items", "cart"),
                        Map.entry("shopping_groups", "group"),
                        Map.entry("shopping_group_members", "group"),
                        Map.entry("shopping_group_items", "group"),
                        Map.entry("orders", "order"),
                        Map.entry("order_items", "order"),
                        Map.entry("payments", "payment"),
                        Map.entry("refund_requests", "refund"),
                        Map.entry("refund_transactions", "refund"),
                        Map.entry("deliveries", "delivery"),
                        Map.entry("stock_movements", "inventory"));
        var writes = Pattern.compile("(?:UPDATE (?=[a-z_]+ SET)|INSERT INTO |DELETE FROM )([a-z_]+)");
        List<String> violations = new ArrayList<>();
        Path business = SOURCE.resolve("business");
        try (var files = Files.walk(business)) {
            for (Path file :
                    files.filter(path -> path.toString().endsWith("Mapper.java")).toList()) {
                String domain = business.relativize(file).getName(0).toString();
                String source = Files.readString(file);
                var matcher = writes.matcher(source);
                while (matcher.find()) {
                    String table = matcher.group(1);
                    // Inventory owns this field even though the order stores its lifecycle marker.
                    if (domain.equals("inventory")
                            && table.equals("orders")
                            && source.startsWith(" SET inventory_status=", matcher.end())) continue;
                    if (table.equals("product_variants")) {
                        if (!List.of("catalog", "inventory").contains(domain)) {
                            violations.add(file + ": writes catalog/inventory table " + table);
                        }
                    } else if (!domain.equals(owners.get(table))) {
                        violations.add(
                                file + ": writes " + table + " owned by " + owners.get(table));
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(), () -> String.join("\n", violations));
    }

    @Test
    void moduleBoundariesAreExplicit() throws IOException {
        List<String> violations = new ArrayList<>();
        try (var files = Files.walk(SOURCE)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                String relative = SOURCE.relativize(file).toString().replace('\\', '/');
                String source = Files.readString(file);
                if (relative.startsWith("modules/dorm/")
                        || relative.matches(
                                "^(controller|service|mapper|entity|dto|security)/.*")) {
                    violations.add(relative + ": legacy package");
                }
                if (relative.startsWith("business/")
                        && (source.contains("com.dorm.modules.")
                                || source.contains("org.springframework.http.")
                                || source.contains("jakarta.servlet.")
                                || source.contains("SecurityContextHolder")
                                || source.contains("io.swagger.")
                                || source.contains("com.fasterxml.jackson.annotation."))) {
                    violations.add(relative + ": business depends on HTTP/client contracts");
                }
                if (relative.contains("/controller/")
                        && source.matches("(?s).*import [^;]*\\.mapper\\.[^;]*;.*")) {
                    violations.add(relative + ": Controller accesses Mapper");
                }
                if (relative.contains("/mapper/")
                        && (source.matches("(?s).*import [^;]*modules\\.[^.]+\\.dto\\.[^;]*;.*")
                                || source.matches("(?s).*\\b(record|class)\\s+\\w+.*"))) {
                    violations.add(relative + ": persistence depends on DTO or embeds models");
                }
                for (String module : List.of("admin", "app", "ai")) {
                    if (!relative.startsWith("modules/" + module + "/")) continue;
                    for (String other : List.of("admin", "app", "ai")) {
                        if (!module.equals(other)
                                && source.contains("com.dorm.modules." + other + ".")) {
                            violations.add(relative + ": depends on entry module " + other);
                        }
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(), () -> String.join("\n", violations));
    }
}
