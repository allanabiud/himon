# Himon

A comic reader based on Mihon (itself a fork of Tachiyomi). It's made for comics first and works with manga too. It's a
standalone app that doesn't follow Mihon's changes.

## Direction

- No native trackers, including Komga, Kavita and Suwayomi. Server integrations, reading progress sync included,
  belong in extensions.
- Extensions use the `extension-api` module and nothing else from the app. Only add to it, and raise
  `ExtensionApi.VERSION` when you do: extensions built for an older version have to keep working. Publish it to the
  `himon-extensions` repo with `./gradlew :extension-api:publishReleasePublicationToExtensionsRepository`.
- Extensions of Mihon and other apps aren't supported.
- Both the code and user-visible English text say "series" and "issue", whether it's a comic or a manga. `Manga` and
  `Chapter` only stay where something outside Himon uses them, such as `ComicInfo.xml` files.
- Older Himon and Mihon backups must stay restorable: never reuse or renumber a protobuf field.
- Until the first public release, change the database's `.sq` files directly, without migrations. After it, migrations
  are append-only.

## Code

- Android app in Kotlin and Jetpack Compose, split into Gradle modules (`app`, `domain`, `data`,
  `presentation-core`, `extension-api`, ...).
- Comment only a non-obvious why: a constraint, a workaround or a decision the code can't show, as short as it can
  be. Short KDoc is fine on any declaration whose purpose its name doesn't make clear. No comments that restate the
  code, no section banners, no TODOs without an issue.
- No speculative abstractions, settings or "just in case" error handling.
- Every file holding substantial code copied from elsewhere names its source, copyright holders and licence in
  its header, wherever the code lands: `// From <repo url>` for a verbatim copy or `// Adapted from <repo url>` for
  code that was modified, split or taken partially, followed by `// Copyright <holders>, <licence>`. A source file
  that already has such a header keeps it. Licence texts reach users through the app's licences screen, not the
  repo.

## Scope

- Stay on the task and match the surrounding code. Report unrelated issues instead of fixing them.
- Don't touch `gradle/` unless asked.

## Verification

The build needs JDK 21 or newer; point `JAVA_HOME` at one if the default is older.

Run `./gradlew check` before committing and fix what fails; never skip or disable a check. If you can't run it,
stop and tell the user.

### Memory

Builds can use all the memory on a small machine and freeze it, which has happened on this project's 8 GB laptop.
On Linux, run Gradle under a hard cap, so the build is killed instead of the system:

```bash
systemd-run --user --scope -q -p MemoryMax=5G -p MemorySwapMax=1G nice -n 15 ./gradlew check
```

- Check `free -m` first, and run one heavy task at a time.
- The cap only covers a daemon started inside it, so make sure `pgrep -af GradleDaemon` finds none from an
  earlier uncapped build.
- The daemons exit after a minute idle. Confirm it with `pgrep -af GradleDaemon`, and `kill` the one your build
  started if it stays.
- Don't raise the heap or worker limits in `gradle.properties` to fix a slow build.

## Commits

- One concern per commit; each compiles on its own.
- Imperative title in the style of the history, e.g. `Restore the window size on launch`. Body only for context
  the title can't carry.
- Never add attribution for agents or tools: the user is the only author, with no `Co-authored-by` or similar trailers.
  This goes for pull requests too.

## Pull requests

When asked to open a PR, end its description with a collapsed summary of the prompt: what the user asked for and
the decisions they made along the way.

```markdown
<details>
<summary>Prompt summary</summary>

...
</details>
```
