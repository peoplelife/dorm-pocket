package com.dormpocket.modules.auth.mapper;

import com.dormpocket.modules.auth.dto.AuthDtos.Profile;
import com.dormpocket.modules.auth.dto.SessionPrincipal;
import com.dormpocket.modules.auth.entity.Account;
import com.dormpocket.modules.auth.entity.NewAccount;
import java.time.Instant;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface AuthMapper {
    @Insert("""
            INSERT INTO users (username, nickname, password_hash, password_changed_at, role, status, created_at, updated_at)
            VALUES (#{username}, #{nickname}, #{passwordHash}, UTC_TIMESTAMP(6), 'student', 'active', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    int insertAccount(NewAccount account);

    @Select("""
            SELECT id, username, nickname, phone, role, status, password_hash
            FROM users WHERE username = #{username} FOR UPDATE
            """)
    Account accountForLogin(String username);

    @Select("""
            SELECT id, username, nickname, phone, role, status, password_hash
            FROM users WHERE id = #{userId} FOR UPDATE
            """)
    Account lockAccount(long userId);

    @Insert("""
            INSERT INTO user_sessions (user_id, token_hash, expires_at, created_at)
            VALUES (#{userId}, #{tokenHash}, #{expiresAt}, UTC_TIMESTAMP(6))
            """)
    int insertSession(@Param("userId") long userId, @Param("tokenHash") String tokenHash, @Param("expiresAt") Instant expiresAt);

    @Select("""
            SELECT s.user_id, u.role, s.id AS session_id
            FROM user_sessions s JOIN users u ON u.id = s.user_id
            WHERE s.token_hash = #{tokenHash} AND s.revoked_at IS NULL
                AND s.expires_at > UTC_TIMESTAMP(6) AND u.status = 'active'
            """)
    SessionPrincipal findSession(String tokenHash);

    @Select("""
            SELECT id FROM user_sessions
            WHERE id = #{sessionId} AND user_id = #{userId}
                AND revoked_at IS NULL AND expires_at > UTC_TIMESTAMP(6) FOR UPDATE
            """)
    Long lockActiveSession(@Param("sessionId") long sessionId, @Param("userId") long userId);

    @Update("UPDATE user_sessions SET revoked_at = UTC_TIMESTAMP(6) WHERE id = #{sessionId} AND revoked_at IS NULL")
    int revokeSession(long sessionId);

    @Update("UPDATE user_sessions SET revoked_at = UTC_TIMESTAMP(6) WHERE user_id = #{userId} AND revoked_at IS NULL")
    int revokeUserSessions(long userId);

    @Update("""
            UPDATE users SET password_hash = #{hash}, password_changed_at = UTC_TIMESTAMP(6), updated_at = UTC_TIMESTAMP(6)
            WHERE id = #{userId}
            """)
    int updatePassword(@Param("userId") long userId, @Param("hash") String hash);

    @Select("SELECT CAST(id AS CHAR) AS id, username, nickname, role, phone FROM users WHERE id = #{userId} AND status = 'active'")
    Profile findProfile(long userId);

    @Update("UPDATE users SET nickname = #{nickname}, updated_at = UTC_TIMESTAMP(6) WHERE id = #{userId} AND status = 'active'")
    int updateNickname(@Param("userId") long userId, @Param("nickname") String nickname);
}
