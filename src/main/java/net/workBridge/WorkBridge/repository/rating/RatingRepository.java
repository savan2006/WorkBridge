package net.workBridge.WorkBridge.repository.rating;

import net.workBridge.WorkBridge.entity.rating.Rating;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface RatingRepository
        extends MongoRepository<Rating, ObjectId> {

    Rating findByServiceRequestId(
            ObjectId serviceRequestId
    );

    boolean existsByServiceRequestId(
            ObjectId serviceRequestId
    );

    List<Rating> findAllByOrderByCreatedAtDesc();

    List<Rating> findByWorkerId(
            ObjectId workerId
    );

    List<Rating> findTop10ByOrderByCreatedAtDesc();

    List<Rating> findByWorkerIdOrderByCreatedAtDesc(
            ObjectId workerId
    );

    long count();

    List<Rating> findAll();
}
