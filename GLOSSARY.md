# LilyTV

The words of this project: an Android TV launcher, its phone companion, and a debloat tool. Each word has one meaning. Use these words in code, tickets and texts.

## Language

### Screens

**Home screen**:
The first screen of LilyTV, with the clock and the home row.
_Avoid_: Launcher screen, dashboard

**Home row**:
The apps that a person selected for the home screen, 12 at most. In the app, its actions are "Add to home" and "Remove from home".
_Avoid_: Favourites, favourite apps, dock

**Continue watching**:
The row of films and episodes that a person started, from the "Watch Next" list of Android TV.
_Avoid_: Nuvio row, poster row

**Safe screen**:
The simple screen that opens when LilyTV failed to start three times in a row.
_Avoid_: Recovery screen, safe mode

**Settings**:
The settings of LilyTV.
_Avoid_: Preferences, options

**Android settings**:
The settings of the TV.
_Avoid_: System settings, TV settings

### Home button

**Home role**:
The Android permission to be the home app. One app has it at a time.
_Avoid_: Default launcher

**Stock launcher**:
The home screen that came with the TV. In texts for people it is "the standard home screen".
_Avoid_: Google launcher, original launcher

**Home button level**:
How much of the Home button LilyTV gets on a TV: "app only", "Home button service" or "full home screen".
_Avoid_: Mode, level (alone)

**Recovery step**:
One step of the way back when LilyTV fails.
_Avoid_: Recovery level

### People and phones

**Owner**:
The person who owns this project, its releases and the first TV.
_Avoid_: User, admin

**Household**:
The people who use one TV. They share one home screen.
_Avoid_: Users, profiles, accounts

**Companion**:
The web page that the TV serves to a phone. In the app it has no name; the place for it is "Phones".
_Avoid_: Phone app, PWA, remote

**Paired phone**:
A phone that a person allowed on the TV with the same two-digit number.
_Avoid_: Connected device, client

**Phone app**:
An Android app on the TV that was made for phones. It is in the group "Made for phones".
_Avoid_: Mobile app

### Debloat

**Turn off**:
Make an app inactive for the main user, without deletion.
_Avoid_: Remove, uninstall, disable (in texts for people)

**Saved state**:
The record of what was on or off before the debloat tool changed something.
_Avoid_: Backup

**Restore**:
Put back the saved state with the debloat tool. It has no other use in this project.
_Avoid_: Reset, undo

**Settings copy**:
The copy of the LilyTV data that the TV keeps before an update.
_Avoid_: Backup, saved state

**Reset**:
Delete the LilyTV data on the TV and start again at the first start.
_Avoid_: Restore, clear

### Releases

**LilyTV Test**:
The separate app for test builds. It can be on the TV together with LilyTV.
_Avoid_: Debug version, beta

**Early version**:
A public release that did not yet run 7 days on the owner's TV.
_Avoid_: Beta, preview

**Serious fault**:
LilyTV does not start, the safe screen opens, the Home button does not open LilyTV, settings are lost, or an update fails and needs help.

**Stable**:
LilyTV met the daily-use limits in the specification for 30 days. An early version that passed 7 days is not "stable"; it is "Latest".
