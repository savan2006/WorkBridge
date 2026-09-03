package net.workBridge.WorkBridge.entity.auth;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/*
 * A single password reset request. Only the SHA-256 hash of the
 * token is ever stored (via TokenHashService, the same pattern
 * used for worker action links and refresh tokens) — the raw
 * token exists only in the email sent to the user, never in the
 * database. Anyone who can read this collection still can't reset
 * anyone's password with what's in it.
 */
@Document(collection = "PasswordResetToken")
public class PasswordResetToken {

    @Id
    private ObjectId id;

    private String userName;

    /** USER, WORKER, or ADMIN — which collection userName belongs to. */
    private String accountType;

    @Indexed(unique = true)
    private String tokenHash;

    private LocalDateTime expiresAt;

    private boolean used = false;

    private LocalDateTime createdAt;


    public ObjectId getId() {
        return id;
    }

    public void setId(ObjectId id) {
        this.id = id;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getAccountType() {
        return accountType;
    }

    public void setAccountType(String accountType) {
        this.accountType = accountType;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public void setTokenHash(String tokenHash) {
        this.tokenHash = tokenHash;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public boolean isUsed() {
        return used;
    }

    public void setUsed(boolean used) {
        this.used = used;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
