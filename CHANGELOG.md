# Changelog

All notable changes to this project will be documented in this file.

The format is a modified version of [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).
- `Added` - for new features.
- `Changed ` - for changes in existing functionality.
- `Improved` - for enhancement or optimization in existing functionality.
- `Removed` - for now removed features.
- `Fixed` - for any bug fixes.
- `Other` - for technical stuff.

## [v0.5.0] - Unreleased
### Added
- Scan the QR code of YACReaderLibrary to add a server
- Long press an issue in Continue reading for the same actions as on the series page

### Changed
- Open sources on a page of their own, with the issues to continue, what was added last, and libraries with their folders
- Download guided reading separately, which makes the app about half the size

### Improved
- Follow the order of panels better in guided reading where they overlap, and find small ones with a caption
- Find the panels of earlier pages ahead as well when going back in guided reading
- Load the models of guided reading ahead, so the first page takes less time
- Show the whole page before and after its panels in guided reading, unless changed in the settings
- Make it easier to see that guided reading is finding panels
- Number the names of added local folders
- Search only the open library or folder of a server
- Long press series of a source to select them, then add them to the library, mark them as read or download their issues
- Replace the filters of sources with their display options, which now include the order of local series and how Continue reading looks
- Enlarge the icon of the source on library covers

### Fixed
- Fix the small text while typing in some fields, such as the address of a server
- Fix the progress bar missing in Continue reading for some comics
- Fix comics staying in Continue reading of YACReader after marking them as unread
- Fix issues of series outside the library showing up in its Continue reading
- Fix guided reading not showing that it's finding panels after jumping to another page
- Fix a single issue in Continue reading never showing as a cover

## [v0.4.0] - Unreleased
### Added
- Add YACReader servers in Browse, as many as you want, each with its own name and icon
- Add folders as sources of their own, for comics stored outside the storage folder
- Open a comic from a file manager to read it right away
- Show two pages side by side on wide screens
- Continue reading from a section at the top of the library

### Changed
- Redesign the library, the reader's controls and the settings
- Move to the GNU Affero General Public License v3.0
- Change the app's package to `com.allanabiud.himon`, which installs as a new app: move over with a backup

### Improved
- Find panels in guided reading with a better model, also those set into others, slanted or without borders, and show
  far fewer pages whole

### Removed
- Remove extensions, and with them the extension stores, source languages and DNS over HTTPS

## [v0.3.0] - Unreleased
### Added
- Read panel by panel with guided reading, by double tapping a panel once that's chosen in the reader's settings
- Show a page whole in guided reading when its panels are unclear, with a setting for how careful to be
- Move through the text in large panels with guided reading, if it would be too small to read

### Changed
- Always collapse a series' description at first
- Show 2 issues per row in the grid by default

### Fixed
- Fix a crash when leaving a comic while its pages are still read from an archive

## [v0.2.0] - Unreleased
### Added
- Show the characters and teams of a series, and search the library for them
- Rate issues, if the source supports it
- Let extensions look for new comics on their server
- Download issues as one file that continues after a pause, if the source supports it

### Changed
- Move the creators of a series to its opened description, and show its issue count and rating beside the cover
- Offer the same display modes and up to 10 items per row in the library, on series pages and when browsing sources
- Switch between what a source lists with tabs, and filter it and change how it's shown in one sheet, like in the library
- Redraw the app icon as an open book with a panel cut out
- Preview each theme with more of its colors
- Lay out the statistics with progress bars and larger totals

### Fixed
- Send the read issues of a migrated series to its new server
- Say when a series couldn't be migrated, and keep its downloads
- Load the reading progress from the server when opening a series
- Don't offer older versions as updates, or show an error if there is no release yet

## [v0.1.0] - Unreleased
The first version of Himon, based on Mihon v0.21.3 and the unreleased changes that followed it.

### Added
- Show issues with their own covers, in a list or a cover grid
- Add settings for the covers per row in the cover grid and for loading issue covers only on Wi-Fi
- Let extensions sync reading progress with their server and link to issue covers
- Include the store with Himon's own extensions
- Show the publisher, first year and every creator of a series by role, such as inkers and letterers
- Show how many issues of a series were published, if its source knows
- Show the release dates of issues, even if only the month or year is known
- Open manga from right to left, and web comics as a long strip, if the source says so
- Check the connection to a server in its extension's settings
- Read creators, formats, page counts, the number of issues and the reading direction from `ComicInfo.xml`

### Changed
- Rename the app to Himon, with its own icon
- Say "issue" and "series" instead of "chapter" and "manga"
- Show issues in a cover grid, sorted by issue number from the first, by default
- Read from left to right by default
- Update every series that isn't completed by default
- Show the icon of each series' source on its cover in the library, instead of only marking local ones, in one color if
  the extension has a themed icon
- List each source once, pinned ones first, instead of in sections
- Move History to the library toolbar and Updates to More
- Keep Data and storage and About only in Settings
- Move Notes on the series page from the menu to the row of buttons
- Search for each creator of a series on their own
- Hide the status of a series when its source doesn't give one
- Say which order the selected sort option gives, like "First to last"
- Use Himon's own extensions instead of Mihon's, with the ways to browse, filters and settings each of them has
- Name up to three writers and pencillers of a series, with everyone in a list
- Lay out the onboarding steps with their own headings, progress and a way back
- Show issue numbers as printed, like "½"
- Don't count annuals, specials and collections as missing or duplicate issues
- Mark read issues with a tick
- Show the source's icon on the series page

### Removed
- Remove the built-in trackers, which are left to extensions
- Remove Mihon's donation prompts
- Remove release predictions, with the upcoming calendar and the custom update frequency
- Remove support for Mihon extensions and for `details.json` files of local series

### Fixed
- Fix years in file names being taken as issue numbers

For the changes before v0.1.0, see [Mihon's changelog](https://github.com/mihonapp/mihon/blob/main/CHANGELOG.md).
