package net.workBridge.WorkBridge.entity.auth;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Document(collection = "LoginAttempt")
@CompoundIndex(
        name = "login_attempt_user_ip_unique_idx",
        def = "{'userName': 1, 'ipAddress': 1}",
        unique = true
)
public class LoginAttempt {

    @Id
    private ObjectId id;


    private String userName;


    private String ipAddress;


    private Integer failedAttempts = 0;


    private LocalDateTime lastFailedAt;


    private LocalDateTime lockedUntil;
}
