package net.workBridge.WorkBridge.entity.request;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Document(collection = "UserActiveRequestLock")
public class UserActiveRequestLock {

    @Id
    private ObjectId id;

    @Indexed(unique = true)
    private String userName;

    private ObjectId serviceRequestId;

    private LocalDateTime createdAt;
}
