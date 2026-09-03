package net.workBridge.WorkBridge.security;

import net.workBridge.WorkBridge.entity.admin.Admin;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.repository.admin.AdminRepository;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UserDetailServiceImpl
        implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private AdminRepository adminRepository;


    @Override
    public UserDetails loadUserByUsername(
            String username
    ) throws UsernameNotFoundException {

        // =================================================
        // USER
        // =================================================

        User user =
                userRepository.findByUserName(
                        username
                );

        if (user != null) {

            return buildUser(
                    user.getUserName(),
                    user.getPassword(),
                    "USER",
                    user.isActive()
            );
        }


        // =================================================
        // WORKER
        // =================================================

        Worker worker =
                workerRepository.findByUserName(
                        username
                );

        if (worker != null) {

            return buildUser(
                    worker.getUserName(),
                    worker.getPassword(),
                    "WORKER",
                    worker.isActive()
            );
        }


        // =================================================
        // ADMIN
        // =================================================

        Admin admin =
                adminRepository.findByUserName(
                        username
                );

        if (admin != null) {

            return buildUser(
                    admin.getUserName(),
                    admin.getPassword(),
                    "ADMIN",
                    admin.isActive()
            );
        }


        throw new UsernameNotFoundException(
                "Invalid username or password"
        );
    }


    // ====================================================
    // BUILD SPRING USER
    // ====================================================

    private UserDetails buildUser(
            String username,
            String password,
            String role,
            boolean active
    ) {

        return org.springframework.security.core.userdetails.User
                .builder()
                .username(username)
                .password(password)
                .roles(role)
                .disabled(!active)
                .build();
    }
}
