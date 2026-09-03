package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminWorkerStatusResponse;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdminWorkerStatusAnalyticsService {

    @Autowired
    private WorkerRepository workerRepository;


    // ----------------------------------------------------
    // Worker Status Analytics
    // ----------------------------------------------------

    public AdminWorkerStatusResponse getWorkerStatus() {

        AdminWorkerStatusResponse response =
                new AdminWorkerStatusResponse();

        List<Worker> workers =
                workerRepository.findAll();

        long available = 0;

        long busy = 0;

        long verified = 0;

        long unverified = 0;

        long inactive = 0;


        for (Worker worker : workers) {

            // --------------------------------------------
            // Inactive Worker
            // --------------------------------------------

            /*
             * Currently, your Worker entity does not have
             * an explicit "active" field.
             *
             * Therefore, we treat a worker as inactive when
             * the worker is unavailable.
             */

            if (!worker.isAvailable()) {

                inactive++;

            } else {

                available++;

            }


            // --------------------------------------------
            // Available / Busy
            // --------------------------------------------

            /*
             * available = true  -> Available
             * available = false -> Busy
             */

            if (!worker.isAvailable()) {

                busy++;

            }


            // --------------------------------------------
            // Verification
            // --------------------------------------------

            if (worker.isVerified()) {

                verified++;

            } else {

                unverified++;

            }

        }


        response.setAvailableWorkers(
                available
        );

        response.setBusyWorkers(
                busy
        );

        response.setVerifiedWorkers(
                verified
        );

        response.setUnverifiedWorkers(
                unverified
        );

        response.setInactiveWorkers(
                inactive
        );

        return response;

    }

}
