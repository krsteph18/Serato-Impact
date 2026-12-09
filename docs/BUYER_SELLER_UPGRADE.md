# Buyer to seller upgrade

This update changes the existing dashboard button rather than adding another widget.

| State | Button | Action |
|---|---|---|
| Guest browsing | SWITCH TO SELLER VIEW | Opens Login |
| Signed-in Buyer | BECOME A SELLER | Confirmation, promote same account, persist, open Seller View |
| Signed-in Seller, marketplace | SWITCH TO SELLER VIEW | Open seller management |
| Signed-in Seller, Seller View | BROWSE MARKETPLACE | Return to public marketplace without logout |

- `Account.java` keeps its `serialVersionUID = 1L` and now allows the role to be promoted.
- `Marketplace.java` moves the same `User` instance from buyers to sellers; IDs and existing data stay intact.
- `AuthenticationService.java` provides the `becomeSeller()` action.
- `Main.java` confirms the upgrade, persists it, handles failed saves, and changes view.
- `SeratoImpactLook.java` sets the label and displays the existing `btnSellerView` button.
- `SeratoImpactLook.form` already defines the button and remains unchanged.

Existing buyer and seller saved accounts can be loaded without migrating class names or rewriting data files. Account upgrades do not enable online synchronization; state remains local to `.serato-impact/marketplace.dat`.
