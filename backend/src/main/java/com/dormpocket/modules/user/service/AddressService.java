package com.dormpocket.modules.user.service;

import com.dormpocket.common.web.ApiException;
import com.dormpocket.common.web.Ids;
import com.dormpocket.modules.user.dto.AddressModels.Address;
import com.dormpocket.modules.user.dto.AddressModels.AddressInput;
import com.dormpocket.modules.user.dto.AddressModels.AddressPatch;
import com.dormpocket.modules.user.mapper.AddressMapper;
import com.dormpocket.modules.user.mapper.AddressMapper.AddressRow;
import com.dormpocket.modules.user.mapper.AddressMapper.AddressWrite;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AddressService {

    private final AddressMapper mapper;

    public AddressService(AddressMapper mapper) {
        this.mapper = mapper;
    }

    public List<Address> list(long userId) {
        return mapper.list(userId).stream().map(AddressService::toAddress).toList();
    }

    @Transactional
    public Address create(long userId, AddressInput input) {
        long locationId = Ids.parse(input.serviceLocationId());
        String name = contactName(input.contactName());
        String phone = contactPhone(input.contactPhone());
        lockUser(userId);
        checkLocation(locationId);
        if (input.isDefault()) {
            mapper.clearDefault(userId);
        }
        AddressWrite address = new AddressWrite(0, userId, locationId, room(input.room()), name, phone, input.isDefault());
        mapper.insert(address);
        return toAddress(find(userId, address.id));
    }

    @Transactional
    public Address patch(long userId, long id, AddressPatch input) {
        lockUser(userId);
        AddressRow previous = find(userId, id);
        long locationId = input.serviceLocationId == null
                ? previous.serviceLocationId() : Ids.parse(input.serviceLocationId);
        if (input.serviceLocationId != null) {
            checkLocation(locationId);
        }
        String name = input.contactName == null ? previous.contactName() : contactName(input.contactName);
        String phone = input.contactPhone == null ? previous.contactPhone() : contactPhone(input.contactPhone);
        boolean isDefault = input.isDefault == null ? previous.isDefault() : input.isDefault;
        if (isDefault && !previous.isDefault()) {
            mapper.clearDefault(userId);
        }
        AddressWrite address = new AddressWrite(id, userId, locationId,
                input.roomWasSupplied() ? room(input.getRoom()) : previous.room(), name, phone, isDefault);
        mapper.update(address);
        return toAddress(find(userId, id));
    }

    @Transactional
    public void delete(long userId, long id) {
        lockUser(userId);
        if (mapper.delete(userId, id) == 0) {
            throw notFound();
        }
    }

    private void lockUser(long userId) {
        if (mapper.lockActiveUser(userId) == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "会话已失效，请重新登录");
        }
    }

    private void checkLocation(long locationId) {
        if (mapper.lockActiveLocation(locationId) == null) {
            throw new ApiException(HttpStatus.CONFLICT, "DELIVERY_UNAVAILABLE", "所选地址不在当前配送范围内");
        }
    }

    private AddressRow find(long userId, long id) {
        AddressRow address = mapper.find(userId, id);
        if (address == null) {
            throw notFound();
        }
        return address;
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "收货地址不存在");
    }

    private static String contactName(String raw) {
        String name = raw.strip();
        if (name.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "contactName（收货联系人）不能为空");
        }
        return name;
    }

    private static String contactPhone(String raw) {
        String phone = raw.strip();
        if (!phone.matches("\\+?[0-9](?:[0-9 -]*[0-9])?")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "contactPhone（收货联系电话）格式不正确");
        }
        String normalized = phone.replace(" ", "").replace("-", "");
        if (!normalized.matches("\\+?[0-9]{7,15}")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "contactPhone（收货联系电话）须含 7 至 15 位数字");
        }
        return normalized;
    }

    private static String room(String raw) {
        return raw == null || raw.isBlank() ? null : raw.strip();
    }

    private static Address toAddress(AddressRow row) {
        return new Address(Long.toString(row.id()), Long.toString(row.serviceLocationId()), row.buildingName(),
                row.deliveryPoint(), row.room(), row.contactName(), row.contactPhone(), row.isDefault());
    }
}
