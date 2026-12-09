import java.io.Serializable;
import java.util.UUID;

public final class User implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String userId;
    private String displayName;
    private String contact;
    // Identifies imported GitHub demo records, not personal seller data.
    private String sharedSeedId;
    public User(String displayName, String contact) {
        this.userId = UUID.randomUUID().toString();
        update(displayName, contact);
    }
    public void update(String displayName, String contact) {
        if (displayName == null || displayName.trim().isEmpty())
            throw new IllegalArgumentException("Display name is required.");
        this.displayName = displayName.trim();
        this.contact = contact == null ? "" : contact.trim();
    }
    public String getUserId() { return userId; }
    public String getDisplayName() { return displayName; }
    public String getContact() { return contact; }
    @Override public String toString() { return displayName; }
    public String getSharedSeedId() { return sharedSeedId; }
    void setSharedSeedId(String sourceId) { this.sharedSeedId = sourceId; }
}
