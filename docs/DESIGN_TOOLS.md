# Design Tools: Replace, Room Shapes, Styles, Report, Web Page

Tools added after comparing with similar programs (`docs/GAP_ANALYSIS.md`).
Most are also commands of the design assistant and of the MCP server
([Command reference](MCP_COMMANDS.md)), and each is one step of **Edit > Undo**.

| Tool | Menu |
| --- | --- |
| [Replace furniture in place](#replace-furniture-in-place) | **Furniture > Replace by the piece selected in catalog** |
| [Room shapes](#room-shapes) | **Plan > Add room from shape...** |
| [Decoration styles](#decoration-styles) | **Plan > Apply style to rooms...** |
| [Home report and budget](#home-report) | **Tools > Home report and budget...** |
| [Versions of a home](#versions-of-a-home) | **File > Versions...** |
| [Elevation drawings](#elevation-drawings) | **File > Export > Export elevation drawing...** |
| [3D web page to share](#3d-web-page-to-share) | **File > Export > Export 3D web page...** |
| [Menus for the commands](#menus-for-the-commands) | Garden, symbols, schedules, furnishing a room, doors, the sun, measures |

## Replace furniture in place

Select the pieces to replace in the plan or the furniture list, select the
one piece that replaces them in the catalog, then **Furniture > Replace by
the piece selected in catalog**. The new piece takes the place, the angle,
the elevation, the level, the visibility and the tags of the old one.

`{"action":"replace_furniture","ids":["F3"],"name":"<exact catalog name>"}`
(`"keep_size":true` keeps the size of the old piece).

## Room shapes

**Plan > Add room from shape...** adds a rectangle, L, T or U shaped room with
its walls from a few sizes, to the right of the plan and selected, ready to
be dragged in place.

![The dialog of room shapes](images/room-shape-dialog.png)

`{"action":"add_room_shape","shape":"L","name":"Living","x":0,"y":0,"width":600,"depth":500,"cut_width":250,"cut_depth":200}`

`width` and `depth` are the bounding box inside the walls. L cuts the top
right corner out; T cuts both bottom corners, leaving a leg of
`width - 2 x cut_width`; U cuts a notch in the middle of the top side. Walls
that already stand along a side aren't added twice.

## Decoration styles

**Plan > Apply style to rooms...** colors the floor, the ceiling and the wall
sides facing the selected rooms (or every room of the level): Scandinavian,
Modern, Industrial, Traditional, Coastal, Mid-century, Minimalist, Dark,
Earthy, Mediterranean. The floor gets a texture of the catalog when one is of
the material of the style - a wooden floor for a style with a wood floor -
and its plain color otherwise. Textures of the default catalog are found
whatever the language of the application. The other side of a wall shared with a room
that isn't styled is left alone.

![The dialog of styles](images/style-dialog.png)

The ground floor of the demo house in the Scandinavian style:

![A floor decorated with a style, from the top](images/view-top-ground.jpg)

`{"action":"apply_style","style":"Coastal","ids":["R1","R2"]}`
(`"textures":false` for plain colors; `list_styles` lists them).

## Home report

**Tools > Home report and budget...** shows the floor areas and
perimeters by room and level, the wall lengths and surfaces, the furniture
counts and prices, with **Copy** and **Save as text file...**. Roofs, slabs,
the ground and the other parts built for the house are listed apart from the
furniture, under *Building and site*.

### Budget

At the bottom of the report window, give unit prices - wall paint or covering
per m2 of wall side, flooring per m2, ceiling paint per m2, baseboard per m -
and a currency, then **Update budget**: the report ends with the cost of each
and a total that includes the furniture that has a price. The prices are
saved with the home. Wall surfaces count both sides of every wall and don't
deduct doors and windows, so the paint line is an upper bound.

![The home report with its budget](images/home-report.png)

`{"action":"set_unit_prices","paint":8,"flooring":35,"baseboard":6,"currency":"EUR"}`
(a negative value removes a price).

## Versions of a home

**File > Versions...** keeps named copies of the home in a folder beside its
file (`My home.sh3d.versions`). **Save a version...** stores the home as it is
now, without changing the file you work on. **Compare with now** tells what
changed since a version (levels, rooms, floor area, walls, furniture added and
removed). **Open in a new window** shows a version; to come back to it, save
it there under the name of the home. Versions are full copies: delete the
ones you no longer need.

## Elevation drawings

**File > Export > Export elevation drawing...** writes a SVG drawing (1 unit = 1 cm) of
the home seen from its front, back, right or left side, with its overall width
and height and the floors. A **section** distance cuts the home that far
behind its front and leaves out what stands before the cut, which shows the
inside. It is a schematic drawing: each wall, door, window and piece of
catalog furniture is the rectangle it fills seen from that side, not the
projection of its 3D model - a home made of large imported models comes out
as boxes. What the house modeling commands build is drawn with its real
shape: roofs and their dormers, slabs, pieces made of parts, walls cut to the
slope of a roof, and the ground around the home.

![The dialog of elevation drawings](images/elevation-dialog.png)

The demo house seen from the south:

![An elevation drawing](images/elevation-south.svg)

`{"action":"export_elevation","side":"south","path":"/home/me/front.svg","section":0}`

## 3D web page to share

**File > Export > Export 3D web page...** writes a folder (`<home>-3d-web`) with the
same walk-through and game mode as the preview. Browsers refuse to load a 3D
scene from a page opened from the disk, so the folder comes with its own way
to be seen, with **no web server to install**:

| On | Do |
| --- | --- |
| This computer, right away | **View it now** at the end of the export, or later **Tools > View 3D web page folder...** |
| Any Windows computer | Double-click **View in browser (Windows).bat** in the folder |
| Any Mac | Double-click **View in browser (macOS).command** (the first time: right-click > Open) |
| Linux, or a Mac from the Terminal | `sh view-in-browser.sh` in the folder |

A launcher starts a tiny web server with what the computer already has -
PowerShell under Windows, Python 3, Ruby or PHP under macOS and Linux - opens
the browser at the address it prints, and stops when its window is closed. It
shows this folder only, to this computer only, and installs nothing. So the
folder can be copied on a USB key or sent as a zip, and seen by someone who
has neither Sweet Home 3D nor a web site.

To share it as a link instead, put the folder on any static web host (GitHub
Pages, Netlify, your own server); with https, a headset gets the **Enter VR**
button. Anyone with the address sees the whole home. `README.txt` in the
folder says all this.

Things that may need a click: Windows may warn before running a `.bat` that
came from the Internet or from a zip (More info > Run anyway); a Mac asks
once to confirm a downloaded `.command`, and a file copied through Windows
may lose its permission to run - then use `sh view-in-browser.sh`.

The 360 degree panorama (`docs/VIEW_3D_NAVIGATION.md`) needs none of this:
its `index.html` contains the picture and opens with a double click.

## Studs of walls

A wall keeps where its studs are, so that the plan, the 3D view, the
elevation of a wall and the framing estimate show the wall as it was built.

1. Select one or more walls and choose **Plan > Building systems > Studs of
   the selected walls...**. Give the spacing (16 in, 24 in, 40 cm and 60 cm
   are one click away), the distance from an end of the wall to its first
   stud, and that end. Check **As built** when you measured them, and write
   in **Source** how: a stud finder, a photo of the open wall, the plans.
2. For a wall measured stud by stud, select it alone: type each distance
   and click **Add**, and check **Only the studs listed** to leave the
   regular studs out. **Reset to regular spacing** forgets them. The drawing
   at the top shows the wall from above with its openings and its studs.
3. Or find the studs in the plan: **Stud tool** in the same menu. Click a
   wall where a stud is - the distances to the two ends of the wall follow
   the pointer, by half a centimeter -, drag a stud to move it, right-click
   it or press Delete to remove it, and press Escape when it's done.

**Studs in the plan** draws them inside the walls: the ones that were
measured solid, the assumed ones lighter and outlined, blocking as a thin
line. With **X-ray walls in the 3D view** also on, the 3D view shows the
plates, the studs, the headers and the sills behind the walls. Nothing is
added to the furniture of the home for that.

The studs at the ends of a wall and beside its doors and windows are always
there: they follow the wall and its openings. Round walls have no studs.
The commands, what is stored and the limits are in
[Studs of walls](MCP_COMMANDS.md#studs-of-walls) of the command reference.

`viewcontroller/HomeWallStuds` holds the layout and computes the members;
`swing/PlanStudsPainter`, `swing/WallFraming3D`, `swing/WallStudsPanel` and
`swing/WallStudsTool` show and edit them (`HomeWallStudsTest`,
`WallStudsPlanTest`, `WallFraming3DTest`).

## Circuits, panels and devices

The circuits, the panels and the devices of the electrical system are changed
by hand in two windows of **Plan > Building systems**. Each change runs the
same command as the assistant or the MCP server would, as one step of
**Edit > Undo**.

**Circuits and panels...** shows the directory of a panel as the card of its
door: odd spaces at the left, even ones at the right, free ones in gray. A
double click on a panel in the plan opens it on that panel.

- A row tells the space, the circuit, what it feeds, the amperes and the
  poles of its breaker, its AFCI or GFCI protection, the count of its devices
  and their load in VA with the percent of the breaker. A bar under the load
  has a mark at 80 %; a circuit over it is red, and counted at the top.
- A breaker with two poles shows in its two spaces, tinted.
- To add a circuit, double-click the description of a free space and type
  what it feeds, or use **Add a circuit**. To change one, double-click a
  cell: its space (two numbers as `5/7` for two poles), its name, its
  description, its amperes, its poles or its protection. **Delete**, or the
  Delete key, removes the selected circuit; its devices stay, without circuit.
- Selecting a circuit selects its devices and its cables in the plan and in
  the 3D view, and highlights it in the plan. Select other devices in the
  plan, then **Assign the selected devices** puts them on it.
  **Route this circuit** joins its devices by cables from its panel.
- **Import a directory...** takes the lines of a directory typed or pasted,
  one breaker each: `1  Kitchen counter 20A`, `2/4  Heat upstairs 40A`, cells
  apart by tabs as copied from a sheet, or the JSON entries of
  `import_directory`. **Preview** tells what would be added and changed;
  **Apply** enters it once the preview was read.
- **Print / copy...** shows the card as a text in two columns, to copy or to
  print.
- **Add a panel...** asks its name, its main breaker and its spaces, then
  one click on a wall of the plan places it.

**Device properties...**, or a double click on a device in the plan, shows
one device: its name, its wall, its side, its distance from the start or the
end of the wall and its height; its cover plate, its gangs and the style of a
switch; its circuit (**New circuit...** adds one with the change), its load
in VA (empty for the usual one of its type) and its GFCI protection; its
status, its source and its notes. A switch lists the lights it controls, with
a list of the other lights to add and whether it is on; a panel has its main
breaker and its spaces. With several devices selected the window shows what
they share - height, cover plate, circuit, status - and gives what is chosen
to all of them. With one switch and lights selected, it shows the switch and
a button that gives it these lights.

**Highlight the circuit of the selected device** keeps the colors of the
devices and of the cables of a circuit over a halo and dims the other
devices and runs of the plan. The list **Highlight in the plan** of the
window of the circuits does the same. Escape in the plan, **No circuit** in
that list, or the menu item without a circuit selected, ends it. It is a
state of the plan: it isn't saved with the home and isn't a step of Undo.
## Elevation of a wall

**Plan > Building systems > Elevation of the selected wall...** - also in
the menu of the right button of the plan - opens a window on one side of the
selected wall, where what is on the wall and in it is seen and edited: its
doors and windows, the devices of the building systems as symbols at their
size and height, the runs in the wall in the color of their system, the
studs (as-built ones solid, assumed ones outlined), the plates, the headers
and the blocks. A ruler along the floor gives the distance from the left end
of the drawing and one at the side the height above the floor, both in the
unit of the preferences; a band and a dashed line mark the usual heights of
outlets (30 to 45 cm) and of switches (122 cm, 48 in).

- **The wall.** *Side A* and *Side B* show the left and the right side of the
  wall, each named by the room it faces. The arrows go to the next and to the
  previous wall around that room. The window follows the wall selected in the
  plan; *Pin this wall* keeps the wall shown. A change made in the plan, by
  an MCP client or by Edit > Undo shows at once.
- **The view.** The wheel zooms around the pointer, *Fit* shows the whole
  wall, dragging the background pans. The rulers stay in the window when the
  wall is larger than it. *Studs*, *Runs*, *Devices*, *Dimensions* and
  *Usual heights* choose what is drawn.
- **Select.** A click selects a device, a run, a stud or a block; a device
  or a run is selected in the plan and the 3D view too. Dragging a device
  moves it along the wall and up or down, by half a centimeter: it stops at
  the usual heights and at the height of the other devices, under or above
  them, and beside the closest stud with *Snap to studs*. Its distances to
  the two ends of the wall, its height, the closest stud and the closest
  door or window follow it. A double click opens its properties: type,
  label, distance from the left end, height, cover plate, switch, gangs,
  circuit, status and notes. Delete removes the selected device, stud or
  block.
- **Add device.** The button lists the types of devices that go on a wall by
  system, with their symbol and a search box; a click in the wall then places
  one on the side shown. Escape cancels.
- **Stud.** As the stud tool of the plan: a click in the wall adds an
  as-built stud, dragging moves one, a right click or Delete removes it. The
  studs at the ends of the wall and beside its openings stay.
- **Blocking.** Dragging from one stud to another adds a block at the height
  of the pointer in each space between studs that the drag crosses; a click
  adds one. A right click removes a block.
- **Measure.** Shift and a drag between two points gives the distance along
  the wall, the difference of height and the distance between them, without
  changing the home.

The line at the bottom of the window tells what the pointer does with the
tool it has. Each action is one step of Edit > Undo, whose keys work in
this window too, and a locked device isn't dragged. An action runs the command an
MCP client would send - `modify_device`, `add_device`, `delete`,
`set_wall_studs` - and `get_elevation_image` with `"wall"` returns the same
drawing, `list_wall_items` the same things as text
([Elevation of a wall](MCP_COMMANDS.md#elevation-of-a-wall)).

A run selected in this window shows a handle at each of its points that is
in the wall: dragging one moves that point along the wall and up or down, by
`modify_run`, as dragging it in the plan does. The run is then as built and
is no longer routed again.

Not there: a point of a run isn't added or removed in this window (the plan
does it), a device isn't moved to the other side of the wall or to another
wall by dragging, and round walls have no elevation.

`viewcontroller/HomeWallElevation` draws the wall for the window and for the
picture, and tells what it drew and where (`getItems`);
`swing/WallElevationEditor` is the window, `swing/WallElevationCanvas` its
drawing with the gestures, `swing/WallElevationDeviceForm` the properties of
a device (`WallElevationEditorTest`). `WallElevationCanvas.RunPointHandler`
gives the command that moves a point of a run; the window installs the one
that calls `modify_run`.

## Implementation

- `viewcontroller/AssistantDesignCommands` - `replace_furniture`,
  `add_room_shape` (`getShapePoints`), `apply_style` (`getStyles`).
- `swing/HomeDesignToolsView` - the dialogs, which run those commands.
- `WebXRPreviewPlugin.exportWebPage` - the web page export; `viewFolder`
  serves a folder with the server of the application;
  `tools/WebFolderLaunchers` writes the launchers (`WebFolderLaunchersTest`).
- `HomeReport` unit prices (`setUnitPrice`, stored as home properties),
  `HomeVersions`, `ElevationDrawing.createSVG`.
- `AssistantDesignCommandsTest`.

## Menus for the commands

What the design assistant and Claude do with commands can be done by hand
from the menus. Each item runs one change that **Edit > Undo** reverts.

| Menu | Item | What it does |
| --- | --- | --- |
| **File > Versions...** | Restore in this home | Replaces the levels and the items of the home by the ones of the version. The home as it is now is saved as a version first |
| **File > Export** | Export elevation picture... | A side of the building drawn square on from the 3D models, with its width and the heights of its levels, as a PNG file |
| **Furniture** | Open the selected doors and windows... | Turns their leaves by an angle; a negative angle opens the other way. Only models with hinges open |
| | Close the selected doors and windows | |
| | State > Place of the state... | Where the selected piece is in the state it shows, from its place of reference: right, front, up, angle, pitch and roll. See [Furniture states](FURNITURE_STATES.md) |
| | Opening of stairs... | Also in the menu of a right click on the piece, in the plan, the furniture list and the 3D view. The opening that the selected staircase cuts in the floors and the ceilings above it: its whole footprint, the steps that need headroom, a rectangle from its center or nothing; the heights between which it cuts; floors, ceilings or both. To draw the opening by hand, draw a room or a closed line in the plan, select it with the staircase, and choose its outline in the dialog; the room or the line can be deleted afterwards. The plan of a level draws the openings cut in its floor as dashed outlines named "opening". It is the [`set_cutout`](MCP_COMMANDS.md) command |
| | Furnish the selected room... | Places catalog furniture for a kind of room, clear of doors, windows and passages. A starting point to arrange by hand |
| **Plan > Garden** | Fence, Hedge, Path along the selected line... | Draw the line with **Plan > Create polylines**, select it, then choose the item and its sizes. A fence is chosen among the 63 styles of [Fences, walls and gates](MCP_COMMANDS.md#fences-walls-and-gates), each with its usual height and posts. The line may be deleted once used |
| | Planting bed in the selected line or room... | The same, for a closed line or a room |
| **Plan > Building systems** | Device palette... | The outlets, switches, lights, plumbing connections and registers by system, with a search box; **Place in the plan** puts one on the wall under the pointer at each click, with its distances to the ends of the wall. See [Building systems](MCP_COMMANDS.md#building-systems-devices-circuits-and-switches) |
| | Add a symbol... | On the selected wall at a distance from its start, or at the middle of the selected room, to move as a piece of furniture |
| | Outlets along the walls of the selected rooms... | At a regular distance, leaving doors free |
| | Rough-in of the selected rooms... | Shows the devices the usual rules would place in the rooms, then places them |
| | Connect the selected switches and lights | The switches turn these lights on; a click on a switch during a virtual visit does it |
| | Device properties... | The place, the cover plate, the circuit, the load and the notes of the selected devices, the lights of a switch, the size of a panel; a double click on a device in the plan shows them too. See [Circuits, panels and devices](#circuits-panels-and-devices) |
| | Draw a run... | The tab **Runs** of the palette: the system, the size, where it runs and the status of a cable, a pipe or a duct, then **Draw in the plan** and click its points. It snaps to the devices, to the middle of the walls and to right angles (Shift frees them); a double-click or Enter ends it, Backspace removes its last point, Escape gives it up. A run selected in the plan shows a handle at each point: drag one to move it, drag a segment to add a point, Delete removes the one clicked last, a double-click on its line shows its properties and its points. Runs that share a wall are drawn side by side, each in its lane, in the order of their systems: click the line of the one you want, its handles are on that line. **Run properties...** and **Split the run here** are in the menu of the plan |
| | Route the circuit of the selected device | The cables of a circuit from its panel, by `route_circuit` |
| | Elevation of the selected wall... | A window on one side of the wall: devices dragged along it and up or down with their distances, added from a list and removed, studs and blocks added, moved and removed, a ruler along the floor and one for the heights. See [Elevation of a wall](#elevation-of-a-wall) |
| | Studs in the plan | Draws the studs inside the walls at their size - as-built ones solid, assumed ones lighter - and the framing in the 3D view while **X-ray walls in the 3D view** is on. See [Studs of walls](#studs-of-walls) |
| | Studs of the selected walls... | Spacing, first stud, end they are measured from, lumber, as built or assumed, and for one wall the list of its studs, with a drawing of the wall that follows what is typed |
| | Stud tool: add, move and remove studs in the plan | A click on a wall adds a stud where it was found, dragging moves one, a right click or Delete removes it, Escape ends |
| | Circuits and panels... | The directory of each panel as the card of its door: its breakers, their circuits, their devices and their loads, to add, change, route, import and print |
| | Highlight the circuit of the selected device | The plan keeps the colors of the devices and of the cables of its circuit over a halo and dims the other systems; Escape ends it |
| | Plan preset, Legend of the devices in the plan | An electrical, low voltage, plumbing or HVAC plan over faded furniture, or a plan without devices; and the legend of the devices and of the lines of the runs |
| | Lock the devices and the runs, X-ray walls in the 3D view | Keeps the pointer from moving them, and shows the cables, the pipes and the ducts through the walls |
| | Check the systems, Panel schedule, Materials of the systems, Low voltage schedule | Advice about the devices and the runs, the breakers with their loads, the devices and the runs to buy, and the low voltage devices with their cables; each schedule with **Export as CSV...** |
| **Plan** | Measure the selection | One piece: the free space on its four sides. Two items: the distance between them. More: the size they take together |
| **3D view** | Sun and shadows... | The place, the date and the time of the sun with a calendar and sliders, its shadows and the false colors of the light ([Sun at a date and a time](VIEW_3D_NAVIGATION.md#sun-at-a-date-and-a-time)) |
| **Tools** | Check the plan... | The defects of the plan, with a button that fixes the ones that can be |
| | Schedules | Doors and windows, rooms, furniture and symbols as tables, each with **Export as CSV...**; and the marks (D1, W2...) written in the plan |
| | Framing estimate... | Studs, plates and headers of the selected walls or of all of them, for a budget |

The details of each one are in the [command reference](MCP_COMMANDS.md).
