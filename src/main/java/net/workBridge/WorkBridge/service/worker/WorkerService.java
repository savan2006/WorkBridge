package net.workBridge.WorkBridge.service.worker;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import net.workBridge.WorkBridge.security.AccountSecurityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class WorkerService {

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AccountSecurityService accountSecurityService;


    // ====================================================
    // FIND WORKER BY USERNAME
    // ====================================================

    public Worker findByUsername(
            String username
    ) {

        if (username == null ||
                username.isBlank()) {

            return null;
        }


        return workerRepository.findByUserName(
                username
        );
    }


    // ====================================================
    // FIND ALL WORKERS
    // ====================================================

    public List<Worker> findAll() {

        return workerRepository.findAll();
    }


    // ====================================================
    // SAVE NEW WORKER
    // ====================================================

    public boolean saveNewWorker(
            Worker worker
    ) {

        if (worker == null) {

            throw new IllegalArgumentException(
                    "Worker cannot be null"
            );
        }


        worker.setPassword(
                passwordEncoder.encode(
                        worker.getPassword()
                )
        );


        worker.setActive(
                true
        );


        worker.setVerified(
                false
        );


        worker.setAvailable(
                false
        );


        worker.setCompletedJobs(
                worker.getCompletedJobs() == null
                        ? 0
                        : worker.getCompletedJobs()
        );


        worker.setAverageRating(
                worker.getAverageRating() == null
                        ? 0.0
                        : worker.getAverageRating()
        );


        worker.setTotalReviews(
                worker.getTotalReviews() == null
                        ? 0
                        : worker.getTotalReviews()
        );


        worker.setCreatedAt(
                worker.getCreatedAt() == null
                        ? LocalDateTime.now()
                        : worker.getCreatedAt()
        );


        workerRepository.save(
                worker
        );


        return true;
    }


    // ====================================================
    // SAVE WORKER
    // ====================================================

    public void saveWorker(
            Worker worker
    ) {

        if (worker == null) {

            throw new IllegalArgumentException(
                    "Worker cannot be null"
            );
        }


        worker.setUpdatedAt(
                LocalDateTime.now()
        );


        workerRepository.save(
                worker
        );
    }


    // ====================================================
    // DEACTIVATE WORKER
    // ====================================================

    public Worker deleteUserByUsername(
            String username
    ) {

        if (username == null ||
                username.isBlank()) {

            return null;
        }


        Worker worker =
                workerRepository.findByUserName(
                        username.trim()
                );


        if (worker == null) {

            return null;
        }


        worker.setActive(
                false
        );


        worker.setAvailable(
                false
        );


        worker.setUpdatedAt(
                LocalDateTime.now()
        );


        workerRepository.save(
                worker
        );


        /*
         * Disable all existing authentication state.
         *
         * This is especially important for workers because an
         * old session or JWT must not allow the worker to continue
         * accepting jobs after deactivation.
         */
        accountSecurityService.invalidateAccount(
                worker.getUserName()
        );


        log.warn(
                "Worker account deactivated: userName={}",
                worker.getUserName()
        );


        return worker;
    }


    // ====================================================
    // FIND AVAILABLE VERIFIED ACTIVE WORKERS
    // ====================================================

    public List<Worker>
    findAvailableVerifiedWorkers(
            String profession
    ) {

        if (profession == null ||
                profession.isBlank()) {

            return List.of();
        }


        return workerRepository
                .findByProfessionIgnoreCaseAndAvailableTrueAndVerifiedTrueAndActiveTrue(
                        profession.trim()
                );
    }
}
