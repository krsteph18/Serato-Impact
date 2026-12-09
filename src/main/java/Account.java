import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.Serializable;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;

/** Authentication identity separate from the legacy seller User object. */
public final class Account implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final int ITERATIONS = 210_000;
    private final String ownerId;
    private AccountRole role;
    private final String email;
    private final byte[] salt;
    private final byte[] passwordHash;
    private final int rounds;

    public Account(String ownerId, String email, char[] password) {
        this(ownerId, email, password, AccountRole.SELLER);
    }
    public Account(String ownerId, String email, char[] password, AccountRole role) {
        if (ownerId == null || ownerId.isBlank()) throw new IllegalArgumentException("Account must have an owner.");
        this.email = normalizeEmail(email);
        if (password == null || password.length < 8) throw new IllegalArgumentException("Password must be at least 8 characters.");
        this.ownerId = ownerId;
        this.role = java.util.Objects.requireNonNull(role, "Account role is required.");
        this.rounds = ITERATIONS;
        this.salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        this.passwordHash = derive(password, salt, rounds);
    }
    public static String normalizeEmail(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > 254 || !EMAIL.matcher(normalized).matches())
            throw new IllegalArgumentException("Enter a valid email address.");
        return normalized;
    }
    private static byte[] derive(char[] password, byte[] salt, int rounds) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, rounds, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (Exception ex) {
            throw new IllegalStateException("Password hashing is unavailable.", ex);
        } finally { spec.clearPassword(); }
    }
    public boolean verify(char[] candidate) {
        if (candidate == null) return false;
        byte[] check = derive(candidate, salt, rounds);
        try { return MessageDigest.isEqual(passwordHash, check); }
        finally { Arrays.fill(check, (byte) 0); }
    }
    public AccountRole getRole() {
        // Java deserialization supplies null for the new field in older marketplace.dat files.
        return role == null ? AccountRole.SELLER : role;
    }
    /** Upgrade an existing buyer without replacing their account, email, or password hash. */
    void promoteToSeller() {
        if (getRole() != AccountRole.BUYER)
            throw new IllegalStateException("Only buyer accounts can be upgraded.");
        role = AccountRole.SELLER;
    }

    /** Only used to roll back an upgrade if writing the data file fails. */
    void rollbackSellerPromotion() {
        if (getRole() != AccountRole.SELLER)
            throw new IllegalStateException("The account is not a seller.");
        role = AccountRole.BUYER;
    }

    public String getOwnerId() { return ownerId; }
    public String getEmail() { return email; }
}
