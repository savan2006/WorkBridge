package net.workBridge.WorkBridge.service.admin;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.entity.admin.Admin;
import net.workBridge.WorkBridge.repository.admin.AdminRepository;
import net.workBridge.WorkBridge.security.AccountSecurityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@Slf4j
public class AdminService {

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AccountSecurityService accountSecurityService;


    // ====================================================
    // FIND ADMIN
    // ====================================================

    public Admin findByUsername(
            String username
    ) {

        if (username == null ||
                username.isBlank()) {

            return null;
        }


        return adminRepository.findByUserName(
                username
        );
    }


    // ====================================================
    // SAVE NEW ADMIN
    // ====================================================

    public boolean saveNewAdmin(
            Admin admin
    ) {

        if (admin == null) {

            throw new IllegalArgumentException(
                    "Admin cannot be null"
            );
        }


        if (admin.getPassword() == null ||
                admin.getPassword().isBlank()) {

            throw new IllegalArgumentException(
                    "Admin password is required"
            );
        }


        admin.setPassword(
                passwordEncoder.encode(
                        admin.getPassword()
                )
        );


        admin.setActive(
                true
        );


        adminRepository.save(
                admin
        );


        log.warn(
                "New admin account created: userName={}",
                admin.getUserName()
        );


        return true;
    }


    // ====================================================
    // UPDATE ADMIN
    // ====================================================

    public Admin updateAdmin(
            Admin existingAdmin,
            String newUsername,
            String newPassword
    ) {

        if (existingAdmin == null) {

            throw new IllegalArgumentException(
                    "Admin not found"
            );
        }


        if (newUsername != null &&
                !newUsername.isBlank()) {

            existingAdmin.setUserName(
                    newUsername.trim()
            );
        }


        if (newPassword != null &&
                !newPassword.isBlank()) {

            existingAdmin.setPassword(
                    passwordEncoder.encode(
                            newPassword
                    )
            );
        }


        adminRepository.save(
                existingAdmin
        );


        return existingAdmin;
    }


    // ====================================================
    // DEACTIVATE ADMIN
    // ====================================================

    public Admin deleteUserByUsername(
            String username
    ) {

        if (username == null ||
                username.isBlank()) {

            return null;
        }


        Admin admin =
                adminRepository.findByUserName(
                        username.trim()
                );


        if (admin == null) {

            return null;
        }


        admin.setActive(
                false
        );


        adminRepository.save(
                admin
        );


        /*
         * Revoke all authentication state immediately.
         *
         * This prevents an already logged-in administrator from
         * continuing to use an existing browser session or JWT.
         */
        accountSecurityService.invalidateAccount(
                admin.getUserName()
        );


        log.warn(
                "Admin account DEACTIVATED: userName={}",
                admin.getUserName()
        );


        return admin;
    }


    // ====================================================
    // REACTIVATE ADMIN
    // ====================================================

    public Admin activateAdmin(
            String username
    ) {

        if (username == null ||
                username.isBlank()) {

            return null;
        }


        Admin admin =
                adminRepository.findByUserName(
                        username.trim()
                );


        if (admin == null) {

            return null;
        }


        admin.setActive(
                true
        );


        adminRepository.save(
                admin
        );


        /*
         * Do not restore old sessions or refresh tokens.
         *
         * The administrator must authenticate again after
         * reactivation.
         */
        log.warn(
                "Admin account REACTIVATED: userName={}",
                admin.getUserName()
        );

        return admin;
    }
}
