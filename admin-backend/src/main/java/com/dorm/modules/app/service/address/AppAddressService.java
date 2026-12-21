package com.dorm.modules.app.service.address;

import com.dorm.business.address.model.AddressModels;
import com.dorm.business.address.service.AddressService;
import com.dorm.modules.app.dto.address.AppAddressDtos;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AppAddressService {
    private final AddressService service;

    public AppAddressService(AddressService service) {
        this.service = service;
    }

    public List<AppAddressDtos.AddressResponse> list(long customerId) {
        return service.list(customerId).stream().map(AppAddressService::toAddressResponse).toList();
    }

    public AppAddressDtos.AddressResponse create(
            long customerId, AppAddressDtos.CreateRequest input) {
        return toAddressResponse(service.create(customerId, toDomain(input)));
    }

    public AppAddressDtos.AddressResponse patch(
            long customerId, long addressId, AppAddressDtos.PatchRequest input) {
        return toAddressResponse(service.patch(customerId, addressId, toDomain(input)));
    }

    public void delete(long customerId, long addressId) {
        service.delete(customerId, addressId);
    }

    private static AppAddressDtos.AddressResponse toAddressResponse(
            AddressModels.AddressResponse value) {
        if (value == null) {
            return null;
        }
        return new AppAddressDtos.AddressResponse(
                value.id(),
                value.buildingName(),
                value.room(),
                value.recipientName(),
                value.recipientPhone(),
                value.isDefault(),
                value.createdAt(),
                value.updatedAt());
    }

    private static AddressModels.CreateRequest toDomain(AppAddressDtos.CreateRequest input) {
        return new AddressModels.CreateRequest(
                input.buildingName(),
                input.room(),
                input.recipientName(),
                input.recipientPhone(),
                input.isDefault());
    }

    private static AddressModels.PatchRequest toDomain(AppAddressDtos.PatchRequest input) {
        return new AddressModels.PatchRequest(
                input.buildingName(),
                input.room(),
                input.recipientName(),
                input.recipientPhone(),
                input.isDefault(),
                input.changedFields());
    }
}
