package net.workBridge.WorkBridge.repository.request;

import net.workBridge.WorkBridge.entity.request.UserActiveRequestLock;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface UserActiveRequestLockRepository
        extends MongoRepository<UserActiveRequestLock, ObjectId> {

    Optional<UserActiveRequestLock> findByUserName(
            String userName
    );

    void deleteByUserName(
            String userName
    );
}
