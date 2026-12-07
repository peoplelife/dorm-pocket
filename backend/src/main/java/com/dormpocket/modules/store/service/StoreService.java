package com.dormpocket.modules.store.service;

import com.dormpocket.common.web.ApiException;
import com.dormpocket.modules.store.dto.StoreDtos.ServiceLocation;
import com.dormpocket.modules.store.dto.StoreDtos.StoreInfo;
import com.dormpocket.modules.store.mapper.StoreMapper;
import com.dormpocket.modules.store.service.StoreHours.Slot;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class StoreService implements ApplicationRunner {
    private final StoreMapper mapper;
    private final ObjectMapper json;
    private final String name;
    private final String supportContact;
    private final String privacyPolicyUrl;
    private final String accountClosureGuideUrl;

    public StoreService(
            StoreMapper mapper, ObjectMapper json,
            @Value("${dormpocket.store.name:寝口袋}") String name,
            @Value("${dormpocket.store.support-contact:}") String supportContact,
            @Value("${dormpocket.store.privacy-policy-url:}") String privacyPolicyUrl,
            @Value("${dormpocket.store.account-closure-guide-url:}") String accountClosureGuideUrl) {
        this.mapper = mapper;
        this.json = json;
        this.name = name;
        this.supportContact = emptyAsNull(supportContact);
        this.privacyPolicyUrl = emptyAsNull(privacyPolicyUrl);
        this.accountClosureGuideUrl = emptyAsNull(accountClosureGuideUrl);
    }

    @Override
    public void run(ApplicationArguments args) {
        businessHours(settings());
    }

    public StoreInfo info(Long locationId) {
        if (locationId != null && !mapper.isActiveLocation(locationId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "该位置不在服务范围内");
        }
        var settings = settings();
        var hours = businessHours(settings);
        var now = Instant.now();
        return new StoreInfo(name, settings.isOpen() && StoreHours.contains(hours, now), hours,
                StoreHours.ZONE.getId(), settings.deliveryFeeCents(), settings.freeDeliveryThresholdCents(),
                settings.groupMinMembers(), settings.groupMaxMembers(), settings.groupDurationMinutes(),
                null, null, now, supportContact, privacyPolicyUrl, accountClosureGuideUrl);
    }

    public List<ServiceLocation> serviceLocations() {
        return mapper.serviceLocations();
    }

    private StoreMapper.Settings settings() {
        var settings = mapper.settings();
        if (settings == null) {
            throw new IllegalStateException("store_settings row with ID 1 is required");
        }
        return settings;
    }

    List<Slot> businessHours(StoreMapper.Settings settings) {
        try {
            List<Slot> hours = json.readValue(settings.businessHours(), new TypeReference<>() {});
            if (hours == null || hours.stream().anyMatch(Objects::isNull)) {
                throw new IllegalArgumentException("Null business hours");
            }
            StoreHours.validate(hours);
            return hours;
        } catch (JsonProcessingException | IllegalArgumentException e) {
            throw new IllegalStateException("Invalid store_settings business hours", e);
        }
    }

    private static String emptyAsNull(String value) {
        return value.isBlank() ? null : value.strip();
    }
}
