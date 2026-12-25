<div align="center">

<img src="./.github/assets/logo.png" alt="Himon logo" title="Himon logo" width="80"/>

# Himon

### Comic reader for Android
Read comics on your device and from your own server. Based on [Mihon](https://github.com/mihonapp/mihon).

[![License: AGPL-3.0](https://img.shields.io/github/license/allanabiud/himon?labelColor=27303D&color=0877d2)](/LICENSE)

*Requires Android 8.0 or higher.*

## Features

<div align="left">

* Issues shown with their own covers, in a list or a cover grid.
* Local reading of content.
* Reading from your own YACReader server, with your progress kept in sync.
* A configurable reader with multiple viewers, reading directions and other settings.
* Publishers, creators, release dates and missing issues, from `ComicInfo.xml` files or your server.
* Restores Himon and Mihon backups.
* Categories to organize your library.
* Light and dark themes.
* Schedule updating your library for new issues.
* Create backups locally to read offline or to your desired cloud service.

There are no built-in trackers and no extensions. Comic servers are built in: YACReader for now, with Komga and Kavita
planned.

See [Getting started](https://github.com/allanabiud/himon/wiki/Getting-started) and [Help](https://github.com/allanabiud/himon/wiki/Help).

</div>

## Contributing

[Code of conduct](./CODE_OF_CONDUCT.md) · [Contributing guide](./CONTRIBUTING.md)

Pull requests are welcome. For major changes, please open an issue first to discuss what you would like to change.

Please report problems with Himon [here](https://github.com/allanabiud/himon/issues), not to Mihon.

### Credits

Himon is built on the work of the [Mihon](https://github.com/mihonapp/mihon/graphs/contributors) and Tachiyomi
contributors. It is not affiliated with or endorsed by the Mihon project.

Guided reading downloads its models from [himon-models](https://github.com/allanabiud/himon-models). It finds panels
with two of them: [Manga Panel Detector](https://huggingface.co/forkger/manga-panel-rfdetr)
by forkger, trained on [Manga109-s](http://www.manga109.org/) and based on
[RF-DETR](https://github.com/roboflow/rf-detr) (Apache-2.0), with its weights reduced to 8 bits, and
[comic-panel-bubble-detection-yolo13n](https://huggingface.co/Gunnm92/comic-panel-bubble-detection-yolo13n) by Gunnm92,
based on [YOLOv13](https://github.com/iMoonLab/yolov13) (AGPL-3.0). It finds text with
[PaddleOCR](https://github.com/PaddlePaddle/PaddleOCR)'s PP-OCRv3 (Apache-2.0).

### Disclaimer

The developer(s) of this application does not have any affiliation with the content providers available, and this application hosts zero content.

### License

Copyright © 2026 allanabiud

Himon is licensed under the [GNU Affero General Public License v3.0](./LICENSE).

It's a modified version of [Mihon](https://github.com/mihonapp/mihon), which is licensed under the
[Apache License 2.0](./LICENSE-Apache-2.0). The Git history shows which files were changed. Mihon's notices:

<pre>
Copyright © 2015 Javier Tomás
Copyright © 2024 Mihon Open Source Project
</pre>

</div>
