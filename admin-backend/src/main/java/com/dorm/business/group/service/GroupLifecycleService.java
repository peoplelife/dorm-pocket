package com.dorm.business.group.service;

import com.dorm.business.group.mapper.GroupMapper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Applies transaction-driven group state changes for order and payment workflows. Callers must
 * already hold the group row lock in their existing transaction before invoking these operations.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class GroupLifecycleService {
    private final GroupMapper mapper;

    public GroupLifecycleService(GroupMapper mapper) {
        this.mapper = mapper;
    }

    public void lockForOrder(long id, LocalDateTime now) {
        mapper.lockGroupState(id, now);
    }

    public int complete(long id, LocalDateTime now) {
        return mapper.completeGroup(id, now);
    }

    public void end(long id, String status, LocalDateTime now) {
        mapper.endGroup(id, status, now);
    }
}
