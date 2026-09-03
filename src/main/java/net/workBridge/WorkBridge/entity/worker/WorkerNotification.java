package net.workBridge.WorkBridge.entity.worker;

import lombok.Data;
import lombok.NoArgsConstructor;
import net.workBridge.WorkBridge.entity.worker.enums.WorkerNotificationStatus;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Document(collection = "workerNotification")
@CompoundIndex(
        name = "worker_notification_request_status_idx",
        def = "{'serviceRequestId': 1, 'status': 1, 'sentAt': -1}"
)
public class WorkerNotification {

    @Id
    private ObjectId id;


    private ObjectId serviceRequestId;


    private ObjectId workerId;


    /*
     * The raw email token is never persisted.
     *
     * It is kept only temporarily in memory so existing mail
     * generation code can still use the same setToken() method.
     */
    @Transient
    private String token;


    /*
     * Only the SHA-256 hash is persisted.
     */
    @Indexed(unique = true)
    private String tokenHash;


    private WorkerNotificationStatus status;


    private LocalDateTime sentAt;


    private LocalDateTime openedAt;


    private LocalDateTime acceptedAt;


    private LocalDateTime expiredAt;


    // ====================================================
    // TOKEN
    // ====================================================

    public void setToken(
            String token
    ) {

        if (token == null ||
                token.isBlank()) {

            throw new IllegalArgumentException(
                    "Token is required."
            );
        }


        this.token =
                token;


        this.tokenHash =
                hashToken(
                        token
                );
    }


    // ====================================================
    // TOKEN HASH
    // ====================================================

    private String hashToken(
            String token
    ) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance(
                            "SHA-256"
                    );


            byte[] hash =
                    digest.digest(
                            token.getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );


            StringBuilder result =
                    new StringBuilder(
                            hash.length * 2
                    );


            for (byte value :
                    hash) {

                result.append(
                        String.format(
                                "%02x",
                                value & 0xff
                        )
                );
            }


            return result.toString();

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "SHA-256 is not available.",
                    exception
            );
        }
    }
}
