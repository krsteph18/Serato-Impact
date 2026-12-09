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

## Key Features

- **Account registration and login:** Account roles distinguish buyers and sellers.
- **Seller capabilities:** Sellers can create and maintain their own card binders and inventory.
- **Browsable collections:** The seller-neutral card catalog is separate from public seller binders.
- **Card inventory and listings:** Inventory items connect cards to quantities and sale listings, including prices.
- **Shopping cart and checkout:** Buyers can collect items in a cart and submit orders; the checkout service works with marketplace stock and seller details.
- **Persistent local data:** The marketplace repository saves and reloads application data between sessions.
- **Desktop interface:** Built with Java Swing and IntelliJ GUI Designer `.form` layouts.

## Technology and Architecture

| Technology or concept | Purpose |
| --- | --- |
| Java | Application logic, models, and services |
| Java Swing | Desktop user interface |
| IntelliJ GUI Designer (`.form`) | Editable UI layouts and component styling |
| Java serialization | Local persistence through `MarketplaceRepository` |
| UML | Documentation of class responsibilities and relationships |

### Main Components

| Area | Classes | Responsibility |
| --- | --- | --- |
| Accounts | `Account`, `AccountRole`, `User`, `AuthenticationService` | Roles, profiles, registration, and login |
| Marketplace | `Marketplace`, `Binder`, `Card`, `InventoryItem`, `Listing` | Catalogs, seller binders, stock, and offers |
| Purchasing | `Cart`, `CartItem`, `CheckoutService`, `Order`, `OrderItem` | Shopping cart and order processing |
| Persistence | `MarketplaceRepository` | Saving and loading marketplace data |
| Interface | `Main`, `AuthForm`, `SeratoImpactLook` | Application startup, authentication UI, and marketplace dashboard |

## UML Class Diagram

The diagram below represents the core classes and relationships described for the project. It is a **core-domain overview**, not an exhaustive list of every Swing form or helper class.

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

## Running the Application

1. Open the Serato Impact project in **IntelliJ IDEA**.
2. Configure a suitable Java SDK (the project has been developed with **Java 17** compatibility).
3. Ensure the **Swing UI Designer** is enabled and `.form` files are compiled with the project.
4. Build or rebuild the project.
5. Run the `main()` method in `Main.java`.

> Open the repository's existing IntelliJ project configuration rather than compiling UI-bound Java files in isolation; the generated form bindings are required for the interface.

## Local Data and GitHub

The application stores its working marketplace data locally using `MarketplaceRepository`. On Windows, the local application-data directory is commonly:

```text
%USERPROFILE%\.serato-impact\
```

Local files may include serialized marketplace state and uploaded card images. **Cloning the GitHub repository does not automatically synchronize live accounts, purchases, or seller inventory across devices.** Only intentionally committed project assets and sanitized shared demo data should be distributed through GitHub. Do not commit actual user credentials, private account data, or live order records.

## Project Scope

Serato Impact is a **desktop marketplace prototype**. Its principal objectives are to organize card collections, make seller binders easier to browse, and demonstrate Java object-oriented design and desktop application development. It is not an official Genshin Impact product, and its local checkout should not be mistaken for a production payment-processing or real-time multi-user service.
