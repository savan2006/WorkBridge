package net.workBridge.WorkBridge.repository.auth;

import net.workBridge.WorkBridge.entity.auth.LoginAttempt;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface LoginAttemptRepository
        extends MongoRepository<LoginAttempt, ObjectId> {

    Optional<LoginAttempt> findByUserNameAndIpAddress(
            String userName,
            String ipAddress
    );

}
