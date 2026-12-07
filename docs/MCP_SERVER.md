# Connecting Claude to a Home (MCP server)

Sweet Home 3D can expose the home you are editing to Claude - Claude Desktop,
Claude Code, or any other [Model Context Protocol](https://modelcontextprotocol.io)
client running on the same computer. Claude can then describe the home, search
the furniture catalog, look at pictures of the plan and of the 3D view, and
edit the home with undoable commands. No API key is involved: the client talks
to Sweet Home 3D, not the other way round.

![The demo house, built through the MCP server](images/house-3d.jpg)

- [Set it up](#set-it-up)
- [What to ask](#what-to-ask)
- [Tools](#tools)
- [Ids and filters](#ids-and-filters)
- [Pictures](#pictures)
- [Security](#security)
- [When something goes wrong](#when-something-goes-wrong)
- [Implementation](#implementation)

Related pages: the [command reference](MCP_COMMANDS.md) lists every edit
command, and the [house modeling tutorial](HOUSE_MODELING_TUTORIAL.md) builds
the house above step by step.

## Set it up

1. Open a home and choose **Tools > Claude MCP server...**
2. Click **Start server**. The dialog shows `Running at http://127.0.0.1:47391/mcp`.

   ![The Claude MCP server dialog](images/mcp-server-dialog.png)

3. Connect Claude, once:
   - **Connect Claude Desktop** adds Sweet Home 3D to the servers of Claude
     Desktop (its `claude_desktop_config.json`, after asking; a copy of the
     previous file is kept beside it as `.before-sweethome3d`). Then quit
     Claude Desktop completely - from its icon near the clock too - and
     reopen it.
   - **Connect Claude Code** runs `claude mcp add --scope user sweethome3d ...`
     for you. If the `claude` command isn't found, click **Copy command** and
     run it in a terminal. Then start a new Claude Code session.
4. Ask Claude about the home: "what rooms does my home have?"

The two boxes of the dialog:

| Box | Effect |
| --- | --- |
| **Allow changes to this home** | Unticked, Claude can read the home and get pictures, but can't change anything nor write files |
| **Start this server each time a home is opened** | Skips steps 1 and 2 from then on. Otherwise the server stops when the home window is closed |

Claude doesn't need to be told anything else: on connection it receives the
instructions of the server, the list of tools and the reference of the edit
commands. If Claude is asked about the home while no server runs, the tools
answer that the server must be started.

Under Windows the place of the configuration file of Claude Desktop depends
on how it was installed (`%LOCALAPPDATA%\Claude-Data\claude_<id>`, the store
package folder, or `%APPDATA%\Claude`), so every one of these folders that
exists gets the entry.

### How the connection works

The buttons register a small program, the *bridge* (`sweethome3d-mcp` in the
packaged application, otherwise
`java -cp <jar> com.eteks.sweethome3d.swing.HomeMCPBridge`). Claude launches
it and talks to it on its standard input and output; the bridge forwards each
message to the server of the home, whose port and token it reads in the Sweet
Home 3D application folder. The registration therefore contains no token and
no port, and it stays valid from one session to the next.

It does contain the path of the application: **connect again after moving
Sweet Home 3D or installing a new version in another folder**. While Claude
runs, its bridge program keeps the application folder in use. Before
deleting or replacing that folder, quit Claude, or click **Release program
folder** in the dialog: the bridge programs stop within a few seconds, and
Claude shows Sweet Home 3D as disconnected until Claude is started again.

With several home windows, the bridge reaches the server started last. The
first server gets port 47391 and the next ones a free port shown in their
dialog; `-Dcom.eteks.sweethome3d.mcp.port=<port>` sets another fixed port.

Clients that take a URL can connect directly to `http://127.0.0.1:47391/mcp`
with the header `Authorization: Bearer <token>` (the token is in the file
`mcp-token`, see [Security](#security)):

```bash
claude mcp add --transport http sweethome3d http://127.0.0.1:47391/mcp \
  --header "Authorization: Bearer <token>"
```

## What to ask

Plain requests work; Claude chooses the tools.

| You ask | Claude uses |
| --- | --- |
| "What rooms does my home have, and how large are they?" | `get_home` |
| "Add a desk and an office chair to the study" | `search_catalog`, `apply_commands` |
| "Move the sofa 50 cm to the right" | `apply_commands` (`move`) |
| "Show me the kitchen" | `get_3d_image` with `"view":"inside"` |
| "Is anything wrong with the plan?" | `check_home`, then `fix_home` |
| "How much flooring do I need?" | `get_report` |
| "Add a hip roof with a dormer over the entrance" | `add_roof`, `add_dormer`, `get_3d_image` |
| "Make a walnut sideboard, 160 cm wide" | `create_furniture`, `get_3d_image` |
| "Here is a photo of the house: check the roof against it" | `get_3d_image` with `compare_with` |
| "Do my review notes" | `get_notes`, `apply_commands`, `update_note` |
| "Undo that" | `undo` |

Every `apply_commands` call is one step of **Edit > Undo** in the
application. Claude works better when it looks at what it did: ask it to
check its work with a picture.

## Tools

| Tool | What it does |
| --- | --- |
| `get_home` | Text description of the levels, rooms (area, extent, center), walls, furniture and selection, with ids. Optional filters `level`, `type`, `name`, `where` and `fields` |
| `list_catalog` | Categories and item names of the furniture catalog |
| `search_catalog` | Best catalog matches for a query (`doors_and_windows` to search doors and windows). The words of the query are compared with the words of the names: whole words (a plural "s" ignored), then names with a word that starts with a word of the query of 3 letters or more; a name of one or two characters, as a letter, only matches a word equal to it. The more words of the query a name has, the higher it comes. When fewer than 3 names match, the pieces whose category, tags or description have most of the words come after them. Pieces that share a name are listed with a handle between brackets (their catalog id, or the name and their rank as `Bookcase (3)`), which `add_furniture`, `get_catalog_image` and `preview_model` take as a name, alone or as the search prints it (`Bookcase ["eTeks#bookcase"]`). With no match, the answer says so |
| `search_textures` | Best texture matches, for the `set_texture` command |
| `get_catalog_image` | The pictures of up to 8 catalog pieces or textures, to choose between search results |
| `check_home` | Report of plan defects (unjoined walls, duplicates, rooms without door, doors out of walls or above the roof, walls beyond a setback...) and of [what shows in 3D](#checks-of-what-shows-in-3d) (roofs in rooms, walls over each other or above the roof, open two-story rooms, wall finishes) with ids, each an error, a warning or an info. Options `min_severity`, `ignore`, `ignore_tags`, `remember`, `forget` ([details](MCP_COMMANDS.md#checks-reports-and-exports)) |
| `get_report` | Floor areas and perimeters by room, wall lengths and surfaces, furniture counts and prices |
| `get_plan_image` | PNG picture of the 2D plan of a level, or of a part of it enlarged `layers` draws over one picture the ground colored by its `slope`, its `contours`, the crowns of the `trees` with their species, the `fences` colored by style and the `ceilings` (the rooms of the level colored and labeled by the height of their ceiling, the ones without a ceiling of their own in grey, and the gaps between ceilings in red) and the `openings` (the outline of what stairs and other pieces cut in the floors of the level, with the id of the piece); `legend`, `scale_bar` and `north_arrow` add them, and `annotate` draws marks that aren't kept in the home |
| `get_3d_image` | PNG picture of the home in 3D (see [Pictures](#pictures)) `exclude_tags`, `include_tags` and `hide_ids` leave items out of one picture (`"exclude_tags":["tree","shrub"]` shows a house past its trees), `"xray":true` draws the generated trees pale and seen through, `season` draws them in another season, `cutaway` leaves out what stands above a height, `"xray_walls":true` draws an X-ray of the building systems (walls seen through, no floor, ceiling or roof, the runs thick in their colors; `highlight_circuit` and `studs` add to it, see [the commands](MCP_COMMANDS.md#building-systems-devices-circuits-and-switches)), and `camera` also takes a place and angles `{"x","y","z","yaw","pitch","fov"}`. `"states":{"F12":"reclined"}` draws pieces in another of their [states](FURNITURE_STATES.md). With `view` and `target`, the trees and the furniture the camera stands in or that are on its line to the target are left out and listed; `"occluders":"keep"` draws them. None of them changes the home `date` and `time` light one picture by the sun of that moment, and `"photo":"PH1"` draws it from where a photo was taken, beside the photo |
| `get_3d_info` | The camera, the stored points of view, the levels, the views and the renderers `get_3d_image` accepts. With `"navigation_log":true`, the last moves of the pointer that turned the camera in the 3D view of the user and the jumps found among them (`count` moves, 120 by default) |
| `help` | Every command of `apply_commands` by area with a line on each; `"command":"add_fence"` gives the syntax of one command and the commands related to it, `"search":"gate"` finds a word |
| `get_capabilities` | The version, what it has (styles of fences, types of gates, coordinate systems, formats) and its limits |
| `get_sun_study_image` | One picture of the home at several hours of a day, or at several dates of a year, with the shadows of the sun ([below](#sun-study)) |
| `sun_study` | Opens or closes your window **Sun and shadows**, plays its animations, and chooses the renderer and the shadows of the 3D view on screen ([below](#sun-study)) |
| `export_blender` | Writes the model and a Blender scene script in a folder, for a high quality render |
| `get_notes` | The review notes pinned to walls, furniture and rooms during a visit ([Review notes](REVIEW_NOTES.md)) |
| `update_note` | Marks a note done with a reply, or deletes it |
| `apply_commands` | Runs a list of edit commands as one undoable change and returns a summary with the ids of what was created ([Command reference](MCP_COMMANDS.md)). `"file":"<absolute path>"` runs the commands of a JSON file instead, up to 2000. A command that fails is named by its number and doesn't stop the others, unless `"stop_on_error":true` |
| `undo` / `redo` | Undoes or redoes the last change, or the last `steps` changes |
| `get_history` | The changes undo and redo would revert or apply again, yours and Claude's |
| `get_changes` | What you added, deleted or modified by hand since Claude last asked |
| `get_elevation_image` | A picture of one side of the building drawn square on, with its dimensions, or one side of a wall with its devices, its runs and its studs ([below](#elevations)) |
| `save_version`, `list_versions`, `compare_versions`, `restore_version` | Versions of the home ([below](#versions-and-saving)) |
| `set_view` | How the 3D view shows on the screen of the user, to start a walkthrough for them: `fullscreen` (true or false) and `minimap` (true, false, or `on`, `corner` and `size`). See [Full screen and the map of the virtual visit](VIEW_3D_NAVIGATION.md#full-screen-and-the-map-of-the-virtual-visit). `get_3d_info` tells the state of both |
| `list_screenshots`, `get_screenshot`, `describe_image` | The [located screenshots](VIEW_3D_NAVIGATION.md#located-screenshots) the user took in the 3D view: each picture with its camera and what was under the pointer. `get_screenshot` takes an `id` (or `latest`), `describe_image` the `path` of a `.png` or `.json` file |
| `save_home` | Saves the home in its file if you allowed it, or writes a copy in a new file |
| `list_homes`, `open_home`, `new_home`, `switch_home` | The homes open in the application, and which one Claude works on |
| `new_home` with `"scratch":true`, `close_home` | A scratch home to try things out, which doesn't take the connection over (see [Scratch homes](#scratch-homes)) |
| `inspect_room` | Six pictures of a room from its middle, looking up at its walls and its ceiling |
| `export_home` | Writes the home as PDF, SVG, OBJ, glTF (`glb`, in meters, with the georeference of the home), CSV, a 3D web page or a 360 degree panorama |
| `add_note` | Pins a review note to an item or a place |
| `start_visit` | Opens the game mode or the walk-through in your browser; E (game) or Enter (walk-through) uses the door, the switch, the light or the piece with states the visitor looks at |

The tools don't reach the network unless you tick **Allow web services
(elevation, parcels, OpenStreetMap, aerial pictures)** in the dialog. With it,
`fetch_elevation`, `import_osm`, `import_parcels` with a `url` and
`set_basemap` ask the USGS, OpenStreetMap, a county parcel server or a map
server for data around the home: the corners of the area asked are sent to
that service, and nothing else of the home
([GIS files and web sources](MCP_COMMANDS.md#gis-files-and-web-sources)). The
box is unticked each time the application starts.

They write the file of the home only if
you tick **Allow saving this home in its file, and replacing files** in the
dialog; without it, saving stays your decision (**File > Save**) and Claude
can only keep versions and write copies in new files.

![The plan with the slopes, the contour lines, the crowns of the trees and the fences drawn over it](images/plan-layers.jpg)

## Versions and saving

*"Save a version before you move the kitchen."* - *"What changed since this
morning?"* - *"Go back to the version before the new roof."*

| Tool | What it does |
| --- | --- |
| `save_version` | Saves a copy of the home with a `label` (or `name`) in the folder of versions beside its file, the one of **File > Versions...**. The home and its file don't change. The label is kept in the name of the file, up to 150 characters: commas and parentheses are kept, what a file name can't hold (`: / \ ? * " < > \|`) becomes a space, and the answer says when a label was shortened. The label given still designates the version |
| `list_versions` | The versions, the most recent first, numbered from 1 |
| `compare_versions` | From a `version` (its number or a part of its label) to the home now, or to another version (`with`): counts and areas, then the items added, removed, moved, resized or renamed, with their ids. `"picture":true` adds both states side by side It ends with what changed on the site: trees added, removed or changed, fences, and the earth moved |
| `restore_version` | Replaces the levels and the items of the home by the ones of a version, as **one change that undo reverts**. The state before it is saved as a version first (`"keep_current":false` skips that). The file of the home isn't written |
| `save_home` | Saves the home in its file: needs **Allow saving**. With `"copy_to":"<path>.sh3d"` it writes a copy in a new file instead, and the home keeps its file and its unsaved state |

![A version at the left, the home now at the right](images/compare-versions.jpg)

A home needs a file before it can have versions: save it once yourself.
Replacing a file that exists (`"replace":true`) needs **Allow saving** too.
To let Claude try something on a copy: `save_home` with `copy_to`, then
`open_home` on the copy.

`open_home`, `new_home` and `switch_home` open or choose a home in its own
window of Sweet Home 3D; from the next call Claude reads and edits that one,
with the same permissions. The home open before stays open. Ids belong to
their home, and start again at F1, W1, R1 in each home.

Three safeguards keep the commands meant for a home out of another one:

- When you close the window of the home Claude works on, the server of
  another open home takes its place. The first tool call Claude makes after
  that isn't run. Its answer says that the home changed, names the home the
  connection now reads and edits, and asks for `get_home` before any id is
  used. The same happens after Sweet Home 3D was started again. `list_homes`,
  `open_home`, `new_home`, `switch_home`, `help` and the catalog tools are
  answered as usual.
- The answer of `apply_commands` ends with the home it edited:
  `Home edited: "C:\...\house.sh3d".` When the commands only read the home
  (`describe_item`, `headroom`, `check_home`...) or moved the camera, it ends
  with `Home: "C:\...\house.sh3d" (no item of it was changed).` instead.
- `apply_commands` takes an optional `"home"`: a part of the file name of the
  home the commands are meant for, or `"unsaved"` for a home never saved. When
  the home of the connection is another one, nothing is run.

`get_changes` lists what you did by hand between two calls of Claude - a
wall you drew, a sofa you moved - with ids. When there are such changes, the
answers of `get_home`, `apply_commands`, `check_home`, `undo` and `redo` end
with a note that says so.

### Scratch homes

`new_home {"scratch":true}` creates an empty home in its own window to try
things out: a model to import, a roof to shape. Unlike `new_home`, it doesn't
take the connection over:

- The answer gives its name, `scratch-1`. The connection stays on your home.
- A call reaches the scratch home only when it names it:
  `{"home":"scratch-1", ...}` among the arguments of `apply_commands`,
  `get_home`, `get_3d_image`, `undo` or any other tool, except the ones that
  choose the home of the connection.
- Its ids are its own and start at F1, W1, R1.
- It's never saved, and closing it asks nothing. It's closed by
  `close_home {"home":"scratch-1"}`, when the session of the client ends, or
  after 30 minutes without a call (the system property
  `com.eteks.sweethome3d.mcp.scratchIdleMinutes` changes that delay).
  `save_home` with `copy_to` and `"home":"scratch-1"` keeps a copy.
- Four scratch homes at most are open at a time.
- When the server is set to start with each home, a scratch home doesn't
  start a server of its own, so the program launched by Claude keeps talking
  to your home.

On any tool, `"home"` may also be a part of the file name of the home the
call is meant for, as on `apply_commands`: nothing is run when the home of
the connection is another one.

## Exports

`export_home` takes a `format` and a `path`:

| Format | Writes |
| --- | --- |
| `pdf` | The pages of **File > Print to PDF**: plan, furniture list, 3D view |
| `svg` | The plan of the selected level |
| `obj` | The 3D model, with its `.mtl` file and its textures beside it |
| `csv` | The furniture list for a program: the `id`, `name`, `level`, `x`, `y`, `elevation`, `angle`, `width`, `depth`, `height`, `visible` and `tags` of each piece, lengths in cm and angles in degrees, the unit in the header (`x_cm`, `angle_deg`). `"units"` gives `m`, `mm`, `in` or `ft`; `"columns":[...]` chooses the columns, with `catalog_id`, `description`, `movable`, `door_or_window` and `created_by` too. The **Export to CSV format** menu item of the window writes the columns and the unit of its furniture list instead |
| `web_page` | A new folder with the 3D visit for a browser, in the folder `path` |
| `panorama` | A new folder with a 360 degree picture from the place of the virtual visitor and its page, in the folder `path` (`width` from 1024 to 8192) |

A file that exists is replaced only with `"replace":true`. Pictures are made
by `get_3d_image` and `get_plan_image`, elevation drawings in SVG by the
`export_elevation` command, schedules in CSV by `export_schedule`, and a
Blender scene by `export_blender`.

## Ids and filters

`get_home` gives every item an id: `F12` furniture, `W3` walls, `R5` rooms,
`L2` levels, `P1` lines of the plan (property lines, setbacks, easements).

```
- Levels (3), from the lowest:
    - L3 "Terrain" at -170 cm, height 169, floor thickness 1: 0 rooms, 0 walls, 1 piece of furniture
    - L1 "Ground floor" at 0 cm, height 250, floor thickness 12: 6 rooms, 18 walls, 41 pieces of furniture (selected: new items go here)
    - L2 "First floor" at 262 cm, height 250, floor thickness 12: 6 rooms, 21 walls, 21 pieces of furniture
- Rooms (12), total floor area 167.72 m2:
    - R1 Living room: 25.2 m2, x 0 to 600, y 0 to 420 cm, center (300, 210) [Ground floor]
    - R2 Kitchen: 15.96 m2, x 620 to 1000, y 0 to 420 cm, center (810, 210) [Ground floor]
```

An id belongs to its item for good: it is a number given once and stored in a
property of the item (`assistantId`), saved with the home. Deleting an item
doesn't change the ids of the others, and its id isn't given to another item
afterwards. Items added by a call get their id at the end of it, and the
answer of the commands that build something names it. The internal id of an
object (`HomeObject.getId()`, shown by `describe_item`) is accepted too.

`get_home` lists every room and wall but only the first 80 pieces of
furniture. Its filters return a part of a large home, with the same ids:

| Argument | Values |
| --- | --- |
| `level` | An id for one level, or a name for every level with it |
| `type` | `rooms`, `walls`, `furniture` (with doors and windows) or `doors_and_windows`, several separated by commas |
| `name` | Only the rooms and furniture whose name contains this text; `Pine\|Oak` for either |
| `where` | The same criteria as the commands: `{"level","tag","name","type","bbox":[x1,y1,x2,y2]}`. `bbox` keeps the items entirely inside the box; with `"bbox_mode":"intersects"` it keeps the ones the box touches, and `"at":[x,y]` keeps what stands at a point. The answer is a flat list of the items that match them all |
| `fields` | With `where`, what to list of each item: `name`, `position`, `size`, `level`, `elevation`, `angle`, `tags`, `type`, `area`, `points`, `color`. For walls also `height` (with the height at the end of a sloped wall), `height_at_end`, `thickness`, `start`, `end`, `left_color`, `right_color`, `joined`; for rooms `floor_color`, `ceiling_color`, `ceiling_height`, `floor_visible`, `ceiling_visible`, and `elevation` (the one of their level). The id is always given |

```json
{"where":{"bbox":[-600,800,1900,1500],"name":"Pine|Oak"},"fields":["name","position"]}
```

A filtered description lists up to 500 pieces. A level is listed with what it
holds, `EMPTY` if nothing, and a note when other levels share its name. A room
is followed by `ceiling hidden` or `floor hidden` when it isn't drawn in 3D,
and a tilted piece by its `pitch` or `roll`.

## Checks of what shows in 3D

`check_home` reports the defects of the plan (walls that don't meet,
duplicates, doors out of walls...) and the ones that only show
when you walk through the home in 3D. Each one names its items by id.

| Type | Severity | What is reported | `fix_home` |
| --- | --- | --- | --- |
| `roof_in_room` | error | A roof, its overhang, its gutters or its downspouts are inside the outline of a room, under its ceiling: the roof of a one-story wing in a two-story room, a porch roof that goes 20 cm into a foyer. Also told when the roof passes the wall at the height of the ceiling and its underside shows under it. The message gives the side of the room, how far the roof comes in, and the number of the edge of the roof to stop at the wall | Cuts the roof along the walls of the room, its shape kept (as `clip_to_rooms`). A room whose cut would unbuild a dormer is skipped and named |
| `overlapping_wall` | error | Two walls of a level drawn over each other for more than 10 cm, their middle lines within half a thickness, with their heights when they differ | Yes, when one covers 80 % of the other: the taller one is kept (the longer one at equal heights), put on the line of the other one if that one follows the axes of the plan and it doesn't, and made as long as both. Walls that share only a part of their length need a decision |
| `door_misaligned` | warning | A door or a window turned by more than 1 degree from its wall, or more than a quarter of the thickness of the wall away from its middle line and out of one of its faces | Yes: it's turned along the wall, and brought back on its middle line if it came out of a face |
| `wall_above_roof` | warning | A wall whose top passes the top of the roof it stands under by 2 to 120 cm, unless it's the wall of a taller part of the building | Yes: `fit_walls_to_roof` is run for exactly those walls |
| `furniture_above_ceiling` | warning | A piece of furniture that reaches higher than the ceiling of its level or, in the room it stands in, than the ceiling where it slopes (`ceiling_slopes`, a ceiling that follows the roof) or was lowered, or than the roof over it: a wardrobe against a knee wall comes out of the ceiling, then of the roof. Told when its middle or two of its corners pass it by more than 5 cm; not for doors, windows, stairs, plants, devices, parts of the building nor rooms outdoors | No |
| `tiny_wall`, `duplicate_wall` | warning | A wall too short to be seen, or drawn over another one | Yes: it is deleted, and the walls it joined are joined to each other in the same step |
| `open_two_story_room` | warning | A room higher than its level, on a side of its outline where the wall and the walls of the floors above stop under its ceiling. An overlook and the low walls inside the open space aren't reported | Yes: the wall is raised to the ceiling of the room |
| `ceiling_gap` | warning | A place less than 2 m wide between ceilings, inside the home, that nothing closes: no ceiling at any height, no slab, no floor of a room above, no wall up to the ceilings, no room that hides its ceiling or follows the roof on purpose. The roof or the sky shows there: the top of stairs that no room covers, or a strip between a room upstairs and a taller room beside it. The answer gives its area, its outline, the roof seen, the ceilings around it with their heights, and what is under it. Gaps under 0.05 m2 or 3 cm wide aren't reported | Yes: a ceiling without room is added over it, at the height of the ceilings around it (the lowest if they differ) |
| `wall_below_ceiling` | warning | A straight wall between two rooms of its level that stops 2 to 60 cm under their ceilings: the rooms are open to each other over it. Also the wall of one room whose top slopes down under its ceiling. A partition inside one room that stops 2 to 60 cm under its ceiling is reported too, unless stairs or an other piece stand over it or `modify_wall` tagged it with `"half_wall":true`. Not reported: a wall more than 60 cm under the ceiling (a low wall), a wall of a room outdoors or of a room higher than its level (see `open_two_story_room`) | Yes: the wall is raised to the lower ceiling |
| `floor_underside_visible` | warning | A part of a room higher than its level (0.05 m2 or more) lies under the floor of a room of a level above: the underside of that floor shows there in place of the ceiling of the tall room | No: take that part out of one of the two rooms |
| `plant_in_room` | warning | The crown of a tree or a shrub that stands outdoors (about a third of its width around its trunk) comes 0.2 m2 or more into a room indoors, at the heights of that room | No: move it or make it narrower |
| `wall_end_unjoined` | warning | The free end of a straight wall stops 0.5 to 12 cm short of the side of the wall it runs to: the face of its end and the gap show | Yes: the wall is lengthened into that wall |
| `stale_join` | warning | An end of a wall is joined to a wall more than 1 cm from it, so the corner drawn between them is wrong. Two walls joined to each other are reported once | Yes: the join is dropped |
| `wall_top_in_floor` | warning | The top of a level wall is between 0.5 cm under and 3 cm above the floor of a room of another level, over 300 cm2 or more where no wall of that level stands on it: it shows as a stripe across the floor | Yes: the wall is lowered 1 cm under the floor |
| `floor_hidden_over_room` | info | A room hides its floor over 1 m2 or more of rooms of a level below whose ceiling is under it: those rooms show from it. Not over a room open on two stories | No: show the floor |
| `furniture_through_ceiling` | warning | A piece of a level hangs 2 to 60 cm under the ceiling of a room of a level below, over 200 cm2 or more of it, as a chimney box. A piece tagged `roof` counts when 40 % of its box is over the room | No: raise it |
| `under_floor_outdoors` | warning | A piece that isn't part of the structure stands under the floor of a deck or a porch and comes through it | No: put it on that floor |
| `railing_unsupported` | warning | A third or more of a railing built by `add_railing` stands over no floor, wall top nor piece top at the height of its foot (stair railings aren't checked) | No: bring the floor up to it |
| `door_above_floor` | warning | The bottom of a door is more than 5 cm above the floors, the slabs and the ground at both of its sides | No: lower it |
| `room_wall_gap` | warning | A side of a room runs along walls over most of its length and stops 2.5 to 8 cm short of the face of one over a fifth of it or more, as along a slanted wall: no floor nor ceiling is drawn in the wedge. Thinner wedges aren't reported | No: move the points of the room |
| `stair_headroom` | warning | Steps of stairs made by `add_stairs` have less than 203.2 cm (6 ft 8 in) under the floor of a room of the level above, over 500 cm2 or more that the opening of the stairs leaves closed | No: `set_cutout` with `"mode":"headroom"` |
| `cutout_empty` | info | A piece 150 cm high or more with an opening (a staircase) stands under rooms, and its opening cuts no floor and no ceiling, as one whose `top` stops under the floor | No |
| `downspout_off_wall` | warning | A roof built by `add_roof` with gutters, default downspouts and an overhang of 15 cm or more, whose model dates from a version that put the downspouts at the start of each gutter, under the corners of the overhang | Yes: the roof is built again, with its downspouts against the walls |
| `dormer_open_below` | warning | A dormer of a roof built by `add_roof` opens on a room of the level of the roof, and 0.25 m2 or more between the walls of the dormer have neither the floor of a room nor a wall: the rooms below show from there | No: bring the room up to the walls of the dormer |
| `dormer_seam` | warning | The front wall and a side wall of a dormer don't meet at their corner in the model of a roof built by an earlier version: the outside shows through a slit as high as these walls. The corners where walls of the home cut the roof aren't looked at | Yes: builds the roof again as it is (as `modify_roof` with `"rebuild":true`) |
| `roof_seam` | warning | A roof built by `add_roof` has a dormer whose roof is thinner than its own, and its model was built by a version that didn't join their undersides along the valleys where their tops meet: the sky shows from the rooms under these valleys, through the roof and through the ceilings that follow it. Or a roof cut by walls was built by a version that left its end open along them: above a wall fitted up to its underside, the inside shows through a slot as high as the roof is thick | Yes: builds the roof again as it is, with the ceilings that follow it |
| `roof_end_open` | warning | An end of a roof built by `add_roof` has no wall of its own (an edge along a taller wall, a gable of a roof built with `"gable_walls":false`, the front of a dormer at a wall that clips the roof, a side where walls cut the roof), and over 20 cm or more the walls under it stop more than 3 cm under its underside, where no other roof passes: the inside shows from outside. An end under the box of a roof that `add_roof` didn't build (a piece with the tag `roof`, a roof of `auto_roof`) isn't reported. The message gives the ends of the open part, its height and the wall under it; it is fixable only when the roof passes over the line of that wall, where `fit_walls_to_roof` can raise it | Yes: raises the wall under it to the roof (`fit_walls_to_roof` with `"raise_only":true`), or gives the roof its gable walls when no wall stands there |
| `duplicate_id` | warning | Items of the file of the home had the id of another item, as the parts of a wall cut by a version before 7.42 that gave its id to both. When the file is read, each one gets an id of its own, and a wall joined to that id is bound to the wall with an end at its own end: joins that were lost at each opening now stay | Yes: acknowledges it. Saving the home writes the new ids |
| `wall_seam` | warning | Two straight walls of different levels stand in line, less than a centimeter beside each other's line, and one stops 0.05 to 2.5 cm before the other one starts, where both rise over 30 cm or more: a line shows between them, as between a wall two stories high and the wall of the level above that goes on from it. The walls of one level are joined by `wall_gap` | Yes: lengthens the shorter wall up to the end of the other one |
| `roof_pieces` | info | Roofs are pieces of furniture with the tag `roof` and "roof" in their name, not built by `add_roof` nor `auto_roof`: the gaps between such a piece, the walls and the panels of its gables aren't measured | No: `adopt_roof` with the pieces of a roof replaces them by a roof that the checks measure |
| `ceiling_seam` | warning | Two rooms of a level whose ceilings are at the same height have sides that run along each other 0.1 to 4 cm apart over 30 cm or more, with no wall between them: a line shows between their ceilings and between their floors, as in an open space drawn as several rooms | Yes: moves the shorter side onto the other one. The rooms keep their names and stay two rooms |
| `ceiling_through_wall` | warning | The outline of a room passes a wall of its level by 1 to 30 cm, over 30 cm or more, into a room whose ceiling is at another height: its ceiling shows as an edge there | Yes: brings the outline back to the middle of the wall |
| `room_open_side` | warning | 20 cm or more of a side of a room indoors that nothing closes down to its floor: no wall of its level, no wall of another level from its floor up, no room people stay in behind (an attic or a crawl space doesn't count), no room below that it overlooks, no roof that comes down to the floor, no front or side of a dormer where the roof it stands on is no more than 15 cm above the floor (higher, the space under the roof beside the dormer shows under that wall), no door, railing, fence nor stairs. Also told when the walls along the side are on another level and start above the floor of the room, as around a garage whose floor is lower: the band under them is open. A room open on more than a quarter of its outline was drawn without walls and isn't reported | No: lengthen the wall named, or add one |
| `rooms_overlap` | warning | Two rooms of a level whose floors show are drawn one over the other on 150 cm2 or more out of the body of the walls. On a strip a few centimeters wide, the outline of one goes through the wall between them, and its ceiling or its floor shows in the other one | No: bring the outline back with `modify_room` |
| `wall_jog_open` | warning | Two walls of a level in the same direction end side by side, one going on where the other one stops, farther apart than their thickness and 80 cm at most, and no wall stands between their ends: a slot is open on all their height. A slot that only joins two parts of a space that walls enclose, as the cavity of a double wall closed at its ends, isn't reported: the space between the walls must lead to a room or to the outside | No: add a wall between the two ends |
| `wall_cavity_open` | warning | Two walls of a level run side by side 1 to 15 cm apart, and at the end of one of them no wall crosses the gap, which opens on a room indoors: what is between and behind them shows. A gap that opens on a space that walls enclose isn't reported | No: add a wall across the gap, or lengthen the wall that meets the end |
| `finish_band_crosses_roof` | warning | A finish of a wall side that changes with the height (`left_finish`, `right_finish`) stops 3 to 80 cm above or under the line where a roof meets the wall 20 cm or more under its top: a band of the finish of the room shows above the roof, or the outside finish starts in the room | No: give that finish `"to":"roof"` |
| `ceiling_wall_slit` | warning | The ceiling that a room got with `"ceiling":"follow_roof"` was built by a version that didn't close it down to the walls that stop 60 cm or less under it, and such walls leave 500 cm2 or more of slits | Yes: the ceiling is built again, closed down to these walls |
| `ceiling_above_roof` | warning | The ceiling of a room, or a slab used as a ceiling, passes the roof that covers it: it shows from outside. A room whose ceiling follows the roof (`"ceiling":"follow_roof"`) isn't tested: it is under the slopes by design | No |
| `roof_at_ceiling` | info | A roof within 3 cm of a ceiling over a quarter of it or more: they show through each other | No |
| `wall_outside_finish_indoors` | warning | A side of a wall that faces a room indoors has an outside material. An attic or a crawl space left as it was built isn't reported: a room that shows no ceiling and whose name has "attic" or "crawl space", or a room that `modify_room` got with `"unfinished":true` | No |
| `wall_inside_finish_outdoors` | info | A side that faces the outside, or a room outdoors, has a color or a texture used in the rooms, in a home where most of the outside has a material of its own | No |
| `wall_side_unpainted` | info | A side that can be seen has no color and no texture, in a home where 30 % of the sides or more are painted | No |

How these are decided:

- **The ceiling of a room** is at the height given by its property
  `com.eteks.sweethome3d.ceilingHeight` (cm above its floor), otherwise at the
  top of its level if it shows its ceiling, otherwise at the lowest slab of
  `add_slab` above it. A room that hides its ceiling under nothing is taken
  as open to the roof and isn't checked.
- **A roof in a room or a ceiling above the roof.** Both are a roof lower
  than the ceiling inside the outline of the room. When the roof covers less
  than half of the room, it's a roof that comes in; otherwise it's the roof
  of the room, and the ceiling is the one out of its place.
- **A wall of a taller part of the building** isn't a wall above the roof.
  These are left out:
  - a wall that passes the roof by more than 120 cm, or that stands on a
    floor above it;
  - a wall that a wall of a level above continues;
  - a wall of a room whose ceiling is higher than the roof where they meet,
    when that roof doesn't cover the room 60 cm behind the wall, or when the
    ceiling is higher than the top of the whole roof: the two-story wall that
    a one-story roof runs into.
- **The roof a wall stands under** is the one over most of its length. A
  roof over less than 40 % of the part of the wall that roofs cover, as the
  overhang of a porch roof across the end of a garage wall, isn't compared
  with it.
- **What a side of a wall faces.** Three points 12 cm away from the face are
  looked for in the rooms of the level of the wall, then in the rooms of the
  other levels that stand in front of 50 cm of the height of the wall or
  more: the two-story room that a wall of the floor above looks into, or a
  garage whose floor is lower. A side that faces no room faces the outside if
  the other side of its wall faces a room; the walls that face no room at all
  (garden walls) are left out.
- **A room is the part of its outline that its walls bound.** A room may be
  drawn larger than the walls around it, as a bay whose outline runs outside
  its angled walls. The walls of its level are taken out of its outline: the
  room is the part that remains where its middle is, with the parts that a
  door or an opening in a wall joins to it. The strip beyond the walls isn't
  the room, so the siding on the outer side of the walls of the bay doesn't
  face it. No rule depends on the length of a wall: a return of 30 cm whose
  brick side stands in a garage is reported.
- **A room outdoors** counts as the outside: siding or brick is right on the
  sides that face it, and the paint of the rooms isn't. A room is outdoors
  when, in this order:
  1. its property `com.eteks.sweethome3d.outdoor` says so. `modify_room` sets
     it with `"outdoor":true` or `false`, and removes it with `null`;
  2. otherwise it is indoors if it has a ceiling (one that shows, a
     `ceiling_height`, a ceiling that follows a roof, a slab over it) or the
     floor of a room of a level above over it;
  3. it's outdoors if a roof covers it and leaves nowhere 150 cm to stand: a
     room drawn at the place of a bay roof or a porch roof;
  4. it's outdoors if a quarter of its outline or more is open: no wall of
     its level along the side, no other room of its level behind it, and no
     roof that comes down to less than 150 cm above the floor there (the
     eaves of an attic close its sides);
  5. it's outdoors if walls close it and none of the roofs of the home covers
     it (a courtyard);
  6. otherwise its name tells: porch, deck, patio, terrace, balcony, veranda,
     yard, garden, lawn, driveway, walkway, courtyard, carport, pergola.
- **The finishes a room sees** on a side are the ones between its floor and
  its ceiling. From the foot of the wall up: its baseboard, if it has a color
  or a texture of its own, then the finishes by height (`left_finish`,
  `right_finish`), then the finish of the side itself. A baseboard or a
  finish as high as the ceiling of the room is the finish of that side for
  the room, whatever the side has behind it or above the ceiling: homes made
  before 7.34 often paint the lower part of a two-story wall with a baseboard
  275 cm high. An outside material in what the room sees is reported, with
  the height it starts at when a baseboard or a finish stops under the
  ceiling. A finish with a sloped top (`"to":"roof"`) counts up to its higher
  end: what is above it is over the roof that meets the wall.
- **Sides that nobody sees** aren't reported and don't count as the outside
  of the home: a side with another wall less than 45 cm in front of it (the
  cavity between two walls drawn side by side), and a side that faces an
  attic or a crawl space, a room that shows neither floor nor ceiling.
  So are three kinds of sides that face no room: a side in the body of
  another wall (a stub drawn at the end of a wall); the wall at the end of
  the cavity between two walls, when they leave less than 45 cm between them
  5 and 20 cm in front of it; and the back of a knee wall, a side that a roof
  passes over 15 cm in front of it and still covers 60 cm in front of it,
  with a room indoors of a level below under both places. No length of wall
  decides: a short wall that faces a room is judged as the others.
- **A side that shows over a lower roof**, more than 30 cm of it above the
  roof 15 cm in front of it, is a part of the outside of the home whatever
  rooms are around it, and is reported as facing "the outside above the roof
  F#": the wall of a taller part of the building seen over the roof of a
  lower one.
- **A space without room between rooms**, as a closet under stairs that was
  drawn with its walls only, isn't the outside: from 25 cm in front of the
  side, rooms indoors are met within 3 m in two at least of the directions
  straight ahead, left and right. An unpainted side there is reported as
  facing such a space.
- **A low wall inside a two-story space** doesn't leave the room open: the
  room behind it is open to the same height, or, behind a closet or stairs
  drawn without a room, the first rooms met in two of those three directions
  are (the room itself counts where it turns around the closet).
- **An outside material** is a texture whose name or catalog id holds one of
  these words: siding, clapboard, weatherboard, cladding, brick, shingle,
  stucco, roughcast, render, facade, exterior, stone wall, log wall, bardage,
  crepi, brique (`HomeDefects.OUTSIDE_MATERIAL_WORDS`). Any other finish, a
  plain color included, is an inside one.

`check_home` also counts the items that cross another item, and lists them
level by level with `"crossings":true`:

- furniture that stands in a wall (over 8 % of its footprint) or in another
  piece (over 60 % of the smaller footprint, at the same height);
- doors and windows turned across their wall, or in another wall;
- walls that cross each other away from their ends;
- the roofs in rooms, the walls and the ceilings above the roof and the
  doors through the roof reported above.

Some crossings are meant, as a shelf set in a wall or a lamp on a table. The
ones that are probably mistakes are marked `suspect:` and listed first, and
named with the count when the list isn't asked: a piece with a part of it on
each side of a wall, walls that cross away from their ends, a door turned
across its wall.

### The visual sweep

Some defects only show in 3D: a slot between two ceilings, a floor that stops
short, a chimney that hangs through a ceiling. `check_home` with
`"visual":true` looks at the home as a visitor would, after the checks above.
The command `check_home` of `apply_commands` takes the same options:

```json
{"visual":true}
{"visual":true,"quality":"high"}
{"visual":true,"levels":["Level 1"],"exterior":false,"quality":"fast"}
```

Each room indoors is seen from a point inside it, at the height of the eyes:
down, to the left, up and to the right of the plan, then looking up and
looking down. Where a roof is lower than the eyes, the room is seen from 20 cm
under that roof, and the finding says so; a place with less than 60 cm under
the roof isn't seen from, and the answer counts these places. The home is seen
from above, from above its four corners and from its four sides. At `normal`
and `high`, each of its eight largest roofs (built by `add_roof` or
`auto_roof`, or tagged `roof`) is also seen from above each of its four sides,
close enough to see a slot between it and a wall. Each end of a roof built by
`add_roof` that has no wall of its own (an edge along a taller wall, a gable
without gable walls, a side where walls cut it) is also seen from above and
from close, 55 degrees down, in as many views as its length takes and 40 at
most: what `roof_end_open` measures shows there as a floor or as the side of
a wall indoors. Nothing is drawn: for a grid of pixels of each view, the
sweep asks the OpenGL renderer which item a picture would show there, as
`identify` does. It reports:

| Seen | From |
| --- | --- |
| The sky or the background | Looking up from a room that shows a ceiling |
| The sky, the ground, a tree, a shrub or a fence outside, where no door nor window opens | Any view of a room: the look goes through no door and no window of the home (its width and its height, 4 cm around). The answer gives the point where the look leaves the room |
| A roof (built by `add_roof` or `auto_roof`, or tagged `roof`) higher than the ceiling | Any view of a room that shows a ceiling. A roof 5 cm at most above the ceiling shows as a line: it is told as `(minor)`, with the point where the look passes the height of the ceiling and what is there: over the top of a wall lower than the ceiling (with the `modify_wall` that raises it), or between the outline of the room and the wall beside it (the outline is to bring to the wall; raising the wall doesn't close it) |
| A roof that enters the room under its ceiling, as an overhang that passes a wall | Any view of a room that shows a ceiling, when the point seen is in the room |
| The top of a wall that stops 2 cm or more under the ceiling | Any view of a room that shows a ceiling, when the look passes over the wall, between its top and the ceiling. The answer names the wall and the height that raises it to the ceiling |
| The underside of the floor of a room above, lower than the ceiling | Any view of a room that shows a ceiling. The edge of a balcony or of a landing seen from a room whose ceiling is above that floor isn't reported |
| A room of a level below, or the ground, under the floor of the room | Looking down. A room seen beyond the edge of the floor, as from a balcony, isn't reported |
| The branches of a tree or a shrub that stands out of the room | Any view, when the point seen is in the room |
| The floor or the ceiling of a room indoors | The views from above the home and from above the sides of its roofs. The edge of a floor, around a bay or a balcony, isn't reported, nor what shows through a door or a window from close to a roof |
| The side of a wall that faces a room indoors | The views from above and from the sides: the wall over a roof that stops under another one, a wall under a roof that doesn't cover it. A wall with finishes that change with the height isn't reported, nor a side that has a finish of the outside of the home: the color or the texture of a side of a wall that faces no room, or the color of the walls of a dormer or of a gable of a roof |

`quality` chooses how closely the views are looked at, and how long it takes:

| `quality` | Pixels of a view of a room | Pixels of a view from outside | Places of a room | A home of 180 walls and 1000 pieces |
| --- | --- | --- | --- | --- |
| `fast` | 48 | 3072 | 1 | 6 s |
| `normal` (default) | 192 | 6912 | 5 at most: a point inside, then the places the farthest from the ones chosen, 2 m apart at least and 35 cm from its sides, as the middle of an alcove | 30 to 40 s |
| `high` | 1200 | 19200 | 9 at most, 1.4 m apart at least | longer |

At `normal` and `high`, each row of pixels starts a little farther than the one
above, so a thin slot that runs up a view crosses the pixels of some rows.

What shows in several views of a room is told once, from the view that shows
the most of it, with the count of the other views:

```
Visual sweep: 27 rooms seen from inside (around, up and down) and the home from above and from its sides, in 597 views of which 768 pixels each were identified from inside, 19200 from outside (quality high).
- R13 "Hallway" (Level 0), looking up: the underside of the floor of R17 "Upstairs hallway" shows in 6 % of the view, as at x 1152, y 709, elevation 373 cm (and in 2 other views)
- R17 "Upstairs hallway" (Level 1), looking up: the roof F12 "Roof" shows, which the ceiling of the room should hide in 8 % of the view, as at x 1481, y 948, elevation 640 cm (and in 2 other views)
```

`rooms` (ids) and `levels` (names or ids) limit the rooms visited,
`"exterior":false` leaves out the views from outside, and `budget` is the
largest count of views (1500 by default, 6000 at most; the rooms left are
counted). Rooms outdoors, attics that show neither floor nor ceiling, and
rooms under 1 m2 aren't visited. The outside seen through a piece of furniture
that stands for a window, and isn't a door or a window of the catalog, is
reported as seen where no window opens. A finding needs a few pixels of a view, so a
slot a few centimeters wide may be missed at the lower qualities, and what a
wall hides from the places a room is seen from isn't found:
`get_3d_image` with `identify` tells what is at a pixel of a picture. The
sweep needs the OpenGL renderer.

Identifying pixels is fast because the shapes of the scene and the triangles
of each shape are sorted in trees of boxes, once: a pixel is compared with the
few shapes along its ray. The same serves `identify` and `labels` of
`get_3d_image`.

With `"states":"all"`, `check_home` also tries the [states](FURNITURE_STATES.md)
of furniture other than the ones shown, and lists a state that would cross a
wall or another piece of its level: a footrest that would hit a table. What a
piece crosses already in the state it shows isn't counted again. A state of a
piece that the file of the home lost (a model saved by a program older than
7.2) is told at the end of each check.

A home of 150 walls, 30 rooms, 500 pieces and 3 roofs is checked in about
0.2 s, the list of crossings included.

## Pictures

### The plan

`get_plan_image` draws a level. With an `area` or a `target`, a part of the
plan is drawn enlarged, black on white, up to 6 times the default scale.

| Argument | Values |
| --- | --- |
| `level` | The name of the level to draw (default: the selected one) |
| `area` | `{"x","y","width","height"}` in centimeters |
| `target` | Ids (`R1`, `F3`...), or `building` for the walls without the garden |
| `max_size` | Largest side in pixels (default 1000, at most 2000) |
| `highlight_circuit` | The name of a circuit: its devices are ringed and its runs drawn in full, the other devices and runs dimmed, as the plan window highlights a circuit. For this picture only; with the `electrical` preset if the home shows no device |

In a plan that shows the devices of a trade, a long name of a device is
written short - the part before its first parenthesis or comma, 24
characters at most, as `Main panel` for `Main panel (GE PowerMark Plus load
center, 40 spaces)` - and a name that would cover the name of a room or of
another device is written at a free place beside its device, or left out
under 75 % of scale when there is none. The piece keeps its whole name, which
a selected device shows.

| `{"level":"Ground floor","target":"building"}` | `{"level":"First floor","target":"building"}` |
| --- | --- |
| ![Plan of the ground floor](images/plan-ground.png) | ![Plan of the first floor, the roofs as dashed outlines](images/plan-first.png) |

A roof is drawn as a dashed outline at its level and at the levels above, so
the rooms under it stay readable. `{"level":"Ground floor","target":"R2"}`
draws one room with what is around it:

![The kitchen enlarged](images/plan-kitchen.png)

### The 3D view

`get_3d_image` draws the home from a view chosen for the picture: the camera
of the user doesn't move.

| `{"view":"south_east","target":"building"}` | `{"view":"top","levels":"selected","level":"Ground floor"}` |
| --- | --- |
| ![The house from the south east](images/tut-5-dormers.jpg) | ![The ground floor from the top](images/view-top-ground.jpg) |

| `{"view":"inside","target":"R1"}` | `{"view":"inside","target":"R2"}` |
| --- | --- |
| ![Inside the living room](images/view-inside-living.jpg) | ![Inside the kitchen](images/view-inside-kitchen.jpg) |

| Argument | Values |
| --- | --- |
| `view` | `current` (default, the camera of the home), `top`, `south`, `north`, `east`, `west`, `south_east`, `south_west`, `north_east`, `north_west` (the target entirely in sight from that side, south being the bottom of the plan), `inside` (standing in a corner of a room, or in the room of a piece, or in front of a wall) |
| `target` | With `view`: ids (`R1`, `F3`, `W2`, several separated by commas), `selection`, or `building` (the walls, without the garden). Default: the whole home |
| `point_of_view` | The name of a point of view stored in the home |
| `screenshot` | The id of a located screenshot, or `latest`: the home as it is now from where the user took that picture, at its size. Not with `view`, `camera`, `point_of_view` nor `photo` |
| `camera` | `{"x","y","height","look_at_x","look_at_y","look_at_height"}` in centimeters, heights above the floor of the level; `z` and `look_at_z` give them from the elevation 0 instead. Or `{"x","y","z","yaw","pitch","fov"}`. A key that isn't one of these is reported in the answer |
| `fov` | Field of view, 20 to 120 degrees (default 63, 85 inside) |
| `levels` | `all` (default) or `selected`: the selected level and the ones under it, to look into a floor from above |
| `level` | The name of the level to select for the picture |
| `renderer` | `auto` (default), `opengl` or `raytrace` |
| `shadows`, `ambient_occlusion` | OpenGL renderer, both `true` by default |
| `quality` | Ray tracer: `low` (default) or `high` (at most 1000 x 750 pixels) |
| `timeout` | Ray tracer: seconds after which it is stopped and an error comes back |
| `width`, `height` | 800 x 500 by default, at most 1600 x 1200 |
| `save_to`, `replace` | Absolute path of a `.png` file written at up to 4096 x 4096 pixels; a copy 1000 pixels wide comes back |
| `store_as` | Name under which the view of the picture is kept in the points of view of the home, to draw the same view again after changes with `point_of_view` |
| `apply` | `true` to move the camera of the 3D view of the user to the view of the picture, once it is drawn (the `set_camera` command takes the same `camera` otherwise). With a `level`, a view of the virtual visitor selects that level too |
| `compare_with`, `compare_mode`, `compare_opacity` | A photo to compare the picture with (below) |

`save_to`, `store_as` and `apply` need **Allow changes to this home**.

Walls and ceilings hide what is indoors from the outside views. For a room or
a piece indoors, use `inside`, or `top` with `"levels":"selected"`. A roof
built by `add_roof` stands on the level of the rooms it covers: to see that
level from the top, hide the roofs first with
`{"action":"hide_layer","tag":"roof"}` and show them again afterwards.

![The first floor from the top, the roofs hidden](images/view-top-first.jpg)

The answer comes with a line that tells the renderer, the options, the time
and the place of the camera:

```
Drawn by the OpenGL renderer (antialiasing, shadows, ambient occlusion), 1200 x 750 pixels, in 2.6 s.
Seen from: view south_east of building, aerial view at x 2377, y 1947, height 1646 cm, yaw 135 degrees,
pitch 30 degrees (positive looks down), field of view 63 degrees. All levels.
```

### Renderers

| OpenGL without shadow (0.8 s) | OpenGL, shadows and ambient occlusion (0.8 s) | Ray tracer, low quality (9.8 s) |
| --- | --- | --- |
| ![Without shadow](images/render-plain.jpg) | ![With shadows](images/render-shadows.jpg) | ![Ray traced](images/render-raytrace.jpg) |

The times are those of these 900 x 560 pictures of the demo house under WSLg.

- `opengl` is the renderer of [OpenGL renderer](OPENGL_RENDERER.md) in a
  context without window: 8 samples per pixel, shadows and ambient occlusion
  unless turned off, the light sources of the lamps in their room. It is used
  whichever renderer the 3D view of the user uses.
- `raytrace` is the photo renderer (SunFlow) at its fastest quality, or at its
  best one with `"quality":"high"`: slower, with reflections.
- `auto` is `opengl`. If OpenGL can't draw, the ray tracer does and the answer
  says so; `"timeout":N` bounds it.
  `-Dcom.eteks.sweethome3d.opengl.images=false` turns the OpenGL pictures off.

Measured on a large home (435 pieces, 25.8 million vertices) through a
running server, while the application displayed the same home with the OpenGL
renderer. Native Windows, GeForce GTX 1660 Ti, Java 8, 3 GB heap, one call
each:

| Picture | Time |
| --- | --- |
| OpenGL with shadows and ambient occlusion, 1200 x 750: the house from a corner, a room from the inside, a floor from the top | 5.3 s, 4.6 s, 2.8 s |
| OpenGL with shadows and ambient occlusion, 1600 x 1000, a room from the inside | 3.3 s |
| OpenGL without shadow, 800 x 500, the whole home | 5.3 s |
| OpenGL with shadows and ambient occlusion, 4000 x 2500 saved in a file | 7.3 s |
| Ray tracer, low quality, 600 x 400, a room from the inside | 149.2 s |

Each picture describes a copy of the home again, which is most of the time
of an OpenGL picture. The ray tracer ran out of memory in one of its threads
during its picture, which came back with a black square: in a home of this
size, with this heap, only the OpenGL renderer is usable. Under WSLg the same
home took 1.2 to 5.6 s without shadow, 8 to 35 s with shadows, and 71 s with
the ray tracer.

### Sun study

Everything the window **3D view > Sun and shadows...** sets
([guide](VIEW_3D_NAVIGATION.md#sun-at-a-date-and-a-time)) can be set by
Claude:

| What | How |
| --- | --- |
| Date, time of day | The `set_sun` command: `{"action":"set_sun","date":"2026-06-21","time":"17:30"}` |
| Light of the 3D view from the sun, false colors | `set_sun` with `"follow":true`, `"false_colors":true`, a number of lux, or `false` |
| North, latitude, longitude, time zone | The `set_compass` command: `"north_direction"` in degrees clockwise from the top of the plan, `"latitude"`, `"longitude"`, `"time_zone":"America/New_York"`; `"georeference":true` takes the place and the true north of the GPS position of the home |
| The window itself | The `sun_study` tool: `{"window":"open"}` or `{"window":"close"}` |
| Its animations | `sun_study` with `"play":"day"` (sunrise to sunset of the date), `"play":"year"` (the days of the year at the time) or `"play":"stop"` |
| Renderer and shadows of the 3D view on screen | `sun_study` with `"renderer":"opengl"` or `"java3d"`, and `"shadows":true` or `false` |

`sun_study` without argument tells whether the window is open, what plays,
and how the 3D view is drawn. An animation moves the date or the time of the
home until it is stopped, and needs **Allow changes to this home**, as do the
renderer and the shadows, which are your preferences for all homes. Opening
and closing the window, and stopping an animation, don't need it.

Claude doesn't see an animation: to look at the sun through a day or a year
it calls `get_sun_study_image`, which returns one picture of the home at
several instants, each with its date, its time and the height of the sun
under it, and the list of the sun height, its azimuth, the length of shadows
and the light on the ground at each instant. The date, the time and the 3D
view of the home don't change.

![Six hours of the day of the June solstice](images/sun-study-day.jpg)

| Argument | Meaning |
| --- | --- |
| `sweep` | `day` (default): the hours of one day. `year`: dates of the year at the same time. `hours`: one picture colored by the hours of direct sun of the day |
| `steps` | Number of pictures: 2 to 12 for a day (6 by default); 2, 3, 4, 6 or 12 for a year (4 by default: the equinoxes and the solstices; 12: the 21st of each month). For `hours`, the instants counted, 4 to 96 (one each 20 minutes by default) |
| `max_hours` | `hours`: the hours shown by the last color (default: the length of the day) |
| `date` | The day shown, or the year of a year sweep (default: the date of the sun of the home) |
| `time` | Year sweep: the local time (default: the time of the sun of the home) |
| `from`, `to` | `day` and `hours`: the first and the last local time. By default from sunrise to sunset |
| `false_colors` | `true`, a maximum in lux, or `false` (default: as the 3D view of the home) |
| `view`, `target`, `camera`, `point_of_view`, `levels`, `renderer`, `shadows`, `save_to`... | As in `get_3d_image`; `width` and `height` are the ones of each picture (400 x 260 by default, at most 800 x 600; for `hours` 800 x 520, at most 1600 x 1200) |

![The afternoon of the equinoxes and the solstices in false colors](images/sun-study-year.jpg)

With `"sweep":"hours"`, the home is drawn at instants spread through the day,
and each point is colored by the time the sun reaches it, from dark blue (never)
to red (all day): where to plant, to sit or to put solar panels. The answer
adds the share of the surfaces in the picture that get less than 2 hours,
2 to 6 hours and more. It needs the OpenGL renderer, and takes a few seconds
on a graphics card (20 to 30 s under WSLg).

![Hours of direct sun on the day of the December solstice](images/sun-hours.jpg)

`set_sun` warns when the sun isn't computed for the GPS position of the home
(the compass was changed after `set_georeference`), and when the time zone is
more than three hours away from the solar time of the longitude.

### Elevations

`get_elevation_image` draws one `side` of the building (`south`, `north`,
`east`, `west`) square on, from the real 3D models: roofs, dormers, doors,
windows and textures. The camera stands so far that lines going away from
it stay parallel to within 2 %. The width of the walls and the heights of
the levels and of the top are drawn in meters; `"dimensions":false` leaves
them out, and `save_to` writes the picture.

![The south elevation of the demo house with its width and its heights](images/elevation-picture.jpg)

The answer gives the scale in centimeters for a pixel, so other sizes can be
measured in the picture. Trees and furniture in front of the building show.

With `"wall":"W12"` instead of `side`, the tool draws one side of that wall
seen square on from the room, as a line drawing: where the wall can be
drilled.

```json
{"wall":"W12","room":"R3","studs":true}
```

- The doors and the windows of the wall, and the devices of the building
  systems that stand on it at their size and height, each with a symbol of
  its kind, its type and its circuit. A ruler along the floor gives the
  distances from the left end of the drawing, one at the left the heights,
  and the usual heights of outlets and switches are marked. It is the
  drawing of the window **Elevation of the selected wall...**
  ([Design tools](DESIGN_TOOLS.md#elevation-of-a-wall)), and the command
  `list_wall_items` gives it as text
  ([Elevation of a wall](MCP_COMMANDS.md#elevation-of-a-wall)).
- The runs in the wall, as lines in the color of their trade, and a circle
  where a run goes through the wall. The devices of the other side are drawn
  as outlines. `"xray":false` leaves the runs and these outlines out.
- `"studs":true` draws the studs of the wall: the layout stored by the
  command `set_wall_studs`, as-built studs solid and assumed ones outlined, with their positions in
  the answer ([Studs of walls](MCP_COMMANDS.md#studs-of-walls)). A wall
  without layout gets the studs of the framing estimate, every
  `stud_spacing` cm (40.64 by default) from its start point, with the ones
  at the sides of the openings and their headers: that isn't a survey.
- `room` or `face` (`left` or `right`, seen from the start point of the wall to
  its end point) chooses the side. Without them, it is the side with the most
  devices. Seen from its left side, the start of a wall is at the right of the
  drawing.
- The answer lists each item with its distance from the left end of the
  drawing and its height above the floor.

### Comparing with a photo

`"compare_with":"<absolute path of a PNG or JPEG>"` returns the picture of
the home at the left and the photo at the right, to check roof lines and
heights. `"compare_mode":"overlay"` draws the photo over the picture instead,
stretched to its size, at `compare_opacity` (0.5 by default).

![The home at the left, the reference picture at the right](images/compare.jpg)

In this example a ray-traced picture of the same house stands in for the
photo. The overlay only stretches the photo: it doesn't match its
perspective, so choose a `view` or a `camera` close to where the photo was
taken.

### What is at a pixel

When something in a picture is wrong and you can't tell which item it is,
`get_3d_image` names it. Draw the picture once, read the pixel of what
puzzles you, then ask the same picture again with `identify`:

```json
{"view":"inside","target":"R1","identify":[[400,250],[400,30]]}
```

The answer gives, for each pixel (x from the left of the picture, y from its
top, 60 pixels at most), the id and the name of the item drawn there, its
part, and the point of the home it shows:

```
[400,250]: W1 wall, its right side (color #3355AA), at x 590, y 8, elevation 57 cm, 6.28 m from the camera
[400,30]: R1 room "Living", its ceiling, at x 312, y 193, elevation 250 cm, 2.99 m from the camera
```

A face that is drawn from one side only and is seen from its other side, as
a ceiling seen from the attic over it, isn't in the picture: the item named is
the one behind it, which the picture shows.

Every picture drawn by the OpenGL renderer also tells when its camera stands
in an item or against it: `The camera is in F548 "Ceiling" or against it`,
when that item fills the picture from less than 12 cm.

| Item | Part told |
| --- | --- |
| A wall | Its left or right side with the finish drawn at that height: its baseboard with its color or its texture, one of its finishes by height (`left_finish` / `right_finish`) with its number and the height it goes up to, or the color or the texture of the side above them; its top, or one of its ends |
| A room | Its floor or its ceiling |
| A piece of furniture | The material of its model at that point, and the piece of a group |
| A roof built by `add_roof` | Its material (slope, fascia, gutter...) and the distance to the closest edge of its outline, with the number of that edge |

`"labels":true` draws the id of each item in sight on the picture, and lists
them in the answer. An item seen in a few pixels only may get no label.

How it works: once the OpenGL renderer drew the picture, a ray is cast
through each pixel in the triangles of the scene, on the processor. Labels
cast a grid of about 1000 rays, which added less than 0.2 s to the picture of
a furnished room under WSLg; the cost in a home with models of hundreds of
thousands of triangles wasn't measured. Limits:

- The ray tracer can't tell: the answer says so when a picture wasn't drawn
  by the OpenGL renderer.
- A glass or another material seen through is the item named. `hide_ids`
  with its id shows what is behind.
- The ground around the home and the sky are both "nothing of the home".

### Some items alone

`"only_ids":["F946"]` draws those items and nothing else: no wall, no room,
no other piece, no ground. Without a view, they are seen entirely from the
south east; `view` and `camera` work as usual. Use it to look at a piece
without the trees, the walls or the roof around it.

### A saved version, without restoring it

`get_3d_image`, `get_plan_image` and `inspect_room` take a `version`: its
number in `list_versions` (1 = the most recent) or a part of its label. The
picture shows that version; the home doesn't change and nothing is added to
its undo history. Ids, targets and levels are the ones of the version.

Without a view, `get_3d_image` draws the version from the camera of the home
as it is now, so the two pictures can be compared. `store_as` is refused: a
point of view is stored in the home, not in a version.

`compare_versions` with a `view` (or a `target`) adds the picture of the
version at the left and of the home now, or of another version, at the right.

### Inspecting a room

Most defects of a room are near its ceiling: a gap over a wall, a roof or a
gutter coming through, a wall left one story tall in a two-story room.
`inspect_room {"room":"R11"}` returns six pictures in one image, taken at eye
height from the place of the room the farthest from its sides and from the
walls that stand in it (the middle of a rectangular room; in an L-shaped
room, a place in the L, not the center of its outline):

1. to 4. toward the north, the east, the south and the west of the plan,
   the camera tilted up so that the top of each wall is in the picture;
5. straight up;
6. from a corner of the room, as `"view":"inside"`.

When that place is less than 1.5 m from the side a picture looks at, as
across a hallway, that picture is taken from the place of the room the
farthest from that side instead, along the hallway: the answer says from
where. The camera of the corner stands 45 cm at least from the sides when the
room is wide enough, never in a wall, at a place that sees the middle.

The camera also stays out of the furniture that stands at the height of the
eyes - the stairs of a stairwell, a wardrobe, a column: when the middle of
the room is in such a piece, the pictures are taken from the place the
farthest from the walls and from that piece, and the answer says so. When a
piece leaves no place in the room, the answer names it, to leave it out with
`hide_ids`.

The answer gives the camera of each picture, to ask `get_3d_image` for one
of them with `identify` or `labels`. In a room whose ceiling is hidden, the
pictures look up to twice the height of the level, where the walls of a room
open to the floor above should reach.

### The inside view

`"view":"inside"` puts the camera in the outline of the room, under its
ceiling and under the roof over it: at 160 cm above the floor where there is
room for it, otherwise 25 cm under the lowest of the ceiling and the roof.
The ceiling is the height given to the room (its property
`com.eteks.sweethome3d.ceilingHeight`), otherwise the top of its level when
its ceiling is shown. Among the corners of the room, the camera goes to one
where a visitor can stand.

### Catalog pictures

`get_catalog_image` returns the icons (256 pixels at most) of up to 8 catalog
pieces or textures named exactly.

## Updating and restarting from Claude

Claude can start Sweet Home 3D when it's closed, quit it, restart it and
install a newer release, with nobody at the computer. Nothing of this is done
unless you tick **Allow Claude to update and restart Sweet Home 3D** in
**Tools > Claude MCP server...**. That box stays ticked until you untick it.

| Tool | What it does |
| --- | --- |
| `app_status` | Tells whether Sweet Home 3D runs, whether its server answers, the open homes and the ones with unsaved changes, the plug-ins that failed, the versions installed, the latest release, what you allowed. Works without the box |
| `app_launch` | Starts Sweet Home 3D in the background and opens `homes` (default: the homes open when it was last quit by these tools), with the server started. When it runs already, opens the homes |
| `app_restart` | Saves the homes, quits, starts again with the same homes and permissions. `"version"` switches to another installed version |
| `app_update` | Installs a newer release (`"version":"latest"` or a version) beside the current one and restarts in it. `"restart":false` only installs |
| `app_rollback` | Restarts in the version installed before the last update |
| `app_quit` | Saves the homes and quits |

These tools are answered by the program Claude launches (`sweethome3d-mcp`),
so they work when Sweet Home 3D is closed. Each answer lists the steps taken.

### Unsaved changes are never lost

`"unsaved"` tells what to do with the homes that have changes:

| Value | What happens |
| --- | --- |
| `save_version` (default) | A named version is kept ("before update to 7.35.1"), then the home is saved in its file |
| `save` | The home is saved in its file |
| `refuse` | Nothing is done if any home has changes |

A home is saved only if **Allow saving** is ticked for it. If one home can't
be saved (a home never saved, a home without **Allow saving**, or `refuse`),
nothing is saved and nothing is quit, and the answer says which home. The
application is never stopped by force.

### Install for automatic updates

`app_launch`, `app_restart` and `app_quit` work with any installation, once
the application was started by hand one time. `app_update` and `app_rollback`
need the versions installed side by side:

1. In **Tools > Claude MCP server...**, click **Install for automatic
   updates...**.
2. Tick **Allow Claude to update and restart Sweet Home 3D**.
3. Restart Claude Desktop, or start a new Claude Code session.

The first step copies the application into one folder
(`%LOCALAPPDATA%\SweetHome3D-fork` on Windows, `~/.local/share/sweethome3d-fork`
on Linux, `~/Library/Application Support/SweetHome3D-fork` on macOS):

```
app/                 the version that is launched
app.txt              the version that app holds
versions/7.35.0/     the other versions, each as its release is unpacked
current.txt          the version that is launched
previous.txt         the version app_rollback goes back to
supervisor/          the copy that runs the program Claude launches
supervisor.txt       the version of that copy
Sweet Home 3D.vbs    starts the current version (sweethome3d.sh elsewhere)
```

The program that runs your homes is always `app\Sweet Home 3D.exe`
(`app/bin/Sweet Home 3D` on Linux), whatever its version. An update or a
rollback renames folders: `app` goes back to `versions/<its version>` and the
version to launch becomes `app`. So what the system allowed that program once
stays allowed after an update.

An installation made by 7.38.0 or older has no `app` folder. The first
`app_launch`, `app_restart` or `app_update` run by a program of `supervisor`
of a newer version moves the current version there, and says so once.

#### The program of `supervisor` is renewed by the application

An update is run by the program of `supervisor`, which can't replace itself.
So each version of the application renews it when it starts, if it's older:

- When nothing runs from `supervisor`, the whole copy is replaced.
- When a client runs it, as Claude Desktop does under Windows, the JAR file of
  the new version is put beside the one in use and the settings of the
  launchers (`app\*.cfg`) are changed to run it. The path of the program
  doesn't change, so the configuration of the client stays as it is.
- The clients that run keep the previous program until they are quit and
  started again. The answer of the next tool says so once, `updates.log`
  keeps it, and `app_status` tells the version of the program that answers
  and whether a newer one waits for a restart of the client.

From an installation made by 7.38.0 or older, this gives, after one
`app_update`:

1. Sweet Home 3D starts in the new version, from `versions\<version>`, and
   renews the program of `supervisor`.
2. Quit and start Claude Desktop again: it runs the new program.
3. `app_restart` moves the version to `app`. Allow `app\Sweet Home 3D.exe`
   once in Controlled folder access: the later updates keep that path.

**Install again for automatic updates...** (the button has this name when the
program of `supervisor` is older than the version that runs, or when the
installation is in the folder of a package) still renews it by hand, with
Claude closed.

### Windows: Controlled folder access

With **Controlled folder access** on (Windows Security > Virus & threat
protection > Ransomware protection), Windows lets only the programs you
allowed write in Documents, OneDrive and the other protected folders, each
known by its full path. Allow `...\SweetHome3D-fork\app\Sweet Home 3D.exe`
once; it stays allowed for every update. In PowerShell run as administrator:

```
Add-MpPreference -ControlledFolderAccessAllowedApplications "<path of the program>"
```

- `app_status` gives the path of the program as Windows sees it.
- When a save is refused, `save_home` and `save_version` tell the message of
  the system, test whether a file can be written in the folder of the home,
  and name the program to allow.
- After `app_launch`, `app_restart`, `app_update` and `app_rollback`, the
  application tests the folders of the open homes, and the answer says
  "Saving is blocked" with the program to allow if one refuses.

### Windows: installed from a Sweet Home 3D started by Claude Desktop

Claude Desktop is installed as a package, and Windows gives the programs it
starts a copy of `AppData\Local` of their own. A Sweet Home 3D started by
Claude that installs itself for updates in `%LOCALAPPDATA%\SweetHome3D-fork`
is really written in
`AppData\Local\Packages\Claude_...\LocalCache\Local\SweetHome3D-fork`.
Windows deletes that folder if Claude Desktop is uninstalled or reset, and
its real path is the one Controlled folder access wants.

- `app_status` shows the real folder, and says when it's a folder of a
  package.
- From such a Sweet Home 3D, **Install for automatic updates...** installs in
  `%USERPROFILE%\SweetHome3D-fork`, which Windows doesn't copy.
- An installation already in the folder of a package gets the button
  **Install again for automatic updates...**: it installs out of the package
  and connects Claude to the new folder. Delete the old folder afterwards.

Claude is connected to the program of `supervisor`, never to a version. So no
version folder is kept busy by Claude: an update needs no **Release program
folder**, and doesn't disconnect Claude. The folder the application ran from
before is left as it is; start Sweet Home 3D from the new folder from then on.

### What an update does

1. Reads the releases of this repository on GitHub, over HTTPS. Only a version
   newer than the current one is installed; an older one is reached with
   `app_rollback` only.
2. Downloads `SHA256SUMS.txt` and its signature `SHA256SUMS.txt.sig`. The
   signature must be made by a key whose public half is built into the
   application. Then downloads the file for this computer and compares its
   SHA-256 digest with the signed list. Anything else is refused, and the
   current version keeps running untouched.
3. Unpacks the release in `versions/<new>`, beside the old one. No file is
   written out of that folder.
4. Saves the homes as `"unsaved"` tells, and asks the application to quit.
5. Switches `current.txt`, renames `app` to `versions/<old>` and
   `versions/<new>` to `app`, and starts `app` in the background with the
   same homes. If a folder can't be renamed, nothing else changes and the
   version that ran is started again.
6. Waits up to 90 s until the new version runs, its server answers with the
   new version number, lists its tools, and has the homes open.
7. If it doesn't, the previous version is started again with the same homes,
   and the answer says why.
8. Tells Claude that the tools changed, so the tools of the new version work
   in the same conversation.
9. Leaves a message shown in the next window: "Sweet Home 3D was updated from
   7.35.0 to 7.35.1 by Claude at 19:42...".

The two newest versions are kept. Every action is recorded in `updates.log`
in the application folder, and `app_status` shows the last ones.

### Plug-ins that failed

A plug-in written for the Java 3D view may throw an exception at each event
of the mouse in the OpenGL 3D view. Sweet Home 3D then stops calling its
listener, writes one line in its log, and keeps the list of these plug-ins
until it is quit (see [What differs from Java 3D](OPENGL_RENDERER.md#what-differs-from-java-3d)).
The list is kept in the running application, which the program of `app_status`
can't see by itself: `app_status` gets it from the server of an open home, in
the answer of `list_homes` it gives back. So both tools end with lines like:

```
Plug-ins that failed and are partly disabled until Sweet Home 3D starts again (the user may remove or update them in the plugins folder):
- Plug-in Pan3dView fails with the OpenGL 3D view: its mouse listener it.ld.sh3dplugins.pan3dview.Pan3dView$MouseMotionListener3D is disabled (java.lang.ClassCastException: ...)
```

Nothing is listed while no plug-in failed, and `app_status` can't tell when
no server answers (no open home, or the server of the open home is stopped).

### Permissions after a restart

- After `app_restart`, `app_update` or `app_rollback`, each home gets back the
  permissions it had (changes, saving, web services) and its server is started.
  They are given once, through a file read and deleted by the application.
- After `app_launch`, or a start by hand, the permissions are the ones of a
  start by hand: **Allow saving** is off, unless you tick **Remember these
  permissions for each home**.

### Background mode

Started by these tools, Sweet Home 3D runs with `--background`: it keeps
running when its last window is closed, with an icon in the notification area
where the system has one (**New home**, **Quit Sweet Home 3D**). Homes open in
normal windows on your desktop.

### Limits

- Releases are signed from the first one after 7.35.0: the workflow that
  publishes them signs `SHA256SUMS.txt` with the repository secret
  `UPDATE_SIGNING_KEY`, and the application holds the matching public key
  (`swing/resources/update-key-1.pem`). `app_update` refuses a release without
  a valid signature, so 7.35.0 and older can't be installed by it, and a
  version must hold the key itself to update: 7.35.0 doesn't.
- If the secret is lost or replaced, add the new public key as
  `update-key-2.pem` (up to 4 keys are read) and keep the old one until every
  installation has a version that holds the new key.
- At most 3 restarts in 10 minutes; then the tools refuse.
- Updates are never made without a request.
- The program in `supervisor` is renewed by the application when it starts,
  not by the update itself: the clients that run keep the previous one until
  they are started again. Renewed in place, it keeps the Java runtime of the
  version that was installed for updates. An application run from a JAR file
  doesn't renew it.
- The renewal in place was run under Windows with a release, a client
  program running from `supervisor` and a newer JAR file; the whole sequence
  with Claude Desktop, from `app_update` to a save in a protected folder,
  wasn't.
- The real folder of an installation made from a packaged application, and a
  save blocked by Controlled folder access, were tested with folders that
  imitate them, not on Windows with Claude Desktop and Defender.
- The smoke test after an update checks that the server answers, lists tools
  and has the homes open. It doesn't compare `check_home` before and after.

## Security

- The server listens on `127.0.0.1` only; other computers can't reach it.
- Every request needs the bearer token. It is 256 random bits, created on first
  use and stored in the file `mcp-token` of the Sweet Home 3D application folder
  (`~/.eteks/sweethome3d` on Linux), readable by its owner only. Delete that
  file to get a new token.
- The bridge program reads that token file, so it works for the user who runs
  Sweet Home 3D only. The registration written in Claude's settings holds no
  secret. **Connect Claude Desktop** changes one entry (`mcpServers.sweethome3d`)
  of Claude Desktop's configuration file, after confirmation.
- The server only starts by itself if you ticked **Start this server each time
  a home is opened** (a file `mcp-autostart` in the application folder).
- Requests with a foreign `Origin` or `Host` header are refused, so a web page
  open in a browser can't relay requests to the server (cross-site requests,
  DNS rebinding).
- File access is limited to what you ask for:

  | Reads | Writes |
  | --- | --- |
  | `add_picture`, `import_texture`, `set_background_image`: the image file given | `get_3d_image`: the `.png` file given by `save_to` |
  | `import_furniture`: the model file given, and the materials and images it names in its own folder | `export_blender`: the folder given |
  | `import_furniture_library`: the `.sh3f` file given | `export_furniture_library`: the `.sh3f` file given |
  | `get_3d_image`: the photo given by `compare_with` | `export_elevation`: the `.svg` file given |
  | `apply_commands`: the JSON file given by `file` | `save_version`: a new file in the folder of versions of the home |
  | `import_parcel`: the GeoJSON file given by `path` | `save_home` with `copy_to`: the `.sh3d` file given |
  | `open_home`: the `.sh3d` file given | `export_home`, `export_schedule`, `get_elevation_image`: the file or the folder given |
  | `compare_versions`, `restore_version`: the versions of the home | `save_home`: the file of the home, with **Allow saving** only |

  `get_3d_image` and `export_furniture_library` refuse to overwrite a file
  without `"replace":true`.
  `add_to_catalog` and `import_furniture_library` change the furniture
  catalog of the user. Writing and importing need **Allow changes to this
  home**. Writing the file of the home, and replacing a `.sh3d` file that
  exists, need **Allow saving this home in its file, and replacing files**,
  which is off each time the application starts unless you tick **Remember
  these permissions for each home**. The tools can't read other
  files or reach the network. `start_visit` opens your web browser on the
  visit served by Sweet Home 3D on this computer. `sun_study` opens a window
of the application and, with **Allow changes to this home**, changes two of
your preferences: the renderer of the 3D view and its shadows.

## When something goes wrong

| What happens | What to do |
| --- | --- |
| Claude says the server must be started | Choose **Tools > Claude MCP server...** and **Start server**, or tick the box that starts it with each home |
| Claude Desktop doesn't list Sweet Home 3D | Quit it completely, from its icon near the clock too, and reopen it. If it still doesn't, click **Connect Claude Desktop** again |
| It worked, then stopped after an update | The registration holds the path of the application: connect again from the new version. Installed for automatic updates (see [Updating and restarting from Claude](#updating-and-restarting-from-claude)), the registration doesn't change with the versions |
| `app_update` says "holds no key to check releases" | This build has no public key to verify releases: see the limits of [Updating and restarting from Claude](#updating-and-restarting-from-claude) |
| An `app_` tool says "Not allowed" | Tick **Allow Claude to update and restart Sweet Home 3D** in **Tools > Claude MCP server...** |
| The application folder can't be deleted or replaced | The bridge program launched by Claude (`sweethome3d-mcp`) runs from it: click **Release program folder** in **Tools > Claude MCP server...**, or quit Claude, then close Sweet Home 3D |
| "No item has the id ..." | The item was deleted. Ask Claude to call `get_home` again |
| "The tool ... has no argument ..." | Claude knows the tools of an older version of Sweet Home 3D. An argument the server doesn't know is refused with the list of the ones it has, instead of being dropped. Start a new conversation, or restart Claude, so it reads the tools again |
| Every picture fails with `NoClassDefFoundError` or "A class or a library can't be loaded" | A plug-in needs a library that Sweet Home 3D doesn't include since 7.32.1 (FreeHEP, Batik, iText, Jeks Parser, Java Media Framework). The answer names the missing class. Since 7.33.1 the pictures of the plan, of the 3D view and of the catalog don't use the readers and writers of images that plug-ins register (SVGTuner 1.0 registers one), so they work with such a plug-in installed; what the plug-in itself does may still fail |
| "Nothing was done: the home of this connection changed..." | The window of the home Claude worked on was closed, or Sweet Home 3D was started again. Ask Claude to call `get_home`, or `switch_home` or `open_home` for the home you want |
| A picture takes minutes | It was drawn by the ray tracer: ask for `"renderer":"opengl"`, or give a `timeout` |
| Claude can't change anything | Tick **Allow changes to this home** |
| Claude says saving isn't allowed | That is the default. Tick **Allow saving this home in its file, and replacing files**, or let it save versions and copies |
| Claude can't save a version | The home was never saved: choose **File > Save as...** once |

## Implementation

- `viewcontroller/HomeMCPHandler` - transport-independent JSON-RPC handling
  (`initialize`, `ping`, `tools/list`, `tools/call`; protocol revisions
  2025-06-18, 2025-03-26 and 2024-11-05) on top of `AssistantCommandExecutor`
  and `HomeAssistantContext`. Called in the event dispatch thread.
- `viewcontroller/HomeItemIds` - the ids of the items.
- A tool that fails with an error of Java (a class that can't be loaded, no
  memory left) answers with a tool error that gives the cause. Each handler
  has an identifier (`getHomeId`), sent by the server in the header
  `X-SweetHome3D-Home`. The bridge program sends back the one of its last
  tool call in `X-SweetHome3D-Expected-Home`, and `handle(request, expectedHomeId)`
  refuses a tool call meant for another home.
- Scratch homes: the handler of the home of the connection runs a call that
  names a scratch home in the handler of that home (`HomeOperations.getHandler`),
  so no second server is started and the port of the connection doesn't change.
  The bridge program sends an identifier of its session in the header
  `X-SweetHome3D-Session`, and the notification
  `notifications/sweethome3d/session_ended` when its client goes away;
  `swing/HomePane` closes the idle ones with a timer.
- Pixels are identified by `j3d/OpenGLSceneRenderer.pickShape`, called by
  `HomeComponent3D.createOpenGLImage` once the image is drawn.
- `tools/ImageProviders` - puts the readers and writers of images of Java
  ahead of the ones registered by plug-ins, after the plug-ins of a home are
  created and before each tool call.
- `viewcontroller/Assistant*Commands` - the commands: `AssistantBuildingCommands`
  (rooms, walls, textures), `AssistantStructureCommands` (levels, walls, plan
  visibility), `AssistantShapeCommands` (roofs, dormers, slabs, ground),
  `AssistantRoofGeometry` and `AssistantRoofModel`, `AssistantMeshBuilder`,
  `AssistantFurnitureBuilder`, `AssistantLibraryCommands`,
  `AssistantLayerCommands`, `AssistantDesignCommands`, `AssistantSiteCommands`
  (lines of the plan, compass, georeference, parcels) with `HomeGeoreference`
  and `HomeRoofs` (ceilings and headroom under roofs), `AssistantArrangeCommands`
  (group, align, mirror, measure), `AssistantGardenCommands` with
  `AssistantRoomFurnisher`, `AssistantScheduleCommands` with `HomeQuantities`
  and `AssistantSymbols`, `AssistantSceneCommands` (lights, sun, doors,
  materials).
- `viewcontroller/HomeVersions`, `HomeContents` (the contents of a home put in
  place of others, for `restore_version`), `HomeChangeJournal` (what the user
  changes by hand between two calls).
- `swing/AssistantModelInspector` - the materials and the hinges of 3D models.
- `viewcontroller/HomeViewpoints` - the cameras of the standard views and of
  the views from the inside, computed from the bounds of the items.
  `HomePane.create3DImage` applies them to a copy of the home and renders it
  with `HomeComponent3D.createOpenGLImage` or `PhotoRenderer`.
- `swing/HomeMCPServer` - Streamable HTTP transport on the JDK `HttpServer`
  (POST only: no server-initiated stream, no session), token file, header checks.
- `swing/HomeMCPBridge` - the stdio program launched by clients (forwards to
  the server, answers the handshake and the tool list itself while no server
  runs via `HomeMCPHandler.handleOffline`, and sends
  `notifications/tools/list_changed` when the tools of the server differ from
  the ones it gave its client), and the registration in Claude
  Desktop and Claude Code. `scripts/package-release.ps1` adds its launcher
  `sweethome3d-mcp` to the application image.
- `swing/HomePane.showMCPServerDialog` - the menu item and dialog.
- Tests: `HomeMCPServerTest` (handler, transport checks, token file),
  `AssistantHouseModelingTest`, `AssistantCommandExecutorTest`,
  `AssistantLayersAndLibraryTest`, `AssistantDesignCommandsTest`. A real
  Claude Code client was run against the server on 2026-11-13
  (`claude -p ... --mcp-config`): it listed the tools, read the home, searched
  the catalog and added a bed. On 2026-11-20 one was run against the
  application under native Windows (Java 8, GeForce GTX 1660 Ti) through the
  bridge: it read the demo house, added a shed with a hip roof, ran
  `check_home` and described a 3D picture.
