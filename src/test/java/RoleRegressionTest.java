import java.io.*;
import java.util.*;

public final class RoleRegressionTest {
    private static int checks;
    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
        checks++;
    }
    private static void mustReject(Runnable action, String description) {
        try { action.run(); throw new AssertionError("Did not reject: " + description); }
        catch (IllegalArgumentException expected) { checks++; }
    }
    public static void main(String[] args) throws Exception {
        Marketplace marketplace = new Marketplace();
        AuthenticationService service = new AuthenticationService(marketplace);
        User buyer = service.signUp("Buyer Sample", "buyer phone", "buyer@example.test",
                "BuyerPass1".toCharArray(), "BuyerPass1".toCharArray(), AccountRole.BUYER);
        check(marketplace.roleForUser(buyer) == AccountRole.BUYER, "buyer role persisted");
        check(marketplace.getBuyers().contains(buyer), "buyer in buyer collection");
        check(!marketplace.getSellers().contains(buyer), "buyer not in seller collection");
        check(marketplace.findSellerById(buyer.getUserId()) == null, "buyer not available as a seller");
        check(service.logIn("buyer@example.test", "BuyerPass1".toCharArray()) == buyer, "buyer login works");
        mustReject(() -> marketplace.addBinder(buyer, "Forbidden", "", true), "buyer binder creation");
        User seller = service.signUp("Seller Sample", "seller phone", "seller@example.test",
                "SellerPass1".toCharArray(), "SellerPass1".toCharArray(), AccountRole.SELLER);
        check(marketplace.roleForUser(seller) == AccountRole.SELLER, "seller role persisted");
        check(marketplace.getSellers().contains(seller), "seller is seller");
        check(!marketplace.getBuyers().contains(seller), "seller is not a buyer profile");
        check(service.logIn("seller@example.test", "SellerPass1".toCharArray()) == seller, "seller login works");
        Binder binder = marketplace.addBinder(seller, "Sale Binder", "My cards", true);
        check(binder.getOwnerId().equals(seller.getUserId()), "seller owns their binder");
        check(marketplace.bindersFor(buyer).isEmpty(), "buyer does not inherit seller binders");
        check(marketplace.findAccount("buyer@example.test").getRole() == AccountRole.BUYER, "account record buyer role");
        mustReject(() -> service.signUp("Other", "", "buyer@example.test", "OtherPass1".toCharArray(),
                "OtherPass1".toCharArray(), AccountRole.SELLER), "duplicate account cannot acquire seller role");
        mustReject(() -> service.logIn("buyer@example.test", "BadPass00".toCharArray()), "wrong password");
        mustReject(() -> service.signUp("No role", "", "invalid-role@example.test", "ValidPass1".toCharArray(),
                "ValidPass1".toCharArray(), null), "missing role");
        User legacy = marketplace.registerAccount("Legacy Seller", "", "legacy@example.test", "LegacyPass1".toCharArray());
        check(marketplace.roleForUser(legacy) == AccountRole.SELLER, "old API defaults to SELLER");
        // Verify serializing the whole marketplace retains buyer profiles, roles and binder ownership.
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) { output.writeObject(marketplace); }
        Marketplace restored;
        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            restored = (Marketplace) input.readObject();
        }
        check(restored.getSellers().size() == 2, "seller count survives reload");
        check(restored.getBuyers().size() == 1, "buyer count survives reload");
        check(restored.findAccount("buyer@example.test").getRole() == AccountRole.BUYER, "buyer role survives reload");
        check(restored.findAccount("seller@example.test").getRole() == AccountRole.SELLER, "seller role survives reload");
        check(restored.bindersFor(restored.findSellerById(seller.getUserId())).size() == 1,
                "seller-owned binder survives reload");
        check(new AuthenticationService(restored).logIn("buyer@example.test", "BuyerPass1".toCharArray()) != null,
                "buyer authentication survives reload");
        System.out.println("PASS: " + checks + " assertions for account roles, permissions, login, and persistence.");
    }
}
