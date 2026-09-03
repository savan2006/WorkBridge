package net.workBridge.WorkBridge.entity.admin;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Document(collection = "AuditLog")
@CompoundIndexes({

        @CompoundIndex(
                name = "audit_actor_created_idx",
                def = "{'actorUsername': 1, 'createdAt': -1}"
        ),

        @CompoundIndex(
                name = "audit_action_created_idx",
                def = "{'action': 1, 'createdAt': -1}"
        ),

        @CompoundIndex(
                name = "audit_entity_created_idx",
                def = "{'entityType': 1, 'entityId': 1, 'createdAt': -1}"
        )

})
public class AuditLog {

    @Id
    private ObjectId id;


    @Indexed
    private String actorUsername;


    private String actorRole;


    private String action;


    private String entityType;


    private String entityId;


    private String description;


    private String ipAddress;


    @Indexed
    private LocalDateTime createdAt;
}
