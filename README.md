# Serato Impact — Optimized Digital Binder Marketplace

A Java Swing / IntelliJ GUI Designer project for card catalogs, seller collections, buyer accounts, and cash-on-pickup shopping.

## What's new

- **Seller View** includes three independently scrollable rows: **General Card Catalog** (seller-neutral), **My Binders** (owned and editable), and **Other Sellers' Binders** (public, in stock, and view-only). Sellers can add cards from other sellers to the cart and check out.
- Buyer / guest marketplace remains the original two rows: catalog and sellable seller binders.
- All edit, add and delete operations still require ownership and the Seller role; a seller cannot edit another seller's binder, including a public one.
- Original burgundy/pink styling, binder artwork, Image Proxy and Builder patterns remain intact.
- Binder cover artworks are decoded once and held in a small bounded cache, avoiding repeated disk reads during searches and refreshes.

## IntelliJ project structure

```text
src/
  main/
    java/          Java classes + paired IntelliJ .form files
    resources/
      images/      Artwork actually referenced by the application
  test/
    java/          RoleRegressionTest and SellerBrowsingRegressionTest
docs/             UML diagram
.idea/            Minimal project / UI Designer configuration
SeratoImpact.iml  Java, resources and test source roots
```

**Why all Java classes share one source directory:** The saved `marketplace.dat` file uses default-package Java serialization class names. Renaming those types to `model.*` or `ui.*` would make older saved files unreadable. The project is instead organized into conventional Java source, resources, tests and documentation folders without altering those serialized class names. GUI Designer `.form` files remain beside their bound `.java` classes.

Removed unused root files, old previews, duplicated JPEGs, two empty card-archive placeholders, the ~9 MB Tumblr GIF, and an unreferenced SVG. None of these are loaded by the app. All 17 referenced PNG/JPG image assets remain available. **The `.serato-impact` data directory is untouched.**

## Start in IntelliJ IDEA

1. Back up `%USERPROFILE%\.serato-impact\marketplace.dat` before upgrading.
2. Open this **folder** as an IntelliJ project.
3. Set **Project SDK to JDK 17 or newer**. Enable the Swing UI Designer plugin.
4. Settings → Editor → GUI Designer → Generate GUI into **Binary class files**.
5. Build → Rebuild Project and run `Main.java`.
6. Sign in as a Seller and select **SWITCH TO SELLER VIEW**. Confirm all three rows display and only owned binders show management controls. Search, add to cart and check out from other sellers as normal.

This is still a **local desktop** app using Java serialization (`%USERPROFILE%\.serato-impact\marketplace.dat`), not an online synchronized marketplace. The project ZIP does **not** contain `.git`; use the patch or copy your committed source into an existing Git checkout rather than replacing its `.git` folder.

## Model and form tests

Run locally with Java 17+ (replace `:` with `;` for the classpath on Windows):

```sh
javac -encoding UTF-8 -d build src/main/java/*.java src/test/java/*.java
java -ea -cp build:src/main/resources RoleRegressionTest
java -ea -cp build:src/main/resources SellerBrowsingRegressionTest
```

The Java source and headless model tests have been verified. IntelliJ's Windows GUI Designer binary form compilation must be verified on the development machine.
