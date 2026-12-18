package com.dorm.business.payment.service;

import com.dorm.business.payment.mapper.PaymentManagementMapper;
import com.dorm.business.payment.model.PaymentManagementModels.*;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class PaymentManagementService {
    private final PaymentManagementMapper mapper;
    public PaymentManagementService(PaymentManagementMapper mapper) { this.mapper = mapper; }
    public long count(Query query) { return mapper.count(query); }
    public Page list(Query query) {
        if (query.page() < 1 || query.pageSize() < 1 || query.pageSize() > 50) throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        return new Page(mapper.list(query, (long) (query.page() - 1) * query.pageSize()), query.page(), query.pageSize(), mapper.count(query));
    }
    public Detail detail(long id) {
        var payment = payment(id);
        String note = switch (payment.fundingSource()) {
            case "simulated" -> "模拟渠道记录，不计入真实收入";
            case "unverified" -> "资金来源待核实，不计入真实收入";
            default -> null;
        };
        if ("succeeded".equals(payment.status()) && !payment.accepted())
            note = (note == null ? "" : note + "；") + "收款未被订单认领，请核对原退款流程";
        return new Detail(payment, mapper.refunds(id), note,
                Set.of("created", "processing").contains(payment.status()) ? List.of("reconcile") : List.of());
    }
    public PaymentRow payment(long id) {
        var row = mapper.get(id);
        if (row == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        return row;
    }
}
