# Copy-and-paste GitHub shared binder update

## Install into your EXISTING IntelliJ + Git project

1. Make a backup of your project and `%USERPROFILE%\.serato-impact\marketplace.dat` and the accompanying `images/` directory.
2. Download **SeratoImpact_GitHubSharing_Patch.zip**, extract it, and copy the `src`, `docs` and `seed-data` folders into the existing **SeratoImpact** IntelliJ project root. Choose **Merge/Replace** for matching `.java` files; keep your existing `.git` folder intact. The patch also includes `.gitignore` and this guide. Do not overwrite a customized `.gitignore` without checking its existing rules.
3. In IntelliJ, ensure JDK 17+ and Swing UI Designer are available. Click **Build > Rebuild Project**, then run `Main.java`.
4. Sign in as a **Seller** (a Buyer can use **Become a Seller**). Create a **public** binder and add cards or artwork as before.
5. Click **MY ACCOUNT > EXPORT PUBLIC BINDERS FOR GITHUB** and confirm. This creates `seed-data/manifest.properties` plus portable `seed-data/images/` in the IntelliJ project root.
6. **Review the contents**, especially public seller display names, binder descriptions and any image metadata, before making a public commit.
7. In the IntelliJ terminal, from your project's root run:

   ```powershell
   git status
   git add src/main/java/ src/test/java/ seed-data/ docs/ .gitignore INSTALL_GITHUB_SHARING.md
   git commit -m "Add shareable public binder demo data and portable card images"
   git push
   ```

8. On a teammate's computer: `git pull`, Rebuild Project, and run `Main.java`. Public demo binders and artwork will be imported automatically. Existing personal accounts, images and saved orders are not shared.

See `docs/GITHUB_SHARED_BINDERS.md` for technical details and limitations. GitHub is not a live database; there is no real-time sharing of accounts, orders, or stock.

**Important:** The ZIP contains the *implementation*, not your actual saved binders (which still live on your computer). You must use the Export option once to produce shareable `seed-data` from your own collection.
