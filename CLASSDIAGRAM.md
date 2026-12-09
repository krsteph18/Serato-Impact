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
