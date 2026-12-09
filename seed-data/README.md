# Shared Serato Impact demo card binders

This folder is empty until a developer exports their PUBLIC collection from the application.

In Serato Impact, sign in as a Seller, open **MY ACCOUNT**, select **EXPORT PUBLIC BINDERS FOR GITHUB**, and confirm. The app will create `manifest.properties` and `images/` here.

Commit these files to GitHub. Other developers will automatically import the demo binders on the next launch after `git pull`. The importer does not overwrite their own local accounts, passwords, private binders or orders. Only publicly displayed sellers' names and public card data belong here. **Review the exported data before publishing.**

GitHub shares snapshots, not live order or inventory synchronization. Do not place `marketplace.dat`, account/password data or private images in this directory.
