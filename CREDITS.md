# Credits and licences

Middle-earth Walking is free software under the [GNU General Public License, version 3](LICENSE). It comes with no warranty.

## Map

The map is by [Jean Tinland](https://www.jeantinland.com), from [Middle-earth interactive map](https://github.com/Jean-Tinland/middle-earth), under GPL-3.0. In December 2026 it was cropped, made smaller and cut into tiles for this app by `tools/map-tiles.py`. The compass rose and paper texture in the original project come from Freepik under other terms, so they are not used here.

## Libraries

These are downloaded by the build and are not part of this repository.

| Library | Licence | Where it is used |
| --- | --- | --- |
| AndroidX: Activity, Compose, DataStore, Health Connect, Lifecycle, WorkManager | Apache 2.0 | In the app |
| Kotlin standard library and coroutines | Apache 2.0 | In the app |
| Guava, Okio, Error Prone, JSpecify and JetBrains annotations | Apache 2.0 | In the app, through AndroidX |
| Protocol Buffers | BSD 3-Clause | In the app, through DataStore and Health Connect |
| Checker Framework annotations | MIT | In the app, through Guava |
| JUnit 4 | EPL 1.0 | Tests only |
| org.json | Public domain | Tests only |

The Gradle wrapper (`gradlew`, `gradlew.bat` and `gradle/wrapper`) is under Apache 2.0.

## Icons

The app icon and tab icons were made for this app and are under the same licence as the code.

## Sources of facts

Distances, dates and stops draw on the pages linked in the [README](README.md). The descriptions are in our own words.

## Tolkien

This is an unofficial, non-commercial fan project. It is not connected to or endorsed by the Tolkien Estate, Middle-earth Enterprises or any publisher. The licence covers this project's own code and artwork, and gives no rights to Tolkien's names, characters or stories.
