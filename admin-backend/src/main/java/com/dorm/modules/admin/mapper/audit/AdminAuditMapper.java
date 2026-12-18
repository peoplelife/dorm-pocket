package com.dorm.modules.admin.mapper.audit;

import com.dorm.modules.admin.model.audit.OperationLogFilter;
import com.dorm.modules.admin.model.audit.OperationLogRow;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AdminAuditMapper {
    String COLUMNS = "id,actor_ref,actor_name,action,object_type,object_id,summary,result,failure_category,trace_id,created_at";
    String FILTER = "<where>"
            + "<if test='filter.actorRef != null'> AND actor_ref=#{filter.actorRef}</if>"
            + "<if test='filter.objectType != null'> AND object_type=#{filter.objectType}</if>"
            + "<if test='filter.objectId != null'> AND object_id=#{filter.objectId}</if>"
            + "<if test='filter.action != null'> AND action=#{filter.action}</if>"
            + "<if test='filter.result != null'> AND result=#{filter.result}</if>"
            + "<if test='filter.traceId != null'> AND trace_id=#{filter.traceId}</if>"
            + "<if test='filter.createdFrom != null'> AND created_at &gt;=#{filter.createdFrom}</if>"
            + "<if test='filter.createdTo != null'> AND created_at &lt;=#{filter.createdTo}</if>"
            + "</where>";

    @Insert("INSERT INTO operation_logs(actor_ref,actor_name,action,object_type,object_id,summary,result,failure_category,trace_id,created_at) "
            + "VALUES(#{actorRef},#{actorName},#{action},#{objectType},#{objectId},#{summary},#{result},#{failureCategory},#{traceId},#{now})")
    int insert(@Param("actorRef") String actorRef, @Param("actorName") String actorName,
            @Param("action") String action, @Param("objectType") String objectType,
            @Param("objectId") String objectId, @Param("summary") String summary,
            @Param("result") String result, @Param("failureCategory") String failureCategory,
            @Param("traceId") String traceId, @Param("now") LocalDateTime now);

    @Select("<script>SELECT " + COLUMNS + " FROM operation_logs " + FILTER
            + " ORDER BY created_at DESC,id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<OperationLogRow> page(@Param("filter") OperationLogFilter filter,
            @Param("limit") int limit, @Param("offset") long offset);

    @Select("<script>SELECT COUNT(*) FROM operation_logs " + FILTER + "</script>")
    long count(@Param("filter") OperationLogFilter filter);

    @Select("SELECT " + COLUMNS + " FROM operation_logs WHERE id=#{id}")
    OperationLogRow detail(@Param("id") long id);
}
