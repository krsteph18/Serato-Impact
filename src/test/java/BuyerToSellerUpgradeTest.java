import java.io.*;
import java.math.BigDecimal;

/** Regression test for upgrading a buyer in-place while retaining purchasing abilities. */
public final class BuyerToSellerUpgradeTest {
    private static int checks;
    private static void check(boolean expression, String message) {
        if (!expression) throw new AssertionError(message);
        checks++;
    }
    private static void rejects(Runnable operation, String message) {
        try { operation.run(); throw new AssertionError("Did not reject: " + message); }
        catch (IllegalArgumentException | IllegalStateException expected) { checks++; }
    }
    public static void main(String[] args) throws Exception {
        Marketplace market = new Marketplace();
        AuthenticationService auth = new AuthenticationService(market);
        User buyer = auth.signUp("Market Buyer", "0987", "marketbuyer@example.test",
                "Welcome123".toCharArray(), "Welcome123".toCharArray(), AccountRole.BUYER);
        User secondBuyer = auth.signUp("Other Buyer", "0988", "otherbuyer@example.test",
                "Welcome234".toCharArray(), "Welcome234".toCharArray(), AccountRole.BUYER);
        User seller = auth.signUp("Seller A", "0989", "seller-a@example.test",
                "Welcome345".toCharArray(), "Welcome345".toCharArray(), AccountRole.SELLER);
        String id = buyer.getUserId();
        Account account = market.findAccount("marketbuyer@example.test");
        check(market.roleForUser(buyer) == AccountRole.BUYER, "starts as buyer");
        check(!market.getSellers().contains(buyer), "not seller before upgrade");
        check(market.bindersFor(buyer).isEmpty(), "no inherited binders");
        rejects(() -> market.addBinder(buyer, "Illegal binder", "", true), "can't list before upgrade");
        check(auth.logIn("marketbuyer@example.test", "Welcome123".toCharArray()) == buyer, "buyer logs in");
        auth.becomeSeller(buyer);
        check(market.roleForUser(buyer) == AccountRole.SELLER, "role upgraded");
        check(market.getSellers().contains(buyer), "seller collection updated");
        check(!market.getBuyers().contains(buyer), "buyer collection updated");
        check(market.getBuyers().contains(secondBuyer), "unrelated buyer untouched");
        check(market.findAccount("marketbuyer@example.test") == account, "same account record");
        check(market.findSellerById(id) == buyer, "seller identity not duplicated");
        check(auth.logIn("marketbuyer@example.test", "Welcome123".toCharArray()) == buyer, "old credentials retained");
        Binder own = market.addBinder(buyer, "Upgraded stock", "Sell cards", true);
        check(own.getOwnerId().equals(id), "new binder assigned to original user id");
        check(market.bindersFor(buyer).size() == 1, "seller owns exactly one binder");
        Binder other = market.addBinder(seller, "Seller cards", "", true);
        other.addCard(new InventoryItem(new Card("Card A", "Event", "", "Common", ""),
                "Mint", 2, new BigDecimal("25.00"), true));
        check(market.otherSellerBinders(buyer).contains(other), "upgraded seller can still browse and buy");
        Cart cart = new Cart();
        cart.add(other, other.getItems().get(0), 1);
        check(CheckoutService.checkout(market, cart, "Market Buyer", "buyer@example.test").size() == 1,
                "upgraded seller can check out");
        rejects(() -> auth.becomeSeller(buyer), "cannot promote twice");
        rejects(() -> auth.becomeSeller(seller), "cannot promote existing seller");
        rejects(() -> auth.becomeSeller(new User("Unknown", "")), "cannot promote unregistered user");
        check(market.roleForUser(secondBuyer) == AccountRole.BUYER, "second buyer unchanged");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) { output.writeObject(market); }
        Marketplace restored;
        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            restored = (Marketplace) input.readObject();
        }
        User stored = restored.findSellerById(id);
        check(stored != null, "upgrade survives serialization");
        check(restored.roleForUser(stored) == AccountRole.SELLER, "role survives serialization");
        check(restored.bindersFor(stored).size() == 1, "binder survives serialization");
        check(new AuthenticationService(restored).logIn("marketbuyer@example.test", "Welcome123".toCharArray()) != null,
                "password still works after reload");
        Marketplace rollback = new Marketplace();
        User rollbackBuyer = rollback.registerAccount("Rollback", "", "rollback@example.test",
                "Welcome123".toCharArray(), AccountRole.BUYER);
        rollback.promoteBuyerToSeller(rollbackBuyer);
        rollback.rollbackBuyerPromotion(rollbackBuyer);
        check(rollback.roleForUser(rollbackBuyer) == AccountRole.BUYER, "failed save can be rolled back");
        check(rollback.getBuyers().contains(rollbackBuyer), "rollback restores buyer collection");
        check(!rollback.getSellers().contains(rollbackBuyer), "rollback removes seller collection entry");
        System.out.println("PASS: " + checks + " buyer-to-seller upgrade assertions.");
    }
}
