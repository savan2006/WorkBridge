package net.workBridge.WorkBridge.service.user;

import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;


    // ====================================================
    // SAVE NEW USER
    // ====================================================

    public boolean saveNewUser(User user) {

        if (user == null) {
            throw new IllegalArgumentException("User cannot be null");
        }

        if (user.getPassword() == null || user.getPassword().isBlank()) {
            throw new IllegalArgumentException("User password is required");
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setActive(true);

        user.setCreatedAt(
                user.getCreatedAt() == null
                        ? LocalDateTime.now()
                        : user.getCreatedAt()
        );

        userRepository.save(user);

        return true;
    }


    // ====================================================
    // SAVE USER
    // ====================================================

    public void saveUser(User user) {

        if (user == null) {
            throw new IllegalArgumentException("User cannot be null");
        }

        user.setUpdatedAt(LocalDateTime.now());

        userRepository.save(user);
    }


    // ====================================================
    // FIND USER
    // ====================================================

    public User findByUsername(String username) {

        if (username == null || username.isBlank()) {
            return null;
        }

        return userRepository.findByUserName(username);
    }


    // ====================================================
    // DEACTIVATE USER
    // ====================================================

    /*
     * Despite the method name, this deactivates the account rather
     * than deleting it (active = false) — kept as-is since renaming
     * a public method here would mean updating every caller as a
     * separate, riskier change than a formatting pass should make.
     */
    public User deleteUserByUsername(String username) {

        User user = userRepository.findByUserName(username);

        if (user == null) {
            return null;
        }

        user.setActive(false);
        user.setUpdatedAt(LocalDateTime.now());

        userRepository.save(user);

        return user;
    }


    // ====================================================
    // UPDATE LAST LOGIN
    // ====================================================

    public void updateLastLogin(String userName) {

        User user = userRepository.findByUserName(userName);

        if (user == null) {
            return;
        }

        user.setLastLoginAt(LocalDateTime.now());

        userRepository.save(user);
    }
}
