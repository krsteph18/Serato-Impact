# Serato Impact — Form-first GUI refactor

## Purpose

This update is based on the `Serato-ImpactF(1).zip` project. It separates **static Swing UI presentation** (layout, rows/columns, colors, fonts, buttons, spacing and image areas) from **Java behavior** (authentication, validation, event listeners, card/image data, navigation and checkout).

**Do not overwrite your `.git` directory or personal `%USERPROFILE%\.serato-impact` data.** This update does not change the serialized model classes or the save-file format.

## Serato Impact color conventions

| UI use | Hex |
| --- | --- |
| Background / deepest burgundy | `#200D1B` |
| Plum panels and card areas | `#44142C` |
| Wine controls and surfaces | `#642444` |
| Primary pink / active buttons | `#E7B4CE` |
| Secondary pink text | `#D5ABC4` |
| Light text | `#E4E4EC` |
| Light input fields | `#F4DCE8` |
| Outline pink | `#A46B8A` |

The gallery/binder cover artwork and original shopping-cart/checkout forms are preserved. The compact Serato header logo is included as a form-referenced asset (`images/serato-logo-header.png`).

## Audited IntelliJ Form pairs

| Form and controller | Change |
| --- | --- |
| `AuthForm` | Welcome, login, and registration panels are `.form` grids; `.java` controls which is visible, validates passwords, and calls account actions. |
| `SeratoImpactLook` | Removed Java theme painter / dashboard reconstruction / binder-tile layout overrides; logo and panel arrangement are form-defined. Dynamic binder rows still refresh in Java. |
| `BinderCoverForm` | The cover, details, statistics and navigation are form-defined; Java selects the appropriate cover art and updates actual binder data. |
| `BinderPagesForm` | All 15 binder pockets, navigation and toolbar are form-defined; Java fills pockets and handles page/card selections. |
| `CardEditorForm` | Fields, section styling, scroll region and buttons are in `.form`; Java validates data and saves changes. |
| `BinderEditorForm` | Title, text fields, visibility and buttons are in `.form`; Java validates and returns user input. |
| `SellerEditorForm` | Profile fields, labels and buttons are in `.form`; Java handles edits. |
| `OrdersForm` | Removed programmatic panel reconstruction, colors, custom buttons and scroll styles; dynamic order details and actions remain Java. |
| `CardDetailsForm` | Removed duplicate Java styling for card image; icon and data binding remain Java. |
| `CartForm` and `CheckoutForm` | Already form-first; left intact to retain screenshot styling and guest/signed-in checkout. |
| Four `BinderTile*Form` types | Already form-first; retained. |
| `EmptyBinderStateForm` (new) | Reusable form-owned empty collection message instead of Java-created labels and styles. |

## Deliberate Java responsibilities

- Updating labels, showing/hiding authenticated controls, adjusting cart quantities and order status are **application behavior**.
- Loading card/binder artwork at the required resolution is **dynamic content rendering**; icon dimensions are taken from form-defined component sizes when possible.
- Adding seller-created binder tiles to the pre-defined FlowLayout row remains necessary; the row's layout and visual properties are in `SeratoImpactLook.form`.
- Creating and dismissing modal `JDialog` windows, suppressing the duplicate native cart table header, scroll increments, and resizing full-resolution image previews are runtime/window behavior that IntelliJ `.form` cannot faithfully encode as editable properties.

The original custom scene wallpaper, custom-painted page cards and transitions built directly in Java were replaced with form-owned, editable static UI. The pages retain their card data, navigation and purchase functionality, but **some animations and page decoration will look different**.

## Install

1. Back up your Git working tree and `%USERPROFILE%\.serato-impact\marketplace.dat`.
2. Extract `SeratoImpact_FormFirst_Patch.zip`.
3. Copy the `src/main/java`, `src/main/resources/images` and optional `docs` contents over the matching paths in your **existing** project. Do not delete files that are not in the patch.
4. In IntelliJ: enable Swing UI Designer, and set **Generate GUI into: Binary class files**.
5. **Build → Rebuild Project**. Run `Main.java` and test welcome/login/signup, binder cover/page navigation, card editing, cart/checkout, and seller orders.
6. If you use Git, run `git status`, then stage only the updated `src` and `docs` files, commit, and push.

## Verification in this environment

- Compiled all Java classes/tests targeting Java 17.
- Six existing model regression suites passed **135 assertions total**.
- All **16** IntelliJ form XML documents parsed and passed a structural/binding audit.
- **178** GUI-bound fields matched their corresponding Java field types via reflection.
- Model classes and data persistence implementation remain unchanged.

**Limitation:** IntelliJ's native Swing GUI Designer compiler was not available in the validation environment. The forms must still be opened and tested in IntelliJ on Windows; Java compilation and XML validation are not a substitute for native form compilation.
