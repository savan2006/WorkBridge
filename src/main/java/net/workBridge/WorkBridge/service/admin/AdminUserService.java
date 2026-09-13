package net.workBridge.WorkBridge.service.admin;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.dto.admin.AdminUserResponse;
import net.workBridge.WorkBridge.mapper.admin.AdminUserMapper;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import net.workBridge.WorkBridge.security.AccountSecurityService;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class AdminUserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminUserMapper adminUserMapper;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private AccountSecurityService accountSecurityService;


    // ====================================================
    // GET ALL USERS
    // ====================================================

    public List<AdminUserResponse> getAllUsers() {

        List<User> users =
                userRepository.findAll();

        List<AdminUserResponse> responseList =
                new ArrayList<>();


        for (User user : users) {

            responseList.add(
                    adminUserMapper.convertToResponse(user)
            );
        }


        return responseList;
    }


    // ====================================================
    // GET USER BY ID
    // ====================================================

    public AdminUserResponse getUserById(
            String userId
    ) {

        if (userId == null ||
                !ObjectId.isValid(userId)) {

            return null;
        }


        User user =
                userRepository
                        .findById(
                                new ObjectId(userId)
                        )
                        .orElse(null);


        if (user == null) {

            return null;
        }


        return adminUserMapper.convertToResponse(user);
    }


    // ====================================================
    // SEARCH USERS
    // ====================================================

    public List<AdminUserResponse> searchUsers(
            String userName
    ) {

        if (userName == null ||
                userName.isBlank()) {

            return getAllUsers();
        }


        List<User> users =
                userRepository
                        .findByUserNameContainingIgnoreCase(
                                userName.trim()
                        );


        List<AdminUserResponse> responseList =
                new ArrayList<>();


        for (User user : users) {

            responseList.add(
                    adminUserMapper.convertToResponse(user)
            );
        }


        return responseList;
    }


    // ====================================================
    // SOFT DELETE / DEACTIVATE USER
    // ====================================================

    public boolean deleteUser(
            String userId
    ) {

        if (userId == null ||
                !ObjectId.isValid(userId)) {

            return false;
        }


        ObjectId id =
                new ObjectId(userId);


        User user =
                userRepository
                        .findById(id)
                        .orElse(null);


        if (user == null) {

            return false;
        }


        if (!user.isActive()) {

            return false;
        }


        user.setActive(false);

        user.setUpdatedAt(
                LocalDateTime.now()
        );


        userRepository.save(
                user
        );


        /*
         * Same full account-lockout path used by a worker's own
         * self-deactivation (WorkerService.deleteUserByUsername) —
         * kills active browser sessions, refresh tokens, and access
         * tokens issued before now. An admin deactivating an account
         * is often urgent (fraud/abuse), so it shouldn't be a weaker
         * lockout than a user doing it to their own account.
         */
        accountSecurityService.invalidateAccount(
                user.getUserName()
        );


        auditLogService.log(
                "ADMIN_DEACTIVATE_USER",
                "USER",
                userId,
                "User account deactivated by administrator."
        );


        log.warn(
                "User account deactivated by admin: userId={}",
                userId
        );


        return true;
    }


    // ====================================================
    // REACTIVATE USER
    // ====================================================

    public boolean activateUser(
            String userId
    ) {

        if (userId == null ||
                !ObjectId.isValid(userId)) {

            return false;
        }


        User user =
                userRepository
                        .findById(
                                new ObjectId(userId)
                        )
                        .orElse(null);


        if (user == null) {

            return false;
        }


        user.setActive(true);

        user.setUpdatedAt(
                LocalDateTime.now()
        );


        userRepository.save(
                user
        );


        auditLogService.log(
                "ADMIN_ACTIVATE_USER",
                "USER",
                userId,
                "User account reactivated by administrator."
        );


        log.warn(
                "User account reactivated by admin: userId={}",
                userId
        );


        return true;
    }


    // ====================================================
    // CONVERT USER → DTO
    // ====================================================

}
