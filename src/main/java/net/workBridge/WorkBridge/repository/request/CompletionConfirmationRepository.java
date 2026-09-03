package net.workBridge.WorkBridge.repository.request;

import net.workBridge.WorkBridge.entity.request.CompletionConfirmation;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CompletionConfirmationRepository
        extends MongoRepository<
        CompletionConfirmation,
        ObjectId
        > {

    Optional<CompletionConfirmation>
    findByToken(
            String token
    );


    List<CompletionConfirmation>
    findByServiceRequestIdAndUsedFalse(
            ObjectId serviceRequestId
    );
}
