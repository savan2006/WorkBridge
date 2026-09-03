package net.workBridge.WorkBridge.entity.rating;

import lombok.Data;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Document(collection = "Rating")
public class Rating {

    @Id
    private ObjectId id;

    @Indexed(unique = true)
    private ObjectId serviceRequestId;

    private ObjectId workerId;

    private String userName;

    private Integer rating;

    private String review;

    private LocalDateTime createdAt;
}
