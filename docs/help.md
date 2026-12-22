# Help

New to Himon? Start with [Getting started](getting-started.md).

## New issues don't show up

- Refresh the series by pulling down on its page. That always checks for new issues.
- For library updates, open **Settings → Library → Smart update**. Each option there makes updates skip some series.
- Issues on a server appear only after the server itself has added them, so update its library first.

## Issues are missing or in the wrong order

Himon takes issue numbers from the file's `ComicInfo.xml` or the server's metadata, and otherwise guesses from the
name. Tag the comic from Metron or ComicVine, then refresh the series.

"Missing issues" only means there is a gap between the numbers Himon found. It doesn't know what was published.

## A server can't be reached

1. Check that the server is running.
2. Open its address in your phone's browser. If it doesn't load there either, the problem is the network or the
   computer's firewall.
3. If the server is at home, make sure the phone is on the same network, and not on a guest Wi-Fi.
4. Compare the address with the one in the extension's settings. A computer's address can change after a restart,
   unless your router reserves it.

## Reading progress isn't synced

Syncing with a server needs an extension that supports it.

- Refresh the series to get progress from the server.
- Progress made offline is sent when the server can be reached again.
- Marking an issue as unread elsewhere doesn't change it in Himon. Mark it as unread in Himon instead.

## An extension doesn't load

It has to be trusted in **Browse → Extensions**. If it still doesn't load, install its latest version.

## More guides

Himon is based on Mihon, and these guides from Mihon's site still apply:

- [Storage](https://mihon.app/docs/faq/storage)
- [Local source](https://mihon.app/docs/guides/local-source/)
- [Cloudflare problems](https://mihon.app/docs/guides/troubleshooting/#cloudflare)
- [Moving series to another source](https://mihon.app/docs/guides/source-migration)

Menus can differ, as Himon has changed since.

## Report a problem

Search the [existing issues](https://github.com/allanabiud/himon/issues) first, then open a new one with your Himon
version, your Android version and the steps that lead to the problem. **Settings → Advanced → Share crash logs** saves
a log you can attach. Look through it before sharing, as it can contain server addresses and comic names.

Please don't report problems with Himon to Mihon.
