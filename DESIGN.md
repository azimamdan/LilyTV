# LilyTV design

The single source for how LilyTV looks, moves and speaks. Read it before you add or change a screen, a component, a widget or text in the app. If a new decision changes a rule, change the rule here in the same pull request.

Reasons and images are in the tickets: [home screen](https://github.com/azimamdan/LilyTV/issues/14), [all apps, settings and first start](https://github.com/azimamdan/LilyTV/issues/20), [Home button and safe screen](https://github.com/azimamdan/LilyTV/issues/12), ["Continue watching"](https://github.com/azimamdan/LilyTV/issues/11), [technology and limits](https://github.com/azimamdan/LilyTV/issues/13), [releases and updates](https://github.com/azimamdan/LilyTV/issues/15).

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
| Free side | Lists and questions use the left half. The right half stays empty |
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
- App icons and pictures are grey (no saturation, 82% to 85% brightness) and get their colours in focus. **[untested]** for speed in Compose.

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

## Remote **[untested]** with the real remote

| Button | Rule |
|---|---|
| Left, Right, Up, Down | One item for each press. The focus stops at an end and does not go around. The view scrolls only as far as necessary |
| OK | Does the main action. The result shows immediately |
| Hold OK | Opens a menu with more actions. Changes to the home row are there. An action that people need often also has a visible way |
| Back | Closes a menu or dialog. Otherwise it goes one screen up, with the focus on the item that opened it. On the home screen it goes to the start position |
| Home | Closes everything and goes to the start position of the home screen |

- **First focus:** the first item, or the safe answer if the action deletes something.
- **Start position:** the first "Continue watching" title. Without that row, the first app.
- **Grid:** Up and Down go to the nearest item in the next line, also if that line is shorter. Home rows remember their last position until Back or Home.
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
- Load an image at the size of its tile. Keep a list lazy: only visible items exist.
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
| No image, or loading | `tile` colour with the title in 14 / 17 sp |

### App circle

| State | Shows |
|---|---|
| Normal | Grey icon, with a 1 dp `line` edge |
| No usable icon | First letter in dots on `tile` |
| Move | Dashed ring. Left and Right move it, OK ends, Back cancels |
| Picked (first start) | White 18 dp badge with its number, name in white |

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
- "Let LilyTV update itself?" comes after "Pick apps for your home screen", on each TV. The setup thus has three to five steps. Explanation: "Updates install while the TV is in standby. Android will ask you to allow LilyTV to install apps. If you skip this, you can allow it later in Settings." Buttons: "Allow" and "Skip".
- After the last step, the home screen opens.

### Message **[untested]**

One line on `tile`, at the lower left inside the safe area, for 4 seconds. It never takes the focus. It confirms something that the person cannot see on this screen ("Films is on the home screen"). If the person must know it or answer, use a dialog.

### Safe screen **[untested]**

The one screen outside this design system. It uses standard Android Views and the system font, black, with no images, no custom font and no shared drawing code, because it must open when the rest fails. Title 32 sp, text 18 sp, five buttons of 450 × 42 dp with a line, white with black text in focus. Back and Home stay on it. The texts are in the [home screen ticket](https://github.com/azimamdan/LilyTV/issues/14).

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

## Phone companion

The companion is not designed yet. It shares the principles, colours, font, dot patterns, the use of red for the one current item, the text rules and the words above. TV sizes, the remote rules and the safe area do not apply to a phone, where controls need a touch area of at least 44 × 44 px.

[Select the look of the companion](https://github.com/azimamdan/LilyTV/issues/17) adds its rules here.
