package com.dorm.modules.admin.service.management.catalog;

import com.dorm.business.catalog.model.CatalogManagementModels;
import com.dorm.business.catalog.service.CatalogManagementService;
import com.dorm.business.shared.BusinessIds;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.catalog.AdminCatalogDtos;
import com.dorm.modules.admin.service.management.audit.AdminAuditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AdminCatalogService {
    private final CatalogManagementService catalog;
    private final AdminAuditService audit;

    public AdminCatalogService(CatalogManagementService catalog, AdminAuditService audit) {
        this.catalog = catalog;
        this.audit = audit;
    }

    public AdminPage<AdminCatalogDtos.Category> categories(String name, Boolean enabled, int page, int pageSize) {
        var found = catalog.categories(name, enabled, page, pageSize);
        return AdminPage.of(found.list().stream().map(AdminCatalogService::category).toList(), page, pageSize, found.total());
    }

    public AdminPage<AdminCatalogDtos.ProductSummary> products(String name, String categoryId, String status, int page, int pageSize) {
        var found = catalog.products(name, categoryId == null ? null : BusinessIds.parse(categoryId), status, page, pageSize);
        return AdminPage.of(found.list().stream().map(AdminCatalogService::summary).toList(), page, pageSize, found.total());
    }

    public AdminCatalogDtos.ProductDetail detail(String id) { return detail(catalog.detail(BusinessIds.parse(id))); }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminCatalogDtos.Category createCategory(AuthenticatedUser actor, AdminCatalogDtos.CategoryCreate input) {
        var row = catalog.createCategory(new CatalogManagementModels.CategoryCreate(input.name(), input.iconUrl(), input.sortOrder(), input.enabled()));
        audit.success(actor, "catalog.category.create", "category", Long.toString(row.id()), "新增分类；enabled=" + row.enabled());
        return category(row);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminCatalogDtos.Category updateCategory(AuthenticatedUser actor, String id, AdminCatalogDtos.CategoryUpdate input) {
        var row = catalog.updateCategory(BusinessIds.parse(id), new CatalogManagementModels.CategoryUpdate(input.name(), input.iconUrl(), input.sortOrder(), input.enabled(), input.expectedUpdatedAt()));
        audit.success(actor, "catalog.category.update", "category", Long.toString(row.id()), "修改分类资料；enabled=" + row.enabled());
        return category(row);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminCatalogDtos.ProductDetail createProduct(AuthenticatedUser actor, AdminCatalogDtos.ProductCreate input) {
        var variants = input.variants() == null ? null : input.variants().stream().map(AdminCatalogService::command).toList();
        var row = catalog.createProduct(new CatalogManagementModels.ProductCreate(BusinessIds.parse(input.categoryId()), input.name(), input.coverImageUrl(), input.description(), input.sortOrder(), variants));
        audit.success(actor, "catalog.product.create", "product", Long.toString(row.product().id()), "新增商品草稿；初始规格数=" + row.variants().size());
        return detail(row);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminCatalogDtos.ProductDetail updateProduct(AuthenticatedUser actor, String id, AdminCatalogDtos.ProductUpdate input) {
        var row = catalog.updateProduct(BusinessIds.parse(id), new CatalogManagementModels.ProductUpdate(BusinessIds.parse(input.categoryId()), input.name(), input.coverImageUrl(), input.description(), input.sortOrder(), input.expectedUpdatedAt()));
        audit.success(actor, "catalog.product.update", "product", Long.toString(row.product().id()), "修改商品资料；categoryId=" + row.product().categoryId());
        return detail(row);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminCatalogDtos.ProductDetail setProductStatus(AuthenticatedUser actor, String id, AdminCatalogDtos.ProductStatus input) {
        var row = catalog.setProductStatus(BusinessIds.parse(id), input.status(), input.expectedUpdatedAt());
        audit.success(actor, "catalog.product.status", "product", Long.toString(row.product().id()), "设置商品状态；status=" + row.product().status());
        return detail(row);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminCatalogDtos.Variant createVariant(AuthenticatedUser actor, String productId, AdminCatalogDtos.VariantCreate input) {
        var row = catalog.createVariant(BusinessIds.parse(productId), command(input));
        audit.success(actor, "catalog.variant.create", "variant", Long.toString(row.id()), "新增规格；初始实存=0；初始占用=0");
        return variant(row);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminCatalogDtos.Variant updateVariant(AuthenticatedUser actor, String id, AdminCatalogDtos.VariantUpdate input) {
        var row = catalog.updateVariant(BusinessIds.parse(id), new CatalogManagementModels.VariantUpdate(input.name(), input.priceCents(), input.groupPriceCents(), input.expectedUpdatedAt()));
        audit.success(actor, "catalog.variant.update", "variant", Long.toString(row.id()), "修改规格资料；priceCents=" + row.priceCents() + ";groupPriceCents=" + row.groupPriceCents());
        return variant(row);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminCatalogDtos.Variant setVariantEnabled(AuthenticatedUser actor, String id, AdminCatalogDtos.VariantEnabled input) {
        var row = catalog.setVariantEnabled(BusinessIds.parse(id), input.enabled(), input.expectedUpdatedAt());
        audit.success(actor, "catalog.variant.enabled", "variant", Long.toString(row.id()), "设置规格启停；enabled=" + row.enabled());
        return variant(row);
    }

    private static CatalogManagementModels.VariantCreate command(AdminCatalogDtos.VariantCreate input) {
        return new CatalogManagementModels.VariantCreate(input.name(), input.priceCents(), input.groupPriceCents(), input.enabled());
    }

    private static AdminCatalogDtos.Category category(CatalogManagementModels.CategoryRow row) {
        return new AdminCatalogDtos.Category(Long.toString(row.id()), row.name(), row.iconUrl(), row.sortOrder(), row.enabled(), row.createdAt(), row.updatedAt());
    }

    private static AdminCatalogDtos.ProductSummary summary(CatalogManagementModels.ProductRow row) {
        return new AdminCatalogDtos.ProductSummary(Long.toString(row.id()), Long.toString(row.categoryId()), row.categoryName(), row.name(), row.coverImageUrl(), row.description(), row.status(), row.sortOrder(), row.createdAt(), row.updatedAt());
    }

    private static AdminCatalogDtos.ProductDetail detail(CatalogManagementModels.ProductDetail found) {
        var row = found.product();
        return new AdminCatalogDtos.ProductDetail(Long.toString(row.id()), Long.toString(row.categoryId()), row.categoryName(), row.name(), row.coverImageUrl(), row.description(), row.status(), row.sortOrder(), row.createdAt(), row.updatedAt(), found.defaultVariantId(), found.variants().stream().map(AdminCatalogService::variant).toList(), found.allowedActions());
    }

    private static AdminCatalogDtos.Variant variant(CatalogManagementModels.VariantRow row) {
        return new AdminCatalogDtos.Variant(Long.toString(row.id()), Long.toString(row.productId()), row.name(), row.priceCents(), row.groupPriceCents(), row.enabled(), row.onHandQuantity(), row.reservedQuantity(), row.onHandQuantity() - row.reservedQuantity(), row.createdAt(), row.updatedAt());
    }
}
