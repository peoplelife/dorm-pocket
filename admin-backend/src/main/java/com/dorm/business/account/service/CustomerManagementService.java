package com.dorm.business.account.service;

import com.dorm.business.account.mapper.AccountMapper;
import com.dorm.business.account.mapper.CustomerManagementMapper;
import com.dorm.business.account.model.CustomerManagementModels.*;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class CustomerManagementService {
    private final CustomerManagementMapper mapper;
    private final AccountMapper accounts;
    public CustomerManagementService(CustomerManagementMapper mapper, AccountMapper accounts) { this.mapper = mapper; this.accounts = accounts; }
    public Page list(Query query) {
        if (query.page() < 1 || query.pageSize() < 1 || query.pageSize() > 50) throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        return new Page(mapper.list(query, (long) (query.page() - 1) * query.pageSize()), query.page(), query.pageSize(), mapper.count(query));
    }
    public Detail detail(long id, boolean orders, boolean groups) {
        var row = mapper.get(id);
        if (row == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        return new Detail(row, orders ? mapper.orders(id) : null, groups ? mapper.groups(id) : null);
    }
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CustomerRow setStatus(long id, String status, String reason, Instant expectedUpdatedAt) {
        if (status == null || !Set.of("active", "disabled").contains(status)) throw BusinessException.field("status", "客户状态必须为active或disabled");
        if (reason == null || reason.isBlank() || reason.length() > 240) throw BusinessException.field("reason", "请填写1～240字符原因");
        var before = accounts.lock(id);
        if (before == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        if (expectedUpdatedAt == null || !expectedUpdatedAt.equals(before.updatedAt().toInstant(ZoneOffset.UTC)))
            throw new BusinessException(BusinessFailure.CONFLICT, "客户资料已变化，请刷新核对后重新提交");
        var now = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        if (!now.isAfter(before.updatedAt())) now = before.updatedAt().plusNanos(1000);
        if (!status.equals(before.status())) mapper.status(id, status, now);
        if ("disabled".equals(status)) accounts.revokeAll(id, now);
        return mapper.get(id);
    }
}
