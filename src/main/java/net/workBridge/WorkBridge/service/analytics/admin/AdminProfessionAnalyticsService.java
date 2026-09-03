package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminProfessionAnalyticsResponse;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminProfessionAnalyticsService {

    @Autowired
    private WorkerRepository workerRepository;


    // ----------------------------------------------------
    // Profession Analytics
    // ----------------------------------------------------

    public AdminProfessionAnalyticsResponse
    getProfessionAnalytics() {

        AdminProfessionAnalyticsResponse response =
                new AdminProfessionAnalyticsResponse();


        Map<String, Long> professionCounts =
                new HashMap<>();


        // ------------------------------------------------
        // Get Workers
        // ------------------------------------------------

        List<Worker> workers =
                workerRepository.findAll();


        // ------------------------------------------------
        // Count Professions
        // ------------------------------------------------

        for (Worker worker : workers) {

            if (worker.getProfession() == null ||
                    worker.getProfession().trim().isEmpty()) {

                continue;

            }

            String profession =
                    worker.getProfession()
                            .trim();


            professionCounts.put(
                    profession,
                    professionCounts.getOrDefault(
                            profession,
                            0L
                    ) + 1
            );

        }


        // ------------------------------------------------
        // No Data
        // ------------------------------------------------

        if (professionCounts.isEmpty()) {

            response.setMostPopularProfession(
                    null
            );

            response.setMostPopularCount(
                    0L
            );

            response.setLeastPopularProfession(
                    null
            );

            response.setLeastPopularCount(
                    0L
            );

            return response;

        }


        // ------------------------------------------------
        // Find Most & Least Popular
        // ------------------------------------------------

        String mostPopular =
                null;

        String leastPopular =
                null;

        long highestCount =
                Long.MIN_VALUE;

        long lowestCount =
                Long.MAX_VALUE;


        for (Map.Entry<String, Long> entry :
                professionCounts.entrySet()) {

            String profession =
                    entry.getKey();

            Long count =
                    entry.getValue();


            // Most Popular

            if (count > highestCount) {

                highestCount =
                        count;

                mostPopular =
                        profession;

            }


            // Least Popular

            if (count < lowestCount) {

                lowestCount =
                        count;

                leastPopular =
                        profession;

            }

        }


        // ------------------------------------------------
        // Response
        // ------------------------------------------------

        response.setMostPopularProfession(
                mostPopular
        );

        response.setMostPopularCount(
                highestCount
        );

        response.setLeastPopularProfession(
                leastPopular
        );

        response.setLeastPopularCount(
                lowestCount
        );


        return response;

    }

}
