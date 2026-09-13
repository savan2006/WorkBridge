package net.workBridge.WorkBridge.service.admin;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.dto.admin.AdminWorkerResponse;
import net.workBridge.WorkBridge.mapper.admin.AdminWorkerMapper;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import net.workBridge.WorkBridge.security.AccountSecurityService;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import net.workBridge.WorkBridge.entity.admin.Admin;

@Service
@Slf4j
public class AdminWorkerService {

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private AdminWorkerMapper adminWorkerMapper;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private AccountSecurityService accountSecurityService;

    @Autowired
    private ServiceRequestRepository
            serviceRequestRepository;


    // ====================================================
    // GET ALL WORKERS
    // ====================================================

    public List<AdminWorkerResponse> getAllWorkers() {

        List<Worker> workers =
                workerRepository.findAll();

        List<AdminWorkerResponse> response =
                new ArrayList<>();


        for (Worker worker : workers) {

            response.add(
                    adminWorkerMapper.convert(worker)
            );
        }


        return response;
    }


    // ====================================================
    // GET WORKER BY ID
    // ====================================================

    public AdminWorkerResponse getWorkerById(
            String workerId
    ) {

        if (workerId == null ||
                !ObjectId.isValid(workerId)) {

            return null;
        }


        Worker worker =
                workerRepository
                        .findById(
                                new ObjectId(workerId)
                        )
                        .orElse(null);


        if (worker == null) {

            return null;
        }


        return adminWorkerMapper.convert(worker);
    }


    // ====================================================
    // SEARCH WORKER
    // ====================================================

    public AdminWorkerResponse searchWorker(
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


        return adminWorkerMapper.convert(worker);
    }


    // ====================================================
    // SOFT DELETE / DEACTIVATE WORKER
    // ====================================================

    public boolean deleteWorker(
            String workerId
    ) {

        if (workerId == null ||
                !ObjectId.isValid(workerId)) {

            return false;
        }


        Worker worker =
                workerRepository
                        .findById(
                                new ObjectId(workerId)
                        )
                        .orElse(null);


        if (worker == null) {

            return false;
        }


        if (!worker.isActive()) {

            return false;
        }


        worker.setActive(false);

        worker.setAvailable(false);

        worker.setUpdatedAt(
                LocalDateTime.now()
        );


        workerRepository.save(
                worker
        );


        // Same full account-lockout path as a worker's own
        // self-deactivation — sessions, refresh tokens, and access
        // tokens, not just refresh tokens.
        accountSecurityService.invalidateAccount(
                worker.getUserName()
        );


        auditLogService.log(
                "ADMIN_DEACTIVATE_WORKER",
                "WORKER",
                workerId,
                "Worker account deactivated by administrator."
        );


        log.warn(
                "Worker account deactivated by admin: workerId={}",
                workerId
        );


        return true;
    }


    // ====================================================
    // REACTIVATE WORKER
    // ====================================================

    public boolean activateWorker(
            String workerId
    ) {

        if (workerId == null ||
                !ObjectId.isValid(workerId)) {

            return false;
        }


        Worker worker =
                workerRepository
                        .findById(
                                new ObjectId(workerId)
                        )
                        .orElse(null);


        if (worker == null) {

            return false;
        }


        worker.setActive(true);

        /*
         * Do not automatically make the worker available.
         *
         * Admin still needs to verify the worker,
         * and the worker can become available later.
         */
        worker.setAvailable(false);

        worker.setUpdatedAt(
                LocalDateTime.now()
        );


        workerRepository.save(
                worker
        );


        auditLogService.log(
                "ADMIN_ACTIVATE_WORKER",
                "WORKER",
                workerId,
                "Worker account reactivated by administrator."
        );


        log.warn(
                "Worker account reactivated by admin: workerId={}",
                workerId
        );


        return true;
    }


    // ====================================================
    // COMPLETED JOBS
    // ====================================================

    public List<ServiceRequest> completedJobs(
            String workerId
    ) {

        if (workerId == null ||
                !ObjectId.isValid(workerId)) {

            return List.of();
        }


        return serviceRequestRepository
                .findByAcceptedWorkerIdAndStatusIn(
                        new ObjectId(workerId),
                        List.of(
                                ServiceRequestStatus.COMPLETED,
                                ServiceRequestStatus.CLOSED
                        )
                );
    }


    // ====================================================
    // VERIFY WORKER
    // ====================================================

    public boolean verifyWorker(
            String workerId
    ) {

        if (workerId == null ||
                !ObjectId.isValid(workerId)) {

            return false;
        }


        Worker worker =
                workerRepository
                        .findById(
                                new ObjectId(workerId)
                        )
                        .orElse(null);


        if (worker == null) {

            return false;
        }


        if (!worker.isActive()) {

            return false;
        }


        worker.setVerified(true);

        worker.setUpdatedAt(
                LocalDateTime.now()
        );


        workerRepository.save(
                worker
        );


        auditLogService.log(
                "ADMIN_VERIFY_WORKER",
                "WORKER",
                workerId,
                "Worker verified by administrator."
        );


        log.info(
                "Worker VERIFIED by admin: workerId={}",
                workerId
        );


        return true;
    }


    // ====================================================
    // UNVERIFY WORKER
    // ====================================================

    public boolean unVerifyWorker(
            String workerId
    ) {

        if (workerId == null ||
                !ObjectId.isValid(workerId)) {

            return false;
        }


        Worker worker =
                workerRepository
                        .findById(
                                new ObjectId(workerId)
                        )
                        .orElse(null);


        if (worker == null) {

            return false;
        }


        worker.setVerified(false);

        worker.setAvailable(false);

        worker.setUpdatedAt(
                LocalDateTime.now()
        );


        workerRepository.save(
                worker
        );


        auditLogService.log(
                "ADMIN_UNVERIFY_WORKER",
                "WORKER",
                workerId,
                "Worker verification revoked by administrator."
        );


        log.warn(
                "Worker verification REVOKED by admin: workerId={}",
                workerId
        );


        return true;
    }


    // ====================================================
    // AVAILABLE WORKERS
    // ====================================================

    public List<AdminWorkerResponse> availableWorkers() {

        List<Worker> workers =
                workerRepository.findByAvailable(
                        true
                );


        List<AdminWorkerResponse> response =
                new ArrayList<>();


        for (Worker worker : workers) {

            /*
             * Only show workers that are also
             * active and verified.
             */
            if (!worker.isActive() ||
                    !worker.isVerified()) {

                continue;
            }


            response.add(
                    adminWorkerMapper.convert(worker)
            );
        }


        return response;
    }


    // ====================================================
    // VERIFIED WORKERS
    // ====================================================

    public List<AdminWorkerResponse> verifiedWorkers() {

        List<Worker> workers =
                workerRepository.findByVerified(
                        true
                );


        List<AdminWorkerResponse> response =
                new ArrayList<>();


        for (Worker worker : workers) {

            response.add(
                    adminWorkerMapper.convert(worker)
            );
        }


        return response;
    }


    // ====================================================
    // SEARCH BY PROFESSION
    // ====================================================

    public List<AdminWorkerResponse> profession(
            String profession
    ) {

        if (profession == null ||
                profession.isBlank()) {

            return List.of();
        }


        List<Worker> workers =
                workerRepository
                        .findByProfessionIgnoreCase(
                                profession.trim()
                        );


        List<AdminWorkerResponse> response =
                new ArrayList<>();


        for (Worker worker : workers) {

            response.add(
                    adminWorkerMapper.convert(worker)
            );
        }


        return response;
    }


    // ====================================================
    // CONVERT WORKER → DTO
    // ====================================================

}
