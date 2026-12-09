# Serato-Impact
CSIT227 - Capstone

Team Members:
Kirshen Steph R. Montanes
Caitlin Alyssa V. Roden
Johanna James M. Paradero

About Serato Impact: 
It is a binder tool, used by collectors to put their binders digitally for their target customers to be able to browse and shop which cards they would want to purchase in a systematic and organized way. 

Class Diagram:
<img width="2177" height="2213" alt="SeratoImpact-ClassDiagram drawio" src="https://github.com/user-attachments/assets/fa344030-e348-486b-aaaa-76173e2ad2eb" />

## Role-based signup and Seller View (December 2026)

Choose **Buyer** or **Seller** from the **Register as** dropdown in the signup form.

- **Buyer**: browse the card catalog and public seller binders, add cards to cart, and check out; cannot create seller binders.
- **Seller**: access the same public marketplace on login, then select **SWITCH TO SELLER VIEW** to create/edit your own binders, manage inventory, and view orders.
- **Guest**: can browse the public marketplace. The Seller View entry opens authentication.

The Seller View entry is one-way by design: **there is no SWITCH TO BUYER VIEW control**. Use **MY ACCOUNT → LOG OUT** to return to the welcome screen; logging in again opens the marketplace. Existing accounts from older saved versions are treated as Seller accounts.

The role selector is a `JComboBox` bound in `AuthForm.form` and populated by `AccountRole.java`. The dashboard's `btnSellerView` is bound in `SeratoImpactLook.form`. The original purple/pink visual identity, artwork, card catalog, seller ownership rules, cart, checkout, Builder and Proxy are preserved.

**Before installing:** copy `%USERPROFILE%\\.serato-impact\\marketplace.dat` to a backup location. This project stores accounts and binders using Java serialization. Keep your existing `.git` directory intact: apply the source-only patch inside the existing Git repository rather than replacing the repository root.

**Build:** open the existing IntelliJ IDEA project, enable Swing UI Designer (Generate GUI into **Binary class files**), then **Build → Rebuild Project** and run `Main.java`. Java 17+ is required.

**Tests:** `RoleRegressionTest.java` in `SeratoImpact/tests` validates signup roles, login, binder permissions, account persistence, and legacy API defaults. Java source compilation and tests were run separately; native IntelliJ GUI Designer compilation on Windows has not been verified.
