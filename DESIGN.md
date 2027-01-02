# LilyTV design

The single source for how LilyTV looks, moves and speaks. Read it before you add or change a screen, a component, a widget or text in the app. If a new decision changes a rule, change the rule here in the same pull request.

What we build and in which order is in the [specification](docs/spec.md). Reasons and images are in the tickets: [home screen](https://github.com/azimamdan/LilyTV/issues/14), [all apps, settings and first start](https://github.com/azimamdan/LilyTV/issues/20), [Home button and safe screen](https://github.com/azimamdan/LilyTV/issues/12), ["Continue watching"](https://github.com/azimamdan/LilyTV/issues/11), [technology and limits](https://github.com/azimamdan/LilyTV/issues/13), [releases and updates](https://github.com/azimamdan/LilyTV/issues/15), [phone companion](https://github.com/azimamdan/LilyTV/issues/17).

**[untested]** marks what nobody has seen or tried on the TV. On a heading, it covers the full section. The owner checked still images of the home screen on an onn. 4K Pro: its sizes, colours, tiles and text. All other results come from an HTML prototype in Chrome. When a TV test passes, remove the mark.

## Principles

1. **Quiet.** The TV is already large, so the content is small. Empty black space is part of the design. Do not fill it.
2. **One thing at a time.** One row, one question or one list on the screen.
3. **Grey until focus.** Colour, names and controls come alive only where the person is.
4. **Red means "you are here".** It has no other use.
5. **Dots are the signature.** They draw the clock and symbols. Text stays in a font that people can read from the sofa.
6. **Always a way out.** Back and Home operate on each screen, and each question has a way to say no.

Direction for `antislop`: ENERGY 1, RHYTHM 1, MOTION 1. A fixed dark theme is deliberate: a TV in a dark room, with black that disappears.

## Units and layout

All sizes are in dp and sp on a screen of 960 × 540 dp. The prototypes use 1920 × 1080 pixels: divide by 2.

| Rule | Value |
|---|---|
| Safe area | 48 dp left and right, 27 dp top and bottom |
| Left edge of all text | x = 48 dp |
| Exceptions to the safe area | The focus bar of a list item starts at x = 32 dp. A row or a list can continue past the right or bottom edge. An item in focus is always fully inside |
| Screen title | x 48, y 27 dp |
| First content below a title | y 70 dp (list) or 73 dp (app list) |
| Free side | Lists and questions use the left half. The right half stays empty. Exception: the QR code of "Add a phone" |
| Radius | Circle for apps and symbols, 5 dp tiles, 6 dp list items, buttons and menu options, 10 dp panels |

### Home screen grid

| Part | Position and size in dp |
|---|---|
| Greeting | x 48, y 27 |
| Clock | x 48, y 63. Without a greeting: y 27 |
| Date | x 48.5, y 120. Without a greeting: y 84 |
| Settings and HDMI circles | 36 wide, y 27, Settings right edge at 912, 66 apart |
| Row name | x 48, y 364 |
| Title tiles | y 393, 144 × 81, gap 14 |
| App circles | y 398, 44 wide, 66 apart |
| Widget area | x 700 to 912, y 100 to 312: two of 100 × 100, one of 212 × 100. Empty in version 1 |

## Colours

| Name | Value | Use |
|---|---|---|
| black | `#000000` | Background, text on white |
| white | `#FFFFFF` | Main text, focus fill, focus ring |
| dim | `#B8B8B8` | Second line, notes, names without focus |
| dim on white | `#3A3A3A` | Second line inside a white focus bar |
| tile | `#1E1E1E` | Circles, tiles without an image, messages |
| line | `#4A4A4A` | Edge of a button, app circle and picker |
| off | `#8A8A8A`, on white `#5A5A5A` | Switch that is off |
| track | `#6A6A6A` | Progress track, dots of hidden rows and other steps |
| red | `#FF3B30` | The focus dot only |

- Text contrast is 4.5:1 or better on each background. `dim` has 10.6:1 on black and 8.4:1 on `tile`.
- `line` has only 2.4:1 on black, so it must not be the only sign of a control. The control also has white text.
- State never depends on colour only. Add a word, a shape or a position.
- App icons and pictures are grey (no saturation, 82% to 85% brightness) and get their colours in focus.

## Type

Font: **Atkinson Hyperlegible Next**, SIL Open Font License 1.1. The licence text ships in the app. It has clear differences between similar letters, which helps at a distance. Other scripts, the safe screen and the Android keyboard use the system font.

| Style | Size / line in sp | Weight | Use |
|---|---|---|---|
| Title | 20 / 24 | 500 | Greeting, screen title, question of a step, text field, picker |
| Panel title | 16 / 20 | 500 | Title in a dialog |
| Body | 14 / 18 | 400, or 500 for names in lists and rows | List names, menu, buttons, date, message |
| Step text | 14 / 20 | 400 | Explanation in the first start |
| Label | 13 / 16 | 400, tiles 500 | Name under a circle or a tile |
| Small | 12 / 15, notes 12 / 17 | 400 | State in a list, episode, note. **This is the smallest text** |

Names use one line and end with "…". Explanations wrap, at most 450 dp wide and four lines.

## Dots and icons

- **Dot pattern:** 7 dots high. A digit or a letter is 5 wide with 1 empty column after it. The colon is 1 wide.
- **Large dots** (clock, first-start symbol): distance 7 dp, diameter 5.5 dp, white.
- **Use:** clock, first-start symbols, our own icons, and the first letter of an app without a usable icon. Never for a sentence, a label or a background pattern.
- **Our own icons:** Settings, All apps, HDMI. They fill about 44% of their circle, in one colour, without outlines.
- Draw new symbols ourselves. Use no icon library, no emoji, and no logo, font or icon of Nothing.
- Apps show their own icon in a circle.

## Focus

Each screen has exactly one item in focus. The focus always shows two signs or more, so it does not depend on colour.

| Item | In focus |
|---|---|
| Title tile | White ring 2.5 dp, 2 dp away. Growth 3%. Colour. Red dot before the name |
| App circle | White ring 2.5 dp. Growth 10%. Colour. Red dot before the name |
| Our own circle | White fill, black symbol. Growth 8%. Name with a red dot |
| List item, menu option, button, picker | White fill, black text, red dot |

- The red dot is 6 dp wide, 5 dp before the name (7 dp in a menu). In a list and a picker it stands at the edge, so the text does not move.
- On the home screen, names of apps and circles show only in focus. In "All apps", all names show.
- A name in focus moves sideways if it would leave the safe area.

## Remote

| Button | Rule |
|---|---|
| Left, Right, Up, Down | One item for each press. The focus stops at an end and does not go around. The view scrolls only as far as necessary |
| OK **[untested]** | Does the main action. The result shows immediately |
| Hold OK **[untested]** | Opens a menu with more actions. Changes to the home row are there. An action that people need often also has a visible way |
| Back **[untested]** | Closes a menu or dialog. Otherwise it goes one screen up, with the focus on the item that opened it. On the home screen it goes to the start position |
| Home **[untested]** | Closes everything and goes to the start position of the home screen |

- **First focus:** the first item, or the safe answer if the action deletes something.
- **Start position:** the first "Continue watching" title. Without that row, the first app.
- **Grid [untested]:** Up and Down go to the nearest item in the next line, also if that line is shorter. Home rows remember their last position until Back or Home.
- If an item in focus disappears, the focus goes to the nearest item.
- **No trap:** from each item, a person can reach each other item, and Back repeated always ends at the home screen. Test this automatically for each new screen, with each state and with 0, 1 and many items.

## Motion **[untested]**

| Change | Time |
|---|---|
| Focus | 120 ms |
| Scroll | 160 ms, fast start and soft end |
| Row change on the home screen | Old row fades in 100 ms. New row moves 24 dp and appears in 160 ms |
| Other screens | No transition |

Motion only answers a button press. If Android removes animations, all changes are immediate.

## Performance

The limits are in the [technology ticket](https://github.com/azimamdan/LilyTV/issues/13). For the design they mean:

- No blur, shadow, glow, gradient or continuous animation.
- Draw the dots again only when they change. The clock changes one time each minute.
- Load an image at the size of its tile, with its round edge in the image. Keep a list lazy: only visible items exist. The home rows are the exception: with 12 items at most, all exist, because a tile that appears during a scroll costs a late frame.
- Animate only position, scale and opacity.

## Components

### Greeting

One line in Title style. A special day comes before the time of day: the person's own day first, then the public days.

| State | Shows |
|---|---|
| Normal | "Good evening, Sam & Robin" |
| No name | "Good evening" |
| Special day | "Selamat Hari Raya Aidilfitri, Sam & Robin" |
| Own day | The text of the person, with no name added |
| Off | Nothing. The clock and the date move up |
| The time of the TV is wrong | No greeting, clock or date. When it is wrong: [specification](docs/spec.md), "No network" |

| From | English | Malay |
|---|---|---|
| 05:00 | Good morning | Selamat pagi |
| 12:00 | Good afternoon | Selamat tengah hari |
| 14:00 | Good afternoon | Selamat petang |
| 19:00 | Good evening | Selamat malam |

The dates of public days come from a list in the app, not from the calendar functions of Android, which can be one day wrong. The rules are in the [ticket](https://github.com/azimamdan/LilyTV/issues/20).

### Dot clock

Hours and minutes in large dots, white. It follows the 12-hour or 24-hour setting of Android and has no seconds and no blink. The date below is `dim`, in the language of the greeting.

### Row with row dots

Row name in Body 500, then one 5 dp dot for each row: white for the row on the screen, `track` for the others. With only one row, no dots. Down and Up replace the row in the same place. New content rows go between "Continue watching" and "Apps". An empty row does not exist: no title, no frame, no message.

### Title tile

| State | Shows |
|---|---|
| Normal | Grey image, title in Label 500, episode in Small |
| Focus | See Focus |
| Progress | Bar at the bottom edge: 2.5 dp, white on `track`, with a 2 dp black line above. Only if there is progress |
| Titles from two or more apps | The app name after the episode, in Small: "S1 E1 · Nuvio". A film shows only the app name. With one app: "Season 1, episode 1" or "Film" |
| No image, or loading | `tile` colour with the title in 14 / 17 sp |

### App circle

| State | Shows |
|---|---|
| Normal | Grey icon, with a 1 dp `line` edge |
| No usable icon | First letter in dots on `tile`. A letter without a dot pattern uses the font |
| Move | Dashed ring. Left and Right move it, OK ends, Back cancels |
| Picked (first start) | White 18 dp badge with its number, name in white |

Menu on the home screen: "Open", "Move", "Remove from home". Menu in "All apps": "Open", "Add to home" or "Remove from home", "App info", "Uninstall".

"All apps" uses circles of 36 dp with the name to the right, in three columns 296 dp apart and lines 50 dp apart. **[untested]**

### List item **[untested]**

466 × 46 dp, one item each 50 dp. Name in Body 500, state in Small below it. The state is a fact ("On", "3 hidden", "Needs permission"), not a description, if the item has a state.

- With a switch: OK changes it immediately and the focus stays.
- Without a switch: OK opens a screen, a dialog or Android.
- An item that cannot do anything now does not show. There are no disabled items.
- More than eight items: the list scrolls below the fixed title.
- One note can follow the list, in Small and `dim`.

### Switch **[untested]**

30 × 16 dp at the right of a list item. On: white track, black knob at the right. Off: `off` outline and knob at the left. In focus, the colours change to stay visible on white. The words "On" or "Off" always show in the state line.

### Button **[untested]**

32 dp high, 1 dp `line`, white Body 500 text at the left. Buttons are below each other, 42 dp apart. The label says what occurs: "Enter a name", not "Continue". "Skip" and "Done" are correct where they are exact.

### Menu **[untested]**

Black panel, 200 dp wide, 1 dp white edge, 18 dp beside its item. Options are 30 dp high. The rest of the screen is 72% darker. A menu has two to four options, and the first one is the same action as OK.

### Dialog **[untested]**

A panel like the menu, 360 dp wide, in the middle, with a title, one short text and options below each other. Use it for a question or an explanation that needs an answer. For an action that deletes: the safe answer is first and has the focus ("Keep everything", then "Reset LilyTV").

### Text entry **[untested]**

- Own screen: title, the text in Title style on a 1 dp white line, 450 dp wide, then a live example or the limit.
- Use the Android keyboard, so voice and phone typing can operate. It covers the lower half, so all content stays above y 300 dp.
- "Done" saves. Back leaves without a change.
- Say the maximum before the person reaches it. Ignore more characters.

### Date picker **[untested]**

Day and month, each in a 46 dp high box, with the value before and after it in `dim`. Up and Down change the value and go around. OK saves, Back cancels.

### First-start step **[untested]**

From the top: "Set up LilyTV" with one dot for each step (y 27), a symbol in large dots (y 63), the question (y 134), the explanation (y 166), then two buttons (y 247): the action and "Skip".

- The explanation says what occurs, and what occurs after "Skip". A permission step comes before the Android question.
- Show only the steps that apply to this TV. Save each step.
- "Let LilyTV update itself?" comes after "Pick apps for your home screen", on each TV. The setup thus has three to five steps. Explanation: "Updates install while the TV is in standby. Android will ask you to allow LilyTV to install apps. If you skip this, you can allow it later in Settings." Buttons: "Allow" and "Skip". On Android 10 and 11, the first two sentences are: "LilyTV looks for updates each day. Android asks you before each install, and it will first ask you to allow LilyTV to install apps."
- After the last step, the home screen opens.

### Message **[untested]**

One line on `tile`, at the lower left inside the safe area, for 4 seconds. It never takes the focus. It confirms something that the person cannot see on this screen ("Films is on the home screen"). If the person must know it or answer, use a dialog.

### Safe screen **[untested]**

The one screen outside this design system. It uses standard Android Views and the system font, black, with no images, no custom font and no shared drawing code, because it must open when the rest fails. Title 32 sp, text 18 sp, five buttons of 450 × 42 dp with a line, white with black text in focus. Back and Home stay on it. The texts are in the [home screen ticket](https://github.com/azimamdan/LilyTV/issues/14).

The question for "Reset LilyTV" is: "This clears your home row and the LilyTV settings. Your other apps stay as they are." "Open another launcher" does not show if the TV has no other launcher.

The fifth button is "Check for update", directly after "Try again". It starts the separate update part of LilyTV, because the safe screen itself uses no network. The owner saw this screen with four buttons, so check that five fit inside the safe area.

### Updates **[untested]**

The first item in "About LilyTV". It is a list page like the other settings. An update never opens a message, a dialog or a screen by itself, and it never interrupts a film.

| Part | Text |
|---|---|
| State | "Up to date", "Version 1.2.0 is ready", "Needs permission", "Could not check", "Not enough space", "Android did not install the update" |
| Information | Installed version, last check, and what is new in five short lines or fewer |
| Action | "Check now", "Install now" if a version is ready, "Allow updates" if the permission is absent |
| Switch | "Install updates automatically". On if the person allowed updates in the first start |
| Switch | "Get early versions". Off at the start. Note: "You get new versions about a week before other people. They can have more faults." |

- The item in "About LilyTV" shows the same state in Small.
- On the home screen, the only sign is the name of the Settings circle in focus: "Settings, update ready". It shows only if an update is ready and the person must act.
- First focus: "Install now", "Allow updates" or "Check now", in this order. Back goes to "About LilyTV".

### Phones **[untested]**

A list page in "Settings", for the [companion](#phone-companion). It comes with version 1.1. Until then, "Settings" does not show it. The item in "Settings" shows "3 phones", "No phones" or "Off".

| Item | State or action |
|---|---|
| "Let phones connect" | Switch. Off: "Off. Paired phones cannot connect". It does not show without a phone |
| "Add a phone" | Opens the code. It does not show if the switch is off or there are 6 phones |
| One item for each phone, last use first | "Used today", "Used yesterday", "Used 12 December". OK asks "Remove Robin's phone?" with "Keep it", then "Remove" |
| "Remove all phones" | From two phones. Asks with "Keep them", then "Remove all" |

- Note: "If phones often lose this TV, give it a fixed address in your router." With 6 phones: "6 is the maximum. Remove a phone to add another." Without a phone: "Only phones in your home Wi-Fi can connect."
- If the connection cannot start, the state of "Let phones connect" is "Could not start. Restart the TV."
- First focus: the first item.

### Add a phone **[untested]**

One screen with four states. Back and "Cancel" end the pairing and go to "Phones".

| State | Shows | First focus |
|---|---|---|
| Code | Title, three numbered steps (y 85, 48 dp apart), "The code works for one phone and for 2 minutes." Button "Cancel" at y 423. QR code at the right | "Cancel" |
| Too old | The code disappears. "This code is too old" in the form of a first-start step, with "New code" and "Cancel" | "New code" |
| No network | "This TV is not in a network" in the form of a first-start step, with "Connect the TV to your home Wi-Fi first." Buttons "Open Android settings" and "Cancel" | "Open Android settings" |
| Approval | The form of a first-start step. The two-digit number in large dots, "Allow this phone?", the name of the phone, and "Choose Allow only if the phone shows the same number." Buttons "Don't allow", "Allow" | "Don't allow" |

After "Allow", "Phones" opens with the message "Robin's phone is connected". No answer in 2 minutes is the same as "Don't allow".

**QR code**

- White field of 370 × 370 dp at x 542, y 85. Black square modules of 10 dp, and an empty edge of 4 modules on each side.
- Version 3, level L, 29 modules. The address must stay at 53 characters or fewer. A longer one needs smaller modules.
- No dots, no logo, no grey and no rounded corners in the code. It is a tool, not decoration.
- No countdown. The person sees one change only, when the code is too old.

A computer read this code from simulated camera pictures, with blur, noise and a view from the side, down to a field 100 pixels wide. No phone has read it from a TV.

## Text in the app

Write for a household, not for a technician.

- Short, natural words. One idea in one sentence. Sentence case. Buttons, names and titles have no full stop.
- Say what occurs and what to do: "It has room for 12 apps. Remove one to add another."
- Use the same word for the same thing: **home screen**, **home row**, **All apps**, **Continue watching**, **Settings** (of LilyTV), **Android settings** (of the TV), **launcher** only in recovery texts.
- No blame, apology, exclamation mark, em dash or technical name (role, service, permission code). "Needs permission" is correct.
- If other people can see something private, say it where the person decides: "Everyone who uses this TV can see these titles."
- Give examples only with invented names and titles.

**English and Malay**

- The person selects the language for the greeting and the date. All other text is English in version 1. A full Malay version is not decided.
- Keep all text in the resource files, with full sentences. Do not build a sentence from parts, because Malay has a different word order.
- Leave 30% more width than the English text needs.
- Malay: standard Bahasa Melayu, "anda" for the person, sentence case, and the greeting that people really say ("Selamat Hari Raya Aidilfitri" in both languages).
- Dates have no comma: "Thursday 31 December", "Khamis 31 Disember".

## Add a new screen

1. Use an existing form: list, app list, question (first-start step), text entry. A new form needs approval of the owner with a prototype.
2. Give it one title and one task.
3. Write its states before you draw it: empty, one, many, long text, no permission, no network.
4. Give the first focus, and the result of Back and Home.
5. Use only the values in this file. If you need a new value, add it here.
6. Test the focus automatically. Then test on the TV with the real remote, and update the marks here.

## Add a new widget **[untested]**

- It goes in the widget area only, on the grid of 100 or 212 × 100 dp. The left side and the rows do not move.
- It shows one fact that a person reads in one second. Dots are for one number or one symbol, and Small or Label for the rest.
- White and grey only. No red, no edge, no background colour other than `tile`.
- It has no motion of its own and draws again only when its data changes.
- Without data it disappears. It does not show an error on the home screen.
- If it can have the focus, add its place to the remote rules above and test for traps.

## Do not

- Use red for errors, badges, progress or decoration.
- Make tiles, circles or the clock larger to fill the space.
- Show a feature that does not operate yet.
- Use text smaller than 12 sp.
- Copy the look of Nothing, Google TV or another launcher.

## Phone companion **[untested]** on a real phone

The page that the TV serves to a paired phone, from version 1.1. What it can do is in the [companion ticket](https://github.com/azimamdan/LilyTV/issues/16). Images and the prototype are in the [look ticket](https://github.com/azimamdan/LilyTV/issues/17).

It shares the principles, colours, font, dot patterns and words above. TV sizes, the remote rules and the safe area do not apply.

### Layout

- One column, 24 px at the sides, for widths from 320 px. It never scrolls sideways.
- All sizes in `rem`, so the text size of the phone applies. At 200%, text wraps and buttons go to the next line. No text has a fixed height.
- The bottom bar and the main button stay above the browser bar, the home line and the keyboard. Use the safe-area values of the browser.
- Each control has a touch area of 44 × 44 px or more.

| Style | Size / line in px at 100% | Use |
|---|---|---|
| Title | 24 / 30, weight 500 | One title on each page |
| Field | 20 / 28 | Text that the person types. Never below 16 px, because iPhones zoom in |
| Body | 17 / 24, names 500 | Lists, buttons, explanations |
| Small | 14 / 20 | State, notes |
| Label | 13 / 17 | Names in the app grid and the bottom bar |

### Components

| Component | Rule |
|---|---|
| Picture of the TV | 16:9 with a 1 px `track` edge: greeting, clock and home apps. It changes with each edit. It has no "Continue watching" titles |
| App grid | The home apps, four in a line, circle 52 px, name below it in two lines at most. A press opens the app on the TV |
| List item | 60 px high. While pressed or selected: white bar, black text, red dot, as on the TV. App icons are grey until then |
| Button | 50 px high, `track` edge. One button on a page can be white: the main action |
| Field | White line below, red text cursor, a label above it that always shows |
| Bottom bar | "Home", "Apps", "Films", 60 px high. The red dot shows the current one. It shows only on these three pages |
| Message | Like the TV, above the bottom bar. 4 seconds, or 8 with "Undo" |
| Question | A panel at the bottom with the safe answer first |
| Keyboard focus | White ring 3 px, 3 px away. After a change or a removal, the focus goes to the nearest item |

Red is the current place or the text cursor, and nothing else. An error has text and no colour.

### Pages

| Page | Content |
|---|---|
| Home | Picture of the TV, app grid, "Edit home screen", then free space and version in Small, or "Update ready. Install it on the TV." |
| Apps | Search field, then all apps from A to Z. "Made for phones" comes last |
| Films | Search field and a text list with name, form and year. A press opens the description and "Open in Nuvio on the TV" at the same place |
| Home screen | Picture of the TV, home apps, "Add an app", "Greeting", "Continue watching" |

- **Sort:** a press on an app shows "Up", "Down" and "Remove". Drag at the handle is an extra way, never the only one.
- **Maximum:** the page shows "7 of 12". At 12: "It has room for 12 apps. Remove one to add another."
- **Edit:** the TV changes immediately, without "Save". Text fields have "Save".
- **Private:** the page says "This phone never shows them" about "Continue watching" titles. It can show their number.
- Do not show remote control, photos or other features that do not operate yet.

### Pairing and faults

Each state is one page: symbol in dots (number: 126 px high), title, what to do, and a button only if it can do something.

| State | Title | What to do |
|---|---|---|
| After the scan | "Connect this phone to the TV?" | Name of the phone, "Ask the TV" |
| Compare | "Does the TV show this number?" | "If it is the same, choose Allow on the TV." "Cancel" |
| Connected | "This phone is connected" | Put the page on the home screen of the phone, with the steps for iPhone or Android |
| Not paired | "This phone is not connected" | Settings, Phones, Add a phone |
| Code too old or used | "This code is too old" | Select "New code" on the TV |
| Not allowed | "The TV did not allow this phone" | Select "Add a phone" and scan the new code |
| Removed | "This phone was removed" | The same path as "Not paired" |
| TV not found | "The TV does not answer" | Turn on the TV, check the Wi-Fi, "Try again". Then: connect the phone again |
| No internet for the search | "The TV has no internet" | On "Films", below the field. "Try again". The other pages operate |
| Nothing found | "Nothing found" | Check the spelling, or type one word |
| No Nuvio | | "Films" is not in the bottom bar |

"TV not found" shows only if the page is already open. Otherwise, the browser shows its own error, and LilyTV cannot change it.

### TMDB

- At the end of "Films": the official logo in white, 11 px high, then "This product uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB." and "The TV sends the words you type to TMDB." The same logo and notice are in "Licences".
- The text comes from the [API terms](https://www.themoviedb.org/api-terms-of-use), and the logo rules from the [logo page](https://www.themoviedb.org/about/logos-attribution). Read on 2027-01-01. Read them again before the build of 1.1.
- Do not change the shape, direction or proportions of the logo. It stays smaller than the page title.
- No posters in version 1.1. Names, forms and years are sufficient and stay quiet.

### Screen reader

- One main heading on each page. It gets the focus when the page opens.
- The picture of the TV is one image with one description. Dots have a text, for example "4 7".
- Messages are announced. Switches, open items and the current page tell their state.
