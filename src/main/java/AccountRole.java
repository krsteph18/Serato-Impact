public enum AccountRole {
    BUYER, SELLER;

    @Override public String toString() {
        return this == BUYER ? "Buyer" : "Seller";
    }
}
