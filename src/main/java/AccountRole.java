/** Persistent account role. Older saved accounts without a role are treated as SELLER. */
public enum AccountRole {
    BUYER, SELLER;

    @Override public String toString() {
        return this == BUYER ? "Buyer" : "Seller";
    }
}
