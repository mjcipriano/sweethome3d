# 3D View Zoom, Standard Views and Room Dimensions

## Zoom of the 3D view

The mouse wheel used to move the camera of the aerial view by 12.5 cm per
notch, whatever its distance: hundreds of notches to step back from a house.
A notch now changes the distance to the home by 12 % (and at least 12.5 cm),
so the zoom is fast from far away and still precise close to the home. In the
virtual visit a notch walks 25 cm (2.5 cm before). Shift makes it three times
faster, and touchpads scroll smoothly (`getPreciseWheelRotation`).

![The tool bar with the 3D zoom buttons](images/toolbar.png)

Other ways to zoom:

| Control | Action |
| --- | --- |
| **3D +** / **3D −** in the tool bar | Zoom in / out; keep the button pressed to continue |
| **3D fit** in the tool bar, or `0` in the 3D view | The whole home in sight (aerial view) |
| `+` / `-` in the 3D view (Shift: faster) | Zoom in / out |
| **3D view > Zoom in / Zoom out / Show whole home**, also in the right-click menu of the 3D view | Same |

The aerial camera can now move away to 12 times the size of the home (5 times
before), at least 100 m.

## Standard views

Nine views show the house from the top, from each of its four sides and from
its four corners, at the distance where it fills the 3D view - the quick views
of other design programs. Three ways to get them:

- **Keys 1 to 9 in the 3D view** (click in it first). The keys are laid out
  as a numeric keypad placed over the plan, the front of the house being the
  bottom of the plan:

  | | | |
  | --- | --- | --- |
  | `7` back left corner | `8` back | `9` back right corner |
  | `4` left side | `5` top | `6` right side |
  | `1` front left corner | `2` front | `3` front right corner |

  The digits above the letters and those of the numeric keypad both work.
  **Shift** with a key looks from higher: a side from 30 degrees above the
  horizon instead of level, a corner from 50 degrees instead of 30.
- **3D views** in the tool bar opens a pad of nine buttons in the same layout;
  Shift + click looks from higher.
- **3D view > Standard views**, also in the right-click menu of the 3D view.

![The nine standard views, laid out as their keys](images/standard-views.jpg)

These views frame the building: its walls and what stands among them or
against them, roofs included. The ground, trees and a driveway don't move the
camera away. **3D fit** (key `0`) shows the whole home with its garden. With
*Center aerial view on selection* ticked in the preferences, the views frame
what is selected. They use the aerial view; store one with **3D view > Store
point of view...** to come back to it.

## Moving in the 3D view

Since 7.33 the 3D view moves the way most 3D programs do.

### Aerial view

| Action | Effect |
|---|---|
| Drag with the left button | Turn around the point the camera looks at (Shift: faster) |
| Drag with the middle or the right button | Move the view sideways and up or down: what is shown follows the mouse. The point the camera turns around moves with it |
| Mouse wheel | Zoom at the mouse: what is under the pointer stays under it, so pointing at a part of the home and turning the wheel goes to it |
| Ctrl + drag with the middle or the right button | Zoom |
| `W` / `S`, up / down arrows | Closer / farther |
| `A` / `D`, Alt + left / right arrows | Move left / right |
| `Q` / `E`, End / Home | Move down / up |
| Left / right arrows, Page up / Page down | Turn around the home, look from lower or from higher |
| Shift with these keys | Three times faster |

A click of the right button without moving the mouse still shows the menu of the 3D view.

What changed in the limits of the camera:

- It comes as close as 25 cm to the point it turns around. Before, it stayed outside of a
  sphere around the whole home, so a part of a large home could not be looked at from close.
- It goes farther away (30 times the size of the home, 500 m at least).
- Once the point it turns around was moved up, the camera goes under the horizon of this
  point, down to 10 cm above the ground, to look at a ceiling or under a roof.

### Virtual visit

| Action | Effect |
|---|---|
| `W` / `S`, up / down arrows | Walk forward / backward |
| `A` / `D`, Alt + left / right arrows | Step left / right |
| `Q` / `E`, End / Home | Go down / up |
| Left / right arrows | Turn |
| Page up / Page down | Look up / down |
| Shift with these keys | Three times faster |
| Drag with the left button | Turn and look up or down |
| Drag with the middle or the right button | Step sideways and go up or down |
| Mouse wheel | Walk forward / backward |
| `M` | Mouse look: the mouse turns the visitor without any button, its pointer hidden and captured in the view. `M`, Escape, a click or another window ends it |
| `E` or Enter on what the white square shows, or a double click | Use it: open or close the door, flip the switch, turn the light on or off, put the piece in its next state. Shift goes back to the previous state |

The keys move the visitor at each frame, at a speed that starts and stops smoothly (2.6 m per
second forward, 110 degrees per second to turn), instead of one step each time the system
repeats the key. `A` and `D` step sideways as in games; they turned the visitor before 7.33,
and `Q` and `E` stepped sideways.

Mouse look captures the pointer: once the pointer is a quarter of the view away from its
middle, it is brought back there, so the visitor turns without end and the pointer never leaves
the view. The jump of the pointer back to the middle isn't a move of the hand: it is taken out
of what the pointer moved by, also when the system tells it a moment late (up to 200 ms) or
tells once more the place the pointer left.

The last 3000 moves of the pointer that turned the camera are kept in a navigation log, with
the angles of the camera before and after each one. `get_3d_info` with
`"navigation_log":true` returns it with the jumps it finds: a move over 30 pixels against the
moves around it, or a camera that changed by more than a degree between two moves.
Since 7.33.1 the pointer is read 120 times per second rather than at each mouse event. In
7.33.0 it was brought back only when it came close to the border of the view, and a pointer
that left the view stopped turning the visitor until it came back in.
The pointer is given back when you press `M` or Escape, click, or switch to another window.
Where the system doesn't let a program move the pointer (some Wayland sessions), the visitor
turns as far as the pointer can go (`swing/MouseLookCapture`).

### Using what the visitor looks at

During a virtual visit a small white square marks the center of the 3D view.
When the visitor looks at something they may change, within 250 cm, a label
under the square names it and tells what the key does: "E: open Front door",
"E: TV down", "E: lights on, Switch". `E`, Enter or a double click does it:

- a door or a window whose model has leaves on hinges opens by 90 degrees,
  then closes; a sliding, pocket, barn or bifold door slides. It moves in six
  pictures, in 0.4 second;
- a piece with states (`docs/FURNITURE_STATES.md`) takes its next state, and
  Shift with the key the previous one;
- a switch turns its lights on or off, and a light is lit or dark.

Each use is one step of **Edit > Undo**, named after the piece ("Open Front
door"). When the visitor looks at nothing to change, `E` raises them as it
did. A key kept down is one use. A wall hides what is behind it.

Two options of the **3D view** menu:

- **Put back what a visit changed when it ends**: when the virtual visit ends
  (back to the aerial view), the pieces the visitor changed take the state
  they had when it started, in one undo step - for a walk-through shown to
  someone. Off by default: what the visitor changes stays.
- **Closed doors stop the visitor**: the visitor doesn't walk through a door
  they could open and that is closed. Off by default. Walls and the other
  pieces stop no one in this visit, and neither do windows.

Claude chooses what the key does on a piece with `set_visit_action`, and
does the same as the key with `use_piece` (`docs/MCP_COMMANDS.md`).

Limits: the label and the square are small windows over the 3D view, as the
map of the visit, read again 7 times a second: the label follows the look
with that delay. States, switches and lights change at once, without
animation. The click is a double click because a single one turns the
visitor. Tried by tests that press the key in the key listener of the 3D
view, not yet by hand in the running application.

Implementation: `viewcontroller/HomeVisitActions` (the target, its cycle and
the commands of a change), `viewcontroller/AssistantVisitCommands`,
`swing/VisitInteraction` (the square, the label, the key, the options).

### Why the virtual visit was slow

Each step of the visitor changed its place in the plan, and the plan was laid out and drawn
again entirely for each change of x, of y and of angle, with its rulers; the visitor was
also selected again at each step, which told every view that the selection changed. On Linux
each thing drawn in the plan waits for the 3D view to finish its frame, so the keys felt slow
even with an empty plan. Now:

- the plan is drawn once in a picture kept while only the visitor moves, and the visitor is
  drawn over it, a dozen times per second at most, in memory then on the screen at once;
- the visitor isn't selected again when it is selected already;
- the 3D view shows the camera where it is at each frame while keys or the mouse move it,
  without the 150 ms animation between two steps.

Measured by holding `W` for 3 seconds in a home of 60 trees under WSLg, the wait of an event
in the queue of the user interface went from 6.5 ms on average (and 41 ms with moves at each
frame before these changes) to 0.7 ms, against 0.1 ms in the aerial view.

## Moving sideways

Turning goes around the center of the home. To look at something off
center, move the camera sideways (what games call strafing):

| Control | Action |
| --- | --- |
| `A` / `D` in the 3D view | Move left / right (Shift: faster). `Q` / `E` did it before 7.33 |
| Alt + left / right arrow | Same |
| Alt + drag the mouse left or right | The home follows the mouse (Shift: faster); dragging up or down moves forward and back as before |
| Home / End | Move up / down |

This works in the aerial view and in the virtual visit. In the aerial view
the camera then turns around the point it was moved to, and stays there when
the home changes; a standard view or **3D fit** comes back to the center. `A`
and `D` and the arrows still turn.

## Doll house display

**3D view > Hide walls in front of the camera (doll house)** leaves out of the
aerial view the walls that stand between the camera and the rooms - those on
the side of the home the camera is on, and that face it - with their doors
and windows, and brings them back as the camera turns. Seen from the top, and
in the virtual visit, every wall is shown. Nothing changes in the home: it is
a setting of the 3D view, off again at the next start.

![The ground floor without and with the doll house display](images/dollhouse.jpg)

In this picture **3D view > Display selected level** also leaves out the first
floor and the roof.

## Sun at a date and a time

**3D view > Sun and shadows...** opens a window which stays beside the home
while you work:

![The window of the sun: place, calendar, sliders of the year and of the day](images/sun-dialog.png)

- **Place**: the latitude, the longitude, the time zone and the north of the
  plan. They are the ones of the compass (**Plan > Modify compass...**).
- **Date**: click a day in the calendar, type the date, or use the buttons of
  the equinoxes and the solstices. The slider goes through the days of the
  year at the chosen time, and **Play the year** does it by itself: you see
  the shadow of a tree at 9 h grow from June to December.
- **Local time**: the slider goes through the hours of the chosen day, and
  **Play the day** runs from sunrise to sunset.
- **Sun**: sunrise, solar noon and sunset, the height and the azimuth of the
  sun, the length of shadows and the light the ground receives by clear sky.
- **3D view**: **Light the 3D view from the sun** replaces the fixed lights of
  the 3D view by the sun (also **3D view > Sun at the date and time of the
  camera**), **Shadows** casts the shadows, and **False colors of the light
  level** shows how much light each surface receives.

![Shadows in the morning of the March equinox](images/sun-shadows.jpg)

Shadows and false colors need the OpenGL renderer; the window offers to turn
it on. The choices are stored in the home. The ray tracer of **3D view >
Create photo...** uses the same date, time and place. The assistant and Claude
set them with `set_sun`
([Command reference](MCP_COMMANDS.md#lights-sun-doors-and-materials)), and
the north and the place with `set_compass`. Through the MCP server, Claude
can also open this window, play its animations, choose the renderer, and get
one picture of the home at several hours of a day or dates of a year
([Sun study](MCP_SERVER.md#sun-study)).

### The place of the home

The sun is computed for the latitude, the longitude, the time zone and the
north of the **Place** box, which are the ones of the compass of the plan.

- When the home has a GPS position (`set_georeference`, or a parcel imported
  with `import_parcel`), the compass receives its place and its true north,
  and the window says so. If they are changed apart later, the window tells
  how far the sun is computed from the home, and **Use the GPS position of
  the home** brings them back together.
- The time zone doesn't come from the coordinates: choose it in the list. A
  warning shows when it is more than three hours away from the solar time of
  the longitude, as sunrise and sunset would then be at odd hours.
- Without a GPS position, the place is the reference city of the time zone of
  the computer: enter yours.

### Pictures of a day, of a year, and hours of sun

Three buttons at the bottom of the window draw what the camera of the 3D
view sees, in a picture you can save:

- **The day in pictures...**: six instants from sunrise to sunset of the
  chosen date;
- **The year in pictures...**: the equinoxes and the solstices at the chosen
  time;
- **Hours of sun...**: each point colored by the time the sun reaches it
  during the chosen day, from dark blue (never) to red (all day).

![Hours of direct sun on the day of the December solstice](images/sun-hours.jpg)

The hours are counted from pictures of the shadows each 20 minutes, so they
are right to about 20 minutes, and by clear sky: a tree counts as it is
modeled, with all its leaves. A surface the sun meets from behind counts as
shade. Claude gets the same pictures with `get_sun_study_image`
([Sun study](MCP_SERVER.md#sun-study)).

### How exact the sun is

The position of the sun comes from the formulas of Jean Meeus
(*Astronomical Algorithms*), the ones of the solar calculator of NOAA, with
the equation of time, the summer time of the time zone and the refraction of
the atmosphere:

- the azimuth and the height are within about 0.01 degree between 1900 and
  2100;
- sunrise and sunset are within a minute up to 72 degrees of latitude (they
  are checked against the published times of London, New York and Paris);
- shadows are cast from this exact direction. Their edge is a few centimeters
  wide in a large scene, as the graphics card draws them from a picture of
  4096 pixels.

The formulas this replaces could be 1.5 degree away in azimuth, and ignored
half hours in time zones such as the one of India.

The result depends on what you enter: check the north of the plan, and that
the terrain, the neighbors and the trees have their real height.

### False colors of the light level

![The light received in the morning, from dark blue in the shade to orange in the sun](images/sun-false-colors.jpg)

Each surface is colored by the light it receives in lux, from dark blue (0)
to red (the maximum chosen beside the box, 120 000 lux by default; a lower
one such as 10 000 lux shows the differences in the shade). The value is the
one of a clear day (clear sky model of the IES):

- the sun, weakened by the air it crosses, by the angle at which it meets the
  surface, and stopped by what casts a shadow;
- the sky, which gives more to what faces upward;
- the ground, which sends back a fifth of what it receives.

Its limits: there is no cloud, light doesn't bounce from walls, and the sky
isn't hidden by what is over a surface. So the values are right outside and
for the patches of sun inside, and too high for the rest of a room or under
a porch.

## Full screen and the map of the virtual visit

**3D view > 3D view on the whole screen** (F11, also in the menu of a right
click in the 3D view) shows the 3D view alone on the screen of the window of
the home, without the frame of a window. F11 or Escape brings it back where it
was: in the window of the home, or in its own window if it was detached. The
camera doesn't change, and the keys and the mouse move it as usual. During a
mouse look, the first Escape ends the mouse look.

**Map of the virtual visit** (P) shows a small map in a corner of the 3D view
while the virtual visitor is the camera, in the window of the home as on the
whole screen:

- the plan of the selected level, the one the visitor stands on: its rooms
  with their names, its walls, its doors and windows in blue, its stairs;
- the visitor as a dot at the center, with the field they see as a cone, and
  under the map the name of the level and of the room they are in;
- the map follows the visitor, the top of the plan up, and changes of level
  with them.

| On the map | Does |
| --- | --- |
| Click | Moves the visitor to that point, facing the same way |
| Drag, or right click | Turns the visitor toward the pointer |
| Wheel | Zooms: the map shows from 4 to 60 m of the plan, 14 m at first |

**Move the map to the other corner** (Shift+P) puts it at the top right or at
the top left, and **Change the size of the map** draws it small, medium or
large: 15, 22 or 30 % of the height of the view. Three more items of the
3D view menu change it: **Turn the map with the view** draws what the visitor
looks at up the map, the names of the rooms upright; **Show or hide the
furniture on the map** draws the pieces that stand on the floor in light
gray; **Change the opacity of the map** goes through 88, 100 and 60 %.

**Level, room and eye height of the visit** (H) shows a line at the bottom of
the 3D view, as "Level 1 - Upstairs Hallway - eyes 160 cm". **Keys of the
visit** (? or F1) lists the keys of the 3D view for a few seconds. Choosing the map during an
aerial view starts the virtual visit. Whether it shows, its corner and its
size are kept for the next homes and the next launches.

The map is a window of its own above the 3D view, drawn in 2D: it adds
nothing to the 3D scene. It hides when another program is in front.

Through the [MCP server](MCP_SERVER.md), `set_view` sets all of it
(`{"fullscreen":true,"screen":0,"information":true,"minimap":{"on":true,"corner":"top_right","size":"medium","rotate":false,"furniture":true,"opacity":0.88}}`;
`screen` is the number of the screen that the view fills, the one of the
window of the home by default) and `get_3d_info` tells its state.

## Located screenshots

A located screenshot is a picture of the 3D view kept with the place it was
taken from, so the spot it shows can be found again without guessing.

- **3D view > Take located screenshot** (F9), or the **3D ◎** button of the
  tool bar, saves the view as it is.
- **Screenshot here**, in the menu of a right click in the 3D view, also
  records what is drawn under the pointer: the item, its part, and the point
  in the home. A ring marks that pixel in the picture.

The picture is drawn at the size of the view (1920 pixels wide at most) by
the OpenGL renderer. As soon as it is asked, the pointer becomes a wait
cursor over the 3D view and a note at its bottom says **Taking the
screenshot...**; the picture is drawn in an other thread, so the view can
still be moved, and a message at the bottom of the view then tells where it
was saved. When the 3D view itself uses the
[OpenGL renderer](OPENGL_RENDERER.md), it draws the picture: the home is
already in the graphics card, so the picture costs about one frame, and it
has shadows and ambient occlusion when the view has them. Its `renderer`
then starts with `Drawn by the OpenGL renderer of the 3D view`. The items
selected in the home are unselected while it is drawn, as their marks would
be in the picture. With the Java 3D view, or if the view can't draw it, the
picture is drawn apart from a copy of the home, without shadows: the first
one of a large home takes much longer, as the whole home is copied to the
graphics card a second time
(`-Dcom.eteks.sweethome3d.opengl.viewImages=false` always draws it that way). It is also copied to the clipboard. The home must have a file: the screenshots go
to the folder `<file of the home>.screenshots` beside it, as two files with
the same name:

| File | Content |
| --- | --- |
| `2026-11-30-102305.png` | The picture, with a strip under it that tells the date, the home, the level, the camera and the item clicked. The same description is in a text chunk of the file, so the picture alone tells where it was taken |
| `2026-11-30-102305.json` | The description: `home`, `version` (the label of the latest saved version), `application`, `camera` (`mode`, `x`, `y`, `z` from the elevation 0, `height` above the selected level, `yaw`, `pitch`, `fov`, and `look_at`, the point at the center of the picture), `level`, `all_levels`, `width`, `height`, `renderer`, and `center` and `clicked`: the `id`, the `name`, the `part`, the `material` and the `point` of what is drawn there |

A program that edits the picture may drop its text chunk: the JSON file
beside it still tells its place.

**3D view > Located screenshot options...** chooses:

| Option | Does |
| --- | --- |
| Folder | Another folder for the screenshots of this home, kept with the home. The tools of the MCP server read it too |
| Twice the size of the 3D view | A picture 3840 pixels wide at most |
| Strip under the picture | On by default |
| Map of the virtual visit in the picture | Draws the map in its corner when it shows on the screen, on by default; the description gets `"minimap":true` |
| Ask for a note | A few words typed for each screenshot, kept as `note` and listed by `list_screenshots` |
| Copy the picture to the clipboard | On by default: each screenshot is saved in its file and copied, ready to paste |
| Add its camera to the points of view | "Screenshot 2026-11-30 10:23:05", at the top of the points of view of the home |
| Show where the screenshots were taken in the plan | A blue dot with the direction of the look, on the level of each screenshot. A double click on one opens its picture |

**Copy camera as JSON**, in the menu of a right click in the 3D view, copies
the camera without taking a picture, as
`{"camera":{"x":120,"y":350,"z":165,"yaw":200,"pitch":12,"fov":70},"level":"Level 1","mode":"virtual_visitor"}`:
its `camera` is the one `get_3d_image` takes.

Through the [MCP server](MCP_SERVER.md), `list_screenshots` lists them,
`get_screenshot` returns one with its description, `describe_image` reads the
description of a picture given by its path, and `get_3d_image` with
`"screenshot":"<id>"` draws the home as it is now from the same place, at the
same size.

## 360 degree panorama

**File > Export > Export 360° panorama...** computes a picture of everything around
the virtual visitor (place him in the plan first) with the photo renderer, and
writes a folder with `panorama.jpg` and an `index.html` to look around in it:
drag to turn, wheel to zoom. The page contains the picture, so it opens with
a double click on any computer, without a web server; on a https web site it
also offers **Enter VR** in a headset. As it is one picture, it loads at once on any device,
whatever the size of the home - a light alternative to the 3D web page for a
heavy home. Sizes: 2048 x 1024 (a few seconds for a small home), 4096 x 2048,
and 4096 x 2048 at the best quality of the renderer, which is much longer.

## Room dimensions in one step

**Plan > Add room dimensions** adds the dimension lines that give the size of
each room of the level, as floor plans show them: inside the room, 25 cm from
its sides, without repeating a size (a rectangle gets one width and one
depth). With rooms selected, only those are dimensioned; lines that already
exist aren't added again, and the whole is one step of Undo. The assistant
and Claude have the same as `{"action":"auto_dimensions"}` (optionally
`"ids":["R1"]`).

## Implementation

- `HomeController3D.zoomCamera(steps)`, `zoomCameraToFit()` and
  `viewFromDirection(yaw, pitch)`; `TopCameraState.zoomCamera` holds the
  ratio. `HomeComponent3D` maps the wheel and the keys, `HomePane` the tool
  bar buttons (`createZoom3DButton`) and menus.
- `HomeController3D.viewFromStandardDirection(direction, higher)`;
  `TopCameraState.centerOnBuilding` leaves the garden out of the bounds the
  view turns around, `zoomCameraToBounds` places the camera from the shape of
  the view (`setViewAspectRatio`), `moveCameraSideways` and `elevateCamera`
  move the center of the aerial view. `HomePane.createStandardViewsButton`.
- `viewcontroller/RoomDimensions.createDimensionLines`,
  `HomeController.addRoomDimensions`.
- `viewcontroller/DollHouseView` chooses the walls; `Wall3D.setHiddenInView`
  and `HomePieceOfFurniture3D.setHiddenInView` leave them out;
  `HomeComponent3D.setDollHouseView`.
- `swing/PanoramaExporter` (spherical lens of `PhotoRenderer`).
- `HomeController3DZoomTest`.
