# Middle-earth Walking

An Android app that turns your daily steps into a walk across Middle-earth, in the footsteps of the Fellowship.

It shows how far along the route you are, the last place you reached and how far it is to the next one. Frodo and Sam's 1,780 miles from Bag End to Mount Doom is the default route. You can switch to Aragorn, Legolas and Gimli, Pippin, Merry or Boromir. Gandalf is missing because no full set of distances for him turned up.

## The Fellowship, day by day

The app also shows where each member was after the same number of days, and how many miles ahead or behind you they are. On day 30 of your walk you see them 30 days after Frodo left Bag End. If your route starts later, at Bree or Rivendell, the count starts on the day that route's walkers left.

Dates come from the Tale of Years, as listed on Tolkien Gateway for [3018](https://tolkiengateway.net/wiki/Third_Age_3018) and [3019](https://tolkiengateway.net/wiki/Third_Age_3019). Each evening they are where the book has them stop for the night, by the same walk logs as the stops below, and they cover the ground between in daylight, as your phone's clock goes from sunrise to sunset for that date in the story. That is about 6 to 6 in September and 8 to 4 in late December. Where the logs and the Tale of Years leave a day out, mostly on Aragorn's and Merry's rides, the app assumes a steady pace. Gaps are measured in miles from Bag End along each member's own road.

## Day by day

Tap **See each day** on the Journey tab for a record of each day since you set out: your steps, how far they took you and where you got to. It is read from Health Connect each time, with your stride as it is now. Miles you entered by hand or restored from a backup are on one line at the end, because the app can't tell which days they belong to.

## Stops

Between the main places are smaller stops, never more than 25 miles apart, each with a line about what happens there. The Journey tab shows the next one and opens the stretch you are walking. Tap any main place to open or close the stops beyond it.

Most stops follow the walk logs at [Visible Procrastinations](https://visibleprocrastinations.wordpress.com/2018/01/25/the-walk-to-rivendell-bag-end-to-rivendell-458-miles/). No log was found for the Paths of the Dead, Merry's ride with the Rohirrim or the march to the Black Gate, so distances there are set by eye, in the book's order.

## Map

The Map tab shows your road, how far along it you are, and where the Fellowship is on the same day. Drag to move and pinch to zoom. The map is [Jean Tinland's Middle-earth map](https://github.com/Jean-Tinland/middle-earth), used under the GPL-3.0. `tools/map-tiles.py` crops it, makes it smaller and cuts it into the tiles in `app/src/main/assets/map`. The crop leaves out the compass rose, and the paper texture isn't used, because both are adapted from Freepik art with its own terms. Most places are where Jean's list of places puts them, and the rest are set by eye. When it is crowded, names that would hide the road or another name are left out until you zoom in.

The rest of the cast is there too: Gandalf, the Black Riders (black diamonds), friends such as Théoden, Éowyn and Faramir, and enemies such as Gollum and Saruman (red diamonds). Below the map is what Gandalf and the Riders are doing that day. Tap **Show everyone** for the others, and tap a name to find them. Radagast is left out, because the book doesn't say where he went.

The Journey tab also says how far you are from Gandalf and the Riders, in a straight line. The Riders' dated sightings come from Tolkien Gateway. The book doesn't say where they were between the Ford of Bruinen and late February, so the app marks that stretch as a guess. It does the same for other gaps, such as Gandalf's way from Lothlórien to Fangorn.

## Story

The Story tab follows the tale day by day: what just passed, what happens today, what is coming up, and the latest news from each region. It runs on the same day count as the Fellowship comparison.

## Steps

Steps come from [Health Connect](https://developer.android.com/health-and-fitness/health-connect/features/steps). The app reads them when you open it.

- **Android 14 and later:** the phone counts steps for Health Connect itself, once its system updates are recent enough.
- **Android 9 to 13:** install Health Connect and a fitness app that writes steps to it.

The journey starts on the day you allow step access. Switching route keeps your steps. Steps are the only health data the app asks for.

### Your stride

The app starts with 2,250 steps a mile. In the Settings tab you can enter your height, in feet and inches or in centimetres, and the app works the stride out from it. It takes a walking step as 0.414 of your height, which is a common rule of thumb. Your own step may differ, so you can also set the stride by hand. A new stride applies to steps already counted as well, but not to miles you entered or restored. Your height stays on the phone, and isn't in backups.

### Miles, kilometres or leagues

Distances are in miles unless you choose kilometres or leagues in the Settings tab. A league is taken as three miles, so leagues are shown with the miles left over, such as 23 leagues and 2 miles. The widget and notifications follow the same choice.

### Stop notifications

Turn on **Tell me when I reach a stop** in the Settings tab to hear about new stops while the app is closed. It is off to start with, because it needs two more permissions: to send notifications, and to read steps in the background. The app then checks your steps about every half hour. Android may hold checks back to save battery, so a notification can come later than that.

### No steps?

If Health Connect has no steps for the last day, the Journey tab shows a card with what to check. One cause is easy to miss. In a second user profile, some phones count steps only if an app in the Owner profile may read them too. This was seen on GrapheneOS. Install the app in Owner as well, allow step access there, and keep that copy installed.

## Widget

The home screen widget shows today's miles, the last stop you reached and how far it is to the next one. It updates each time you open the app. To have it update about every half hour as well, add the widget, open the Settings tab and tap **Allow** under **Keep the widget up to date**.

## Backup

**Save a backup**, in the Settings tab, writes your route, miles, start date and stride to a file. **Restore a backup** puts them back after a reset or on a new phone. Steps the phone has counted since the backup was saved are added on top. Fellowships aren't included.

**Start again from the beginning**, also in Settings, asks you to type ACCEPT first.

## Fellowships

The Fellowship tab lets friends walk together. One person starts a fellowship and sends its code, and the others join with it. Everyone sees each member's place on the road, and how many miles ahead or behind they are, on the Fellowship and Journey tabs. That goes by how far each of you has walked, so a road that starts at Bree or Rivendell gives no head start. Friends are purple on the map, and first in the list below it. There are no accounts to make.

- **What is shared:** the name you choose, your route, how far you have walked and how many days you have been walking. Step counts and dates stay on the phone. Leaving deletes what you shared.
- **When it updates:** each time a member opens the app. It doesn't update in the background.
- **Changing phones:** see [Changing phones](#changing-phones).

Progress is kept in Cloud Firestore, in a Firebase project you own. The app is built without fellowships until you connect one:

1. Create a project in the [Firebase console](https://console.firebase.google.com). The free Spark plan is enough.
2. Under Authentication, turn on the **Anonymous** sign-in method.
3. Create a Firestore database named `(default)`, and publish the contents of `firestore.rules` as its rules.
4. Add a web app in the project settings, then create `firebase.properties` next to this file with its two values. Git ignores the file, so they stay out of the code:

       projectId=your-project
       apiKey=your-web-api-key

5. In the [Google Cloud console](https://console.cloud.google.com/apis/credentials), restrict that key to the **Identity Toolkit API** and the **Token Service API**. The app uses the key for nothing else. Leave the application restriction at **None**, because the app doesn't send what the Android one checks.

Anyone can read both values out of a built app, so they aren't secrets. The rules are what protect the data.

## Changing phones

A new phone starts a new journey. To carry on the old one, restore a [backup](#backup). Without one, tap **Enter your progress by hand** on the Settings tab and give the day you set out and the miles you had walked. New steps count on top.

If you are in a fellowship, tap **Leave** on the old phone first, then join again with the same code. If the old phone is lost, your friends can read you your miles and start date from the Fellowship tab. Your old entry stays there until it is deleted in the Firebase console.

## Build

You need JDK 17 or later and the Android SDK.

    ./gradlew :journey:test :app:assembleDebug

The tests that share progress between walkers run against the Firebase emulators, and are skipped without them:

    npx firebase-tools emulators:exec --project demo-walkers --only auth,firestore "./gradlew :app:testDebugUnitTest"

The APK lands in `app/build/outputs/apk/debug/`. It is signed with your own debug key, so Android won't install it over a copy signed by someone else. Uninstall that copy first, which also clears its progress.

- `journey` holds the routes and the distance arithmetic, in plain Kotlin.
- `app` holds the Android app, in Jetpack Compose.

## Distances

Distances are estimates from [Frodo's route](https://lord-of-the-steps.ru/en/blog/frodos-route), which credits Karen Wynn Fonstad's *The Atlas of Middle-earth*, and [Walking into Mordor](https://lotroplayers.com/2013/09/26/walking-into-mordor/). They include stretches the characters rode, sailed or were carried.

## Licence

Copyright (C) 2026 Vince Curran and contributors.

This program is free software: you can use, change and share it under the terms of the [GNU General Public License, version 3](LICENSE). It comes with no warranty. The map is by Jean Tinland. [CREDITS.md](CREDITS.md) lists the credits and the licences of everything else.

This is an unofficial fan project, not connected to or endorsed by the Tolkien Estate or Middle-earth Enterprises.
