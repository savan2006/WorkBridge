package net.workBridge.WorkBridge.repository.auth;

import net.workBridge.WorkBridge.entity.auth.UsernameRegistry;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface UsernameRegistryRepository
        extends MongoRepository<UsernameRegistry, ObjectId> {

    Optional<UsernameRegistry> findByUserName(
            String userName
    );

    boolean existsByUserName(
            String userName
    );
}
