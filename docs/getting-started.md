# Getting started

Himon reads comics from two places: files on your device, and sources added by extensions, such as your own comic
server.

## Choose a storage folder

On the first launch, Himon asks for a folder. Create one just for Himon, for example `Himon`. It keeps downloads,
automatic backups and your local comics there. You can change it later in **Settings → Data and storage**.

## Add comics from your device

1. In the storage folder, open the `local` folder, or create it if it's missing.
2. Make a folder in it for each series and put its issues inside:

   ```
   Himon/local/
   └── Green Lantern Corps (2006)/
       ├── Green Lantern Corps 001.cbz
       └── Green Lantern Corps 002.cbz
   ```

3. In Himon, open **Browse → Local source**, then the series, and add it to your library.

CBZ, CBR, CB7, CBT and EPUB files work, as do ZIP, RAR, 7Z and TAR archives and plain folders of images. PDF files
don't. Titles, issue numbers and other details come from the `ComicInfo.xml` inside a file when it has one, so comics
tagged from Metron or ComicVine are recognized best.

Mihon's [local source guide](https://mihon.app/docs/guides/local-source/) covers custom covers and details, and applies
to Himon too.

## Add sources with extensions

Extensions let Himon read from other places, such as your own comic server. Mihon extensions work too.

1. Install an extension, either from its APK or from an extension store. Stores are added in
   **Settings → Browse → Extension stores**, and their extensions are listed in **Browse → Extensions**.
2. If the extension is shown as untrusted in **Browse → Extensions**, trust it.
3. If it needs setting up, like a server's address, open its settings from the same list.
4. Open the source in **Browse → Sources**, find a series and add it to your library.

Some server extensions also sync your reading progress. Each extension's own page explains what it supports.

An extension can run any code inside the app, so only add stores and trust extensions from people you trust.

Himon's developer makes some extensions for comic servers, which are kept separate from the app.

## Make it yours

- **Covers:** open the filter button on a series page, then **Display**, to switch between the cover grid and the list
  and to choose the covers per row. **Set as default** in its menu applies your choices to other series.
- **Reading direction:** pages go left to right. Change it for one series from the reader, or for all of them in
  **Settings → Reader**.
- **Backups:** turn on automatic backups in **Settings → Data and storage**.

Something not working? See [Help](help.md).
