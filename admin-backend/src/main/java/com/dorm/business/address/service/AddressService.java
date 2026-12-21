package com.dorm.business.address.service;

import static com.dorm.business.address.model.AddressModels.*;

import com.dorm.business.address.entity.CustomerAddress;
import com.dorm.business.address.mapper.AddressMapper;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class AddressService {
    private final AddressMapper mapper;

    public AddressService(AddressMapper mapper) {
        this.mapper = mapper;
    }

    public List<AddressResponse> list(long customerId) {
        return mapper.list(customerId).stream().map(AddressService::response).toList();
    }

    public CustomerAddress owned(long customerId, long id) {
        CustomerAddress row = mapper.owned(id, customerId);
        if (row == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        return row;
    }

    @Transactional
    public AddressResponse create(long customerId, CreateRequest input) {
        lock(customerId);
        var now = LocalDateTime.now(ZoneOffset.UTC);
        if (input.isDefault()) mapper.clearDefault(customerId, now);
        mapper.insert(
                new CustomerAddress(
                        0,
                        customerId,
                        input.buildingName(),
                        input.room(),
                        input.recipientName(),
                        input.recipientPhone(),
                        input.isDefault(),
                        now,
                        now));
        return response(owned(customerId, mapper.insertedId()));
    }

    @Transactional
    public AddressResponse patch(long customerId, long addressId, PatchRequest input) {
        lock(customerId);
        var old = owned(customerId, addressId);
        var now = LocalDateTime.now(ZoneOffset.UTC);
        if (Boolean.TRUE.equals(input.isDefault())) mapper.clearDefault(customerId, now);
        var row =
                new CustomerAddress(
                        old.id(),
                        customerId,
                        input.changedFields().contains("buildingName")
                                ? input.buildingName()
                                : old.buildingName(),
                        input.changedFields().contains("room") ? input.room() : old.room(),
                        input.changedFields().contains("recipientName")
                                ? input.recipientName()
                                : old.recipientName(),
                        input.changedFields().contains("recipientPhone")
                                ? input.recipientPhone()
                                : old.recipientPhone(),
                        input.changedFields().contains("isDefault")
                                ? input.isDefault()
                                : old.isDefault(),
                        old.createdAt(),
                        now);
        mapper.update(row);
        return response(row);
    }

    @Transactional
    public void delete(long customerId, long id) {
        lock(customerId);
        Long owner = mapper.owner(id);
        if (owner != null && owner != customerId)
            throw BusinessException.of(BusinessFailure.NOT_FOUND);
        mapper.delete(id, customerId);
    }

    private void lock(long customerId) {
        if (mapper.lockCustomer(customerId) == null)
            throw BusinessException.of(BusinessFailure.SESSION_EXPIRED);
    }

    private static AddressResponse response(CustomerAddress row) {
        return new AddressResponse(
                Long.toString(row.id()),
                row.buildingName(),
                row.room(),
                row.recipientName(),
                row.recipientPhone(),
                row.isDefault(),
                row.createdAt().toInstant(ZoneOffset.UTC),
                row.updatedAt().toInstant(ZoneOffset.UTC));
    }
}
