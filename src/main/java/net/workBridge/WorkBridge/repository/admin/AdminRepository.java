package net.workBridge.WorkBridge.repository.admin;

import net.workBridge.WorkBridge.entity.admin.Admin;
import net.workBridge.WorkBridge.entity.user.User;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AdminRepository extends MongoRepository<Admin, ObjectId> {
    Admin findByUserName(String username);
}
