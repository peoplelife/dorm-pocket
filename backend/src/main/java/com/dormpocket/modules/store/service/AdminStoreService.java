package com.dormpocket.modules.store.service;

import com.dormpocket.common.web.ApiException;
import com.dormpocket.modules.store.dto.AdminStoreDtos.AdminServiceLocation;
import com.dormpocket.modules.store.dto.AdminStoreDtos.LocationInput;
import com.dormpocket.modules.store.dto.AdminStoreDtos.LocationPatch;
import com.dormpocket.modules.store.dto.AdminStoreDtos.StoreSettings;
import com.dormpocket.modules.store.dto.AdminStoreDtos.StoreSettingsPatch;
import com.dormpocket.modules.store.mapper.AdminStoreMapper;
import com.dormpocket.modules.store.mapper.AdminStoreMapper.LocationWrite;
import com.dormpocket.modules.store.mapper.StoreMapper;
import com.dormpocket.modules.store.mapper.StoreMapper.Settings;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class AdminStoreService {
    private final AdminStoreMapper admin;
    private final StoreMapper mapper;
    private final StoreService store;
    private final ObjectMapper json;

    public AdminStoreService(AdminStoreMapper admin, StoreMapper mapper, StoreService store, ObjectMapper json) {
        this.admin = admin;
        this.mapper = mapper;
        this.store = store;
        this.json = json;
    }

    public StoreSettings settings() {
        return settings(mapper.settings());
    }

    @Transactional
    public StoreSettings update(StoreSettingsPatch patch) {
        var current = settings(admin.lockSettings());
        var hours = Objects.requireNonNullElse(patch.businessHours, current.businessHours());
        int min = Objects.requireNonNullElse(patch.groupMinMembers, current.groupMinMembers());
        int max = Objects.requireNonNullElse(patch.groupMaxMembers, current.groupMaxMembers());
        if (min < 2 || max < min) {
            throw invalid("拼单最低人数至少为 2，人数上限不得小于最低人数");
        }
        try {
            StoreHours.validate(hours);
        } catch (IllegalArgumentException error) {
            throw invalid("营业时段不能重叠");
        }
        var updated = new Settings(
                Objects.requireNonNullElse(patch.isOpen, current.isOpen()), hoursJson(hours),
                Objects.requireNonNullElse(patch.deliveryFeeCents, current.deliveryFeeCents()),
                Objects.requireNonNullElse(patch.freeDeliveryThresholdCents, current.freeDeliveryThresholdCents()), min, max,
                Objects.requireNonNullElse(patch.groupDurationMinutes, current.groupDurationMinutes()),
                patch.capacityWasSupplied() ? patch.getMaxActiveOrders() : current.maxActiveOrders());
        admin.updateSettings(updated);
        return settings(updated);
    }

    public List<AdminServiceLocation> locations() { return admin.locations(); }

    @Transactional
    public AdminServiceLocation createLocation(LocationInput input) {
        var write = new LocationWrite(0, input.buildingName().strip(), input.deliveryPoint().strip(), input.isActive(), input.sortOrder());
        admin.insertLocation(write);
        return location(admin.insertedId(), write);
    }

    @Transactional
    public AdminServiceLocation updateLocation(long id, LocationPatch patch) {
        var current = admin.lockLocation(id);
        if (current == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "服务位置不存在");
        }
        var write = new LocationWrite(id,
                text(patch.buildingName, current.buildingName()), text(patch.deliveryPoint, current.deliveryPoint()),
                Objects.requireNonNullElse(patch.isActive, current.isActive()),
                Objects.requireNonNullElse(patch.sortOrder, current.sortOrder()));
        admin.updateLocation(write);
        return location(id, write);
    }

    private StoreSettings settings(Settings settings) {
        if (settings == null) {
            throw new IllegalStateException("store_settings row with ID 1 is required");
        }
        return new StoreSettings(settings.isOpen(), store.businessHours(settings), settings.deliveryFeeCents(),
                settings.freeDeliveryThresholdCents(), settings.groupMinMembers(), settings.groupMaxMembers(),
                settings.groupDurationMinutes(), settings.maxActiveOrders());
    }

    private String hoursJson(List<StoreHours.Slot> hours) {
        try {
            return json.writeValueAsString(hours);
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Unable to serialize business hours", error);
        }
    }

    private static String text(String incoming, String current) {
        if (incoming == null) return current;
        if (incoming.isBlank()) throw invalid("宿舍楼和交付地点不能为空白");
        return incoming.strip();
    }

    private static AdminServiceLocation location(long id, LocationWrite write) {
        return new AdminServiceLocation(Long.toString(id), write.buildingName(), write.deliveryPoint(), write.isActive(), write.sortOrder());
    }

    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }
}
