# Modification summary

**Seller browsing**
- `SeratoImpactLook.form`: added Other Sellers heading, horizontal scrollpane and tile panel.
- `SeratoImpactLook.java`: always displays reference catalog; displays own and other seller collections in separate rows for Seller View; keeps shopping cart visible and responsive rows working.
- `Marketplace.java`: added `otherSellerBinders(User)` filtering from public in-stock binders, excluding the current seller.
- `Main.java`: enforces ownership-based editing on each open binder. Other sellers' binders are browseable/purchasable, never editable.

**Optimization / housekeeping**
- `BinderTileBehavior.java`: added an 8-entry decoded-image cache and resource-path fallback.
- Kept serialized model class names and UID values unchanged to retain old `marketplace.dat` compatibility.
- Organized Java, resources, tests, documents, and IntelliJ project configuration.
- Removed extraneous assets not referenced at runtime; kept all referenced artwork.
