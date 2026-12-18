package com.dorm.business.account.mapper;

import com.dorm.business.account.model.CustomerManagementModels.*;
import org.apache.ibatis.annotations.*;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface CustomerManagementMapper {
    String COLUMNS = "id,username,nickname,phone,status,created_at,updated_at";
    String FILTER = "<where><if test='q.id!=null'>id=#{q.id}</if><if test='q.keyword!=null'> AND (LOCATE(#{q.keyword},username)>0 OR LOCATE(#{q.keyword},nickname)>0)</if><if test='q.status!=null'> AND status=#{q.status}</if><if test='q.createdFrom!=null'> AND created_at &gt;= #{q.createdFrom}</if><if test='q.createdTo!=null'> AND created_at &lt;= #{q.createdTo}</if></where>";
    @Select("<script>SELECT " + COLUMNS + " FROM customers " + FILTER + " ORDER BY created_at DESC,id DESC LIMIT #{q.pageSize} OFFSET #{offset}</script>")
    List<CustomerRow> list(@Param("q") Query query, @Param("offset") long offset);
    @Select("<script>SELECT COUNT(*) FROM customers " + FILTER + "</script>")
    long count(@Param("q") Query query);
    @Select("SELECT " + COLUMNS + " FROM customers WHERE id=#{id}")
    CustomerRow get(@Param("id") long id);
    @Update("UPDATE customers SET status=#{status},updated_at=#{now} WHERE id=#{id}")
    int status(@Param("id") long id, @Param("status") String status, @Param("now") LocalDateTime now);
    @Select("SELECT id,lifecycle_status,total_cents,created_at FROM orders WHERE payer_customer_id=#{id} ORDER BY created_at DESC,id DESC LIMIT 5")
    List<OrderBrief> orders(@Param("id") long customerId);
    @Select("SELECT g.id,g.status,g.created_at FROM shopping_groups g WHERE EXISTS(SELECT 1 FROM shopping_group_members m WHERE m.group_id=g.id AND m.customer_id=#{id}) OR g.host_customer_id=#{id} ORDER BY g.created_at DESC,g.id DESC LIMIT 5")
    List<GroupBrief> groups(@Param("id") long customerId);
}
