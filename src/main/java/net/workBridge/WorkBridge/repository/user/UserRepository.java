package net.workBridge.WorkBridge.repository.user;

import net.workBridge.WorkBridge.entity.user.User;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface UserRepository extends MongoRepository<User, ObjectId> {
    User findByUserName(String username);

    User findByEmail(String email);

    List<User> findByUserNameContainingIgnoreCase(String userName);

    long count();
}
