package com.debtcollector.bff.shared.audit;

import com.debtcollector.bff.shared.security.SecurityUtils;
import com.debtcollector.bff.shared.utils.ApplicationContextProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PostRemove;
import jakarta.persistence.PostUpdate;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class AuditEntityListener {

    private final ObjectMapper objectMapper;

    public AuditEntityListener() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    @PostPersist
    public void onPostPersist(Object entity) {
        if (entity instanceof AuditLog) {
            return;
        }
        logAudit(entity, "CREATE", null, entity);
    }

    @PostUpdate
    public void onPostUpdate(Object entity) {
        if (entity instanceof AuditLog) {
            return;
        }
        logAudit(entity, "UPDATE", null, entity);
    }

    @PostRemove
    public void onPostRemove(Object entity) {
        if (entity instanceof AuditLog) {
            return;
        }
        logAudit(entity, "DELETE", entity, null);
    }

    private void logAudit(Object entity, String action, Object oldVal, Object newVal) {
        try {
            Long entityId = getEntityId(entity);
            if (entityId == null) {
                return;
            }

            String entityName = entity.getClass().getSimpleName();
            String oldJson = oldVal != null ? objectMapper.writeValueAsString(oldVal) : null;
            String newJson = newVal != null ? objectMapper.writeValueAsString(newVal) : null;
            String username = SecurityUtils.getCurrentUserUsername();

            AuditLog audit = AuditLog.builder()
                    .entityName(entityName)
                    .entityId(entityId)
                    .action(action)
                    .oldValue(oldJson)
                    .newValue(newJson)
                    .performedBy(username)
                    .build();

            AuditLogRepository repo = ApplicationContextProvider.getBean(AuditLogRepository.class);
            if (repo != null) {
                repo.save(audit);
            }
        } catch (Exception e) {
            log.error("Failed to log audit for entity: {}", entity.getClass().getName(), e);
        }
    }

    private Long getEntityId(Object entity) {
        try {
            java.lang.reflect.Method method = entity.getClass().getMethod("getId");
            Object id = method.invoke(entity);
            if (id instanceof Long) {
                return (Long) id;
            }
            if (id instanceof Integer) {
                return ((Integer) id).longValue();
            }
        } catch (Exception e) {
            // Reflective fallback, do not throw
        }
        return null;
    }
}
