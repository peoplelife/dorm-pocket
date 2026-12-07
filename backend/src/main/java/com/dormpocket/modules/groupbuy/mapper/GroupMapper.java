package com.dormpocket.modules.groupbuy.mapper;

import java.time.Instant;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface GroupMapper {
    String GROUP = """
            SELECT id, invite_code, host_user_id, service_location_id,
                   CAST(address_snapshot AS CHAR) AS address_snapshot, status,
                   min_members, max_members, expires_at
            FROM group_buys
            """;

    @Select(GROUP + "WHERE id = #{id}")
    GroupRow find(@Param("id") long id);

    @Select(GROUP + "WHERE id = #{id} FOR UPDATE")
    GroupRow lock(@Param("id") long id);

    @Select(GROUP + "WHERE invite_code = #{code}")
    GroupRow findByCode(@Param("code") String code);

    @Select(GROUP + "WHERE invite_code = #{code} FOR UPDATE")
    GroupRow lockByCode(@Param("code") String code);

    @Insert("""
            INSERT INTO group_buys (invite_code, host_user_id, service_location_id, address_snapshot,
                                      status, min_members, max_members, expires_at, created_at, updated_at)
            VALUES (#{code}, #{hostId}, #{locationId}, #{addressJson}, 'forming', #{minMembers}, #{maxMembers},
                    #{expiresAt}, #{now}, #{now})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(GroupWrite group);

    @Select("SELECT status FROM group_members WHERE group_buy_id = #{id} AND user_id = #{userId}")
    String membership(@Param("id") long id, @Param("userId") long userId);

    @Select("""
            SELECT m.user_id, u.nickname, m.joined_at
            FROM group_members m JOIN users u ON u.id = m.user_id
            WHERE m.group_buy_id = #{id} AND m.status = 'active'
            ORDER BY m.joined_at, m.user_id
            """)
    List<MemberRow> members(@Param("id") long id);

    @Insert("""
            INSERT INTO group_members (group_buy_id, user_id, status, joined_at)
            VALUES (#{id}, #{userId}, 'active', #{now})
            """)
    void addMember(@Param("id") long id, @Param("userId") long userId, @Param("now") Instant now);

    @Update("""
            UPDATE group_members SET status = 'active', joined_at = #{now}, left_at = NULL
            WHERE group_buy_id = #{id} AND user_id = #{userId} AND status = 'left'
            """)
    void rejoin(@Param("id") long id, @Param("userId") long userId, @Param("now") Instant now);

    @Update("""
            UPDATE group_members SET status = 'left', left_at = #{now}
            WHERE group_buy_id = #{id} AND user_id = #{userId} AND status = 'active'
            """)
    void leave(@Param("id") long id, @Param("userId") long userId, @Param("now") Instant now);

    @Select("""
            SELECT a.service_location_id, l.building_name, l.delivery_point, a.room, a.contact_name, a.contact_phone
            FROM user_addresses a JOIN service_locations l ON l.id = a.service_location_id
            WHERE a.user_id = #{userId} AND a.id = #{addressId} FOR SHARE
            """)
    AddressRow address(@Param("userId") long userId, @Param("addressId") long addressId);

    String SELLABLE = "(s.status = 'active' AND p.status = 'active' AND c.is_active = 1)";
    String SKU = """
            JOIN products p ON p.id = s.product_id
            JOIN categories c ON c.id = p.category_id
            """;

    @Select("SELECT " + SELLABLE + " AS sellable, s.stock_on_hand - s.stock_reserved AS stock FROM product_skus s "
            + SKU + "WHERE s.id = #{skuId}")
    SkuRow sku(@Param("skuId") long skuId);

    @Select("""
            SELECT COALESCE(SUM(quantity), 0) FROM group_cart_items
            WHERE group_buy_id = #{id} AND sku_id = #{skuId} AND user_id <> #{userId}
            """)
    long otherQuantity(@Param("id") long id, @Param("skuId") long skuId, @Param("userId") long userId);

    @Select("""
            SELECT i.id, i.user_id, i.sku_id, p.name AS product_name, s.spec_name, i.quantity,
                   s.price_cents, COALESCE(s.group_price_cents, s.price_cents) AS group_price_cents,
                   s.stock_on_hand - s.stock_reserved AS stock,
            """ + SELLABLE + " AS sellable " + """
            FROM group_cart_items i
            JOIN group_members m ON m.group_buy_id = i.group_buy_id AND m.user_id = i.user_id AND m.status = 'active'
            JOIN product_skus s ON s.id = i.sku_id
            """ + SKU + "WHERE i.group_buy_id = #{id} ORDER BY i.sku_id, i.user_id")
    List<ItemRow> items(@Param("id") long id);

    @Insert("""
            INSERT INTO group_cart_items (group_buy_id, user_id, sku_id, quantity, created_at, updated_at)
            VALUES (#{id}, #{userId}, #{skuId}, #{quantity}, #{now}, #{now})
            ON DUPLICATE KEY UPDATE quantity = #{quantity}, updated_at = #{now}
            """)
    void setItem(@Param("id") long id, @Param("userId") long userId, @Param("skuId") long skuId,
                 @Param("quantity") int quantity, @Param("now") Instant now);

    @Delete("DELETE FROM group_cart_items WHERE group_buy_id = #{id} AND user_id = #{userId} AND sku_id = #{skuId}")
    void removeItem(@Param("id") long id, @Param("userId") long userId, @Param("skuId") long skuId);

    @Delete("DELETE FROM group_cart_items WHERE group_buy_id = #{id} AND user_id = #{userId}")
    void clearItems(@Param("id") long id, @Param("userId") long userId);

    @Update("""
            UPDATE group_buys SET status = 'cancelled', close_reason = #{reason},
                closed_by_user_id = #{userId}, closed_at = #{now}, updated_at = #{now}
            WHERE id = #{id} AND status = 'forming'
            """)
    void cancel(@Param("id") long id, @Param("userId") long userId, @Param("reason") String reason, @Param("now") Instant now);

    @Update("""
            UPDATE group_buys SET status = 'locked', locked_at = UTC_TIMESTAMP(6), updated_at = UTC_TIMESTAMP(6)
            WHERE id = #{id} AND status = 'forming'
            """)
    int markLocked(@Param("id") long id);

    @Update("""
            UPDATE group_buys SET status = 'failed', close_reason = 'group_expired',
                closed_at = UTC_TIMESTAMP(6), updated_at = UTC_TIMESTAMP(6)
            WHERE status = 'forming' AND expires_at <= UTC_TIMESTAMP(6)
            ORDER BY expires_at, id LIMIT 100
            """)
    void expireForming();

    record GroupRow(long id, String inviteCode, long hostUserId, long serviceLocationId, String addressSnapshot,
                    String status, int minMembers, int maxMembers, Instant expiresAt) {}

    record MemberRow(long userId, String nickname, Instant joinedAt) {}

    record AddressRow(long serviceLocationId, String buildingName, String deliveryPoint, String room, String contactName,
                      String contactPhone) {}

    record SkuRow(boolean sellable, int stock) {}

    record ItemRow(long id, long userId, long skuId, String productName, String specName, int quantity,
                   int priceCents, int groupPriceCents, int stock, boolean sellable) {}

    final class GroupWrite {
        public long id;
        public final long hostId;
        public final long locationId;
        public final String code;
        public final String addressJson;
        public final int minMembers;
        public final int maxMembers;
        public final Instant now;
        public final Instant expiresAt;

        public GroupWrite(long hostId, long locationId, String code, String addressJson,
                          int minMembers, int maxMembers, Instant now, Instant expiresAt) {
            this.hostId = hostId;
            this.locationId = locationId;
            this.code = code;
            this.addressJson = addressJson;
            this.minMembers = minMembers;
            this.maxMembers = maxMembers;
            this.now = now;
            this.expiresAt = expiresAt;
        }
    }
}
