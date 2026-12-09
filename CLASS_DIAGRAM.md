# Serato Impact — role-based binder marketplace (December 2026)

```mermaid
classDiagram
    direction TB
    class AccountRole {
        <<enumeration>>
        BUYER
        SELLER
    }
    class Account {
        -String ownerId
        -String email
        -byte[] salt
        -byte[] passwordHash
        -AccountRole role
        +verify(char[] password) boolean
        +getRole() AccountRole
    }
    class User {
        -String userId
        -String displayName
        -String contact
        +update(String name, String contact) void
    }
    class AuthenticationService {
        +signUp(name, contact, email, password, confirmation, role) User
        +logIn(email, password) User
    }
    class Marketplace {
        -List~User~ sellers
        -List~User~ buyers
        -List~Account~ accounts
        -List~Binder~ binders
        -List~Order~ orders
        +registerAccount(name, contact, email, password, role) User
        +findUserById(String id) User
        +roleForUser(User user) AccountRole
        +addBinder(User seller, ...) Binder
        +availableSellerBinders() List~Binder~
    }
    class Binder {
        -String binderId
        -String ownerId
        -List~InventoryItem~ items
        +addCard(InventoryItem item) void
    }
    class InventoryItem {
        -Card card
        -int quantity
        -Listing listing
    }
    class Card {
        -String name
        -String category
        -String rarity
    }
    class Listing {
        -BigDecimal price
        -boolean forSale
    }
    class Cart {
        -List~CartItem~ items
    }
    class Order {
        -String sellerId
        -String buyerName
        -List~OrderItem~ items
    }
    class CheckoutService {
        +checkout(Marketplace, Cart, String, String) List~Order~
    }
    class AuthForm {
        -JComboBox~AccountRole~ cmbSignupRole
        +LoginAction
        +SignupAction
    }
    class SeratoImpactLook {
        -JButton btnSellerView
        +show(User, boolean, AccountRole) void
    }
    class Main {
        -User currentUser
        -boolean sellerMode
        +enterSellerView() void
    }
    class MarketplaceRepository {
        +load() Marketplace
        +save(Marketplace) void
    }

    Account --> AccountRole : persists role
    Account --> User : ownerId
    Marketplace "1" o-- "0..*" Account : authenticates
    Marketplace "1" o-- "0..*" User : buyers / sellers
    Marketplace "1" o-- "0..*" Binder : inventories
    User "1" --> "0..*" Binder : sellers only
    Binder "1" *-- "0..*" InventoryItem
    InventoryItem --> Card
    InventoryItem --> Listing
    Cart "1" *-- "0..*" CartItem
    Order "1" *-- "1..*" OrderItem
    CheckoutService ..> Cart
    CheckoutService ..> Marketplace
    CheckoutService ..> Order
    AuthenticationService ..> Marketplace
    AuthForm ..> AccountRole : signup selection
    Main ..> AuthenticationService
    Main ..> SeratoImpactLook
    Main ..> AuthForm
    MarketplaceRepository ..> Marketplace : serialize
```

## Access and navigation rules

- **Buyer registration** creates a buyer profile and a login account, **not** seller inventory.
- **Seller registration** creates a seller profile and a login account. Only authenticated sellers can create or manage seller-owned binders.
- Both roles initially open the public catalog and seller marketplace after registration/login.
- Authenticated sellers can select **SWITCH TO SELLER VIEW**. This one-way entry is not offered to buyer accounts. Guests can use it to open the login screen.
- There is no **SWITCH TO BUYER VIEW** button/action; to return to the public marketplace from Seller View, sign out and log back in.
- The historical `Account` records without a serialized role are treated as `SELLER`, preserving older data.
- Shopping cart, cash-on-pickup checkout, Builder and Proxy implementations remain part of the application.
