package net.workBridge.WorkBridge.repository.worker;

import net.workBridge.WorkBridge.entity.worker.Worker;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface WorkerRepository extends MongoRepository<Worker, ObjectId> {

    Worker findByUserName(String username);

    Worker findByEmail(String email);

    List<Worker> findByProfessionIgnoreCase(String profession);

    List<Worker> findByCityIgnoreCase(String city);

    List<Worker> findByVerified(boolean verified);

    List<Worker> findByAvailable(boolean available);


    // ----------------------------------------------------
    // Public Analytics
    // ----------------------------------------------------

    List<Worker> findTop10ByOrderByAverageRatingDesc();

    List<Worker> findTop10ByOrderByTotalReviewsDesc();

    List<Worker> findTop10ByOrderByCompletedJobsDesc();

    List<Worker> findTop10ByOrderByExperienceDesc();

    List<Worker>
    findTop10ByVerifiedTrueAndAvailableTrueOrderByAverageRatingDesc();

    List<Worker> findTop10ByOrderByCreatedAtDesc();

    List<Worker>
    findTop10ByProfessionIgnoreCaseOrderByAverageRatingDesc(
            String profession
    );


    // ----------------------------------------------------
    // Counts
    // ----------------------------------------------------

    long count();

    long countByVerifiedTrue();

    long countByAvailableTrue();

    long countByAvailableFalse();


    // ----------------------------------------------------
    // Available + Verified + Active Workers
    // ----------------------------------------------------

    List<Worker>
    findByProfessionIgnoreCaseAndAvailableTrueAndVerifiedTrueAndActiveTrue(
            String profession
    );

    
}
