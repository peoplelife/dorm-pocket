package com.dorm.business.group.service;

import com.dorm.business.group.mapper.GroupManagementMapper;
import com.dorm.business.group.model.GroupManagementModels.*;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class GroupManagementService {
    private final GroupManagementMapper mapper;
    public GroupManagementService(GroupManagementMapper mapper) { this.mapper = mapper; }
    public Page list(Query query) {
        if (query.page() < 1 || query.pageSize() < 1 || query.pageSize() > 50) throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        return new Page(mapper.list(query, (long) (query.page() - 1) * query.pageSize()), query.page(), query.pageSize(), mapper.count(query));
    }
    public Detail detail(long id) {
        var row = mapper.get(id);
        if (row == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        var members = mapper.members(id);
        var items = mapper.items(id);
        return new Detail(row, members.stream().limit(100).toList(), items.stream().limit(1000).toList(), members.size() > 100, items.size() > 1000);
    }
}
