# Sharing demo binders and card images through GitHub

## What's included

`seed-data/manifest.properties` and `seed-data/images/` carry a public-only, portable snapshot of sellers' public nonempty binders (seller display name, binder title and description, card metadata, condition, quantity, selling status and price, and artwork). Previously imported GitHub-demo binders are retained when another developer exports their work. The general catalog on each installation indexes imported public cards into Character, Equipment, Event, Support, and Other.

The export **never reads** the application's `Account` objects, authentication credentials, private binders, buyer profiles, seller contact fields or orders. However, free-text **public** binder titles, seller display names, descriptions and card images can contain identifying information. Review them before pushing to a public repository. Image metadata, if present, is not stripped.

## Steps on the exporting developer's Windows computer

1. Back up `%USERPROFILE%\.serato-impact\marketplace.dat` and its `images` folder.
2. Open the project in IntelliJ, Build > Rebuild Project, and run `Main`.
3. Create or update a seller's **PUBLIC** binder and add card artwork using the Card Editor.
4. Open **MY ACCOUNT > EXPORT PUBLIC BINDERS FOR GITHUB** and confirm.
5. Under the **project root**, inspect `seed-data/manifest.properties` and `seed-data/images` to confirm that you're comfortable sharing everything there.
6. Open IntelliJ Terminal from the project directory and run:

   ```powershell
   git status
   git add src/main/java/ src/test/java/ seed-data/ .gitignore docs/GITHUB_SHARED_BINDERS.md
   git commit -m "Share public demo binders and portable card images"
   git push
   ```

   If your Git repo's root is a parent directory (e.g. `Serato-Impact` rather than `SeratoImpact`), these commands still work when run from the inner IntelliJ project directory because Git accepts paths relative to the current working directory.

## Steps for another developer

1. `git pull` in their existing clone (or clone the repo), and open the `SeratoImpact` IntelliJ module.
2. Build > Rebuild Project, run `Main`, then browse **Public Seller Binders**. The application detects `seed-data/manifest.properties` and imports that public snapshot automatically.
3. Their original local user accounts and private binders stay in `%USERPROFILE%\.serato-impact\marketplace.dat`. The imported demo seller names appear in the marketplace, but those imported profiles **do not come with login credentials** and are view-only for other users.
4. The next updated seed manifest received by `git pull` refreshes imported binders on the next launch, without creating duplicate copies. Personal binders are not overwritten.

## Important limitations

- **You must export before pushing.** Merely clicking Save in Serato Impact updates local `marketplace.dat`, not the Git repository. The app deliberately doesn't auto-commit private data.
- **This is a shared demo snapshot, not a multi-user backend.** GitHub has no shared stock lock, no live order sync, and no shared authentication. Real checkout quantities and orders are still local to each developer.
- An imported seller's public binder is **not editable** through a different developer's login. Local order-related stock changes on imported demo binders can be reset by a subsequent Git demo refresh. Use a real backend for production inventory/checkout.
- If two developers export independently before pulling, Git may report a conflict in `manifest.properties`; resolve it before pushing. Coordinate who exports the shared snapshot.
- Exported card images use `seed:images/<SHA-256>.png/.jpg` references, not the original absolute Windows file paths. Old locally saved images continue to work.
- The `SharedBinderData` importer adds optional provenance fields to `User` and `Binder` while retaining their `serialVersionUID = 1L` for compatibility with existing local saves.
- If IntelliJ launches using an unusual working directory, set VM options to `-Dserato.projectRoot=C:\\path\\to\\SeratoImpact`.

## Files changed

- `SharedBinderData.java` — public export, portable image-copying, import/merge, version tracking.
- `MarketplaceRepository.java` — one-time pre-import backup of the local save.
- `CardImage.java`, `RealImage.java` — resolve both existing local image paths and Git seed references.
- `Binder.java`, `User.java` — keep a stable identity for imported demo objects.
- `Main.java` — automatic demo import and an explicit **MY ACCOUNT > EXPORT PUBLIC BINDERS FOR GITHUB** action.
- `SharedBinderDataRegressionTest.java` — export privacy, imported artwork, duplicate prevention, pull updates and two-developer merge coverage.
- `.gitignore` — avoid accidentally staging personal marketplace files.

All existing IntelliJ `.form` layouts remain unchanged.
