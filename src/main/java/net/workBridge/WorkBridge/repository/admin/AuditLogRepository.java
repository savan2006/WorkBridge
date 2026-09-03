package net.workBridge.WorkBridge.repository.admin;

import net.workBridge.WorkBridge.entity.admin.AuditLog;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface AuditLogRepository
        extends MongoRepository<AuditLog, ObjectId> {

    List<AuditLog> findAllByOrderByCreatedAtDesc();

    List<AuditLog> findByActorUsernameOrderByCreatedAtDesc(
            String actorUsername
    );

    List<AuditLog> findByActionOrderByCreatedAtDesc(
            String action
    );

    List<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(
            String entityType,
            String entityId
    );
}
