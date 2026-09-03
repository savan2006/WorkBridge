package net.workBridge.WorkBridge.repository.auth;

import net.workBridge.WorkBridge.entity.auth.PasswordResetToken;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PasswordResetTokenRepository
        extends MongoRepository<PasswordResetToken, ObjectId> {

    PasswordResetToken findByTokenHash(String tokenHash);

    void deleteByUserName(String userName);
}
