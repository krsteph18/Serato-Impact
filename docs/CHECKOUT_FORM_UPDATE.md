# Serato Impact — Guest and Signed-in Checkout / Form-first Cart & Checkout

## Update scope (2026-12-09)

- **Guest**: `CheckoutForm` displays buyer name and contact input fields. Both must be filled to confirm an order.
- **Signed-in Buyer or Seller**: the buyer input fields are hidden. The registered `User` display name and contact are used; if the profile contact is blank, the account's login email is used. The `Main` controller passes `currentUser` to checkout.
- **Order total**: cart and checkout each show a visible `ORDER TOTAL` panel, populated before confirmation. It is always calculated using the current prices; a final stock/availability check occurs on purchase.
- **UI split**: all colors, fonts, spacing, total panels, button arrangements and layout for **CartForm** and **CheckoutForm** now live in their `.form` files. Their `.java` files contain only event handling, values, validation, order actions and dialog lifecycle. The Java code no longer calls `removeAll()`/`setLayout()` or custom UI painting for these screens.
- **Modal flow**: Cart closes before launching Checkout, avoiding two layered modal dialogs.

## Changed files

- `src/main/java/Main.java`
- `src/main/java/CheckoutService.java`
- `src/main/java/CheckoutForm.java`
- `src/main/java/CheckoutForm.form`
- `src/main/java/CartForm.java`
- `src/main/java/CartForm.form`
- `src/test/java/CheckoutIdentityRegressionTest.java` (new)

## Install in your existing Git checkout

1. **Back up** the Git working directory and `%USERPROFILE%\.serato-impact\marketplace.dat`.
2. Extract the patch ZIP and copy the `src` folder's contents over the matching `src` folder in your project. **Do not overwrite `.git`.**
3. In IntelliJ IDEA, configure JDK 17+ and enable Swing UI Designer's **Generate GUI into: Binary class files** mode.
4. **Build > Rebuild Project** and launch `src/main/java/Main.java`.
5. Test as Guest: add a seller card to cart, select Checkout, fill name/contact, see total, confirm.
6. Test logged-in Buyer and Seller: the identity fields are hidden; the total is visible; confirm with no buyer-input step.
7. Test editing the total-box color, layout and label typography through `CheckoutForm.form` and `CartForm.form` in IntelliJ GUI Designer.

## Git commands

From the repository root:

```powershell
git status
git add src/main/java/Main.java src/main/java/CheckoutService.java src/main/java/CheckoutForm.java src/main/java/CheckoutForm.form src/main/java/CartForm.java src/main/java/CartForm.form src/test/java/CheckoutIdentityRegressionTest.java docs/CHECKOUT_FORM_UPDATE.md
git commit -m "Fix guest and signed-in checkout and form-owned total panels"
git push
```

## Tests performed

Java 17 compiler succeeded for all project source and test classes. Six console regression test suites passed (135 assertions total), including 17 new guest/signed-in checkout assertions. All 15 `.form` files parse as XML and their Java field bindings exist. The two modified forms also passed grid-position checks.

**Not verified:** IntelliJ's native Windows form compiler and final visual layout. Also, **other legacy screens** (e.g. OrdersForm, card editor and dashboard) still contain Java-driven styling from the uploaded project. This patch changes the two affected checkout screens rather than risking a broad GUI rewrite.

**Payments:** Orders remain cash on pickup. This change does not add a payment gateway or real-time inventory syncing.
