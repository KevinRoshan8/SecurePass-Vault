package storage;

import java.time.LocalDateTime;

/**
 * Domain model representing a cleartext credential record during active runtime.
 */
public class Credential implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private java.util.UUID id = java.util.UUID.randomUUID();
    public java.util.UUID getId() { return id; }
    void assignId(java.util.UUID value) { id = java.util.Objects.requireNonNull(value); }

    private String website;
    private String username;
    private String password; // Cleartext password (decrypted in session)
    private String category;
    private LocalDateTime createdDate;
    private LocalDateTime modifiedDate;

    public Credential(String website, String username, String password, String category,
                      LocalDateTime createdDate, LocalDateTime modifiedDate) {
        this.website = website;
        this.username = username;
        this.password = password;
        this.category = category;
        this.createdDate = createdDate;
        this.modifiedDate = modifiedDate;
    }

    public String getWebsite() {
        return website;
    }

    public String getUsername() {
        return username;
    }

    void clearSecret() { password = null; }

    public String getPassword() {
        return password;
    }

    public String getCategory() {
        return category;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public LocalDateTime getModifiedDate() {
        return modifiedDate;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Credential that = (Credential) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return String.format("[%s] Website: %s | User: %s", category, website, username);
    }
}
