import java.util.Arrays;

/** User signup and login. All passwords remain char[] and are never serialized as plaintext. */
public final class AuthenticationService {
    private final Marketplace marketplace;
    public AuthenticationService(Marketplace marketplace) { this.marketplace = marketplace; }
    public User signUp(String name, String contact, String email, char[] password, char[] confirmation) {
        return signUp(name, contact, email, password, confirmation, AccountRole.SELLER);
    }
    public User signUp(String name, String contact, String email, char[] password,
                       char[] confirmation, AccountRole role) {
        try {
            if (password == null || !Arrays.equals(password, confirmation))
                throw new IllegalArgumentException("Passwords do not match.");
            return marketplace.registerAccount(name, contact, email, password, role);
        } finally {
            if (password != null) Arrays.fill(password, '\0');
            if (confirmation != null) Arrays.fill(confirmation, '\0');
        }
    }
    /** Upgrade the currently authenticated buyer (the UI supplies the signed-in profile). */
    public void becomeSeller(User signedInUser) {
        marketplace.promoteBuyerToSeller(signedInUser);
    }

    public User logIn(String email, char[] password) {
        try {
            String normalized = Account.normalizeEmail(email);
            Account account = marketplace.findAccount(normalized);
            if (account == null || !account.verify(password))
                throw new IllegalArgumentException("Incorrect email or password.");
            User owner = marketplace.findUserById(account.getOwnerId());
            if (owner == null) throw new IllegalStateException("This account profile could not be found.");
            return owner;
        } finally {
            if (password != null) Arrays.fill(password, '\0');
        }
    }
}
