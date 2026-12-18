package com.dorm.business.refund.service;

import com.dorm.business.refund.mapper.RefundManagementMapper;
import com.dorm.business.refund.model.RefundManagementModels.*;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class RefundManagementService {
    private final RefundManagementMapper mapper;
    public RefundManagementService(RefundManagementMapper mapper) { this.mapper = mapper; }
    public long count(Query query) { return mapper.count(query); }
    public Page list(Query query) {
        if (query.page() < 1 || query.pageSize() < 1 || query.pageSize() > 50) throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        return new Page(mapper.list(query, (long) (query.page() - 1) * query.pageSize()), query.page(), query.pageSize(), mapper.count(query));
    }
    public Detail detail(long id) {
        var row = mapper.get(id);
        if (row == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        var order = mapper.order(row.orderId());
        if (order == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        var actions = Set.of("pending_review", "failed").contains(row.status()) ? List.of("approve", "reject")
                : Set.of("approved", "processing").contains(row.status()) ? List.of("execute") : List.<String>of();
        return new Detail(row, order, mapper.transactions(id), actions);
    }
}
