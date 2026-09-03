package net.workBridge.WorkBridge.entity.request;

import lombok.Data;
import lombok.NoArgsConstructor;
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
import net.workBridge.WorkBridge.service.notification.mail.ServerToUserMail;

@Data
@NoArgsConstructor
@Document(collection = "CompletionConfirmation")
@CompoundIndex(
        name = "completion_request_used_idx",
        def = "{'serviceRequestId': 1, 'used': 1, 'expiresAt': 1}"
)
public class CompletionConfirmation {

    @Id
    private ObjectId id;


    /*
     * The raw token is never persisted.
     *
     * ServerToUserMail can still use this transient value to
     * construct the email link.
     */
    @Transient
    private String token;


    /*
     * Only the SHA-256 hash is persisted.
     */
    @Indexed(unique = true)
    private String tokenHash;


    private ObjectId serviceRequestId;


    private String userName;


    private LocalDateTime createdAt;


    private LocalDateTime expiresAt;


    private LocalDateTime usedAt;


    private boolean used;


    // ====================================================
    // TOKEN
    // ====================================================

    /*
     * Existing mail code calls setToken().
     *
     * Keep that API so ServerToUserMail does not need to change.
     * The raw value is transient, while the deterministic hash is
     * persisted automatically.
     */
    public void setToken(
            String token
    ) {

        this.token =
                token;


        this.tokenHash =
                hashToken(
                        token
                );
    }


    // ====================================================
    // HASH
    // ====================================================

    private String hashToken(
            String token
    ) {

        if (token == null ||
                token.isBlank()) {

            throw new IllegalArgumentException(
                    "Token is required."
            );
        }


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


            for (byte value : hash) {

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
