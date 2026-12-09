# Serato Impact — Public seller binder visibility fix

## Why seller binders were missing for buyers
`Marketplace.availableSellerBinders()` previously required one *currently saleable* card,
and `Binder.getVisibleItems(false)` excluded display-only and sold-out cards. The global
card catalog tracks card definitions separately, so cards could appear in the catalog
without their seller binder appearing on the buyer dashboard.

## New behavior
- Public seller-owned binders containing cards appear to buyers, regardless of whether the cards are for sale.
- Buyers can flip through display-only and sold-out cards. These cards are labelled `NOT FOR SALE`.
- Only stock explicitly marked for sale and with quantity > 0 can be added to the cart or checked out.
- Private seller binders are never exposed to other users.
- Empty seller binders remain hidden from the public marketplace to avoid old empty template clutter.
- Buyer search can find binders by seller display name, binder name, description, or card metadata.
- Sellers retain access to their own binders and other sellers' public collections.
- Card catalog remains seller-neutral; a reference card alone does not imply that any seller owns a copy.

## Apply to existing IntelliJ/Git project
1. Back up `%USERPROFILE%\.serato-impact\marketplace.dat` and commit/backup your current source.
2. Extract this patch and copy the files under `src/` into the *matching paths* in your IntelliJ repository.
   Do not place `src` inside `src`. If your working root is `SeratoImpact/`, place `src/main/java/Binder.java` there.
3. Keep `.git`, `.idea`, and your existing serialized marketplace file untouched.
4. Build > Rebuild Project (IntelliJ Swing UI Designer must be enabled; generate GUI into binary class files).
5. In Seller View, make a binder public and give it one card. In Buyer View it should appear with the seller's name.

### Files changed
- `Binder.java`: visitor visibility of public binder cards
- `Marketplace.java`: buyer/seller binder listing filters
- `SeratoImpactLook.java`: buyer and seller section labels, search by seller name
- `BinderTileBehavior.java`: accurate card-count wording
- `BinderPagesForm.java`: `NOT FOR SALE` label for display-only cards
- `SeratoImpactLook.form`: section headings (editable in IntelliJ)
- Regression tests for browsing and checkout restrictions

### Compile and run model tests
On Windows PowerShell from the project root:
```
javac -encoding UTF-8 -d build src/main/java/*.java src/test/java/*.java
java -ea -cp "build;src/main/resources" PublicSellerBinderVisibilityTest
java -ea -cp "build;src/main/resources" SellerBrowsingRegressionTest
java -ea -cp "build;src/main/resources" RoleRegressionTest
java -ea -cp "build;src/main/resources" BuyerToSellerUpgradeTest
```

These tests pass with plain Java. Native IntelliJ GUI Designer rendering still needs local verification.

This full project includes all source, resources and IntelliJ settings from the previous version.


## GitHub shared demo binders (new)

Sellers can open **MY ACCOUNT > EXPORT PUBLIC BINDERS FOR GITHUB**. The app writes a sanitized, portable public snapshot to `seed-data/` for Git tracking. Pulling developers import this snapshot automatically on startup. Account credentials, private binders, contacts, and orders are never serialized into the Git snapshot. See [`INSTALL_GITHUB_SHARING.md`](INSTALL_GITHUB_SHARING.md) and [`docs/GITHUB_SHARED_BINDERS.md`](docs/GITHUB_SHARED_BINDERS.md).
