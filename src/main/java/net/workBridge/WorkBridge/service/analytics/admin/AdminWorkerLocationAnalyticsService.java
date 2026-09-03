package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminWorkerLocationResponse;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminWorkerLocationAnalyticsService {

    @Autowired
    private WorkerRepository workerRepository;


    // ----------------------------------------------------
    // Worker Location Analytics
    // ----------------------------------------------------

    public AdminWorkerLocationResponse getWorkerLocationAnalytics() {

        AdminWorkerLocationResponse response =
                new AdminWorkerLocationResponse();

        List<Worker> workers =
                workerRepository.findAll();

        Map<String, Long> workersByCity =
                new HashMap<>();

        Map<String, Long> workersByProfession =
                new HashMap<>();


        // ------------------------------------------------
        // Process Workers
        // ------------------------------------------------

        for (Worker worker : workers) {

            // --------------------------------------------
            // Workers By City
            // --------------------------------------------

            String city =
                    worker.getCity();

            if (city != null &&
                    !city.isBlank()) {

                city = city.trim();

                workersByCity.put(
                        city,
                        workersByCity.getOrDefault(
                                city,
                                0L
                        ) + 1
                );

            }


            // --------------------------------------------
            // Workers By Profession
            // --------------------------------------------

            String profession =
                    worker.getProfession();

            if (profession != null &&
                    !profession.isBlank()) {

                profession =
                        profession.trim();

                workersByProfession.put(
                        profession,
                        workersByProfession.getOrDefault(
                                profession,
                                0L
                        ) + 1
                );

            }

        }


        response.setWorkersByCity(
                workersByCity
        );

        response.setWorkersByProfession(
                workersByProfession
        );

        return response;

    }

}
