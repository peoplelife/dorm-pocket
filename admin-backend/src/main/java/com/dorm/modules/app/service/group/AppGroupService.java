package com.dorm.modules.app.service.group;

import com.dorm.business.group.model.GroupModels;
import com.dorm.business.group.service.GroupService;
import com.dorm.modules.app.dto.group.AppGroupDtos;

import org.springframework.stereotype.Service;

@Service
public class AppGroupService {
    private final GroupService service;

    public AppGroupService(GroupService service) {
        this.service = service;
    }

    public AppGroupDtos.Created create(long customerId, long addressId) {
        return toCreated(service.create(customerId, addressId));
    }

    public AppGroupDtos.Page page(long customerId, String scope, int page, int size) {
        var value = service.page(customerId, scope, page, size);
        return new AppGroupDtos.Page(value.items().stream().map(item -> new AppGroupDtos.Summary(
                item.id(), item.status(), item.isHost(), item.hostNickname(), item.buildingName(),
                item.room(), item.minMembers(), item.maxMembers(), item.memberCount(),
                item.expiresAt(), item.createdAt(), item.orderId(), item.itemCount(),
                item.previewImageUrls(), toMoney(item.money()))).toList(),
                value.page(), value.pageSize(), value.total());
    }

    public AppGroupDtos.Detail detail(long customerId, long groupId, String clientType) {
        return toDetail(service.detail(customerId, groupId, clientType));
    }

    public AppGroupDtos.Invitation invitation(String invitationCode, String source) {
        return toInvitation(service.invitation(invitationCode, source));
    }

    public AppGroupDtos.Joined join(long customerId, String invitationCode) {
        return toJoined(service.join(customerId, invitationCode));
    }

    public AppGroupDtos.Changed quantity(
            long customerId, long groupId, long variantId, int quantity) {
        return toChanged(service.quantity(customerId, groupId, variantId, quantity));
    }

    public void leave(long customerId, long groupId) {
        service.leave(customerId, groupId);
    }

    public AppGroupDtos.Cancelled cancel(long customerId, long groupId) {
        return toCancelled(service.cancel(customerId, groupId));
    }

    private static AppGroupDtos.Created toCreated(GroupModels.Created value) {
        if (value == null) {
            return null;
        }
        return new AppGroupDtos.Created(value.groupId(), value.version(), value.expiresAt());
    }

    private static AppGroupDtos.Joined toJoined(GroupModels.Joined value) {
        if (value == null) {
            return null;
        }
        return new AppGroupDtos.Joined(value.groupId(), value.version(), value.joinedAt());
    }

    private static AppGroupDtos.Changed toChanged(GroupModels.Changed value) {
        if (value == null) {
            return null;
        }
        return new AppGroupDtos.Changed(
                value.groupId(), value.version(), value.variantId(), value.quantity());
    }

    private static AppGroupDtos.Cancelled toCancelled(GroupModels.Cancelled value) {
        if (value == null) {
            return null;
        }
        return new AppGroupDtos.Cancelled(value.groupId(), value.status(), value.version());
    }

    private static AppGroupDtos.Address toAddress(GroupModels.Address value) {
        if (value == null) {
            return null;
        }
        return new AppGroupDtos.Address(
                value.buildingName(), value.room(), value.recipientName(), value.recipientPhone());
    }

    private static AppGroupDtos.Member toMember(GroupModels.Member value) {
        if (value == null) {
            return null;
        }
        return new AppGroupDtos.Member(
                value.customerId(), value.nickname(), value.isHost(), value.joinedAt());
    }

    private static AppGroupDtos.Item toItem(GroupModels.Item value) {
        if (value == null) {
            return null;
        }
        return new AppGroupDtos.Item(
                value.memberId(),
                value.selectedByCustomerId(),
                value.selectedByNickname(),
                value.variantId(),
                value.productName(),
                value.variantName(),
                value.coverImageUrl(),
                value.quantity(),
                value.unitPriceCents(),
                value.payableUnitPriceCents(),
                value.availableQuantity(),
                value.availability());
    }

    private static AppGroupDtos.Money toMoney(GroupModels.Money value) {
        if (value == null) {
            return null;
        }
        return new AppGroupDtos.Money(
                value.itemsAmountCents(),
                value.discountCents(),
                value.deliveryFeeCents(),
                value.totalCents());
    }

    private static AppGroupDtos.Detail toDetail(GroupModels.Detail value) {
        if (value == null) {
            return null;
        }
        return new AppGroupDtos.Detail(
                value.id(),
                value.status(),
                value.version(),
                value.hostCustomerId(),
                value.isHost(),
                value.minMembers(),
                value.maxMembers(),
                value.memberCount(),
                value.expiresAt(),
                value.invitationCode(),
                value.invitationUrl(),
                value.orderId(),
                toAddress(value.deliveryAddress()),
                value.members().stream().map(AppGroupService::toMember).toList(),
                value.items().stream().map(AppGroupService::toItem).toList(),
                toMoney(value.money()),
                value.allowedActions());
    }

    private static AppGroupDtos.Invitation toInvitation(GroupModels.Invitation value) {
        if (value == null) {
            return null;
        }
        return new AppGroupDtos.Invitation(
                value.hostNickname(),
                value.buildingName(),
                value.memberCount(),
                value.maxMembers(),
                value.status(),
                value.expiresAt(),
                value.canJoin());
    }
}
