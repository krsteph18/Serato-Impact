# Serato Impact — Restore Screenshot Cart Layout (Form-First)

Use this patch with the preceding `SeratoImpact_CheckoutFormFix` release.

## Changes
- `CartForm.form`: screenshot-inspired dark plum shopping-cart modal, header/close button, five-column table header, quantity controls, left total / right seller note, bottom buttons.
- `CheckoutForm.form`: matching form-first dark design, guest fields or account identity, prominent order total before confirmation.
- `CartForm.java`, `CheckoutForm.java`: only wire close buttons, disable redundant native table header, and configure undecorated JDialog window. No Java colors, fonts, or custom panel layouts.
- Original guest-vs-account purchasing and stock validation remain unchanged.

## Install in IntelliJ
1. Back up your Git working tree and local saved data.
2. Copy the four files under `src/main/java/` into your existing `src/main/java/`.
3. Enable the Swing GUI Designer plugin. Under Settings > Editor > GUI Designer choose `Generate GUI into: Binary class files`.
4. Build > Rebuild Project, then run `Main.java`.
5. Test the cart at normal scale, test Cart > Checkout both signed-in and as guest.

The forms are editable. Backgrounds, fonts, spacing, text, and button-wrapper colors are in the `.form` files. The `.java` files contain event wiring/data processing and the two dialog/window behavior calls that IntelliJ `.form` cannot express.

If an old UI still appears after rebuild, remove stale compiled output from `out/` and rebuild; do not delete the `.form` files.
