# Serato Impact

**Digital Card Binder Marketplace**

Serato Impact is a Java desktop application that combines a digital trading-card collection binder with a marketplace for browsing and purchasing cards offered by different sellers.

## Contributors

- **MONTANES, KIRSHEN STEPHEN**
- **PARADERO, JOHANNA JAMES**
- **RODEN, CAITLIN ALYSSA**

## Project Description

**Serato Impact** is designed to make trading-card collections easier to organize, display, and explore. Instead of searching through physical binders at card shows or asking sellers to check every card individually, users can browse digital binders and inspect cards in one application.

The system separates a **general card catalog**, which organizes reference cards by category without attributing them to a seller, from **seller-owned binders**, which contain the cards that an individual seller chooses to display or offer for sale. Users can register as buyers or sellers, and sellers can manage their collections while continuing to browse other sellers' public binders. Buyers can add eligible listings to a shopping cart and proceed through checkout. Guest checkout requires buyer contact details, whereas signed-in accounts can use their saved profile information.

The project focuses on **collection management and marketplace functionality**, not on simulating the Genshin Impact trading-card game's combat mechanics.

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
    class CartItem
    class Order {
        -String sellerId
        -String buyerName
        -List~OrderItem~ items
    }
    class OrderItem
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


## Project Scope

Serato Impact is a **desktop marketplace prototype**. Its principal objectives are to organize card collections, make seller binders easier to browse, and demonstrate Java object-oriented design and desktop application development. It is not an official Genshin Impact product, and its local checkout should not be mistaken for a production payment-processing or real-time multi-user service.
