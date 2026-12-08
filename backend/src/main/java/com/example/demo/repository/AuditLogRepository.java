package com.example.demo.repository;

import com.example.demo.model.AuditLog;
import com.example.demo.model.AuditActionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Audit entries are immutable once written: this repository intentionally
// exposes NO update/delete operations. Admin listing + filters only.
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    Page<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<AuditLog> findByActionTypeOrderByCreatedAtDesc(AuditActionType actionType, Pageable pageable);

    Page<AuditLog> findByPerformedByOrderByCreatedAtDesc(String performedBy, Pageable pageable);

    Page<AuditLog> findByTargetTypeAndTargetEntityIdOrderByCreatedAtDesc(
            String targetType, Long targetEntityId, Pageable pageable);

    // Combined filter: action + performer + entity, date range as ISO strings
    // (lexicographic comparison == chronological for ISO timestamps).
    @Query("SELECT a FROM AuditLog a WHERE " +
           "(:action IS NULL OR a.actionType = :action) AND " +
           "(:user IS NULL OR a.performedBy = :user) AND " +
           "(:targetType IS NULL OR a.targetType = :targetType) AND " +
           "(:targetId IS NULL OR a.targetEntityId = :targetId) AND " +
           "(:from IS NULL OR a.createdAt >= :from) AND " +
           "(:to IS NULL OR a.createdAt <= :to) " +
           "ORDER BY a.createdAt DESC")
    Page<AuditLog> search(
            @Param("action") AuditActionType action,
            @Param("user") String user,
            @Param("targetType") String targetType,
            @Param("targetId") Long targetId,
            @Param("from") String from,
            @Param("to") String to,
            Pageable pageable);
}