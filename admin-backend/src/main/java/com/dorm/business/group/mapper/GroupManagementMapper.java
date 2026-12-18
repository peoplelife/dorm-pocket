package com.dorm.business.group.mapper;

import com.dorm.business.group.model.GroupManagementModels.*;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface GroupManagementMapper {
    String COLUMNS = "g.id,g.host_customer_id owner_customer_id,g.status,g.min_members,g.max_members,(SELECT COUNT(*) FROM shopping_group_members m WHERE m.group_id=g.id AND m.left_at IS NULL) member_count,(SELECT o.id FROM orders o WHERE o.group_id=g.id LIMIT 1) order_id,g.expires_at,g.created_at,g.updated_at,g.version,g.invitation_code,g.building_name,g.room,g.recipient_name,g.recipient_phone";
    String FILTER = "<where><if test='q.id!=null'>g.id=#{q.id}</if><if test='q.ownerCustomerId!=null'> AND g.host_customer_id=#{q.ownerCustomerId}</if><if test='q.status!=null'> AND g.status=#{q.status}</if><if test='q.createdFrom!=null'> AND g.created_at &gt;= #{q.createdFrom}</if><if test='q.createdTo!=null'> AND g.created_at &lt;= #{q.createdTo}</if></where>";
    @Select("<script>SELECT " + COLUMNS + " FROM shopping_groups g " + FILTER + " ORDER BY g.created_at DESC,g.id DESC LIMIT #{q.pageSize} OFFSET #{offset}</script>")
    List<GroupRow> list(@Param("q") Query query, @Param("offset") long offset);
    @Select("<script>SELECT COUNT(*) FROM shopping_groups g " + FILTER + "</script>")
    long count(@Param("q") Query query);
    @Select("SELECT " + COLUMNS + " FROM shopping_groups g WHERE g.id=#{id}")
    GroupRow get(@Param("id") long id);
    @Select("SELECT m.id,m.customer_id,c.nickname,c.phone,m.joined_at,m.left_at FROM shopping_group_members m JOIN customers c ON c.id=m.customer_id WHERE m.group_id=#{id} ORDER BY m.id LIMIT 101")
    List<MemberRow> members(@Param("id") long groupId);
    @Select("SELECT i.id,i.member_id,m.customer_id,i.variant_id,i.quantity,p.name product_name,v.name variant_name,v.price_cents,v.group_price_cents FROM shopping_group_items i JOIN shopping_group_members m ON m.id=i.member_id JOIN product_variants v ON v.id=i.variant_id JOIN products p ON p.id=v.product_id WHERE i.group_id=#{id} ORDER BY i.id LIMIT 1001")
    List<ItemRow> items(@Param("id") long groupId);
}
