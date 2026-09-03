package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminWorkerRankingsResponse;
import net.workBridge.WorkBridge.dto.analytics.publicapi.TopWorkerResponse;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class AdminWorkerAnalyticsService {

    @Autowired
    private WorkerRepository workerRepository;


    // ----------------------------------------------------
    // Worker Rankings
    // ----------------------------------------------------

    public AdminWorkerRankingsResponse getWorkerRankings() {

        AdminWorkerRankingsResponse response =
                new AdminWorkerRankingsResponse();

        List<Worker> workers =
                workerRepository.findAll();


        // Top Rated
        response.setTopRatedWorkers(
                convertToResponse(
                        workers.stream()
                                .filter(worker ->
                                        worker.getAverageRating() != null
                                )
                                .sorted(
                                        Comparator.comparing(
                                                Worker::getAverageRating,
                                                Comparator.reverseOrder()
                                        )
                                )
                                .limit(10)
                                .toList()
                )
        );


        // Lowest Rated
        response.setLowestRatedWorkers(
                convertToResponse(
                        workers.stream()
                                .filter(worker ->
                                        worker.getAverageRating() != null &&
                                                worker.getTotalReviews() != null &&
                                                worker.getTotalReviews() > 0
                                )
                                .sorted(
                                        Comparator.comparing(
                                                Worker::getAverageRating
                                        )
                                )
                                .limit(10)
                                .toList()
                )
        );


        // Most Completed
        response.setMostCompletedWorkers(
                convertToResponse(
                        workers.stream()
                                .filter(worker ->
                                        worker.getCompletedJobs() != null
                                )
                                .sorted(
                                        Comparator.comparing(
                                                Worker::getCompletedJobs,
                                                Comparator.reverseOrder()
                                        )
                                )
                                .limit(10)
                                .toList()
                )
        );


        // Most Reviewed
        response.setMostReviewedWorkers(
                convertToResponse(
                        workers.stream()
                                .filter(worker ->
                                        worker.getTotalReviews() != null
                                )
                                .sorted(
                                        Comparator.comparing(
                                                Worker::getTotalReviews,
                                                Comparator.reverseOrder()
                                        )
                                )
                                .limit(10)
                                .toList()
                )
        );

        return response;

    }


    // ----------------------------------------------------
    // Worker -> TopWorkerResponse
    // ----------------------------------------------------

    private List<TopWorkerResponse> convertToResponse(
            List<Worker> workers
    ) {

        List<TopWorkerResponse> response =
                new ArrayList<>();

        for (Worker worker : workers) {

            TopWorkerResponse dto =
                    new TopWorkerResponse();

            if (worker.getId() != null) {

                dto.setWorkerId(
                        worker.getId().toHexString()
                );

            }

            dto.setUserName(
                    worker.getUserName()
            );

            dto.setProfession(
                    worker.getProfession()
            );

            dto.setExperience(
                    worker.getExperience()
            );

            dto.setAverageRating(
                    worker.getAverageRating()
            );

            dto.setTotalReviews(
                    worker.getTotalReviews()
            );

            dto.setCompletedJobs(
                    worker.getCompletedJobs()
            );

            dto.setVerified(
                    worker.isVerified()
            );

            dto.setAvailable(
                    worker.isAvailable()
            );

            dto.setCity(
                    worker.getCity()
            );

            response.add(dto);

        }

        return response;

    }

}
