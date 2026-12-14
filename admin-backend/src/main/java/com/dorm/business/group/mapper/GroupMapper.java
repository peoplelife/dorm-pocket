package com.dorm.business.group.mapper;

import com.dorm.business.group.entity.ShoppingGroup;
import com.dorm.business.group.entity.ShoppingGroupMember;
import com.dorm.business.group.model.GroupModels.*;

import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface GroupMapper {
    String COLUMNS =
            "id,host_customer_id,invitation_code,status,version,min_members,max_members,expires_at,building_name,room,recipient_name,recipient_phone,created_at,updated_at";

    String MY_GROUPS = """
            FROM shopping_groups g
            JOIN shopping_group_members mine ON mine.group_id=g.id
              AND mine.customer_id=#{customerId} AND mine.left_at IS NULL
            WHERE
            <choose>
              <when test="scope == 'current'">
                g.status IN ('open','locked') AND g.expires_at &gt; #{now}
              </when>
              <otherwise>
                (g.status IN ('cancelled','expired','completed')
                 OR (g.status IN ('open','locked') AND g.expires_at &lt;= #{now}))
              </otherwise>
            </choose>
            """;

    @Select("<script>SELECT COUNT(*) " + MY_GROUPS + "</script>")
    long countMine(@Param("customerId") long customerId, @Param("scope") String scope,
                   @Param("now") LocalDateTime now);

    @Select("<script>SELECT g." + "id,g.host_customer_id,g.invitation_code,g.status,g.version,"
            + "g.min_members,g.max_members,g.expires_at,g.building_name,g.room,"
            + "g.recipient_name,g.recipient_phone,g.created_at,g.updated_at " + MY_GROUPS
            + " ORDER BY g.created_at DESC,g.id DESC LIMIT #{size} OFFSET #{offset}</script>")
    List<ShoppingGroup> pageMine(@Param("customerId") long customerId, @Param("scope") String scope,
                                 @Param("now") LocalDateTime now, @Param("size") int size,
                                 @Param("offset") long offset);

    @Select("""
            <script>
            SELECT g.id group_id,c.nickname host_nickname,COUNT(m.id) member_count,o.id order_id
            FROM shopping_groups g JOIN customers c ON c.id=g.host_customer_id
            LEFT JOIN shopping_group_members m ON m.group_id=g.id AND m.left_at IS NULL
            LEFT JOIN orders o ON o.group_id=g.id
            WHERE g.id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            GROUP BY g.id,c.nickname,o.id
            </script>
            """)
    List<Overview> pageOverviews(@Param("ids") List<Long> ids);

    String ITEM_COLUMNS = """
            SELECT i.group_id,i.member_id,m.customer_id,c.nickname,i.variant_id,
            p.name product_name,v.name variant_name,p.cover_image_url,i.quantity,
            v.price_cents,v.group_price_cents,v.on_hand_quantity-v.reserved_quantity available_quantity,
            v.enabled variant_enabled,p.status product_status,ca.enabled category_enabled
            FROM shopping_group_items i
            JOIN shopping_group_members m ON m.id=i.member_id AND m.group_id=i.group_id
            JOIN customers c ON c.id=m.customer_id
            JOIN product_variants v ON v.id=i.variant_id JOIN products p ON p.id=v.product_id
            JOIN categories ca ON ca.id=p.category_id
            """;

    @Select("<script>" + ITEM_COLUMNS + " WHERE m.left_at IS NULL AND i.group_id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
            + " ORDER BY i.id</script>")
    List<ItemView> pageItems(@Param("ids") List<Long> ids);

    @Select("SELECT " + COLUMNS + " FROM shopping_groups WHERE id=#{id}")
    ShoppingGroup get(long id);

    @Select("SELECT " + COLUMNS + " FROM shopping_groups WHERE id=#{id} FOR UPDATE")
    ShoppingGroup lock(long id);

    @Select("SELECT " + COLUMNS + " FROM shopping_groups WHERE invitation_code=#{code}")
    ShoppingGroup byCode(String code);

    @Select("SELECT " + COLUMNS + " FROM shopping_groups WHERE invitation_code=#{code} FOR UPDATE")
    ShoppingGroup lockByCode(String code);

    @Insert(
            "INSERT INTO shopping_groups(host_customer_id,invitation_code,status,version,min_members,max_members,expires_at,building_name,room,recipient_name,recipient_phone,created_at,updated_at) VALUES(#{hostCustomerId},#{invitationCode},#{status},#{version},#{minMembers},#{maxMembers},#{expiresAt},#{buildingName},#{room},#{recipientName},#{recipientPhone},#{createdAt},#{updatedAt})")
    int insert(ShoppingGroup row);

    @Select("SELECT LAST_INSERT_ID()")
    long insertedId();

    @Select(
            "SELECT id,group_id,customer_id,joined_at,left_at,created_at,updated_at FROM shopping_group_members WHERE group_id=#{groupId} AND customer_id=#{customerId}")
    ShoppingGroupMember membership(
            @Param("groupId") long groupId, @Param("customerId") long customerId);

    @Select(
            "SELECT m.id,m.customer_id,c.nickname,m.joined_at FROM shopping_group_members m JOIN customers c ON c.id=m.customer_id WHERE m.group_id=#{groupId} AND m.left_at IS NULL ORDER BY m.joined_at,m.id")
    List<MemberView> members(long groupId);

    @Select(
            "SELECT COUNT(*) FROM shopping_group_members WHERE group_id=#{groupId} AND left_at IS NULL")
    int memberCount(long groupId);

    @Insert(
            "INSERT INTO shopping_group_members(group_id,customer_id,joined_at,left_at,created_at,updated_at) VALUES(#{groupId},#{customerId},#{now},NULL,#{now},#{now})")
    int addMember(
            @Param("groupId") long groupId,
            @Param("customerId") long customerId,
            @Param("now") LocalDateTime now);

    @Update(
            "UPDATE shopping_group_members SET joined_at=#{now},left_at=NULL,updated_at=#{now} WHERE id=#{memberId}")
    int rejoin(@Param("memberId") long memberId, @Param("now") LocalDateTime now);

    @Update(
            "UPDATE shopping_group_members SET left_at=#{now},updated_at=#{now} WHERE id=#{memberId} AND left_at IS NULL")
    int leave(@Param("memberId") long memberId, @Param("now") LocalDateTime now);

    @Delete("DELETE FROM shopping_group_items WHERE member_id=#{memberId}")
    int clearItems(long memberId);

    @Select("SELECT COUNT(*) FROM shopping_group_items WHERE group_id=#{groupId}")
    int itemCount(long groupId);

    @Select(
            "SELECT quantity FROM shopping_group_items WHERE member_id=#{memberId} AND variant_id=#{variantId}")
    Integer quantity(@Param("memberId") long memberId, @Param("variantId") long variantId);

    @Insert(
            "INSERT INTO shopping_group_items(group_id,member_id,variant_id,quantity,created_at,updated_at) VALUES(#{groupId},#{memberId},#{variantId},#{quantity},#{now},#{now})")
    int addItem(
            @Param("groupId") long groupId,
            @Param("memberId") long memberId,
            @Param("variantId") long variantId,
            @Param("quantity") int quantity,
            @Param("now") LocalDateTime now);

    @Update(
            "UPDATE shopping_group_items SET quantity=#{quantity},updated_at=#{now} WHERE member_id=#{memberId} AND variant_id=#{variantId}")
    int changeItem(
            @Param("memberId") long memberId,
            @Param("variantId") long variantId,
            @Param("quantity") int quantity,
            @Param("now") LocalDateTime now);

    @Delete(
            "DELETE FROM shopping_group_items WHERE member_id=#{memberId} AND variant_id=#{variantId}")
    int removeItem(@Param("memberId") long memberId, @Param("variantId") long variantId);

    @Update("UPDATE shopping_groups SET version=version+1,updated_at=#{now} WHERE id=#{groupId}")
    int bump(@Param("groupId") long groupId, @Param("now") LocalDateTime now);

    @Update(
            "UPDATE shopping_groups SET status='cancelled',version=version+1,updated_at=#{now} WHERE id=#{groupId}")
    int cancel(@Param("groupId") long groupId, @Param("now") LocalDateTime now);

    @Update(
            "UPDATE shopping_groups SET status='locked',version=version+1,updated_at=#{now} WHERE id=#{id}")
    void lockGroupState(long id, LocalDateTime now);

    @Update(
            "UPDATE shopping_groups SET status='completed',version=version+1,updated_at=#{now} WHERE id=#{id} AND status='locked'")
    int completeGroup(@Param("id") long id, @Param("now") LocalDateTime now);

    @Update(
            "UPDATE shopping_groups SET status=#{status},version=version+1,updated_at=#{now} WHERE id=#{id} AND status='locked'")
    void endGroup(long id, String status, LocalDateTime now);

    @Select("SELECT id FROM orders WHERE group_id=#{groupId}")
    Long orderId(long groupId);

    @Select("SELECT nickname FROM customers WHERE id=#{customerId}")
    String nickname(long customerId);

    @Select(ITEM_COLUMNS + " WHERE i.group_id=#{groupId} AND m.left_at IS NULL ORDER BY i.id")
    List<ItemView> items(long groupId);
}
