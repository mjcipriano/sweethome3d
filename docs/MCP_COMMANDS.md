# Command Reference

The commands that edit a home. Claude sends them through the `apply_commands`
tool of the [MCP server](MCP_SERVER.md), and the built-in
[design assistant](AI_ASSISTANT.md) uses the same ones. You normally don't
write them yourself: you ask in plain words and the AI chooses the commands.
This page is for understanding what it can do, for checking what it did, and
for writing prompts that name a command.

The text Claude receives is produced by
`HomeAssistantContext.getCommandReference()`; this page follows it.

- [Conventions](#conventions)
- [Designating items](#designating-items)
- [Rooms and walls](#rooms-and-walls)
- [Levels and stairs](#levels-and-stairs)
- [Doors, windows and furniture](#doors-windows-and-furniture)
- [Changing items](#changing-items)
- [Colors, textures and styles](#colors-textures-and-styles)
- [Roofs](#roofs)
- [Slabs and ground](#slabs-and-ground)
- [Grading and terrain measures](#grading-and-terrain-measures)
- [Site: lot lines, setbacks and georeference](#site-lot-lines-setbacks-and-georeference)
- [Furniture made from parts](#furniture-made-from-parts)
- [Pictures, models and libraries](#pictures-models-and-libraries)
- [Tags and layers](#tags-and-layers)
- [Labels and dimensions](#labels-and-dimensions)
- [Arranging and measuring](#arranging-and-measuring)
- [Garden](#garden)
- [Fences, walls and gates](#fences-walls-and-gates)
- [Trees and plants](#trees-and-plants)
- [Outdoor structures and site items](#outdoor-structures-and-site-items)
- [Neighbors and context](#neighbors-and-context)
- [GIS files and web sources](#gis-files-and-web-sources)
- [Photos](#photos)
- [Furnishing a room by itself](#furnishing-a-room-by-itself)
- [Lights, sun, doors and materials](#lights-sun-doors-and-materials)
- [Camera](#camera)
- [Checks, reports and exports](#checks-reports-and-exports)
- [Schedules, symbols and framing](#schedules-symbols-and-framing)
- [Undo groups](#undo-groups)
- [Help](#help)

## Conventions

A call is a list of commands, each an object with an `action`:

```json
{"commands": [
  {"action": "add_rectangular_room", "name": "Study", "x": 0, "y": 0, "width": 400, "depth": 300},
  {"action": "add_furniture", "name": "Desk", "x": 200, "y": 40}
]}
```

- **One call is one step of Edit > Undo**, whatever the number of commands.
  [Undo groups](#undo-groups) make one step of several calls.
- At most **100 commands** per call. A longer list goes in a file: the
  `apply_commands` tool takes `{"file":"<absolute path>"}` in place of
  `commands`, a JSON file holding the list (or an object with `commands`), up
  to 2000 commands, applied as one step of undo.
- Lengths and coordinates are in **centimeters**. `x` grows to the right of
  the plan and `y` **downward**: north is `-y`, south is `+y`.
- Angles are in degrees, clockwise. At angle 0 the front of a piece faces
  `+y` (the bottom of the plan).
- Heights (`elevation`, `eave_height`, `top`) are above the floor of the
  level of the item, unless said otherwise.
- A field left out keeps its default, or leaves the item unchanged.
- Colors are `"#RRGGBB"`.
- Coordinates beyond 1,000,000 cm and sizes beyond 100,000 cm are refused.
- The answer lists what was applied, what was ignored and why. It ends with
  `Ids of what was created:` and the id and name of every item the call
  added - walls of a room, windows of a dormer, stakes of a lot line - so no
  `get_home` is needed to find them. A command that fails doesn't stop the
  others.

### What a call answers

`apply_commands` runs every command of a call as one step of undo, and its answer has:

- the totals: what was added, modified and deleted;
- a line for each command that has something to tell, with the ids of what it built;
- the ids of everything created.

A command that fails doesn't stop the ones after it. When a call has several commands and one of
them failed or changed nothing, its messages start with `Command N:` and the answer ends with
`Results by command: 1-3 ok, 4 add_gate failed, 5 ok, 6 move did nothing`. The argument
`"stop_on_error":true` of `apply_commands` stops at the first command that fails instead, and
tells how many commands weren't run.

## Designating items

Every item has an id: `F12` for furniture, doors and windows, `W3` for walls,
`R5` for rooms, `L2` for levels, `P1` for the lines of the plan. The id is given once and stored in the item
(property `assistantId`), saved with the home. It doesn't change when other
items are added or deleted, and it isn't given again after its item is
deleted. `get_home` lists the ids.

In a call with several commands, `"last"` stands for the last item created by the commands
before it: `{"action":"add_fence",...},{"action":"add_gate","fence":"last",...}`. It is read
in the fields that name items (`id`, `ids`, `fence`, `target`, `item`, `on`, `around`...), and
`"$last"` in any field, also before a part as in `"$last:end"`.

A command that changes items takes one of:

| Field | Designates |
| --- | --- |
| `"id":"F12"` | One item |
| `"ids":["F12","W3"]` | Several items |
| `"target":"selection"` | What is selected in the application |
| `"names":["Sofa"]` | Furniture by name |
| `"where":{...}` | Every item that matches all the criteria given |

The criteria of `where`:

| Criterion | Matches |
| --- | --- |
| `"level"` | The items of that level (a name or an id) |
| `"tag"` | The furniture with that tag |
| `"name"` | The items whose name contains this text; `"Pine\|Oak"` matches either |
| `"type"` | `furniture`, `doors_and_windows`, `lights`, `stairs`, `groups`, `all_furniture`, `walls`, `rooms` or `polylines`; several may be given |
| `"bbox":[x1,y1,x2,y2]` | The items inside that box (`box` is accepted too) |
| `"name_regex"` | The items whose name matches this regular expression, whatever the case: `"^Pine \\d+$"` |
| `"created_by"` | `agent` for what commands created, `user` for what was drawn by hand |

```json
{"action":"move_to_level","where":{"level":"Old","type":"furniture"},"level":"L2"}
{"action":"delete","where":{"tag":"scaffold","bbox":[0,0,500,400]}}
{"action":"select","where":{"name":"Pine|Oak","bbox":[0,0,2000,1500]}}
```

**Trying a command.** `"dry_run":true` on any command changes nothing. A
command that takes targets answers with the items it targets, and `delete`
with the items it would delete. Only `delete`, `auto_layout_systems` and
`import_directory` check everything in a dry run: for the other commands it
checks the targets, not the other keys, and the answer says so.

`delete` is careful with what it is given:
- A key it doesn't read fails the command and nothing is deleted, so a
  misspelled `dry_run` can't delete anything.
- With `where` or `names`, more than 20 items are deleted only with
  `"confirm":true`. Without it the answer gives their count and the first
  ones.

```json
{"action":"delete","where":{"name_regex":"^Cable"},"dry_run":true}
{"action":"delete","where":{"name_regex":"^Cable"},"confirm":true}
```

`select` answers with the list of what it selected, with ids: with a `bbox`
it is the way to see what stands in an area. The `get_home` tool takes the
same `where`, and `"fields":["name","level","area"]` to list only these of
each item.

An empty `where` designates nothing. An id whose item was deleted is reported
as an error (`No item has the id R54...`), and the other commands of the call
are still applied.

## Rooms and walls

| Command | What it does |
| --- | --- |
| `add_rectangular_room` | A room **and** its walls. `x`,`y` = top left corner of the inside, `width`, `depth`. Or `"next_to":"R1"` (an id or a name) with `"side":"north\|south\|east\|west"` and `"offset"` to put it against a room. A wall that already stands along a side is used again. Options: `"walls":false`, `thickness`, `height`, `floor_color` |
| `add_room_shape` | An L, T or U shaped room with its walls: `shape`, `width`, `depth` (its bounding box), `cut_width`, `cut_depth`. See [Design tools](DESIGN_TOOLS.md#room-shapes) |
| `add_room` | A room from `points` `[[x,y],...]`, without walls. Options: `floor_color`, `"ceiling_visible":false`, `floor_offset` with `slab_thickness` (see [Slabs](#slabs-and-ground)) |
| `add_wall` | One wall: `x1`,`y1`,`x2`,`y2`, `thickness`, `height` |
| `modify_room` | Changes rooms: `name`, `points` (one room at a time), `floor_color`, `ceiling_color`, `ceiling_visible`, `floor_visible`, `area_visible`, `floor_offset`, `ceiling` and `flat_ceiling_at` (see [ceilings under a roof](#ceilings-under-a-roof)). The room may also be given by `"room":"<name>"` |
| `modify_wall` | Changes walls: `height`, `height_at_end` (a sloped top; 0 levels it), `thickness`, `arc_extent` in degrees (0 straightens it), `top_color`, `x1`, `y1`, `x2`, `y2` (move its ends; also `"start":[x,y]`, `"end":[x,y]`, or `"end":"start"` or `"end"` with `"to":[x,y]` or `"length":N`, the length of the wall with its other end where it is). The wall keeps its id, its finishes, its baseboards and its joins. A wall joined at the end that moves follows it, as when the end is dragged in the plan, and the answer names it; with `"follow":false` it stays, and an end moved away from the wall it was joined to isn't joined to it anymore. The heights at the ends of the wall stay as they were: a sloped top keeps its `height` and `height_at_end` over the new length, so its slope changes. The doors and the windows that stood in the wall and are out of it afterwards are named, `baseboard`, `left_color` / `right_color` / `color`, `left_texture` / `right_texture` / `texture`. When one of its keys can't be applied, nothing is changed; a key it doesn't have is reported with the key or the command to use |
| `split_wall` | Cuts a wall in parts: `id`, then `at` (a point `[x,y]` or a list of points, each taken at the point of the wall the closest to it) or `at_distance` (cm from its start, a number or a list). Each part keeps the thickness, the colors, the textures, the finishes, the baseboards and the properties of the wall; a sloped top, the bands of finish whose top slopes and the arc of a round wall are shared between the parts. Each new part is a wall of its own, with its id and its object id. The first part keeps the id and the wall joined at the start, the last one the wall joined at the end, and the parts are joined to each other. A door or a window over a cut stops the command, unless `"force":true`. One undo step |
| `remove_wall_part` | Opens a wall between two points: `id`, `from` and `to` (points), or `from_distance` and `to_distance` (cm from its start). The parts left keep everything of the wall and their joins. A door or a window in the part removed stops the command, unless `"force":true`. `"under":"F28"` in place of the points opens the wall over the width of that door, window or piece, which may be on another level (a foundation wall that runs across a garage door); `margin` widens the opening on both sides. `"height":N` opens the wall up to N cm only and keeps what is above as a header, a piece as `add_header` builds, with the thickness and the color of the wall |
| `join_walls` | Joins an end of a wall to another wall: `wall`, `end` (`start` or `end`), `to`, `to_end`. Without `to_end`, the end of `to` less than 20 cm away is taken, or `to` itself where the wall ends against its side. The end moves to the end of the other wall, unless `"move":false` |

```json
{"action":"add_rectangular_room","name":"Kitchen","next_to":"Living room","side":"east","width":380,"depth":420}
{"action":"modify_room","id":"R12","ceiling_visible":false,"name":"Bonus room"}
{"action":"modify_wall","id":"W4","baseboard":{"height":90,"thickness":2,"texture":"Small red bricks","side":"left"}}
```

Every room is drawn with a flat ceiling. Over a terrace or for a paved area
outdoors, hide it with `"ceiling_visible":false`: otherwise it shows as a
slab at the height of the level. Under a sloped roof, give the room a
[ceiling that follows the roof](#ceilings-under-a-roof).

A baseboard as high as needed, with a color or a texture, is how one wall
gets two finishes by height - a brick base under siding. `"baseboard":false`
removes it.

### Ceilings, two-story rooms, wall finishes, openings and railings

| Command | What it does |
| --- | --- |
| `modify_room` | Also `"ceiling_height":N` (cm above the floor of the room; `"level"` puts it back at the top of the level), `"ceiling_level":"<level>"`, `ceiling_thickness`; `"ceiling":true` or `false` shows or hides the ceiling, as `ceiling_visible`; and `wall_color` or `wall_texture`, which paints every wall side that faces the room, the ones that had a finish too (`"only":"unpainted"` leaves those) |
| `modify_level` | `height` with `"keep_wall_heights":false` gives the new height to the walls that were as tall as the level; the answer lists them |
| `add_ceiling` | A ceiling that isn't the one of a room, over a place no room covers: `points`, `level`, `height` above the floor of the level (by default its top) or `match` (a room whose ceiling gives the height, the color, the texture and the thickness), `color`, `thickness`, `name`. It is saved as a room without floor, marked `com.eteks.sweethome3d.ceilingOnly`, listed apart from the rooms and left out of areas, `room_schedule` and `get_report` `"follow":["R13","R17"]` (or `true` with `match`) keeps its height equal to the one of the ceiling of the first of these rooms when a command changes it |
| `open_to_above` | A two-story room in one step: `room`, `to_level`, `ceiling` (`level`, `follow_roof`, `none`), and `overlook` with `along` (`north`...), `railing` (a style of `add_railing` or a catalog name), `height`, `upper_wall` (`remove`, `low`). The levels without rooms (the one of a roof, of helpers) are ignored, the ceiling is the one of the rooms of `to_level` when they have a `ceiling_height`, and no wall is added along a side that walls of any level already close. The answer lists what is still inside the opened space |
| `paint_rooms` | Gives each wall side the color or the texture of the room it faces: `rooms`, `level`, `"only":"unpainted\|all"`, `color` or `texture` for the rooms that have none |
| `modify_wall` | Also `left_finish` / `right_finish`: up to 4 finishes from the floor up, each with `to` (a height, or `"roof"` to stop under a lower roof of any kind, named by `"roof":"F12"` if needed) and `color` or `texture`; `openings` replaces the openings of the wall |
| `add_opening` | An opening in a straight wall without a door or a window: `wall`, `from` and `to` (cm from the start of the wall) or `center` and `width`, `bottom` and `top` or `height`, `lining`, `lining_color`. `delete` removes it |
| `add_header` | A beam over an `opening` (an opening, a door or a window), along a `wall` with `from` and `to`, or between two `points`: `bottom`, `top` or `height`, `thickness`, `bearing`, `color`, `"to_walls":false`. What a wall as thick as the header already closes is left out, and nothing is added where it closes everything, unless `"force":true` |
| `add_soffit` | A lowered part of a ceiling over `points`, or over a whole `room`: `bottom`, `top`, `color` or `texture` |
| `add_railing` | A railing along `points` (`[x,y]` or `[x,y,z]`): `height`, `style` (`square`, `turned_balusters`, `cable`, `glass`), `spacing`, `top_rail`, `color` (balusters), `rail_color` (the top rail), `post_color` (the posts or newels, the `color` by default), `level`; `"stairs":"F3"` with `side` follows stairs and goes on along the points: stairs made by `add_stairs`, or any staircase whose treads are found in its model (see [Stairs of any model](#stairs-of-any-model)) |
| `modify_railing` | Builds a railing again with other options: `id`, then any option of `add_railing` |

```json
{"action":"modify_room","id":"R4","ceiling_height":243.84}
{"action":"open_to_above","room":"R11","to_level":"Level 1","overlook":{"along":"north","railing":"turned_balusters","height":91}}
{"action":"modify_room","id":"R2","wall_color":"#D5AC6B"}
{"action":"paint_rooms","only":"unpainted"}
{"action":"modify_wall","id":"W52","left_finish":[{"to":"roof","color":"#D5AC6B"}]}
{"action":"add_railing","points":[[100,300],[500,300]],"height":91,"style":"square","spacing":12}
```

See [Ceilings and two-story rooms](HOUSE_MODELING_TUTORIAL.md) and the section
on wall finishes, openings, headers and railings in the same guide.

## Levels and stairs

| Command | What it does |
| --- | --- |
| `add_level` | Adds a level above the others and selects it: `name`, `elevation`, `height` |
| `select_level` | New items go to the selected level: `name` (a name or an id; `level` is read too). A wrong key or name is answered with the key expected and the levels of the home |
| `modify_level` | `new_name`, `elevation`, `height`, `floor_thickness`, `viewable`, `elevation_index` |
| `delete_level` | Deletes an empty level, given by `name`, `id` or `ids` (several levels). One that isn't empty is refused with the list of what is on it, unless `"move_contents_to":"<level>"` or `"delete_contents":true` |
| `merge_levels` | Moves everything `from` a level `into` another one and deletes it. Furniture keeps its height above the ground |
| `move_to_level` | Moves furniture, walls or rooms to `level`. Furniture keeps its elevation above the floor of its level, except a piece already at the height of the level it goes to (a window kept in the level under the one it shows in), which keeps its height above the ground. `"keep":"absolute"` (the height above the ground) or `"relative"` (the elevation) chooses, and the answer gives the new elevations |
| `add_stairs` | Stairs from the selected level to the next one, which they cut open: `x`, `y`, `angle`, `width`, `shape` (`straight`, `L`, `U`, `spiral`), `turn` (`left`, `right`), `railing` (`true`, `"left"`, `"right"`). Options: `length`, `tread`, `rise`, `color` |
| `set_stair_runner` | A carpet runner on the treads, the risers and the landings of a staircase: `id`, `width`, `color`, `finish` (`fabric` by default), `edge_color` (the color of the treads and the risers that show at its sides). `"runner":false` removes it. See [Stairs of any model](#stairs-of-any-model) |
| `set_cutout` | Sets the opening that stairs, or any piece, cut in the floors and the ceilings they pass, which is their whole footprint otherwise: `id`, then `rect` (`{"left":N,"right":N,"front":N,"back":N}`, distances in cm from the center of the piece as the plan shows it, each one the half of the piece by default and free to go beyond it), or `points` (an outline `[[right,front],...]` in cm from the center), or `plan_points` (an outline in the coordinates of the plan). `margins` grow or shrink each side of a rectangle or of the footprint, `offset` (`{"right":N,"front":N}`) moves the outline. `"mode":"footprint"` puts the whole footprint back, `"mode":"none"` stops the piece from cutting. The outline turns, moves, mirrors and stretches with the piece, and is saved as the cut-out shape every version of Sweet Home 3D reads. The answer and `describe_item` give the outline in the plan and the floors it opens `bottom` and `top`, in cm above the bottom of the piece, limit the heights between which it cuts (its bottom and its top otherwise; `null` puts them back): a top under the ceiling of a room open on two stories leaves that ceiling whole. `"cuts":["floors"]` or `["ceilings"]` cuts only those `"mode":"headroom"` computes the opening of stairs made by `add_stairs` from their steps: the part of the flights and landings where the underside of the floor above is less than `headroom` cm (203.2 by default, 6 ft 8 in) over a step; it is kept as an outline. `check_home` reports `stair_headroom` when steps have less than that under a floor left closed `"volumes":[{...},{...}]` gives the piece up to 8 openings, each with its own `rect`, `points` or `plan_points`, `bottom`, `top` and `cuts`: the floor opened over the upper flight only, and a wider well in the ceiling above. They are kept in the property `com.eteks.sweethome3d.cutVolumes`; a version that doesn't know it cuts all the outlines over the height of the piece `"cuts":["floors","ceilings","roofs"]` also cuts the outline as a hole in the roofs built by `add_roof` over it; the hole follows the opening when a command runs after the piece moved or changed, and goes away with it |

A level is designated by its id, or by its name when no other level has it: a
name shared by several levels is refused, with their ids. Add the upper level
before the stairs; the answer gives the floor size the stairs take.

### Stairs of any model

A staircase of the catalog, of a library or of a staircase generator isn't
made by `add_stairs`, so its steps are found in its 3D model: the shapes or
the materials named after treads (`Tread`, `Step`, `Marche`...), or, when
nothing is named, the flat faces of the model that climb by even risers. The
top of each tread, its width, the direction in which each flight climbs and
the landings come from there. A staircase is refused, with the reason, when
no steps are found, and when its steps turn (spiral stairs, winders): only
straight flights and landings are followed.

```json
{"action":"modify_furniture","ids":["F173"],"railing":{"style":"square","color":"#FFFFFF","rail_color":"#3B2416","post_color":"#3B2416","newel":"turned"}}
{"action":"modify_furniture","ids":["F173"],"railing":false}
{"action":"set_stair_runner","id":"F173","width":90,"color":"#E3D9C6","finish":"fabric","edge_color":"#6B2A1E"}
{"action":"set_stair_runner","id":"F173","runner":false}
{"action":"add_railing","stairs":"F173","side":"left","style":"cable"}
```

- `modify_furniture` with `"railing":{...}` replaces the handrail of the
  model: the materials of its own handrail, rods, balusters and posts
  (`Handrail_left`, `HandrailSupport_left`...) are hidden, and a railing is
  built with newels at the foot, at the top and at the corners of the
  landings, balusters standing on the treads and a handrail `height` cm
  above the nosings (91 by default). Options: `style` (`square`,
  `turned_balusters`), `color` (balusters), `rail_color`, `post_color`,
  `newel` (`square`, `turned`), `top_rail` (`square`, `round`, `flat`),
  `spacing`, `post_size`, `side` (`left`, `right`, `both`, for who climbs).
  Without `side`, it goes where the handrail of the model was, or on the
  sides that no wall closes. `"railing":false` hides the handrail of the
  model and removes the railing built; `"railing":true` shows the one of the
  model again. The answer names the materials hidden. A handrail that shares
  its material with the steps, as the one of the staircase of the default
  catalog, can't be hidden alone, and the answer says so.
- `set_stair_runner` lays a thin runner on each tread, around its nosing,
  down each riser and across the landings, around a quarter or a half turn.
  It is centered and at most 4 cm narrower than the treads. `edge_color`
  colors the materials of the treads and of the risers of the model, or the
  whole piece when the steps have no material of their own.
- The railing and the runner are pieces of furniture named `Stair railing`
  and `Stair runner`, kept beside their stairs: they move, turn, change level
  and are built again at the new size with them, are deleted with them and
  come back with them when the deletion is undone, whether the stairs are
  changed by a command or by hand. They are changed and removed through
  their stairs.
- `add_railing` with `stairs` builds a railing of any style of its own along
  one side, which goes on along `points` and doesn't move with the stairs.
- `set_material` with `"visible":false` (or `"opacity":0`) hides one
  material of any model, as the rods above: see
  [Lights, sun, doors and materials](#lights-sun-doors-and-materials).
- `check_home` reports `stairs_top_mismatch` when the top tread of a
  staircase is more than 2 cm above or below the floor of the level it
  reaches: "F173's top tread is 19 cm above the floor of Level 1 (one riser
  too many)". Stairs that end with a riser over their top tread are measured
  at the top of that riser. `fix_home` rescales the height of the staircase
  so its top is flush, and gives the new height of the risers; what is built
  on the stairs follows.

## Doors, windows and furniture

| Command | What it does |
| --- | --- |
| `add_furniture` | A catalog piece by its **exact** name: `name`, `x`, `y`, `angle`, `width`, `depth`, `height`, `elevation`. Also `color`, `tags`, `level`, `name_override` (the name it shows instead of the catalog name), `"mirrored":true`, and `"on_terrain":true` with `offset`. Without `elevation`, a piece put outdoors where a terrain is stands on it. A key that isn't one of these is reported |
| `modify_furniture` | Changes furniture in one command: place, angle, size, elevation, color, name, tags, level, visibility. See [below](#one-command-to-change-furniture) |
| `add_door_or_window` | A catalog door or window: `name`, `x`, `y`, `angle`. Give a point of the center line of the wall and the direction of the wall as the angle. It goes to the level of the wall at that point when the selected level has no wall there (the closest level, if walls of several are there), or to `level`; the answer names that level, and says when no wall is at the point. `panels` (`six`, `four`, `two`, `shaker`, `flush`) gives a door whose leaf swings a model built at its size: frame, casing and a leaf with these panels on both faces, with `hardware` (`knob`, `lever`, `none`), `hardware_color` (`#C9A24A`), `casing` (`false` leaves the frame only) and `color` (`#F4F2EC`); without `name`, the door of the catalog gets it. `modify_furniture` takes the same keys on a door that exists: it keeps its place, its size, its swing, its hinge side and the opening it cuts, and `color` then repaints its leaf and its frame, not its hardware. `type` (`sliding`, `pocket`, `barn`, `bifold`) builds a door that doesn't swing ([below](#doors-with-a-style)). `lite` cuts a lite with glass through the leaf of a door that swings and `sidelights` adds fixed sidelights in its frame ([below](#lites-and-sidelights)). `type` (`arch_top`, `fixed`, `double_hung`), `top`, `grille` and `arch_grille` build a window in one piece, with a round top and muntins ([below](#windows-with-a-round-top-and-grilles)) |
| `replace_furniture` | Swaps pieces for another catalog piece at the same place, angle, level and tags: `name`, `"keep_size":true` |
| `duplicate` | Copies of furniture, each shifted by `dx`,`dy`: `count`; `level` puts the copies on another level |
| `add_trim`, `remove_trim` | The moldings of the walls of a room: chair rail, crown, wainscot, baseboard ([below](#moldings-and-window-treatments)) |
| `add_window_treatment`, `remove_window_treatment` | Blinds, curtains, sheers or a valance at a window, which follow it |
| `search_catalog` | The best catalog matches for `query`, reported in the answer |

Furniture can only be added by a name of the catalog: the `search_catalog`
and `list_catalog` tools find one, and `get_catalog_image` shows it.

### States of furniture and joints of models

A piece can take several shapes, one at a time: see
[Furniture states](FURNITURE_STATES.md).

| Command | What it does |
| --- | --- |
| `add_state` | Gives a piece another state without changing what it shows: `id`, `name`, then `model` (a model file with the size options of `import_furniture`), or `hinges` and `rails` (a pose of its model), or nothing (a copy of the shape shown). `anchor` (`back`, `front`, `left`, `right`, `center`, with `top`, `middle` or `bottom` after a comma for the height: `back,top`), `size`, `current_name`, `"switch":true`. Where the state puts the piece: `offset` (`{"right":N,"front":N,"up":N}` in cm from the place of reference of the piece, or `left`, `back`, `down`), `angle` (degrees added), `pitch` and `roll` (degrees of tilt added); or a fixed place with `"position":"absolute"` and `x`, `y`, `angle`, `elevation`; `elevation` alone or `"absolute":["elevation"]` fixes only the height. `"from_current":true` keeps what the piece shows and where it is as the new state |
| `modify_state` | Changes where a state puts the piece: `id`, `state`, and the keys `offset`, `angle`, `pitch`, `roll`, `elevation`, `x`, `y`, `position`, `absolute`, `anchor` of `add_state`. A piece in this state moves with it. `"reference":true` makes the place of this state the place of reference, without moving anything |
| `set_state` | Puts pieces in one of their states, in one undo step: `ids`, `state`. The answer gives the size, the corners and, for a piece its states move, the elevation and the angle |
| `rename_state` | `id`, `state`, `new_name` |
| `remove_state` | `id`, `state` |
| `set_joints` | Turns hinges and slides rails one by one: `ids`, `hinges` (`{"1":90,"seat1_back":25}`, degrees), `rails` (cm), `joint_names` (`{"seat1_back":"hinge_2"}`) |

```json
{"action":"add_state","id":"F12","name":"reclined","model":"/models/recliner-open.glb","width":200,"anchor":"back"}
{"action":"set_state","ids":["F12"],"state":"reclined"}
{"action":"set_joints","ids":["F7"],"hinges":{"1":70}}
```

## Changing items

| Command | What it does |
| --- | --- |
| `move` | `dx`,`dy` (relative) or `x`,`y` (absolute) |
| `rotate` | `angle` (absolute) or `by` (added); `pitch` or `roll` tilts a piece, and both at 0 set it upright |
| `resize` | `width`, `depth`, `height` |
| `set_elevation` | `elevation` above the floor of the level (negative: under it), or `"on_terrain":true` (with `"offset":N` cm above it, and `"align_to_slope":true` to tilt a bench or a shed as the ground under it, by `max_tilt` degrees (20) at most) to put the piece on the ground built by `set_terrain` |
| `set_visible` | `"visible":true\|false` |
| `rename` | `name` |
| `delete` | Deletes the items |
| `select` | Selects items in the application, by `ids`, `names` or `where`, and lists them |
| `set_plan_visibility` | How the plans of the levels above a piece show it: `"value":"draw\|outline\|hide"` |
| `describe_item` | Every property of one item, reported in the answer |
| `reduce_detail` / `restore_detail` | Shows the reduced model of heavy pieces in the 3D view, or the full one |

### One command to change furniture

```json
{"action":"modify_furniture","where":{"tag":"patio"},"dx":50,"angle":90,"height":80,
 "on_terrain":true,"color":"#8E9398","name":"Patio chair","add_tags":["outdoor"]}
```

`modify_furniture` takes furniture by `id`, `ids` or `where`, and only what changes:

| Keys | What changes |
| --- | --- |
| `x`, `y`, or `dx`, `dy` | Its place |
| `angle`, or `by`; `pitch`, `roll` | Its angle |
| `width`, `depth`, `height` | Its size |
| `elevation`, or `on_terrain` with `offset` | Its elevation |
| `color`, `texture` | Its color or its texture |
| `name` | Its name |
| `tags`, `add_tags`, `remove_tags` | Its tags |
| `level` | Its level |
| `visible` | Whether it shows |

A key that isn't one of these doesn't stop the command: the answer warns about it and lists the
keys. `move`, `rotate`, `resize`, `set_elevation`, `set_color`, `rename` and `set_tags` still do
each one of these changes.

### Leftovers

| Command | What it does |
| --- | --- |
| `find_duplicates` | The pieces that repeat another one: same model and size, within `tolerance` cm (5) in the plan and in height above the ground, and at the same angle: two windows one above the other aren't duplicates. The answer ends with the `delete` command that keeps one of each |
| `find_floating` | The pieces outdoors whose bottom is more than `tolerance` cm (10) above or under the ground built by `set_terrain`; what stands in a room or within the outline of the walls is indoors and left alone. The answer ends with the `set_elevation` command that puts them on it |
| `set_site_defaults` | `"on_terrain":false` leaves the pieces added outdoors at the elevation 0 of their level; kept with the home |
| `optimize_models` | Shows the reduced version of every 3D model of `min_kb` KB (500) or more in the 3D view, and tells the ones that have none yet |

Both find commands change nothing, and `where` limits them to some pieces.

## Colors, textures and styles

| Command | What it does |
| --- | --- |
| `set_color` | `color` of furniture; of a wall (both sides, or `"part":"left"\|"right"`); of a room (its floor, or `"part":"ceiling"`) |
| `set_texture` | `texture` of rooms, walls and furniture, with `part` (`floor`, `ceiling`, `left`, `right`). Options: `scale` (2 = twice as large), `angle`, `offset_x`, `offset_y`, and `tint` (`"#RRGGBB"`, multiplied with its colors) and `brightness` (0.6 darkens it, 1 leaves it), which make a texture of its own in the catalog. When no texture matches a photo, `import_texture` with a crop of the photo gives the real one |
| `search_textures` | The best texture matches for `query` |
| `apply_style` | Colors the floor, the ceiling and the facing wall sides of rooms in a named style; `"textures":false` keeps plain colors |
| `list_styles` | The styles |

Several catalog textures may share a name. `set_texture` takes the first one
and says so with the others; add `"category":"<category>"` or
`"catalog_id":"<id>"` to choose. The answer always names the texture applied.

The left side of a wall is at the left of someone walking from its start to
its end.

## Roofs

| Command | What it does |
| --- | --- |
| `add_roof` with `points` | One roof over any polygon, as one piece on a level |
| `add_dormer` | A dormer or a cross gable on a slope of such a roof, with its windows |
| `modify_dormer` | Changes one dormer; the others and their windows are kept |
| `remove_dormer` | Removes one dormer and its windows |
| `modify_roof` | Changes the pitch, the eaves, the overhang or one edge of such a roof |
| `fit_walls_to_roof` | Gives the walls under a roof the height of its underside |
| `headroom` | The height of the ceiling of the rooms under a roof |
| `auto_roof` | A simple roof over the walls of the selected level, on a level named `Roof` above them (the older command) |
| `convert_roof` | Makes a roof built by `auto_roof` a roof as `add_roof` builds them, with the same eaves (`"keep":"top"` for the same top) |
| `adopt_roof` | Replaces the pieces of furniture that make a roof by a roof as `add_roof` builds them, measured from these pieces and from the walls under them |

```json
{"action":"add_roof","level":"First floor",
 "points":[[-20,-20],[1020,-20],[1020,740],[-20,740]],
 "eave_height":120,"pitch":40,"overhang":50,"type":"gable",
 "texture":"Red tiles","texture_scale":2,"gutters":true,"ridge_cap":true}
```

| Field of `add_roof` | Meaning |
| --- | --- |
| `points` | The outside corners of the walls it covers |
| `level` | The level it stands on (default: the selected one) |
| `eave_height` | Height of the top of these walls above the floor of the level |
| `pitch` | Slope in degrees |
| `overhang` | How far it goes beyond the walls |
| `type` | `hip`, `gable` (gables at the ends of each wing), `shed` (one slope rising from `low_side`) or `flat` |
| `edges` | Instead of `type`, one item per edge, the first from point 1 to point 2: `{"type":"hip"}` is an eave with a slope rising from it, `{"type":"gable"}` a vertical end, `{"type":"abut"}` an end against the wall of a taller part of the building: no overhang and no gable wall there. An edge may have its own `pitch`, `overhang` and `eave_height` (see "Eaves at different heights") |
| `texture`, `texture_scale`, `texture_angle`, `color` | The covering |
| `gable_color`, `fascia`, `fascia_color`, `underside_color`, `soffit`, `ridge_cap` | The finish |
| `gutters`, `downspouts` | Gutters along the eaves, with their downspouts |
| `gable_walls` | The walls the roof draws under its gables, on by default |
| `thickness` | Thickness of the roof |
| `holes` | Outlines cut through the roof, each as `[[x,y],[x,y],[x,y],...]`: the shaft of a skylight, the chase of a chimney. `modify_roof` replaces them, and `"holes":[]` removes them |

How the shape is computed: the polygon is covered by convex parts - itself if
it is convex, the largest rectangles in it if its corners are square. Over
each part a plane rises from each eave and the roof is the lowest of them.
Where parts overlap, the highest shows: the wings of an L, T or U shaped
house meet in valleys, and the ridge of a narrow wing ends in the slope of a
wider one. This equals a straight skeleton for a convex polygon only. A
polygon that is neither convex nor made of square corners is cut in parts
that may meet with a step; the answer says so, and one `add_roof` per wing
gives a better result.

### Dormers

```json
{"action":"add_dormer","roof":"F51","side":"south","offset":300,"width":240,"height":150,
 "type":"gable","window":"Small window","windows":2}
{"action":"add_dormer","roof":"F51","side":"north","offset":200,"width":300,"height":140,
 "setback":0,"ridge":"match","windows":[{"name":"Small window","width":90,"height":110}]}
{"action":"modify_dormer","roof":"F51","index":1,"width":260,"windows":3}
{"action":"remove_dormer","roof":"F51","index":2}
```

| Field of `add_dormer` | Meaning |
| --- | --- |
| `roof` | The id of the roof. It may be left out when the home has one roof |
| `side` | The eave the dormer looks over: `north`, `south`, `east`, `west`, or `"edge":N` |
| `offset` | Centimeters from the west or north end of that side (for an `edge`, from its start) to the **center** of the dormer |
| `position` | The same place as a fraction, from 0 to 1. A value above 1 is read as centimeters, and the answer says so |
| `width`, `height` | Its width and the height of its front wall |
| `type` | `gable`, `shed`, `hip` or `flat` |
| `setback` | How far its front wall stands back from the eave (default 40); 0 puts it in line with the wall of the house |
| `pitch` | The slope of its own roof |
| `ridge` | `"match"` raises its ridge to the top of the roof: a cross gable |
| `window` | The catalog window of its front wall |
| `windows` | A number, for that many `window` side by side, or a list where each item is a name or `{"name","width","height","sill"}` |
| `window_spacing` | The space between its windows in cm, the group centered in the front: 0 for windows mulled together, their frames touching. Without it, the windows are spread along the front, one in each equal part |

The opening a dormer cuts in the roof ends at its side walls, whatever the
width of the dormer. Its windows are doors and windows of the home; a dormer
without `window` and without a name in `windows` is built without window, and
the answer says so.

`modify_dormer` takes `index` (the dormers are numbered from 1, in the order
`describe_item` on the roof lists them) and any field of `add_dormer`.
`remove_dormer` takes `index`; the dormers after it are numbered again. Both
leave the other dormers alone: their windows keep their ids, their place and
the size you may have given them by hand. The windows of the changed dormer
move with it.

### Changing a roof

```json
{"action":"modify_roof","roof":"F51","pitch":35,"eave_height":140,"raise_walls":true}
{"action":"modify_roof","roof":"F52","edge":{"index":2,"type":"abut"}}
```

`modify_roof` changes a roof built by `add_roof` with `points` without
building it again: any field of `add_roof`, or `edge` (one edge) / `edges` (a
list), each with the `index` of the edge - the edge 1 goes from point 1 to
point 2 - and its `type`, `pitch` or `overhang`. Its dormers and their windows
are kept. `"rebuild":true` alone builds the roof again as it is, with what
this version repairs in its model. `"raise_walls":true` moves the top of the walls under the roof by as
much as its eaves moved.

### Eaves at different heights

```json
{"action":"modify_roof","roof":"F439","edge":{"index":1,"eave_height":170},"raise_walls":true}
{"action":"fit_walls_to_roof","roof":"F439"}
```

An edge takes its own `eave_height`: the height of the top of the wall under
it, above the floor of the level of the roof, as the `eave_height` of the
roof. It is for a roof that sits on two-story walls and comes down to a knee
wall on one side.

- The slope of that edge rises from its own height. Where it meets the other
  slopes, the hips, the valleys and the ridge move: the ridge goes away from
  the lower eave and comes down, unless other slopes set the top.
- `"keep_top":true` makes the slope of that edge steeper (or flatter) instead,
  so the top of the roof stays where it was. The answer gives the new pitch.
- Beside a lower eave, the roof comes down along the walls of the next edges:
  their top isn't level there. `"raise_walls":true` moves the walls under the
  edge to its new height, and `fit_walls_to_roof` cuts the walls beside it
  along the slope.
- `"eave_height":false` in the edge gives it the height of the roof again. A
  new `eave_height` of the roof moves the edges that have their own by as much.
- `headroom` and `modify_room` with `"ceiling":"follow_roof"` read the roof as
  it is: the low part under the slope, then the flat ceiling.
- `convert_roof` first, for a roof built by `auto_roof`.

An eave may also change height along one edge:

```json
{"action":"modify_roof","roof":"F439","edge":{"index":1,"eave_spans":[[0,400,150]]}}
{"action":"fit_walls_to_roof","roof":"F439"}
```

- Each span is `[from, to, height]`: two distances in cm from the start of the
  edge (its first point), and the height of the top of the wall between them.
  The rest of the edge keeps its own height.
- The roof is cut across at the ends of a span. The part over the span rises
  from its lower eave to a lower ridge, and a wall closes the step between it
  and the part beside it. The slope of the opposite edge doesn't move.
- `fit_walls_to_roof` cuts the wall under the edge where the eave changes
  height, and the walls across the house under the step.
- The spans are for an eave (an edge of type `hip`), at least 20 cm long.
  `"eave_spans":false` removes them. A new `eave_height` of the roof moves
  them by as much.

### A roof that stops at a taller wall, and its gutters

```json
{"action":"modify_roof","roof":"F52","edge":{"index":4,"type":"clip"}}
{"action":"modify_roof","roof":"F52","clip_to_rooms":["R11","R12"]}
{"action":"set_gutters","roof":"F52","edges":[{"index":3,"gutter_spans":[[0,320],[700,1447]]}],"downspouts":[{"edge":3,"at":120}]}
```

- An edge of type `clip` keeps the shape the roof had at that edge and cuts it
  at the vertical plane of that edge, without overhang, fascia, gutter,
  downspout or gable wall there: an eave keeps its slope, a gable stays a
  gable, and the top of the roof doesn't move. `"clip_of":"hip|gable"` in the
  edge gives that shape; it is stored when an edge becomes a `clip`. `abut`
  still makes a lean-to rising toward the wall.
- `clip_to_walls` (ids of walls), `clip_to_rooms` (ids of rooms) and
  `"clip":"taller_walls"` cut the roof where it would enter taller parts of
  the building; `"clip":false` removes the cut. The overhangs of eaves and of
  gables are cut with the roof. A wall of `clip_to_walls` cuts what is behind
  it, seen from the middle of the roof. A wall that runs past a side of the
  roof, its middle being beyond the ends of the wall, cuts the part that the
  other walls and it enclose; when that isn't clear, only the wall itself is
  cut out of the roof and the answer says so. Where a wall cuts the roof, the
  roof has no fascia nor gutter, and its end is closed in the color of the
  roof. A dormer whose place is clipped is kept, its
  front at the face of the wall that clips the roof, without front wall nor
  window there.
- In `modify_roof`, `edges` whose items all give their `index` changes these
  edges only, as `edge` does; a list without numbers gives every edge again.
- An edge keeps the `eave_height` and the gutter that are its own when
  `modify_roof` gives a `type` for the whole roof. A list of `edges` without
  numbers, or new `points`, replaces every edge: the answer then names each
  edge that has no eave height of its own any more, with the height it had.
  `describe_item` of a roof lists the eave of each edge that has its own.
- `set_gutters` on a roof built by `auto_roof` converts it first, as
  `convert_roof` does, with the same eaves, and says so: an automatic roof has
  no edges to hang gutters on.
- `set_gutters` changes the gutters, the fascia and the downspouts of a roof
  without building its shape again: `gutters`, `downspouts` (true, false, or a
  list of `{"edge":N,"at":N}`), `gutter_color`, `fascia`, `fascia_color`, and
  `edges` with `index`, `gutter`, `gutter_spans` (cm from the start of the
  edge) and `fascia`.
- A downspout ends on the first roof under it, where it empties through an
  elbow, as the pipe of a two-story roof that stops on the roof of a garage;
  `"to":"ground"` in a downspout of the list runs it down to the ground.
  The windows of the dormers stay where they are, also when they were
  moved to an other level.
- Dormers stay on their side at the same place when the points or the edges
  of the roof change. A change of a roof names the walls left above it.
- A key that an edge, a dormer or a window of a dormer doesn't have is
  reported, as is a value that was changed to fit.

### Walls under a roof

`fit_walls_to_roof`: `roof` (its id). The outside walls under the roof get the
height of its underside; `"all":true` includes the inside walls, `ids`
chooses walls. The top of a wall is one straight line, so a wall is cut where
the roof changes above it: under a peak, and at the sides of a dormer or of a
cross gable, where the wall goes up to the roof of the dormer. The walls
added stay at the level of the wall they continue and joined to it, and the
answer gives their ids. Run it again after the roof or its dormers change.

A wall that rises above the roof but belongs to a taller part of the building
beside it is left as it is, and the answer names it: a wall that a wall of
the level above continues, the wall of a room whose ceiling is above the roof
where the roof doesn't go 60 cm into that room, or a wall under another,
higher roof. Fitting it would cut a two-story wall down to the one-story roof
beside it. `"force":true` raises such a wall where the roof is above it, as
under a gable that goes above it, and lowers it nowhere: the wall is cut
where the roof crosses its top. `"lower":true` with `"force":true` cuts it
down to the roof. `"raise_only":true` does the same for every wall given,
whatever part of the building it belongs to: it is what `fix_home` runs for
a `roof_end_open`. The answer names the walls that were lowered. The parts of
a wall that is cut share its bands of finish whose top slopes. The answers of `modify_roof`,
`add_dormer`, `modify_dormer` and `remove_dormer` name the walls left above
the roof by the same rule.

`fit_walls_to_roof` works on a roof built by `auto_roof` too. Such a roof is
full from its base to its top, so the walls go up to 1 cm under that top. Its
shape is read from its model, at the size, the place and the angle the piece
has now.

```json
{"action":"convert_roof","roof":"F12"}
{"action":"convert_roof","roof":"F12","thickness":20,"color":"#6B4A3A","gable_walls":false}
```

`adopt_roof` is for a roof made of pieces of furniture: the halves of a gable
taken in a catalog, with thin panels that fill its ends. The gaps between
such pieces and the walls can't be measured nor repaired, so the command
replaces them by one roof built as `add_roof` does:

```json
{"action":"adopt_roof","pieces":["F445","F446","F433","F434"]}
{"action":"adopt_roof","pieces":["F445","F446"],"pitch":41,"overhang":25,"keep_pieces":true}
```

- the pieces less than 15 cm thick are the panels of the gables, the other
  ones the slopes; they must be along the axes of the plan;
- the ridge runs along the side that two halves share (`"ridge":"x"` or
  `"y"` says otherwise);
- the walls that bear the roof are the ones whose top is where the pieces
  start: the roof goes on their level, its outline is their outside and its
  eaves are at their top;
- the pitch is the height of the tallest piece over what it covers across
  the ridge, and the overhangs are how far the pieces go beyond the walls;
- the two edges where the ridge ends are gables. An edge along a taller wall
  over 90 % of its length is a `clip` edge, and a taller wall along a part of
  an edge goes in `clip_to_walls`;
- the color of the slopes and of the gables are the ones of the pieces.

`points`, `pitch`, `eave_height`, `overhang`, `level`, `color`,
`gable_color`, `gable_walls` and `thickness` give other values. The answer
tells what was read. The pieces are deleted unless `"keep_pieces":true`; one
undo brings them back. `check_home` lists the roofs still made of pieces as
`roof_pieces`.

`convert_roof` makes a roof built by `auto_roof` a roof as `add_roof` builds
them, which `modify_roof`, `add_dormer` and `set_gutters` change. Its eaves
and its underside start where the base of the old roof was, and its thickness
is added above, so nothing new comes down into the rooms under it;
`"keep":"top"` keeps its top instead and lowers its eaves by its thickness.
It gets the corners of the old roof as its points, without
overhang nor gutters, and one edge per side: an eave with its pitch where the
old roof sloped up, a gable elsewhere. It is `thickness` cm thick (15 by
default) and open under its slopes, where the old one was full. It can be
undone.

### Ceilings under a roof

```json
{"action":"modify_room","id":"R7","ceiling":"follow_roof"}
{"action":"modify_room","id":"R9","ceiling":"follow_roof","flat_ceiling_at":260}
{"action":"headroom","ids":["R7","R9"]}
```

`"ceiling":"follow_roof"` (for `add_room` and `modify_room`) gives a room
under a roof built by `add_roof` a ceiling under its slopes, dormers
included, in place of the flat one. `"flat_ceiling_at":N` levels it at N cm
above the floor where the roof is higher: a cathedral ceiling with a flat
middle. Where a wall of the room stops 60 cm or less under that ceiling, as a
wall that slopes away under the roof of a dormer, the ceiling gets panels
that close it down to the wall, so no slit shows the roof or the sky; run the
command again after such a wall changes. `"ceiling":"flat"` gives back the flat ceiling of the level. The
ceiling is a piece of the home named after the room; it is built again when
the roof, its dormers or the room change, and isn't drawn in the plan.

### Sloped ceilings without a roof

```json
{"action":"modify_room","id":"R18","ceiling_slopes":[{"side":"north","from":170,"pitch":26}]}
{"action":"modify_room","id":"R18","ceiling_slopes":[{"edge":2,"from":120,"pitch":40},{"side":"south","from":120,"pitch":40}],"flat_ceiling_at":240}
{"action":"modify_room","id":"R18","ceiling_slopes":false}
```

`"ceiling_slopes"` gives a room a sloped ceiling of its own, for a room
under a roof or an attic that isn't modeled, as a room with a knee wall. Each
slope rises from a side of the room: `side` is `north`, `south`, `east` or
`west` (the side of the box around the room), or `edge` is the number of a
side of the room, from 1 (the side 1 goes from its first point to its second
one). `from` is the height in cm of the ceiling above the floor along that
side, and `pitch` the angle of the slope in degrees. The ceiling is the
lowest of the slopes and of its flat part, which is at the height of the
ceiling the room had (its `ceiling_height`, otherwise the height of its
level) or at `flat_ceiling_at`. The roofs above the room aren't read. The
answer gives the area under each slope, how far from its side it reaches the
flat part, and the headroom; `headroom` and the views from inside the room
read these slopes. `"flat_ceiling_at"` alone moves the flat part,
`"points"` builds the ceiling again on the new shape, and
`"ceiling_slopes":false` (or `"ceiling":"flat"`) gives back the flat
ceiling. `"ceiling_slopes"` and `"ceiling"` can't be given together.

`headroom` reports, for the rooms given by `ids` or for every room, the
lowest and the highest height of the ceiling and the floor area at least
213 cm (7 ft) high. `describe_item` on a room gives the same. A room that
shows a ceiling of its own also gets what is over it: the least distance from
that ceiling to the underside of a roof built by `add_roof`, with the place,
and to the underside of the floor of a room above. A ceiling above the
underside of a roof is one the roof comes through:

```
- R5 "Hallway": 250 cm high; its ceiling at 250 cm is 4.2 cm under the underside of the roof F12 where they are the closest, at (312, 905)
- R4 "Bedroom": headroom from 202 to 240 cm, ...; its ceiling at 240 cm is 37 cm ABOVE the underside of the roof F3 where they are the closest, at (5, 595): the roof comes through that ceiling
```

In the plan, slabs and pieces made of parts are drawn seen from the top,
whatever the preference for furniture icons. A roof is a thin dashed outline at its own level and at the
levels above, and a click there doesn't select it (select it in the furniture
list). `set_plan_visibility` changes this.

## Slabs and ground

| Command | What it does |
| --- | --- |
| `add_slab` | A slab of any shape, as a piece of furniture: a driveway, a garage floor, a terrace, a ramp |
| `set_terrain` | The ground, through points of known height |

`add_slab`: `points`, `top` (height of its top above the floor of the level,
which may be negative), `thickness`, `color` or `texture` (with
`texture_scale`, `texture_angle`), `side_color`, `name`.
`"top_at":[[x,y,z],[x,y,z],[x,y,z]]` tilts its top through three points.

`add_room` and `modify_room` take `"floor_offset":N` with
`"slab_thickness":N`: a slab with the finish of the floor replaces the floor
of the room, which is hidden.

```json
{"action":"set_terrain","texture":"Grass",
 "points":[[-1400,-1200,60],[2800,-1200,60],[-400,760,0],[1900,760,0],[-1400,2400,-140],[2800,2400,-140]],
 "areas":[{"points":[[0,1030],[400,1030],[400,2500],[0,2500]],"color":"#77777A"}]}
```

`set_terrain`: `points` `[x,y,z]`, joined by triangles, or
`"grid":{"x","y","width","depth","heights":[[z,...],...]}`. `z` is in
centimeters, 0 being the floor of the level at the elevation 0. `texture` or
`color` for the whole, `areas` for parts with a finish of their own. Calling
it again replaces the ground.

- The 3D view of Sweet Home 3D draws a flat ground at the height 0, except
  over what stands on a level under it. The ground therefore goes to a level
  under the others (`Terrain`, added if needed) and is hidden in the plans of
  the other levels.
- The ground is left open under the rooms it reaches and under their walls,
  so the floors show. It is built again by itself when rooms or walls are
  added, moved or deleted, also by hand in the plan, and after undo.
- A slab whose top isn't above the height 0 is hidden by the flat ground
  where no terrain replaces it; the answer of `add_slab` says so.

## Grading and terrain measures

`set_terrain` builds the ground from points. These commands read it from a grid of heights or from
a file, shape it, and measure it. The ground takes up to 100 000 points.

| Command | What it does |
| --- | --- |
| `set_terrain` with `raster` or `file` | The ground from a grid of heights, a GeoTIFF, an Esri ASCII grid, x y z lines or a LAS point cloud |
| `add_terrain_patch` | Refines a part of the ground with finer points, the rest staying as it is |
| `trees_from_lidar` | Finds the treetops of a LAS point cloud and plants a tree at each one |
| `shift_terrain` | Moves the whole ground up by `offset` cm (down if negative), or puts it at a height at a place with `pin` |
| `reseat_all` | Puts the plants and the pieces back on the ground, and builds the fences again on it |
| `modify_terrain_area` | Changes the finish of one area of the ground, or of a part of it, without touching the heights |
| `terrain_areas` | Lists the areas of the ground and the grading recorded with it |
| `add_pad` | A flat or sloped pad cut or filled under a polygon, the ground joining it around |
| `flatten_area` | A pad at the mean height of the ground in a polygon |
| `smooth_area` | Softens the bumps of the ground in a polygon |
| `add_berm`, `add_swale` | A rounded mound, or a shallow channel, along a line |
| `grade_path` | The ground of a road, a driveway or a path along a center line |
| `extend_terrain` | Extends the ground to cover every item of the home plus a `margin` |
| `cut_fill_report` | The volumes cut and filled since the ground was first graded |
| `contours` | Draws the contour lines of the ground in the plan |
| `spot_elevations` | The height of the ground at points, with labels in the plan |
| `slope_map` | The share of the ground by slope, and its steepest places |
| `site_report` | The site in figures: lot, built and paved surfaces, lawn, fences, trees, beds, earth moved, slopes |
| `export_site` | Writes the site as GeoJSON in longitude and latitude |

```json
{"commands":[
  {"action":"set_terrain","file":"/home/me/lot.asc","srs":"EPSG:2240","units":"ft",
   "max_points":30000,"pin":{"x":250,"y":900,"height":-15}},
  {"action":"add_pad","points":[[0,0],[1200,0],[1200,900],[0,900]],"height":-10,"blend_distance":300},
  {"action":"grade_path","points":[[1400,900],[1400,2400],[900,3000]],"width":350,"cross_slope":2},
  {"action":"add_swale","points":[[-300,-200],[-300,1100]],"depth":25,"width":200},
  {"action":"contours","interval":30},
  {"action":"cut_fill_report"}
]}
```

### Heights from a raster or a file

- `raster` is `{"x0","y0","cell","cols","rows","heights"}`: `x0`, `y0` is the place of the first
  height, at the top left; `cell` the distance between two heights in cm; `heights` the rows from
  the top of the plan to its bottom, one after the other (or a list of rows), in cm.
- `file` is the absolute path of a **GeoTIFF** (`.tif`: one band of 16 or 32 bit integers or of
  32 or 64 bit floats, not compressed or compressed by Deflate or LZW, not BigTIFF), of an
  **Esri ASCII grid** (`.asc`), of a text of `x y z` lines (`.xyz`, `.txt`, `.csv`), or of a
  **LAS point cloud** (`.las`), of which the points of the ground class are kept, or without
  classes the lowest point of each cell. `units` (`m` by default, `ft`, `cm`) is the unit of its distances and
  `z_units` the one of its heights. Its place is given by `"srs":"EPSG:2240"` with the
  georeference of the home, or by `x`, `y`, the place in the plan of its lower left corner, its
  north up the plan.
- The heights are thinned to `max_points` (20 000, up to 100 000): more are kept where the ground
  changes, and `max_error_cm` (5) is the error accepted.
- `datum_offset_cm` is added to every height. `"pin":{"x","y","height"}` moves the ground up or
  down for it to be at that height at that place, like the bottom of a doorstep.
- Compressed LAZ point clouds aren't read: `laszip -i in.laz -o out.las` writes a LAS file.
- **The edge of scattered points.** Points that don't fill a rectangle have a ragged edge, and the
  triangles that join them would close it with long thin slivers, whose slopes don't exist.
  `"max_edge":N` leaves out the triangles of the edge that have a side along it longer than N cm,
  one after the other from the outside: the triangles inside the ground are kept whatever their
  size, so the ground under a house without ground points stays. `"max_edge":"auto"` takes 5 times
  the usual distance between the points, and it is the default for the points of a `.xyz` or
  `.las` file; `"max_edge":0` keeps every triangle. The answer tells how many were left out.
  `"clip":[[x,y],...]` keeps only the ground inside an outline, as the one of the lot with a
  margin. Both are kept with the ground: grading it doesn't bring the slivers back.
- `"resample_cm":N` grids the points before they are joined: the mean height of the points of
  each square of N cm, at its center.
- **A ground that replaces another one** keeps the `areas` of the old one - the finishes of the
  lawn, the street, the driveway - unless `areas` is given, `[]` for none. This is true of
  `set_terrain` in all its forms and of `fetch_elevation`.
- `add_terrain_patch` takes `points`, a `raster` or a `file` the same way: they replace the points
  of the ground inside the box around them. It isn't counted as earth moved.
- `trees_from_lidar` reads a `.las` `file` placed the same way. A treetop is what stands more than
  `min_height` cm (300) above the ground and is the highest within `window_m` meters (3). Each one
  becomes a generated tree with its height and the radius of its crown, a conifer when its crown
  is narrow, with the `tag` `lidar` for `update_trees` and `relabel_trees`.
  - A classified cloud gives its trees by its vegetation points only (classes 3 to 5). With a
    ground class and no vegetation class, the unclassified points are taken, poles and cars among
    them; without any class, the lowest points are the ground and a building counts as trees.
  - The tops over the building points of the cloud (class 6, and the cells around them for the
    edge of a roof) are left out, as the ones over the rooms of the house, its roofs and the
    neighbor buildings of the home.
  - A lower top under the crown of a higher tree is merged with it, so a wide crown isn't cut
    into several trees. The crown of a tree stops where the canopy falls under half its height or
    rises again towards the next tree.
  - The trees stand on the ground, and the answer tells how many tops were left out or merged.

### Grading

Each grading command builds the ground again with its finishes, as one step of undo, and tells the
earth it moved.

**What stands on the ground follows it.** After a grading command, and after a `set_terrain` or a
`fetch_elevation` that replaces the ground, the generated plants, the pieces put on the terrain
(`on_terrain`), the outdoor structures and the neighbor buildings go up or down by what the ground
changed under them, keeping the offset they had above it, and the fences whose ground changed are
built again. The answer tells how many. A structure built for a slope - a deck, a path - is moved
by the change at its center and named in the answer when the ground didn't change the same way
under all of it. What stands on the floor of a room, or out of the ground, isn't moved.

- `"reseat":false` on any of these commands leaves everything at its height.
- `{"action":"reseat_all"}` puts things back later, without the ground as it was: the generated
  plants at their `offset`, the pieces put on the terrain on it, and every fence built again. The
  structures that aren't at the height of the ground at their center, as a pool that is dug, are
  listed and keep their height.

| Command | Parameters |
| --- | --- |
| `add_pad` | `points` of the polygon, `height` in cm (the mean of the ground there by default), `"slope":{"percent":2,"dir":180}` for a pad that drains (`dir` is the downhill direction: 0 up the plan, 90 its right), `blend_distance` (200) over which the ground joins it, `"blend_curve":"linear\|smoothstep"` |
| `flatten_area` | `points`, `blend_distance` |
| `smooth_area` | `points`, `radius` (300), `strength` from 0 to 1. Only heights change: the part of the polygon out of the ground adds nothing to it |
| `add_berm` | `points` of the line, `height` (60), `width` (300) |
| `add_swale` | `points`, `depth` (30), `width` (200) |
| `grade_path` | `points` of the center line, `width` (300); the ground goes straight from the height of a point to the next one, or through `"heights":[one per point]`; `cross_slope` in % towards the right of the direction walked, `crown` in cm, `"ditch":{"depth":30,"width":100}`, `blend_distance` (150). It shapes the ground only: `add_path` or `add_slab` lays the surface |
| `extend_terrain` | `margin` (500). The new part is at the height of the closest edge: no height is fetched for it |

### Areas of the ground and their finish

The ground has a finish of its own, and `areas` with another one: a driveway, a lawn, a path.
Each area has an id, `A1`, `A2`..., in the order they were given. The last one is drawn above the
others.

- `{"action":"terrain_areas"}` lists them: id, name, finish, bounding box and surface. So does
  `describe_item` with the id of the ground. The surface of an area is the one of its outline,
  counted whole even where another area covers it.
- `modify_terrain_area` changes the finish of one area. The ground is built again from the same
  points, so its heights, its grading and what stands on it don't change.

| Parameter | Meaning |
| --- | --- |
| `area` | The id of the area (`A2`), its name, its `surface` or its texture, or `base` for the ground around the areas |
| `at` | In place of `area`: a point `[x,y]` in the area. The area drawn at that point is the one changed; a point out of every area designates the ground around them |
| `color`, or `texture` with `texture_scale` and `texture_angle` | The new finish. A color replaces a texture, and a texture a color |
| `name`, `surface` | The name of the area, and what it is for `site_report` (driveway, patio, lawn...) |
| `split` | A polygon `[[x,y],...]`: only the part of the area inside it gets the finish, and becomes a new area just above it. With `base`, the polygon itself becomes an area |
| `remove` | `true` gives the area back to what is under it |

```json
{"commands":[
  {"action":"terrain_areas"},
  {"action":"modify_terrain_area","area":"Yard","texture":"Grass"},
  {"action":"modify_terrain_area","at":[1200,2600],
   "split":[[1000,2400],[1600,2400],[1600,3800],[1000,3800]],"color":"#7A5A3A","name":"Bed"}
]}
```

The ids of the areas after the change are in the answer: a split adds an area after the one it is
a part of, and the ids of the following ones go up by one. The id of the ground itself (`F12`)
may change too, as after a grading command.

### Grading kept when the ground is rebuilt

`add_pad`, `flatten_area`, `smooth_area`, `add_berm`, `add_swale`, `grade_path` and the step
that `add_retaining_wall` cuts are recorded with the ground, in the order they were run.
`terrain_areas` lists them. When `set_terrain` or `fetch_elevation` replaces the ground, they are
run again in that order on the new one, and the areas keep their finish.

- A pad is recorded at the height it was built at, also when that height was the mean of the
  ground: the house that stands on it doesn't move when the heights around it change.
- A path without `heights`, a berm, a swale and a smoothed area follow the new ground.
- `"grading"` on `set_terrain` chooses what happens:

| `grading` | What `set_terrain` does |
| --- | --- |
| `replay` (default) | Runs the grading again. If one operation can't be, nothing is changed and the answer names it and tells why |
| `keep_possible` | Replaces the ground, runs again what can be, and names what was lost |
| `drop` | Replaces the ground without any grading |

An operation can't be run again when some of its points are out of the new ground, or of its
`clip`. A smoothed area is lost only when none of the new ground is in its polygon. The check
is made on the new points before their long edge triangles are left out (`max_edge`): an
operation in such a triangle is tried, and named in the answer if it fails.

**A ground graded with 7.33.1 or earlier** has no recorded grading: its pads and paths are only
in its points. `modify_terrain_area` and `terrain_areas` work on it as on any ground. A
`set_terrain` with new points would lose that grading, so it changes nothing and says so, unless
`"grading":"drop"` or `"keep_possible"` is given. What is graded from this version on is recorded
after it. A ground that was never graded is replaced as before.

What isn't recorded: `add_terrain_patch`, `shift_terrain` and `extend_terrain` change the points
of the ground, not its grading, and aren't run again. The grading recorded for a structure
deleted since then, as the step of a retaining wall, is still run again.

### Measures

- `cut_fill_report` compares the ground with what it was before its first grading, in m3 and
  cubic yards, in the whole ground or in `"area":[[x,y],...]`. A new `set_terrain`, or
  `"reset":true`, starts the count again.
- `contours` draws a line every `interval` cm, the ones at 5 intervals thicker and labeled with
  their height in cm; `area` limits them, `color` colors them, `"labels":false` leaves the labels
  out. They are lines of the plan: run `contours` again after the ground changed, and
  `"remove":true` deletes them.
- `spot_elevations` gives the height at each of `points` and writes it in the plan, unless
  `"labels":false`.
- `slope_map` gives the surface by slope (under 2 %, 2 to 5 %, 5 to 8.33 %, 8.33 to 15 %, 15 to
  25 %, over 25 %), the steepest place, and the places at `threshold` % (25) or more. It is a
  table: no overlay is drawn in the plan.

### Site report and export

- `site_report` gives the area of the lot (its property lines), what is built or paved with its
  share of the lot, the lawn left, the planting beds, the generated trees by species, the fences
  by style and by owner, the earth cut and filled and the slopes.
  - **Driveways, patios and paths** are the slabs, the paths, the rooms outdoors and the `areas`
    of the ground that their name, their texture or a tag tells: a room named Driveway, an area
    `{"name":"Street"}` or `{"surface":"patio"}`, an asphalt texture. Names with drive, road,
    street, parking or asphalt count as driveways; patio, terrace, deck, porch or pool as patios;
    walk or path as paths; concrete, paver, stone, brick or gravel as other paved places; lawn,
    grass, mulch or garden aren't paved. With a lot, only their part on the lot is counted, and a
    place under two of them is counted once in the total. Slabs and paths are counted by the
    rectangle around them.
  - **Crowns** are given in all, crowns that overlap counted twice, then over the lot only, each
    place counted once, with the count of trees that stand on the lot.
  - The lots of the neighbors aren't the lot: only the property lines are.
- `export_site` writes `path`, a `.geojson` file, with the lot lines and the other lines, the
  fences (style, height, owner, length, gates), the generated trees and shrubs (species, height,
  crown radius, trunk diameter, tags), the rooms outdoors, the slabs, the roofs and the garden
  pieces. It needs the georeference of the home, and `"replace":true` to overwrite a file.
  - A lot line has a `role`: `subject` for a property line, `neighbor` for the lot of a neighbor
    and for a line drawn by `add_polyline` whose `name` tells a neighbor, a parcel, a lot line, a
    property or a boundary.
  - The rooms of the house are left out, and the answer tells how many:
    `"interior_rooms":true` adds them with the kind `room_interior`. A room is outdoors when its
    name is the one of a driveway, a patio, a deck, a porch, a path, a lawn, a yard, a garden or a
    pool, when it has the tag `site` or `outdoor`, or when walls run along less than half of its
    outline; the tag `interior` keeps a room in the house.

### Limits

- Heights from a web service come through `fetch_elevation`, with the permission of the user.
- BigTIFF, JPEG or LERC compressed rasters and LAZ point clouds aren't read.
- The ground is one surface: a patch refines its points, it isn't a ground of its own.
- `grade_path` builds no curb (`add_curb` does), and `add_pad` no wall (`add_retaining_wall` does).
- A ground of 100 000 points takes about 5 seconds to build and makes a heavy 3D model.

## Site: lot lines, setbacks and georeference

| Command | What it does |
| --- | --- |
| `add_polyline` | A line drawn in the plan: an easement, a utility line, a fence line |
| `add_property_line` | The closed line of a lot, with its area |
| `add_setback` | The line buildings must keep behind, at a distance from a property line |
| `modify_polyline` | Changes a line: `points`, `color`, `thickness`, `dash`, `name` |
| `set_compass` | The north of the plan, the place and the look of the compass |
| `set_georeference` | The place of the plan on the Earth |
| `import_parcel` | Draws the lot lines of a survey from GeoJSON or Esri JSON |
| `get_coordinates` | The latitude, longitude and projected coordinates of points of the plan (`plan_to_geo` is the same) |
| `geo_to_plan` | The points of the plan of places given by latitude and longitude, or by coordinates in a system |

```json
{"action":"add_property_line","points":[[-600,-700],[1900,-700],[1900,1500],[-600,1500]],
 "label":"Lot 12","stakes":true}
{"action":"add_setback","from":"P1","distance":300}
{"action":"add_polyline","points":[[-600,900],[1900,900]],"name":"Sewer easement",
 "color":"#2060C0","dash":"dash_dot","thickness":2}
```

These are lines of the plan, not furniture: they get ids `P1`, `P2`..., are
listed by `get_home`, matched by `where` with `"type":"polylines"`, described
by `describe_item` and deleted by `delete`. They never count as furniture out
of a room.

- `add_polyline`: `points`, `color`, `thickness`, `dash` (`solid`, `dashed`,
  `dotted`, `dash_dot`), `"closed":true`, `name`, `level`, `arrows` (`start`,
  `end`, `both`), and `"elevation":N` to show it in the 3D view at that
  height. In a georeferenced home, `"geo":[[lon,lat],...]` replaces `points`.
- `add_property_line`: `points` and an optional `label`. The answer gives its
  length and its area in m2, sq ft and acres. `"stakes":true` adds stakes at
  its corners and a string between them in the 3D view, which follow the
  ground (`stake_height`, 90 cm by default).
- `add_setback`: `from` (the id of a property line), `distance`, and `side`
  (`inside` by default). The answer gives the area left to build on.

`check_home` reports the walls that stand beyond a setback line or a
property line, as errors, with the id and the name of that line. When several
closed property lines are drawn, only the lot the walls stand in is used, and
the neighbor lots that `import_parcels` draws (kind `neighbor_lot`) never are.

![A lot line shown in the 3D view by its stakes and its string](images/site-lines.jpg)

### North and georeference

```json
{"action":"set_compass","north_direction":12,"latitude":33.95,"longitude":-84.55}
{"action":"set_georeference","lat":33.95,"lon":-84.55,"x":0,"y":0,"rotation":12}
{"action":"import_parcel","srs":"EPSG:2240","geojson":{"type":"Polygon","coordinates":[[[2180338,1437084],[2180420,1437084],[2180420,1437180],[2180338,1437180],[2180338,1437084]]]}}
{"action":"get_coordinates","points":[[0,0],[1000,0]],"srs":"EPSG:2240"}
```

- `set_compass`: `north_direction` is the angle in degrees, clockwise, from
  the top of the plan to the north. The sun of the 3D view and of photos
  follows it. Also `latitude`, `longitude`, `time_zone`, `x`, `y`,
  `diameter`, `"visible":false`. `"georeference":true` gives it the latitude,
  the longitude and the true north of the georeference of the home, when
  they were changed apart.
- `set_georeference`: the point `x`,`y` of the plan is at `lat`,`lon`, and
  the true north is `rotation` degrees clockwise from the top of the plan.
  Or `"points":[{"lat","lon","x","y"},{...}]`, two points known both ways. It
  sets the compass to the true north and is stored with the home.
- `import_parcel`: `geojson` (a Polygon, MultiPolygon, Feature or
  FeatureCollection), or `esrijson` (with `rings`), or the `path` of such a
  file. `srs` is the system of its coordinates. The lot lines become property
  lines, placed by the georeference of the home; in a home without one, the
  middle of the parcel goes to `x`,`y` with the north at the top, and the
  home gets that georeference.
- `geo_to_plan`: `points` as `[latitude, longitude]` or `{"lat","lon"}`, or with
  `"srs":"EPSG:2240"` as `[x, y]` in that system. The answer gives each point of the plan in cm,
  and all of them as a list ready for `points`. A point more than 100 km from the home is refused:
  it is usually a longitude written first.
- `set_georeference` with 3 `points` or more fits the turn and the place of the plan to all of
  them, and tells how far each one is off and the scale between the plan and the ground. The plan
  keeps its scale.
- `get_coordinates`: `points` of the plan, or `ids` of items, with an
  optional `srs` for projected coordinates beside latitude and longitude.

| `srs` | System |
| --- | --- |
| `EPSG:4326`, `EPSG:4269` | Longitude and latitude in degrees (the default) |
| `EPSG:3857` | Web Mercator, meters |
| `EPSG:326xx`, `EPSG:327xx`, `EPSG:269xx` | UTM zones, meters |
| `EPSG:2240`, `EPSG:2239` | Georgia West and East, US survey feet |
| `EPSG:26967`, `EPSG:26966` | Georgia West and East, meters |
| A PROJ text | `+proj=tmerc`, `utm`, `lcc`, `merc` or `longlat`, with `+lat_0`, `+lon_0`, `+k`, `+x_0`, `+y_0`, `+lat_1`, `+lat_2`, `+units=m\|ft\|us-ft` |

Coordinates are computed on the GRS80 ellipsoid, without datum shift: NAD83
and WGS84 are taken as equal, which is right within about a meter. A plan is
flat, so a lot is drawn at its true size around the georeferenced point; this
is for placing a house on its lot, not for surveying.

## Doors with a style

```json
{"action":"add_door_or_window","x":962,"y":877,"angle":270,"width":71,"panels":"six","hardware":"knob"}
{"action":"modify_furniture","ids":["F27"],"panels":"six","hardware":"lever","hardware_color":"#B0B0B0"}
{"action":"add_door_or_window","x":300,"y":0,"width":180,"type":"sliding","glass":true,"open":0.4}
{"action":"modify_furniture","ids":["F1120"],"type":"bifold","panels":"six","leaves":4,"open":0.3}
{"action":"modify_furniture","ids":["F31"],"type":"barn","panels":"two","side":"right","open":0.5}
```

`panels`, `hardware`, `hardware_color`, `casing`, `color` and `type` give a
door a model built for it, in place of the one of the catalog. It stays a
door: it cuts its wall, and `check_home` and the moldings read it as one.

| `type` | Door |
| --- | --- |
| `swing` (default) | The leaves the door of the catalog has, with their hinges and their swing. The door keeps its size and its place |
| `sliding` | `leaves` (2, 3 or 4; 2 by default) on two tracks, which slide over each other |
| `pocket` | One leaf that slides into the wall |
| `barn` | One leaf hung on a rail in front of the wall. The piece becomes as wide as its opening and its leaf beside it, and 12 cm higher for its rail; it cuts its opening only, which stays where it was |
| `bifold` | Pairs of leaves that fold: `leaves` 2 or 4 (4 by default over 110 cm) |

- `panels` is `six`, `four`, `two`, `shaker` or `flush` (`six` by default for
  a door that swings, `flush` for the other types), on both faces of each
  leaf; `"glass":true` makes each leaf a frame around a pane, as a patio door.
- `hardware` is `knob`, `lever`, `pull` or `none`; the doors that slide or
  fold get pulls. `casing` (`true` by default) puts flat boards around the
  opening against both faces of the wall.
- `open` from 0 to 1 shows a sliding, pocket, barn or bifold door open. The
  part of a leaf that is in the wall isn't drawn. A door that swings is
  drawn closed, with its swing in the plan.
- `side` (`left` or `right`, seen from the front of the door) is the side a
  pocket or a barn door slides to and the one a bifold door of 2 leaves folds
  to.
- A door with a `type` other than `swing` is fitted to the wall it stands
  in: its depth is the thickness of that wall plus what stands out of it,
  and it is centered on the wall. The leaf of a barn door and the fold of a
  bifold door are at the front of the door: turn the door by 180 degrees to
  have them at the other side of the wall.
- The keys given change the style the door has, and the others stay.
  `"type":"swing"` gives back a leaf that swings.
- The leaf of a door that swings turns on hinges, as the leaves of the doors
  of the catalog: `open_door`, `set_joints` (`"hinges":{"1":60}`) and the key
  of the visit open it, with what it carries.
- `width` and `height` given to `modify_furniture` build a door that swings
  again at its new size: its rails, its panels and its lite keep their
  proportions rather than being stretched.

### Lites and sidelights

```json
{"action":"add_door_or_window","x":150,"y":730,"width":91.5,"panels":"six","color":"#FFFFFF",
 "lite":{"shape":"oval","glass":"leaded"},"sidelights":{"width":30,"glass":"beveled"}}
{"action":"modify_furniture","ids":["F13"],"lite":{"shape":"arch","width":45,"height":90,"center_height":150,"glass":"frosted"}}
{"action":"modify_furniture","ids":["F13"],"sidelights":{"side":"left"}}
{"action":"modify_furniture","ids":["F13"],"lite":false,"sidelights":false}
```

`lite` cuts an opening through the leaf of a door that swings and fills it
with glass. The lite is part of the leaf: it turns with it when the door
opens, and the 3D view sees through it.

| Key of `lite` | Meaning |
| --- | --- |
| `shape` | `oval` (the default), `arch` (a rectangle under half a circle), `rect` or `half_round` (half a circle on its diameter, as a fan light) |
| `width`, `height` | Its size in cm. Without them it suits the leaf: an oval half as wide as the leaf in its upper half. The height of a `half_round` lite is half its width |
| `center_height` | The height of its center above the bottom of the door. Without it the lite is near the top of the leaf |
| `glass` | `clear` (the default), `frosted`, `leaded` (a lattice of lead in diamonds, with a border) or `beveled` (a border and a chain of diamonds held by zinc came, the edges of each piece brighter) |

- A molding in two steps holds the glass on both faces of the leaf. The came
  of a leaded or a beveled glass is built in relief, not drawn as a tint.
- The rows of panels that the lite reaches leave it their place: a `six`
  panel door with an oval lite in its upper half keeps its two bottom panels.
  A row the lite reaches by a few centimeters only (it keeps at least 60 % of
  its height) is shortened under a rail instead. The answer tells how many
  panels gave way: "the lite takes the place of 2 of its 4 panels".
- The lite leaves 7 cm of the leaf around it; the answer says when it doesn't
  fit, and the door keeps the model it had.
- `"lite":true` is an oval of clear glass, `"lite":false` takes the lite
  away. A map changes the keys it gives: `{"glass":"frosted"}` keeps the shape
  and the size. A lite goes in each leaf of a double door. The leaves of the
  doors that slide or fold have `"glass":true` instead.

`sidelights` adds fixed panes of glass beside the door, in its frame: the
piece is one door, wider by its sidelights, which cuts one opening in its
wall. Only the leaf turns.

| Key of `sidelights` | Meaning |
| --- | --- |
| `width` | The width of each sidelight in cm, its own jamb included (30 by default, from 15 to 120) |
| `glass` | `clear` (the default), `frosted`, `leaded` or `beveled` |
| `side` | `both` (the default), `left` or `right`, seen from the front of the door |

- The `width` given to `add_door_or_window` is the width of the door alone:
  the sidelights are added to it, and the answer tells the width of the
  piece. The leaf stays where a door alone would have it, so the point `x`,
  `y` is the middle of the door, not of the piece.
- When sidelights are added, changed or taken away with `modify_furniture`,
  the leaf and its swing keep their place in the plan; the piece grows or
  shrinks around them.
- A `width` given to `modify_furniture` afterward is the width of the whole
  piece: the door and its sidelights share it in the proportions they had.

The style of a door is kept in its property `assistantDoorStyle`, which
`describe_item` shows whole: it is saved with the home and it is what
`modify_furniture` changes.

## Windows with a round top and grilles

```json
{"action":"add_door_or_window","type":"arch_top","x":150,"y":730,"width":91,"height":183,"grille":"3x3","arch_grille":"radial"}
{"action":"add_door_or_window","type":"double_hung","top":"segment","x":400,"y":0,"width":100,"height":160,"grille":"colonial"}
{"action":"modify_furniture","ids":["F21"],"width":120,"height":160,"grille":"prairie","arch_grille":"none"}
{"action":"modify_furniture","ids":["F8"],"grille":"2x2"}
```

`type`, `top`, `grille` and `arch_grille` build a window in one piece at
its `width` and its `height`, in place of the model of the catalog: its
frame as deep as the wall it stands in, its sashes, its glass and its
muntins. It stays a window: it cuts its wall and the schedules read it.

| `type` | Window |
| --- | --- |
| `fixed` | One sash that doesn't open |
| `double_hung` | Two sashes one behind the other, the lower one at the front; the upper one has the top of the window. The sashes are drawn closed and don't slide |
| `arch_top` | A `fixed` window with `"top":"half_round"`, 91 x 183 cm when no size is given |

| `top` | Shape |
| --- | --- |
| `flat` (default) | A rectangle |
| `half_round` | Half a circle on straight sides. Its radius is half the width of the window at any size, so the window is never a pointed lancet |
| `segment` | An arc of a circle a fifth of the width high |
| `gothic` | Two arcs as wide as the window that meet at a point, 0.87 times the width high |

- The opening the window cuts in its wall has the outline of its top (the
  `cutOutShape` of the piece), so the wall closes around the arch.
- A window too low for its top is refused, and the answer tells the height
  it needs: half its width plus 10 cm for a `half_round` top.
- `grille` is `"NxM"` - `N` lites in the width and `M` in the height of the
  straight part of the window, or of each sash of a double-hung window -,
  `colonial` (lites of about 26 x 32 cm, counted from the size), `prairie`
  (two muntins near each side around a large lite) or `none`. The muntins
  are 2.2 cm wide on both faces of the glass.
- `"arch_grille":"radial"` puts muntins like the rays of the sun in a
  `half_round` or a `gothic` top, around half a circle at its center, above a
  muntin at the bottom of the top; it is the default when the window has a
  grille, and `"none"` leaves the top in one lite. The lites at the edge of
  the top are about as wide as the ones under it. The muntins of a window
  with a `segment` top go up to it.
- `modify_furniture` changes the `top`, the `grille`, the `arch_grille`, the
  `color`, the `width` and the `height` of such a window: it is built again,
  and its top keeps its shape. Given to a window of the catalog, these keys
  replace its model by a window built at its size. Resized by hand in the
  window that modifies furniture, the model is stretched instead: give the
  size to `modify_furniture` to get a round top back.
- A window higher than 215 cm above the floor with the elevation of the
  catalog is put with its head 213 cm above the floor, at the height of the
  head of a door; `elevation` chooses its sill. The answer tells it.

The style of a window is kept in its property `assistantWindowStyle`,
shown whole by `describe_item`.

## Moldings and window treatments

A finish band of `modify_wall` is paint: it has no depth. The moldings of a
room are pieces built along the faces of the walls that face it.

```json
{"action":"modify_room","id":"R30","chair_rail":{"height":86,"profile_height":6,"depth":2,"color":"#F4F2EC"},
 "crown":{"height":10,"depth":8,"color":"#F4F2EC"},"wainscot":{"height":92,"color":"#F2F0EA","panels":true}}
{"action":"add_trim","room":"R30","crown":true,"walls":["W20","W21"]}
{"action":"add_trim","room":"R3","baseboard":{"height":10,"depth":1.5,"profile":"colonial","color":"#F4F2EC"}}
{"action":"add_trim","room":"all","level":"Level 0","baseboard":true}
{"action":"remove_trim","room":"R30","kinds":["wainscot"]}
```

| Key | Molding |
| --- | --- |
| `chair_rail` | A rail whose middle is `height` cm above the floor (86), `profile_height` high (6) and `depth` deep (2) |
| `crown` | A molding `height` high (10) and `depth` deep (8) at the top of the walls, or under the ceiling of the room where it is lower |
| `wainscot` | A panel `depth` thick (1.2) from the floor up to `height` (92); `"panels":true` adds raised panels of about 60 cm between the openings |
| `baseboard` | A baseboard `height` high (10) and `depth` deep (1.5) at the foot of the walls; `profile` is `colonial` (a cap in two steps), `ogee` (three steps) or `square`. It stops at the doors, at the width of their model, so at their casing |

- `true` in place of an object gives these sizes; `color` is `#F4F2EC` by
  default. `add_trim` takes the same keys as `modify_room`, with `room`.
  `"room":"all"` builds them for every indoor room that straight walls face,
  of one level with `level`, each room with its own piece.
- Only the straight walls of the level of the room are followed, where the
  room is in front of them; `walls` limits the molding to some of them.
- A molding is cut at the doors and the windows it would cross: a rail stops
  at a door and passes under a window that starts above it.
- Under a roof, a wall may be lower than a molding, or its top may slope
  under it, as a gable or a wall under a rake:
  - A wainscot follows the wall. Where the top of the wall slopes lower than
    it, its top is cut along the slope, 3 cm under the top of the wall so
    that it doesn't touch the ceiling: its boards and its raised panels are
    cut to the slope, their tops parallel to it, under a cap rail of 3 cm
    that follows the slope. It is at its full height where the wall is high
    enough, and it stops 3 cm under the top of a knee wall that is lower than
    it. In such a room the whole wainscot gets the cap rail, so that it runs
    on from the rake to the level parts; a wainscot whose walls are all
    higher than it has none, as before. No wainscot where it would be less
    than 12 cm high.
  - A chair rail runs level where the wall is at least 3 cm higher than its
    top, and ends there with a return: its end is cut at 45 degrees back to
    the wall. It isn't built on a wall lower than it.
  - The answer names the walls where this was done.
- Where the moldings of two walls meet at a corner of the room, inside or
  outside, each is cut on the bisector of the corner (mitred); at a door or at
  the end of a wall, a molding ends square.
- Each kind is one piece with the tags `trim` and `built_in`, a part of the
  building for `check_home`. Giving a kind again replaces it; `false` removes it.
- After the commands of a call, the moldings whose walls, doors or windows
  changed are built again, with their id; the ones of a room that was
  deleted are removed.
- A piece holds 150 parts at most: a wainscot too long for its panels is built
  without them, and the answer says so.

`add_window_treatment` dresses a window or a glazed door on the side of the
room it opens on, at its size, without any place to compute:

```json
{"action":"add_window_treatment","window":"F165","type":"wood_blind","color":"#D9BE8C","drop":0.8}
{"action":"add_window_treatment","windows":["F116","F117","F118","F119"],"type":"blind"}
{"action":"add_window_treatment","window":"F166","type":"wood_blind","slats":"half","drop":0.6}
{"action":"add_window_treatment","windows":["F16","F170","F17","F169"],"type":"sheer","span":true,"open":0.2}
{"action":"remove_window_treatment","window":"F165"}
```

| `type` | Built |
| --- | --- |
| `blind`, `wood_blind` | A head rail, slats and a bottom rail, let down by `drop` (0 raised, 1 down to the sill); the slats that are raised are stacked on the bottom rail |
| `cellular` | A head rail and a shade let down by `drop` |
| `curtain` | A rod above the window and panels in folds down to the floor, half drawn by default |
| `sheer` | A rod and a translucent panel in folds across the window |
| `valance` | A band 25 cm high across the top of the window |

- **Slats.** `"slats":"closed|half|open"`, or `"tilt"` from 0 (flat) to 90, turns
  the slats of a `blind` or a `wood_blind`. They are closed by default: the slats
  lap over each other and the blind reads as a panel of its color. Open slats
  lie flat and show the window between them.
- **Curtains and sheers.**
  - `"open"` from 0 (drawn across the window) to 1 (pulled to its sides): 0 for
    a sheer, 0.5 for a curtain. `drop` still works for a curtain as `1 - open`.
  - `"fullness"` from 1 (flat) to 3 gives the depth of the folds (2 by default).
  - `"opacity"` from 0.05 to 1: 0.6 for a sheer, 1 for a curtain. A translucent
    panel also glows a little, as fabric does in front of a window.
  - `"rod_height"` is the height of the rod above the floor, `rod_color` its
    color, and `"length":"sill"` stops the panels under the sill.
- **Under a slope.** The rod of a curtain or of a sheer and a valance are
  wider than their window and stand above it. Where the ceiling of the room
  or the roof comes lower over one of their ends, as over a window of a
  gable, they are put under it. A `rod_height` that is given is kept.
- **One treatment across several windows.** `"span":true` with `"windows":[...]`
  builds one treatment from the first edge to the last, above the highest of
  the windows given, so list a window that sits above the others too (an arch
  over three windows). The windows must be side by side in one wall. Without
  `span`, each window gets its own.
- `color` for all of them. `room` names the room when rooms are at both sides
  of the window.
- A key that the type doesn't read (`tilt` on a sheer, a misspelled key) is
  refused with the list of its keys, and nothing is built. `add_trim` does the
  same for its keys and for the keys of each molding.
- A window keeps one treatment of each type: the same type again replaces it.
- A window kept in a level under the one it shows in (a dormer window in the
  ground level at 388 cm) gets its treatment where it shows, down to the floor
  of that level. If no level is at its height, the command fails and says so.
  `check_home` reports such a window or piece as `furniture_on_other_level`,
  with the `move_to_level` that puts it in its level without moving it.
- The treatments are built again, with their id, after a command that moves or
  resizes their window, and removed when it is deleted. Blinds built by 7.43.0
  are built again closed by the first command that runs.

## Furniture made from parts

`create_furniture` builds a piece that is in no catalog.

```json
{"action":"create_furniture","name":"Chimney","x":760,"y":250,"elevation":300,"structure":true,
 "parts":[{"shape":"box","z":0,"width":70,"depth":70,"height":220,"texture":"Small red bricks"},
          {"shape":"box","z":220,"width":86,"depth":86,"height":8,"color":"#B8B4AC"},
          {"shape":"cylinder","z":228,"diameter":30,"height":35,"color":"#A0522D"}]}
```

`"opacity"` from 0.05 to 1, with a color, lets see through a part: a sheer
curtain, a glass shade, a plastic bin. `"glow"` from 0 to 1 shows that share
of its color whatever the light: a lit shade, a screen, a sheer in front of a
window. `"level":"<name>"` puts the piece on
that level, as in `add_furniture`, `add_picture` and `duplicate`. Without it,
a piece placed in a room of one other level only goes to that level instead of
the selected one, and the answer names the level.

Parts are in centimeters in the frame of the piece: `x` to its right, `y`
toward its front, `z` up. `x`,`y` are the **center** of a part and `z` its
**bottom**. At most 150 parts. A part and its coordinates may reach 200 m,
enough for a fence or a string along a lot; a part beyond that is refused
with its number and its size.

| Shape | Fields |
| --- | --- |
| `box` | `width`, `depth`, `height` |
| `cylinder`, `cone` | `diameter`, `height`, `top_scale` (0 to 1) to taper it, `"axis":"x"\|"y"` to lay it down, with its `length` along that axis |
| `sphere` | `diameter` |
| `prism` | A polygon `points` (relative to the `x`,`y` of the part) pushed up by `height` |
| `wedge` | A box cut in a slope: `high_side` (`back`, `front`, `left`, `right`), or `"ridge":"x"\|"y"` for a peak along its middle |
| `extrude` | A bar along a `path` of points `[x,y,z]` with a `width` and a `height`, or a `diameter`; `"closed":true` for a loop |
| `sweep` | A section carried along the **curve** through a `path` of points `[x,y,z]`: smooth, without joints |
| `lathe` | A `profile` of points `[radius,z]` turned around the vertical |
| `torus` | A ring: `diameter` (or `radius`) of the circle in the middle of its tube, `tube` diameter, and `axis` (`z` lying flat, `x` or `y` standing) |
| `capsule` | A rod with round ends: `diameter`, `length` |
| `cushion` | A soft box: `width`, `depth`, `height`, `radius` of its edges, `bulge` (0 to 1) of its top and bottom |

Curved shapes:

```json
{"shape":"sweep","path":[[-16,-16,44],[-17.5,-20,72],[0,-23,95],[17.5,-20,72],[16,-16,44]],"width":2.2,"height":5,"up":[0,1,0]}
{"shape":"lathe","profile":[[2,0],[4,3],[3,6],[5,10],[1.5,14],[1.5,40],[3,42]]}
{"shape":"cushion","width":190,"depth":93,"height":18,"radius":5,"bulge":0.3}
{"shape":"cylinder","axis":"x","diameter":5.5,"length":40}
```

- **`sweep`** is for bent wood and tube: a chair bow, the arm of a chandelier,
  an arched rail, a wire basket.
  - Its section is a circle (`diameter`), a rectangle (`width` across the path
    and `height`), an ellipse (`"round":true` with a width and a height) or a
    `"profile":[[u,v],...]`.
  - The section turns as little as it can along the path, so a flat bow
    doesn't twist. `"up":[x,y,z]` gives the direction its `height` keeps.
  - `"taper":[start,end]` scales the section along the path, `"caps"` is
    `flat`, `round` (a circle only) or `none`, `"segments"` the count of rings
    (8 for each span of the path by default, 240 at most), `"closed":true` a loop.
  - `"smooth":false` keeps straight segments between the points, cut at an
    angle where they meet: a frame without notches. `extrude` is unchanged, and
    `"smooth":true` on an `extrude` makes it a sweep.
- **`lathe`** is for turned shapes: a column, a finial, a globe, a bell shade,
  a vase, a turned leg, a bowl.
  - The profile goes from the bottom to the top, and is curved between its
    points without going past them; `"smooth":false` keeps straight segments
    with sharp edges.
  - `"segments"` (32) is the count of faces around, `"sweep_angle"` builds a
    part of a turn, and `"caps":"none"` leaves open the ends that aren't on the
    axis. An open lathe, as an open sweep, is drawn on both its sides: a bowl
    seen from above, a shade seen from below and a tube seen from its end show
    their inside. `"double_sided":true` does the same for any part, and
    `false` keeps the outside only. A profile that goes up outside and comes back down inside makes a
    bowl or a shade with a thickness.
- **Rounded edges.** `"radius"` on a `box` rounds all its edges, and on a
  `prism` the corners of its outline in the plan.
- **Laid down.** With `"axis":"x"` or `"y"`, a `cylinder`, a `cone`, a
  `capsule`, a `torus` or a `lathe` has its `length` along that axis and its
  `diameter` across it. A `width`, `depth` or `height` across the axis that
  isn't the diameter is reported and the diameter is kept; give the three sizes
  without a diameter for an oval one.

Any part takes `color`, or `texture` with `texture_scale` and
`texture_angle`, `rotation` (degrees around the vertical) and `yaw`, `pitch`,
`roll`.

A texture is laid at its size on each flat face. On a curved part it follows
the surface from a face to the next one:

- `lathe`, `cylinder`, `cone`, `sphere`, `capsule` and `torus`: around the
  axis and along the profile. The distance around is measured at the mean
  radius of the profile, so the image is narrower where the part is thinner
  and wider where it is thicker.
- `sweep`: along the path and around the section.
- `cushion` and a `box` with a `radius`: each side with half of the round
  edges around it.

Around a part that closes on itself the image is resized, by the same amount
in both directions, to repeat a whole number of times with no seam (a texture
24 cm wide shows 3 times around 75 cm, each 25 cm wide). `texture_scale`
changes the size of the image and `texture_angle` turns it; a turned texture
isn't resized and may show a seam.

Options of the piece: `x`, `y`, `angle`, `elevation`, `tags`,
`"catalog":"<category>"` to save it in the furniture catalog (`"place":false`
to save it without adding it to the home), and `"structure":true` for a part
of the building or of its site - a chimney, a post, a fence - which
`check_home` then doesn't report as furniture out of its room.
`"on_terrain":true` measures the `z` of each part, and of each point of the
`path` of an `extrude`, from the ground under it: stakes and a string line
that follow the slopes of the ground built by `set_terrain`.

`modify_furniture_parts` changes the parts of such a piece without building
it again: `set` (with an `index`, 1 = the first part), `add`, `remove`, or
`parts` to replace them all.

## Pictures, models and libraries

| Command | What it does |
| --- | --- |
| `add_picture` | Furniture showing an `image`: `"mode":"panel"` (a painting, a poster, a screen), `"box"` or `"floor"` (a rug). Missing sizes follow the proportions of the image. `"mode":"decal"` is the picture alone, 0.1 cm thick, without a box and seen from both sides: the transparent parts of a PNG show the wall behind it, as for a vinyl decal or lettering (put it 0.2 cm in front of the wall); `"floor_decal"` lies flat. The other modes show the color of their box where the picture is transparent |
| `import_furniture` | A 3D model file (GLB, glTF, OBJ, DAE, 3DS, KMZ, ZIP) as a new piece: `path`, `name`, `width` or `height`, or `length` (the longest side), `front`, `target_triangles`, `triangle_budget`, `keep_helpers`, `materials` (`{"name":"#RRGGBB"}`), `source`, `author`, `license`. Without `elevation` the piece stands on the floor or the ground under it. See [Importing 3D models](LAYERS_AND_FURNITURE_LIBRARIES.md) |
| `find_model` | Searches Sketchfab and Poly Haven for models that can be downloaded: `query`, `library` (`sketchfab`, `polyhaven`, `all`), `license` (`cc0`, `by`, `by-sa`... or a list), `max_triangles`, `count`. Each line gives the `source` to import, the author, the license and what it requires, the triangles and the size of the download. Needs web services allowed by the user |
| `import_model` | Downloads and imports a model: `"source":"sketchfab:<uid>"`, `"polyhaven:<id>"` or the https address of a `.glb`, `.gltf`, `.obj` or `.zip` file, with the options of `import_furniture`. Its page, author and license are kept with the piece. Poly Haven: `resolution` (`1k`, `2k`, `4k`). Files of 150 MB at most |
| `set_model_token` | For scripts; a user types the token in the application instead, under **Tools > Claude MCP server... > Model libraries...**, where it is tested and never shown to the assistant. Keeps the API token of the user for the downloads of a library: `library`, `token`; `"remove":true` forgets it. Sketchfab downloads need it. It's stored in the application folder, sent to that library only and never repeated in an answer |
| `model_credits` | Lists the pieces whose model has an author, a license or a source, with what each license requires. `export_home` writes the same list in a CREDITS file beside what it exports |
| `import_texture` | An `image` added to the textures catalog and applied to the ids given: `name`, `width` (the real size of what it shows), `part` |
| `set_background_image` | The picture of a floor plan behind the plan, to trace it: `image`, `width` (real width), `x`, `y`. `remove_background_image` removes it |
| `add_to_catalog` | Saves pieces of the home in the furniture catalog: `category` |
| `export_furniture_library` | Writes a `.sh3f` library from pieces or from a `category`: `path`, `name`, `"install":true`, `"replace":true` |
| `import_furniture_library` | Installs a `.sh3f` library: `path` |

Paths are absolute paths on the computer that runs Sweet Home 3D. See
[Tags, layers and furniture made by the AI](LAYERS_AND_FURNITURE_LIBRARIES.md).

## Tags and layers

| Command | What it does |
| --- | --- |
| `add_tags`, `remove_tags`, `set_tags` | Tags of furniture, doors and windows: `tags`. Instead of ids: `type` and / or `with_tag` |
| `hide_layer`, `show_layer`, `select_layer` | Every piece with a `tag`, or of a `type`; `"tag":"untagged"` = the pieces without tag. With `"system":"electrical.lighting"` and `"in":"plan"` or `"3d"`, a layer of the building systems in one view only (see "Building systems") |

## Labels and dimensions

| Command | What it does |
| --- | --- |
| `add_label` | `text`, `x`, `y` |
| `add_dimension` | A measurement line: `x1`,`y1`,`x2`,`y2`, `offset` |
| `auto_dimensions` | The dimension lines that give the size of every room of the level, or of `ids` |

## Arranging and measuring

| Command | What it does |
| --- | --- |
| `group` | Makes one piece of furniture of several, moved and rotated together |
| `ungroup` | Frees the pieces of a group |
| `align` | Puts an edge of furniture on the same line, or pushes furniture against a wall |
| `distribute` | Equal gaps between furniture along `x` or `y` |
| `mirror` | Flips furniture, walls, rooms and lines across a vertical or a horizontal line |
| `lock` / `unlock` | Furniture that stays in place, or moves again |
| `lock_base_plan` / `unlock_base_plan` | Locks the walls, rooms, doors and windows, as Plan > Lock base plan |
| `measure` | Distances, free space around a piece, what is at a point, a bounding box. Changes nothing |

```json
{"action":"group","ids":["F1","F2","F3"],"name":"Dining set"}
{"action":"ungroup","id":"F9"}
{"action":"align","ids":["F1","F2","F3"],"edge":"left"}
{"action":"align","ids":["F2","F3"],"edge":"front","to":"F1"}
{"action":"align","ids":["F4"],"wall":"W3"}
{"action":"distribute","ids":["F1","F2","F3","F4"],"axis":"x"}
{"action":"distribute","ids":["F1","F2","F3"],"axis":"y","spacing":20}
{"action":"mirror","ids":["F1","W2","R1"],"axis":"x","about":400}
{"action":"lock","ids":["F1"]}
{"action":"measure","from":"F1","to":"W3"}
{"action":"measure","clearance":"F1"}
{"action":"measure","at":[250,120]}
```

Furniture is designated as in the other commands: `id`, `ids`, `names`,
`where` or `"target":"selection"`. Each change is undone with the rest of
the call.

- `group`: 2 pieces at least, and an optional `name`. The answer gives the id
  of the group, which `move`, `rotate` and `delete` take as any piece. The
  pieces of a group have no id of their own while they are in it; `ungroup`
  gives them back the ids they had.
- `align`: `edge` is `left`, `right`, `top`, `bottom`, `center_x` or
  `center_y`, read on the bounding box of each piece in the plan, so turned
  pieces work. Without `to`, the pieces go to the outermost edge of the set
  (the center of the set for `center_x` and `center_y`). With `"to":"F1"`
  (a piece, a wall, a room or a line), they go to the edge of that item,
  which stays in place.
  `front` and `back` are the sides of the piece `to` (the first of `ids`
  without `to`): the other pieces slide until their own outline reaches the
  line of that side.
  `"wall":"W3"` without `edge` pushes each piece straight against the face
  of the wall on the side where it stands. Pieces are moved, never turned.
  It doesn't work with a round wall.
- `distribute`: `axis` is `x` (left to right) or `y` (top to bottom). With 3
  pieces at least, the two outermost ones stay and the others are spread
  with equal gaps between the bounding boxes. With `"spacing":N`, the first
  piece stays and each next one comes N cm after the previous. The answer
  gives the gap; a negative gap means the pieces overlap.
- `mirror`: `"axis":"x"` swaps left and right across the vertical line
  `x = about`; `"axis":"y"` swaps top and bottom across the horizontal line
  `y = about`. Without `about`, the line goes through the center of the
  bounding box of the items, so they flip in place. Furniture gets its
  position, its angle and its model mirrored; a round wall keeps its curve,
  and the colors of its two sides follow. Walls joined to a mirrored wall
  keep their common end. Dimension lines and labels are mirrored when they
  are in the selection (`"target":"selection"`), as they have no id.
  A door or a window mirrored without its wall may end out of it.
- `lock`: a locked piece can't be moved in the plan with the mouse, and
  `align`, `distribute` and `mirror` leave it in place and say so. `move`,
  `rotate` and `resize` still change it. Walls and rooms aren't locked one by
  one: `lock_base_plan` locks them all together.
- `measure` reports, in cm:
  - `"from"` and `"to"` (ids of furniture, walls, rooms or lines), or
    `"from_point":[x,y]` and `"to_point":[x,y]`: the shortest distance
    between the two outlines with the two nearest points, 0 when they overlap
    or touch, then the distance between the centers with `dx` and `dy`.
  - `"clearance":"F1"`: the free distance at the front, the back, the left
    and the right of a piece up to the nearest wall or piece of its level,
    with the id of what stands there, up to 1000 cm. The front of a piece is
    its side at the bottom of the plan when its angle is 0, and its left the
    side at the left then. Pieces that don't stand at the height of the
    measured piece (a rug, a ceiling light), doors, windows, hidden pieces
    and the slabs, grounds and roofs made by commands aren't counted.
  - `"at":[x,y]`: the rooms, the walls, the furniture and the lines that
    contain the point or come within `tolerance` cm of it (5 by default), on
    the selected level or on `level`, and the elevation of the floor of that
    level.
  - `ids` alone: the bounding box of the items, its size and its center.

## Garden

Fences, hedges, paths and planting beds are built as one piece of furniture each, where they are
drawn: `points` are points `[x,y]` of the plan in centimeters. They **follow the ground** built by
`set_terrain` when there is one (and stand at the height 0, or on the floor of a terrace, when there
is none), go to the selected level unless `level` names another one, and are flagged as a part of the
site: `check_home` doesn't report them as furniture out of a room, and they have the tag `garden`.
A line whose last point repeats the first one is closed, as with `"closed":true`.

| Command | What it does |
| --- | --- |
| `add_fence` | A fence, a garden wall or a barrier along `points`, in one of 63 styles, with its gates. See [Fences, walls and gates](#fences-walls-and-gates) |
| `add_hedge` | A hedge along `points`, mitred at its corners, with chamfered top edges: `height` (150), `width` (60), `color` (a dark green), `closed`, `name`. `"species":"boxwood"` gives it the leaves of a species, and `"pruned_shape":"natural\|box\|rounded"` its shape |
| `add_path` | A paved strip along the center line `points`, mitred at its corners and laid on the ground: `width` (100), `thickness` (4), `color` or `texture` (with `texture_scale`, `texture_angle`), `"edging":true` for a curb on both sides (`edging_color`), `closed`, `name`. `"stepping_stones":{"length":40,"gap":20}` lays separate slabs of `length` x `width` cm instead |
| `add_planting_bed` | An area of soil over the polygon `points`: `thickness` (6), `color` (dark soil) or `texture`, `"border":{"height":10,"width":5,"color":"#RRGGBB"}` for an edging, `name`. `"plants":{"names":["azalea"],"spacing":80}` (or `name`, or just a list of names) scatters plants inside it: a name is a species of `list_species`, which gives generated plants, or else the exact name of a catalog piece like `Plant`. `add_groundcover` is the same command: `material` is `pine_straw`, `hardwood_mulch`, `rubber_mulch`, `gravel`, `river_rock`, `lawn`, `fescue`, `bermuda`, `zoysia`, `centipede`, `st_augustine`, `leaf_litter`, `moss`, `ivy`, `vinca` or `pachysandra`, and `"edging":"steel\|brick\|stone\|liriope"` borders it |
| `add_trees` / `scatter` | Plants put on the ground: `"names":[...]` (or `name`), species of `list_species` or exact names of catalog pieces, in the polygon `"area":[[x,y],...]` or along the line `"along":[[x,y],...]`, every `spacing` cm (300) or `count` of them. `"min_distance_from_buildings"` (150), `"jitter":N` cm, `"rotate":false` |

```json
{"commands":[
  {"action":"add_fence","points":[[-800,-600],[1800,-600],[1800,1400],[-800,1400]],"closed":true,
   "style":"picket","height":110,"openings":[{"at":1300,"width":120,"open_angle":40}]},
  {"action":"add_hedge","points":[[-750,-550],[-750,1350]],"height":180,"width":70},
  {"action":"add_path","points":[[500,-600],[500,-200],[300,0]],"width":120,"texture":"Paving stone","edging":true},
  {"action":"add_planting_bed","points":[[900,900],[1700,900],[1700,1300],[900,1300]],
   "border":{"height":12},"plants":{"names":["Plant","Flowers"],"spacing":70}},
  {"action":"add_trees","area":[[-800,-600],[1800,-600],[1800,1400],[-800,1400]],"names":["Plant"],"count":8}
]}
```

The answer of each command gives the id of what it built, its length or its area, and its count of
posts, of stones or of plants with their ids.

- **Posts of a fence.** Each side of the line is cut in equal spans no longer than the distance
  between posts, so a side of 5 m with a spacing of 240 cm has 3 spans of 167 cm. A corner has one
  post, shared by its two sides.
- **On a slope.** Posts are upright and stand a little into the ground; rails, panels and wires go
  straight from a post to the next one, parallel to the ground between them. Hedges, paths and
  planting beds are cut every 50 cm (more on very long lines) and each part takes the height of the
  ground under it, across their width too. They aren't built again when `set_terrain` changes the
  ground: delete them and run the command again. A fence is the exception: `check_home` tells when
  the ground changed under it, and `{"action":"modify_fence","id":"F7","rebuild":true}` builds it again.
- **The ground of a fence.** The posts of a fence stand on the terrain of `set_terrain` only, at the
  elevation 0 where there's none: never on the floor of a room, a slab or a piece of furniture. So a
  fence that ends at the corner of a house, under the floor of a bay or of an upper part that comes
  out of the wall, stays on the ground (before, such a point took the height of that floor when it was
  less than 150 cm above the terrain, and the last span went up the house). A point in the footprint
  of a wall takes the lowest height of the terrain just outside the wall, as the terrain under a house
  may be raised to its floor. When the ground rises or falls between two posts by more than the
  height of the fence (and by more than 50 cm under a low one), the answer of `add_fence` and `modify_fence` names the span and the wall its
  end or its start is in: `Warning: the last span rises 196 cm over 1.1 m, from (1925, 1644) to
  (1925, 1535): its end is in the wall W140`. A fence with an `elevation` stands on a structure and
  isn't concerned, nor are the styles `retaining_wall` and `ha_ha`, which are built on slopes. A fence built by a previous version on the floor of a porch or a terrace is
  reported by `check_home` as a fence the ground changed under: `"rebuild":true` puts it on the
  terrain, and `"elevation":N` raises it by the height of that floor above the terrain.
- **Plants and trees.** A name of `names` is first read as a species of `list_species` (`azalea`,
  `red_maple`): the plants are then the generated ones of [Trees and plants](#trees-and-plants).
  Otherwise it must be the exact name of a catalog piece, whatever its case: a name that is neither
  is refused with the close species and catalog names, and never matched to a piece that only looks
  like it. Each plant is put at the height of the ground at its place and marked as standing outdoors. Their places come from a grid moved at random, but the
  same points always give the same places. `add_trees` and `scatter` skip the places in a room or
  closer than `min_distance_from_buildings` to a room or a wall of any level, and place 400 pieces at
  most at a time. The default catalog has no tree, only `Plant` and `Flowers`: use the species, or
  add trees with `import_furniture` or a furniture library and find their names with `search_catalog`.

![A picket fence with its gate opening, a hedge, stepping stones and a planting bed around the demo house](images/garden.jpg)

## Fences, walls and gates

`add_fence` builds a fence, a garden wall or a barrier as **one piece**: its posts, its rails, what
fills its spans and its gates. The piece keeps its description, so every command below changes it and
builds it again, and Edit > Undo takes each change back. It has the tags `garden` and `fence`.

| Command | What it does |
| --- | --- |
| `add_fence` | Builds a fence along `points`, `along` a line, or `between` two places |
| `modify_fence` | Changes any option of a fence, or its `points`; `null` removes an option; `"rebuild":true` builds it again on the ground as it is now |
| `add_gate`, `modify_gate`, `remove_gate` | Opens a gate in a fence, changes it, or closes the fence again |
| `extend_fence` | Continues the last side of a fence `to` a point, `"to":"terrain_edge"`, `"to":"model_edge"`, or `by` N cm; `"end":"start"` for its first side |
| `join_fences` | Makes one fence of fences whose ends meet within `tolerance` cm (30). It keeps the style of the first one, and the corner post is shared |
| `split_fence` | Cuts a fence in two `at` a distance along it, or `near` a point |
| `trim_fence` | Keeps the parts inside a `polygon` (points, or the id of a room or of a closed line), or outside it with `"keep":"outside"` |
| `offset_fence` | Moves a fence sideways by `distance` cm, or adds a copy with `"copy":true` |
| `convert_to_fence` | Replaces a row of furniture (fence panels put one by one) by one fence through their centers, with their height and their elevation; `"keep":true` keeps the pieces |
| `fence_report` | The length of each line with the share of its gates (`6 m of line: 2 m of fence, 4 m of gates`), posts by type, panels, gates, bags of concrete and fasteners, with totals by style and by owner. Posts, panels, concrete and fasteners count the fenced part. `measure` with `"fences":true` gives the same |
| `schedule` with `"type":"gates"` | The gates, how they swing and the room they need |
| `list_fence_styles` | The styles and the gate types, described |

```json
{"commands":[
  {"action":"add_fence","style":"privacy_solid","along":"lot_line","offset":15,
   "from":[1800,-600],"to":[-800,1400],"height":180,"owner":"1230 Fernwood",
   "post":{"spacing":240,"cap":"pyramid"},"cap_rail":true},
  {"action":"add_gate","fence":"F12","near":[500,1400],"width":110,"type":"single_swing",
   "swing":"out","latch":"lockable"},
  {"action":"add_fence","style":"pier_and_panel","points":[[-800,-600],[1800,-600]],
   "infill":{"style":"ornamental_steel","finials":"spear"},
   "openings":[{"at":1300,"width":360,"type":"drive_arch","operator":"swing_arm"}]}
]}
```

![Twelve of the styles of fences, each with a gate](images/fence-styles.jpg)

### Where the fence goes

| Parameter | Meaning |
| --- | --- |
| `points` | The points `[x,y]` of its line. `"closed":true` joins the last one to the first |
| `along` | Instead of points: the id of a line (`P5`), of a room (`R12`), of a wall or of another fence, or `lot_line` for the property line (`lot_line:P5` when there are several), or a list of points |
| `offset` | With `along`: how far from that line, in cm. Positive is the inside of a closed line, or the left of an open one |
| `from`, `to` | With `along`: the part of the line to follow. Each is a distance in cm from its first point, or a point `[x,y]` |
| `skip` | With `along`: parts left open, like a driveway: `[[from,to],...]` |
| `between` | Instead of points: `[a,b]`, each one a point `[x,y]`, `"W3:start"`, `"W3:end"`, `"R2:1"` (the first corner of a room), `"P5:end"` or `"F7:end"` |
| `snap` | Moves the points given as `[x,y]` to the end of a wall or to a point of a fence closer than this distance |
| `level` | Its level (the selected one by default) |

### Styles

`style` is one of the 63 names below; the names in brackets are accepted too. Each style comes with
its usual height, posts and colors, and every one of them can be changed.

**Wire and mesh**

| Style | What it is | Height | Posts every |
| --- | --- | --- | --- |
| `chain_link` (or `chainlink`, `wire`, `mesh`) | Diamond mesh on steel posts, with a top rail | 120 | 300 |
| `welded_wire` | Rectangular welded grid, alone or in a wood or metal frame | 120 | 240 |
| `hog_panel` (or `cattle_panel`) | Heavy welded panels between wood posts or T-posts | 127 | 240 |
| `field_fence` (or `woven_wire`) | Woven farm wire on T-posts or wood posts | 120 | 300 |
| `deer_fence` | Tall black mesh that deer don't jump, on tall posts | 230 | 450 |
| `garden_wire_tpost` | Green steel T-posts with a wire mesh, around a vegetable garden | 120 | 240 |
| `poultry_netting` (or `hexagonal`, `chicken_wire`) | Chicken wire on posts or in a wood frame | 120 | 240 |
| `electric` | 1 to 6 strands of polywire or tape on thin insulated posts | 110 | 400 |
| `barbed_wire` | 3 to 5 strands of barbed wire on wood posts or T-posts | 120 | 400 |
| `high_tensile` | Smooth tight wires with braced corners | 130 | 600 |
| `cable_rail` | Horizontal stainless cables between wood or metal posts, under a top rail | 100 | 150 |
| `security_mesh` (or `358_anti_climb`, `anti_climb`) | Very fine welded mesh that can't be climbed, with an optional topping | 240 | 250 |

**Wood**

| Style | What it is | Height | Posts every |
| --- | --- | --- | --- |
| `picket` | Pickets with a gap on two rails | 120 | 240 |
| `privacy_solid` (or `stockade`, `privacy`, `panel`, `solid`) | Vertical boards without gap | 180 | 240 |
| `board_on_board` | Overlapping vertical boards, the same on both sides | 180 | 240 |
| `shadowbox` | Boards that alternate on each side of the rails | 180 | 240 |
| `horizontal_slat` | Modern horizontal boards with a thin gap | 180 | 180 |
| `louvered` | Angled louvers that hide the view and let the air through | 180 | 180 |
| `basketweave` | Thin boards woven between the posts | 180 | 180 |
| `lattice_top` | A privacy fence with a band of lattice on top | 180 | 240 |
| `lattice_panel` (or `lattice`) | A full lattice, as under a deck or for a screen | 150 | 240 |
| `split_rail` | Rough split rails mortised into the posts | 110 | 300 |
| `post_and_rail` (or `ranch_rail`, `rail`, `ranch`) | 2 to 4 planed rails nailed on the posts | 120 | 240 |
| `post_and_board` | Wide boards on the posts, as around a horse farm | 140 | 240 |
| `crossbuck` (or `x_rail`) | A cross between the top and the bottom rails | 120 | 240 |
| `zigzag_rail` (or `worm_fence`) | Rails stacked in a zigzag, without posts | 110 | no posts |
| `wattle` (or `woven_branch`) | Woven saplings between stakes | 120 | 60 |
| `bamboo` | Bamboo canes, rolled or in panels | 180 | 240 |
| `reed` (or `brush`, `heather_screen`) | A rolled natural screen of reed, brush or heather | 180 | 200 |
| `log_palisade` | Upright logs with pointed tops | 200 | no posts |
| `snow_fence` | Thin slats held by wires, unrolled for the winter | 120 | 250 |

**Metal and composite**

| Style | What it is | Height | Posts every |
| --- | --- | --- | --- |
| `ornamental_steel` (or `wrought_iron`) | Steel pickets with finials between rails | 150 | 240 |
| `aluminum_ornamental` | Lighter aluminum pickets, with pressed points or a flat top | 140 | 180 |
| `pool_code` | An ornamental fence that a child can't climb or squeeze through: gaps under 10 cm, 122 cm high at least, a gate that closes by itself | 137 | 180 |
| `corrugated_metal` | Corrugated sheets in a wood or steel frame | 180 | 240 |
| `steel_panel` (or `laser_cut`) | Sheets of steel, plain or cut with a pattern | 180 | 180 |
| `perforated_metal` | Sheets pierced with holes | 150 | 180 |
| `gabion` | Wire baskets filled with stones | 100 | no posts |
| `vinyl_privacy` | White PVC boards without gap, with routed posts and caps | 180 | 240 |
| `vinyl_picket` | White PVC pickets | 120 | 240 |
| `vinyl_rail` (or `paddock_vinyl_rail`) | White PVC rails slid in the posts | 137 | 240 |
| `vinyl_semi_privacy` | White PVC boards with a thin gap | 180 | 240 |
| `composite_privacy` | Composite boards between aluminum posts | 180 | 180 |
| `composite_slat` | Composite slats with gaps between aluminum posts | 180 | 180 |
| `glass_panel` | Panes of glass, framed or frameless, around a pool or a deck | 122 | 150 |

**Masonry and solid walls**

| Style | What it is | Height | Posts every |
| --- | --- | --- | --- |
| `brick_wall` | A brick wall with a coping, and piers if asked | 180 | no posts |
| `stone_wall` (or `dry_stack`) | A wall of fieldstone, ashlar or flagstone | 120 | no posts |
| `stucco_wall` | Blocks covered with stucco, with a cap | 180 | no posts |
| `cmu_wall` (or `split_face_block`) | A wall of concrete blocks | 180 | no posts |
| `concrete_panel` (or `precast`) | Precast concrete panels between concrete posts | 180 | 240 |
| `pier_and_panel` | Masonry piers with another style between them, given by `infill` | 150 | 240 |
| `retaining_wall` | A wall that holds the ground of its higher side | 15 | no posts |

**Living barriers**

| Style | What it is | Height | Posts every |
| --- | --- | --- | --- |
| `hedge` | A hedge, planted by add_hedge along the same line | 150 | 240 |
| `espalier` | Trees trained flat on wires between posts | 180 | 300 |
| `living_willow` | Willow rods planted in a diamond pattern, which take root | 150 | no posts |

**Specialty**

| Style | What it is | Height | Posts every |
| --- | --- | --- | --- |
| `temporary_construction` | Steel panels on block feet around a work site | 180 | 290 |
| `silt_fence` | Black fabric on stakes that holds the mud of a work site | 60 | 180 |
| `orange_safety_mesh` | Orange plastic mesh on T-posts | 120 | 250 |
| `dog_run_panel` | Modular welded panels in a steel frame | 180 | 150 |
| `pipe_fence` | Welded steel pipes, as around a corral | 140 | 240 |
| `guardrail` | The steel rail along a road | 75 | 190 |
| `ha_ha` | A wall sunk in the ground, which keeps animals out without hiding the view | 120 | no posts |
| `bollards` | Bollards in a row: steel, concrete or lighted | 90 | 150 |

`hedge` plants a hedge with `add_hedge` along the same line, without posts or gates.

### Options of every style

| Parameter | Meaning |
| --- | --- |
| `height` | Its height in cm. `height_profile` gives one height per point instead, for a fence that gets lower or higher along its line |
| `follow_ground` | `rake` (the default: each span parallel to the slope), `step` (level panels that step down; `max_step` warns about steps higher than it, and `"fill_gaps":"kickboard"` or `"soil"` closes the gap under them) or `level` (a flat top) |
| `post` | `{"spacing","size","shape","cap","embed_depth","set_in"}`. `shape` is `square`, `round`, `t_post`, `u_channel` or `i_beam`; `cap` is `flat`, `pyramid`, `ball`, `solar_light`, `copper` or `none`; `set_in` is `concrete`, `driven` or `gravel`, and with `embed_depth` gives the bags of concrete of the report. `post_spacing`, `post_size`, `post_shape` and `post_cap` are accepted too |
| `rails` | `{"count":N}`, or `rail_count` |
| `color`, `texture` | The color, or a catalog texture with `texture_scale`, of what fills the spans. `post_color`, `rail_color` and `infill_color` color each part |
| `side` | `left` (the default) or `right`: the finished side, seen when walking from the first point to the last. Gates open to the other side |
| `kickboard` | The height of a board along the ground |
| `lighting` | `{"type":"post_cap","spacing":2}` puts a light on every second post; `"type":"strip"` draws a strip under the top rail. They are drawn, and don't light the 3D view |
| `elevation` | Raises the whole fence above the ground, for one on a deck |
| `owner`, `ownership_side` | Free texts, like `"1230 Fernwood"`, shown by `fence_report` and `describe_item` |
| `report` | `false` leaves the fence out of `fence_report` |
| `name`, `tags` | Its name and more tags |

Options of some styles:

| Styles | Options |
| --- | --- |
| `chain_link` | `mesh_size` (5), `gauge`, `"finish":"galvanized\|black_vinyl\|green_vinyl\|brown_vinyl"`, `top_rail`, `bottom_rail` or `tension_wire`, `"privacy_slats":"vertical\|hedge\|winged"` with `slat_color`, `barbed_top` (0 to 3) |
| `welded_wire`, `hog_panel` and the other meshes | `cell_w`, `cell_h`, `"frame":"none\|wood\|metal"`, `wire` |
| `security_mesh` | `"topping":"razor_wire\|spikes\|rotating_spike_bar"` |
| `electric`, `barbed_wire`, `high_tensile`, `cable_rail` | `strands`, or `strand_heights` in cm above the ground |
| `picket`, `vinyl_picket`, `snow_fence` | `"top":"dog_ear\|pointed\|gothic\|french_gothic\|flat\|rounded"`, `gap`, `picket_width`, `"scallop":"concave\|convex"` |
| `privacy_solid`, `vinyl_privacy` | `top`, `cap_rail`, `trim_board` |
| `horizontal_slat`, `louvered`, `composite_slat` | `slat_height`, `gap`, `"frame":"wood\|aluminum\|steel"`, `"orientation":"vertical"` |
| `lattice_top`, `lattice_panel` | `lattice_height`, `"lattice_pattern":"square\|diagonal"`, `lattice_cell` |
| `split_rail`, `post_and_rail`, `post_and_board`, `vinyl_rail`, `pipe_fence` | `rail_count`, `rail_height`, `rail_width` |
| `ornamental_steel`, `aluminum_ornamental`, `pool_code` | `"finials":"spear\|quad_flair\|ball\|fleur_de_lis\|none"`, `rings` or `scrolls`, `puppy_pickets`, `rail_count` (2 to 4), `picket_spacing`, `press_point` or `flat_top` |
| `steel_panel`, `perforated_metal` | `"pattern":"none\|geometric\|foliage"`, `open_area` (%), `hole_size` |
| `gabion` | `stone_color`, `basket_size` |
| `glass_panel` | `"frame":"framed\|frameless"`, `cap_rail` |
| `brick_wall` | `"bond":"running\|flemish\|english"`, `coping`, `piers_every`, `thickness` |
| `stone_wall` | `"stone":"fieldstone\|ashlar\|flagstone"`, `thickness` |
| `pier_and_panel` | `infill`: the style between the piers and its options, like `{"style":"ornamental_steel"}` |
| `retaining_wall` | `"retains":"left\|right"`: the side of the higher ground (the higher one by default). Its top follows that ground and its `height` is what stands above it. It doesn't change the terrain |
| `bollards` | `"type":"steel\|concrete\|lighted"` |

A key that the style doesn't read isn't an error: the fence is built, and a warning on its own line,
after the line of the result, names the key. `spacing` is read as `post_spacing` when the fence gives
neither `post_spacing` nor `"post":{"spacing"}`.

The answer gives the length of the line of the fence. When it has gates, it gives the share of the
gates too: `6 m of line (2 m of fence, 4 m of gates)`.

The materials of a fence are named after its parts, so `list_materials` shows them and `set_material`
changes one: `posts`, `caps`, `rails`, then `pickets`, `boards`, `bars`, `wires`, `mesh`, `slats`,
`lattice`, `panels`, `glass`, `wall`, `coping`, `stones`, `screen` or `infill` for what fills the
spans, and `gate_posts`, `gate_rails`, `gate_pickets`..., `gate_hardware`, `gate_operator` for the
gates. The parts of the style between the piers of `pier_and_panel` start with `panel_`. A name ends
with `_2` when two parts of the same kind look different.

A fence built by the version 7.29 or before kept no description. The first command that names it
gives it one: a straight fence along an axis of the plan gets its line from the place of the piece,
and any other one needs `modify_fence` with its `points`. Its gates are to add again with `add_gate`.

### Gates

A gate is given in `openings` when the fence is built, or added later by `add_gate`. It is placed by
`at`, the distance in cm from the first point to its middle along the fence, or by `near`, a point
`[x,y]`. The posts on both sides are taller, and the gates are numbered along the fence in the answer.
`near` is a point of the fence or close to it: a point farther than half the width of the gate, and
than 100 cm, is refused with its distance to the fence.

A `sliding`, `rolling` or `cantilever` gate slides along the fence, on the side of `slide_direction`:
it needs a run of fence as long as itself there, and 40 % more for the tail of a `cantilever` gate.
`add_gate` and `modify_gate` refuse a gate that lacks this run and tell how much is free on each side;
`"force":true` builds it anyway, and the answer then keeps a warning.

| Parameter | Meaning |
| --- | --- |
| `width` | Its width in cm (100) |
| `type` | `single_swing`, `double_swing`, `sliding`, `rolling`, `cantilever`, `bifold`, `vertical_lift`, `arm_barrier`, `pedestrian_turnstile`, `arched_top`, `drive_arch`, `arbor_gate`, `walk_through_kissing_gate`, `cattle_guard`, or `gap` for an opening without gate |
| `swing` | `in` (the default: away from the finished side), `out` or `both` |
| `hinge` | `start` or `end`: the side of the hinges |
| `open_angle` | How far it is drawn open, in degrees. `open`, from 0 to 1, for the gates that slide, fold or lift |
| `style` | What fills it. By default the style of the fence; a wall has a gate of steel bars, wires a gate of pipes |
| `arch`, `arch_height` | `convex` or `concave`, for `arched_top` and `drive_arch` |
| `slide_direction` | `start` or `end`, for the gates that slide |
| `latch` | `gravity`, `magna_latch_pool`, `drop_rod`, `lockable`, `keypad`, `electric_strike` or `none` |
| `operator` | `none`, `swing_arm` or `slide_motor` |
| `self_closing` | `true` for hinges that close it |
| `height`, `name` | Its height when it differs from the fence, and its name |
| `follow_ground` | For the gates that swing, on a ground with slopes: `rack` slopes its rails with the ground under it, its sides upright, as the panels of the fence (the default in a fence whose `follow_ground` is `rake`); `bottom` keeps its top level and cuts its bottom along the ground; `level` keeps it a rectangle, as high as the higher end of its opening |
| `rake`, `rise` | The slope given by hand, when the real gate differs from the ground drawn: `rake` in degrees, or `rise` in cm from the start to the end of the opening. `0` is a level gate |
| `ground_clearance` | What is left between its bottom and the ground, in cm (5) |

On a slope, the answer tells how each gate follows the ground: `racked 8.3 deg (29 cm up from its start
to its end), 5 cm above the ground`, or `level over a ground that rises: 5 to 34 cm above it`. Each leaf
of a gate with two leaves follows the ground under it. A gate that slides, rolls or lifts stays level,
and tells it when `follow_ground` asks for something else.

A leaf turns around upright hinges, so its bottom keeps its heights while the ground changes under it.
The answer gives the angle at which its bottom meets the ground - `its bottom meets the ground once 42
deg open` - as a leaf that swings uphill does, or a racked leaf hinged at the high end of its opening.
`open_angle` stops at that angle, with a note. `swing`, `hinge` and `ground_clearance` change it.

![A row of gates: arm barrier, turnstile, arched top, drive arch, arbor gate, kissing gate and cattle guard](images/fence-gates.jpg)

### What `check_home` tells about fences

| Issue | Severity |
| --- | --- |
| A fence crosses a wall, or runs inside a room that has walls and a ceiling | error |
| A fence crosses a slab named driveway, road, street or parking without a gate | warning |
| A gate hits a wall, the trunk of a tree, a shrub or a piece of furniture when it swings. Only what stands between the ground and the top of the gate, where the leaf goes, counts: the leaves of a tree above the gate don't | warning |
| A `pool_code` fence is under 122 cm, has gaps of 10 cm or more, or a gate that doesn't close by itself, opens to the pool or has a low latch | warning |
| A pool built by `add_pool` in the ground has no closed barrier: no `pool_code` fence, or one that leaves a way to the water. The fence may be closed around the pool or end at the walls of the house; an opening of the type `gap` is a way in. A pool above the ground with a wall of 122 cm or more, and a pond, aren't checked | warning |
| A fence stands beyond the property lines, with the distance. A fence with an `owner` isn't checked, unless the owner is `me`, `us`, `owner`, `home` or `shared`: the fence of a neighbor stands on the lot of the neighbor. The lot lines of neighbors drawn by `import_parcels` aren't used | warning |
| The ground changed under the posts of a fence since it was built. A fence with an `elevation`, like the railing of a deck, stands on a structure and isn't checked | warning |
| `fence_climbs`: the ground under a span of a fence, between two posts, is steeper than 45 degrees, as when a point of the fence is on a bank or in a wall where the terrain goes up. The steepest span is told, with its rise, its length, its ends and the wall its end is in. A rise of less than 50 cm, a fence with an `elevation` and the styles `retaining_wall` and `ha_ha` aren't checked | warning |

### Limits

- The meshes, the lattices and the pierced sheets are pictures one sees through, drawn on a flat
  surface: they have no thickness, and from far away their wires fade.
- The styles `retaining_wall` and `ha_ha` of `add_fence` don't change the terrain: `add_retaining_wall`
  cuts the step in the ground and builds the wall.
- `"pattern":"custom_svg"` isn't read: the panels are plain.
- The lights of posts are drawn but light nothing.
- A fence follows the ground from post to post: closer posts follow a rough ground better.

## Trees and plants

`add_tree` and `add_shrub` build a plant from its **species**: a trunk that divides into limbs
and twigs grown in the shape of the crown of the species, bark, and clusters of leaves one sees
through, light enough to plant hundreds of them. A plant stands on
the ground built by `set_terrain`, keeps its description, and has the tags `tree` or `shrub` and
the name of its species. `add_trees` and `add_planting_bed` with `names` plant the same generated
plants when a name is a species, and catalog pieces when it is the exact name of one.

| Command | What it does |
| --- | --- |
| `add_tree` | One tree: `species`, `x`, `y`, and the sizes below |
| `add_shrub` | One shrub, ornamental grass or groundcover plant, with `pruned_shape` |
| `add_trees` with `trees` | Many trees at once, each with its own keys, in one step of undo. Keys beside `trees` are the ones of every tree that doesn't give them |
| `add_trees` with `species` | Generated trees scattered in an `area` or `along` a line, as `forest_fill` |
| `forest_fill` | Fills a polygon with a mix of species, and smaller plants between them |
| `import_trees` | Trees read from a CSV or GeoJSON file, or text |
| `update_trees` | Compares a new list with the trees that have a tag: adds, removes, or marks as removed |
| `relabel_trees` | Another species for generated trees, at the same place and with the same sizes |
| `grow_trees` | Makes the trees older or younger by `years` |
| `set_season` | The season, or the detail, of every generated plant of the home |
| `set_plant_style` | What shows the plants: generated models or trees of the furniture catalog, natural or simple |
| `replace_furniture` with `species` | Replaces pieces of furniture by plants of a species, at their places and with their sizes |
| `list_species` | The species, with their common name, whether they keep their leaves, and their usual height |

```json
{"commands":[
  {"action":"add_tree","species":"white_oak","x":1200,"y":-400,"height":1800,"crown_radius":700},
  {"action":"add_tree","species":"crape_myrtle","x":300,"y":900,"multi_trunk":4,"season":"summer"},
  {"action":"add_shrub","species":"boxwood","x":150,"y":300,"pruned_shape":"ball","height":90},
  {"action":"add_trees","tag":"lidar","species":"loblolly_pine","trees":[
     {"x":-900,"y":-800,"height":2400,"crown_radius":350},
     {"x":-500,"y":-1100,"height":2100,"crown_radius":300,"species":"sweetgum"}]},
  {"action":"forest_fill","area":[[2000,-2000],[5000,-2000],[5000,1000],[2000,1000]],
   "species":{"loblolly_pine":3,"sweetgum":1},"understory":["flowering_dogwood","azalea"],"density":4}
]}
```

![Trees of a few species in spring, summer, autumn and winter](images/tree-seasons.jpg)

### Sizes of a plant

Sizes are in cm. What isn't given is the usual size of the species, in proportion to `height`.

| Key | Meaning |
| --- | --- |
| `species` | A name of `list_species`, like `red_maple`, or its common name. `generic_deciduous`, `generic_conifer` and `generic_broadleaf_evergreen` stand for any tree |
| `height` | Its height |
| `crown_radius`, or `crown_w` and `crown_d` | The width of its crown |
| `crown_base` | The height under its crown |
| `trunk_dbh` | The diameter of its trunk. Grasses and groundcover plants (muhly grass, liriope, mondo grass...) are a clump without a trunk |
| `trunk_lean` | `{"angle":N,"dir":N}`: degrees from upright, towards a direction of the plan (0 is up the plan, 90 its right) |
| `multi_trunk` | The number of its trunks |
| `season` | `spring`, `summer`, `autumn` or `winter`. By default the season of the home |
| `lod` | `impostor` (pictures of the plant on 9 flat faces), `low` (2 000 triangles at most), `medium` (10 000 at most, the default) or `high` |
| `seed` | A number that gives another shape of the same species. Without it, the place of the tree chooses among 5 shapes |
| `pruned_shape` | `natural`, `ball`, `box`, `cone` or `hedge_section`, for a clipped shrub |
| `offset` | Raises it above the ground |
| `style` | `natural` (the default: branches and clusters of leaves) or `simple` (plain masses of leaves, as before 7.31) |
| `profile` | Values that change how it grows, see [How a tree grows](#how-a-tree-grows) |
| `model` | `generated` (the default) or `catalog`: a tree of the furniture catalog at the size of the plant |
| `catalog_name` | The exact name of the piece of the catalog that shows it |
| `angle` | Its angle in degrees. Without it a tree is turned its own way, from its place |
| `name`, `tags`, `level` | Its name (the common name of the species by default), more tags, its level |

Plants of the same species, season, proportions and close heights (1 m apart under 10 m, 2 m
above) share one model, so a forest stays light.
A key that isn't one of these is reported in a warning.

### How a tree grows

Since 7.32.1 a cluster of leaves has the size of a real one (35 to 55 cm) whatever the size of
the tree: a larger crown has more clusters, up to what its detail allows, then larger ones. The
leaves are at the outside of the crown and its heart is left to its limbs, so that the sky and
the limbs show through it. The clusters of a limb share a picture, are lit as the mass of that
limb, and have its color in autumn. In winter the twigs are fewer and the dead leaves an oak
keeps stay low in the crown. The masses of a pine are set around its trunk at heights that
differ. `"card"` of a `profile` was a share of the radius of the crown before 7.32.1; it is now
a multiplier around 1.

![A white oak at the high detail](images/tree-natural.jpg)

A generated tree is grown, not assembled from shapes:

- **Branches.** Points are scattered in the measured shape of the crown - its height, its base,
  its width - and the branches grow step by step toward the points closest to them until each
  point is reached (space colonization). The outline of the crown goes in and out, and a few holes
  are left in it, so that no tree is symmetric. Conifers keep a trunk up to their top; an old pine
  has a bare trunk under separate masses of needles; a crape myrtle starts from several trunks.
- **Limbs.** Each limb is as thick as what it carries (the sum of the sections of its branches,
  with an exponent of 2.4), from the measured diameter of the trunk down to the twigs, and the
  trunk widens at the ground.
- **Leaves.** Each end of a branch carries a cluster of leaves: crossed cards with a picture of a
  twig and its leaves, cut out so that the sky shows between them. The picture is drawn for the
  species - lobed leaves of oaks, pointed ones of maples, tufts of needles of pines, sprays of
  spruces, flat scales of cedars - in three tones: darker in the heart of the crown, lighter at
  its top. The cards are lit as parts of the round mass of the crown.
- **Bark.** Plates for pines, furrows for oaks, paper for birches, patches for crape myrtles.
- **Seasons.** In autumn the leaves mix the colors of the species with some that didn't turn
  yet. In winter a deciduous tree shows its branches and twigs, with the dead leaves oaks and
  beeches keep. In spring the trees that bloom carry their flowers, before their leaves for some.
- **Detail.** `low` keeps the trunk, the main limbs and a few large clusters (about 1 000
  triangles), `medium` about 6 000 to 8 000, `high` 15 000 to 30 000 with twigs and small clusters.
- **Impostors.** `"lod":"impostor"` shows a plant with pictures of it: the plant is built at its
  medium detail, drawn from 8 sides and from the top, and the 9 pictures are laid on 4 crossed
  upright cards and a horizontal one (18 triangles, one image of 768 x 768 pixels). Each side
  of a card shows what is seen from there, and the horizontal card is seen from above only.
  The cards show no shadow cast on them in the OpenGL renderer, but cast theirs on the ground.
  Impostors are for the many trees seen from far: from close they are flat, their image weighs
  about 300 KB in the file of the home for each different tree, and they are the same tree at
  every season until `set_season` builds them again. Palms, grasses and the plants of
  `"style":"simple"` have impostors too.
- **In the plan** a plant is drawn with its picture seen from the top, its leaves cut out as
  in the 3D view, whether the furniture is displayed with its icons or not.
- **Models kept.** A model is kept in the folder `cache/models` of the folder of the
  application of the user (`.eteks/sweethome3d` in the home folder under Linux), under a name
  computed from what it was built with and from the program that built it: the same tree asked
  later, in any home, is read from this folder instead of being grown again. The folder is
  limited to 256 MB, the models used the longest time ago leaving first. The Java property
  `com.eteks.sweethome3d.assistantModelCache` gives another folder, or `false` to keep nothing,
  and `com.eteks.sweethome3d.assistantModelCacheSize` another limit in bytes.
- The same species, sizes and `seed` give the same tree. Its height and the width of its crown
  are the ones asked.

The values of each form of crown and of each species are in the file
`AssistantPlantProfiles.properties` of the program, and `profile` replaces them for one plant:

| Value | Meaning |
| --- | --- |
| `excurrent` | 1 for a trunk that goes up to the top, 0 for a trunk that divides |
| `trunk_top` | Where a trunk that divides ends, as a share of the height of the crown |
| `shell` | How much the ends of the branches go to the outside of the crown (1 fills it evenly) |
| `irregularity` | How far the outline goes in and out of the measured shape (share of the radius) |
| `gaps` | The share of the crown left as holes |
| `clumps` | The count of separate masses of the crown (0 for one mass) |
| `up`, `droop` | How much the branches turn upward, and how much they hang away from the trunk |
| `pipe` | The exponent that gives the thickness of a limb from the ones it carries (2 to 3) |
| `leaf` | The picture of the clusters: `ovate`, `lance`, `lobed`, `palmate`, `round`, `broad`, `small`, `compound`, `tuft`, `spray`, `scale` |
| `card`, `lift`, `along` | What multiplies the size of a cluster (1 is 35 to 55 cm according to the kind of leaf), how much it points up, and 1 to put clusters along the branches |
| `clump_size` | The radius of each mass of a crown made of separate masses (`clumps`), as a share of the radius of the crown |
| `density` | Multiplies the count of branch ends and of clusters |
| `bark` | `bark`, `bark_plated`, `bark_furrowed`, `bark_birch` or `bark_smooth` |
| `marcescent` | The share of dead leaves kept in winter |
| `autumn` | More colors of the leaves in autumn, as hex numbers separated by `/` |

```json
{"action":"add_tree","species":"river_birch","x":900,"y":200,"height":1100,
 "profile":{"droop":0.6,"gaps":0.4,"card":0.8}}
```

### Trees of the catalog

`"model":"catalog"` shows a plant by a tree of the furniture catalog, scaled to its height and to
its crown, turned and mirrored its own way and a little wider or narrower than its neighbors, so
that repeated models don't look cloned. The piece is the first one the catalog has among the names
kept for the kind of species - `Pine`, `Ponderosa` for pines, `Sycamore maple` for oaks and maples,
`Poplar` for tall narrow trees, `BirchTree` for small ones, listed in
`AssistantPlantProfiles.properties` - or the one named by `catalog_name`. When the catalog has
none, the plant is generated and the answer tells it. Such a plant is still a plant: it keeps its
species, its tags and its sizes for `relabel_trees`, `grow_trees`, `update_trees` and the checks.
It shows the leaves of its model in every season.

```json
{"commands":[
  {"action":"set_plant_style","model":"catalog"},
  {"action":"set_plant_style","ids":["F12","F13"],"model":"generated","style":"natural"}
]}
```

`set_plant_style` without `ids` or `where` changes every plant of the home and the ones added
later; `"style":"simple"` goes back to the plain masses of leaves of the first versions.

### Species

95 species of trees and 35 of shrubs, grasses and groundcovers, weighted to the southeastern
United States. `list_species` gives them all.

| Group | Species |
| --- | --- |
| Conifers | `loblolly_pine`, `shortleaf_pine`, `longleaf_pine`, `slash_pine`, `virginia_pine`, `white_pine`, `eastern_red_cedar`, `leyland_cypress`, `arizona_cypress`, `bald_cypress`, `eastern_hemlock`, `fraser_fir`, `blue_spruce`, `norway_spruce`, `deodar_cedar`, `cryptomeria`, `arborvitae_green_giant`, `arborvitae_emerald` |
| Broadleaf evergreens | `southern_magnolia`, `magnolia_little_gem`, `magnolia_dd_blanchard`, `live_oak`, `american_holly`, `nellie_stevens_holly`, `yaupon`, `wax_myrtle`, `cherry_laurel`, `tea_olive`, `loquat`, `camellia_tree` |
| Oaks | `white_oak`, `northern_red_oak`, `southern_red_oak`, `water_oak`, `willow_oak`, `scarlet_oak`, `post_oak`, `chestnut_oak`, `pin_oak`, `shumard_oak`, `overcup_oak` |
| Shade trees | `sweetgum`, `tulip_poplar`, `red_maple`, `sugar_maple`, `japanese_maple`, `japanese_maple_laceleaf`, `river_birch`, `mockernut_hickory`, `pignut_hickory`, `black_gum`, `american_beech`, `sycamore`, `black_walnut`, `pecan`, `saucer_magnolia`, `american_elm`, `lacebark_elm`, `zelkova`, `ginkgo`, `honey_locust`, `black_locust`, `black_cherry`, `persimmon`, `sassafras`, `hackberry`, `mimosa`, `bradford_pear`, `sourwood` |
| Ornamentals | `crape_myrtle`, `crape_myrtle_natchez`, `crape_myrtle_dwarf`, `flowering_dogwood`, `kousa_dogwood`, `eastern_redbud`, `redbud_forest_pansy`, `yoshino_cherry`, `kwanzan_cherry`, `fringe_tree`, `serviceberry`, `vitex`, `smoke_tree`, `windmill_palm`, `sabal_palm`, `needle_palm` |
| Fruit trees | `apple`, `peach`, `pear`, `fig`, `citrus` |
| Generic | `generic_deciduous`, `generic_conifer`, `generic_broadleaf_evergreen`, `dead_snag`, `stump` |
| Shrubs | `azalea`, `native_azalea`, `boxwood`, `hydrangea`, `oakleaf_hydrangea`, `panicle_hydrangea`, `gardenia`, `loropetalum`, `indian_hawthorn`, `abelia`, `nandina`, `dwarf_yaupon`, `japanese_holly`, `inkberry`, `spreading_juniper`, `upright_juniper`, `yew`, `shrub_rose`, `knockout_rose`, `climbing_rose`, `forsythia`, `spirea`, `viburnum`, `rhododendron`, `fothergilla`, `ninebark`, `butterfly_bush`, `distylium`, `sasanqua`, `blueberry` |
| Grasses and groundcovers | `muhly_grass`, `miscanthus`, `fountain_grass`, `liriope`, `mondo_grass` |

![The conifers, the broadleaf evergreens and the oaks](images/tree-species.jpg)

### Lists of trees

- `import_trees` reads `path` (an absolute path), `csv` (a text) or `geojson` (an object). A CSV
  starts with a line of column names among `x`, `y` (cm of the plan) or `lat`, `lon` (with the
  georeference of the home), `height`, `crown_radius`, `crown_base`, `dbh`, `species`, `tag`.
  GeoJSON points are longitude and latitude, with the same names in their properties.
  `"units":"m"` or `"ft"` gives the unit of the sizes of the file. A species the program doesn't
  know becomes a generic tree with the name of that species as a tag.
- `update_trees` takes a `tag` and a new list (`trees`, `csv`, `geojson` or `path`). A tree of the
  list with no tree of the home within `tolerance` cm (150) is added; a tree that is much higher
  in the list takes its new sizes; a tree of the home that isn't in the list is deleted, or with
  `"mark_removed":true` or `"removed_since":"2018"` kept as a pale ghost with the tag `removed`
  and that mark (the date of the day for `mark_removed`).
- `forest_fill` plants `density` trees per 100 m2, or one every `spacing` cm, on a grid moved at
  random. A density of 4 is a tree every 5 m, 0.5 a tree every 14 m: 80 m2 at 0.5 get one tree.
  The answer gives the number planted beside the number the density expects for the area.
  `species` and `understory` are a name, a list, or weights like `{"loblolly_pine":3,"sweetgum":1}`.
  The understory has its own grid, with as many plants as trees, or its own density or spacing:
  `"understory":{"species":["azalea","flowering_dogwood"],"density":8}`.
  Heights vary by `variation` (0.25). The same `seed` gives the same forest. Places in a room, or
  closer than `min_distance_from_buildings` (150) to one, are skipped. 3000 plants at most per call.

### Seasons and growth

- `set_season` with `season`, or with `date` (`YYYY-MM-DD`, read with the hemisphere of the home),
  builds every generated plant again: deciduous trees are bare in winter, colored in autumn, pale
  green in spring, and the ones that bloom carry their flowers in spring or in summer. The season is
  kept with the home for the plants added later. `"lod":"low"` changes their detail the same way.
- `grow_trees` adds `years` (negative: takes them away): each tree grows at the rate of its
  species - about 35 cm a year for a black gum, 75 for a tulip poplar or a loblolly pine - and
  slower only once it passes three quarters of the largest size of the species, which it doesn't
  pass. Its crown and its trunk follow. The answer gives the average growth by species. `where` or
  `ids` limits it.

### Limits

- Seasons don't change catalog pieces, hedges or planting beds.
- Hedges and planting beds take the color of a species or of a cover, not its shape.
- The sun study uses the leaves the plants show: run `set_season` for the date studied.
- `trees_from_lidar` finds trees in a LAS point cloud, as generic conifers or deciduous trees: the
  species isn't guessed, `relabel_trees` gives it.
- The detail doesn't change with the distance of the camera: `set_season` with `lod` sets it for all.
- The pictures of leaves and of bark are drawn by the program, not photographs, and a `low` tree
  isn't a picture of the tree seen from a few sides (an impostor): it is fewer, larger clusters.
- Palms, grasses, stumps, clipped shrubs and the ghosts of removed trees keep their simple shapes.
- A tree built before 7.31 keeps its model until a command builds it again (`set_season`,
  `grow_trees`, `set_plant_style`).

## Outdoor structures and site items

What stands around a house, each built as one piece on the ground at its place. The pieces placed
by `x`, `y` and `angle` can be moved and turned afterwards; the ones drawn over `points` stay where
they are. All have the tag `site`, and a key that a command doesn't read is reported in a warning.

| Command | What it builds |
| --- | --- |
| `add_deck` | A deck over a polygon or a rectangle, on posts, with skirting, a railing, stairs and benches |
| `add_patio`, `add_pavers` | A paved surface with a pattern and a border |
| `add_pergola`, `add_arbor`, `add_carport` | Posts, beams and rafters; an arbor has lattice sides, a carport a roof |
| `add_gazebo` | A floor, posts, a railing and a pointed roof, with 6 or 8 sides |
| `add_shed`, `add_greenhouse` | Walls, a gable, lean-to or gambrel roof and doors; in glass for a greenhouse |
| `add_playset`, `add_trampoline` | A fort with a slide and swings; a trampoline with its net |
| `add_pool`, `add_pond` | Water with a coping and paving around it, in the ground or above it; a pond with an edge of stones |
| `add_firepit`, `add_outdoor_kitchen` | A ring of stone with a seat wall; a counter with a grill |
| `add_driveway`, `add_sidewalk`, `add_curb` | A strip laid on the ground along a center line, or a polygon |
| `add_retaining_wall` | A step cut in the ground along a line, and the wall that holds it |
| `add_steps_on_slope` | Steps between two points (`points`, or `from` and `to`), as many as the ground asks for |
| `add_drainage` | A downspout extension, a French drain, a catch basin, a dry creek bed or a culvert |
| `add_utility` | An AC condenser, a generator, a meter, a propane tank, septic and well markers, a utility pole, a transformer box, a mailbox, a street light, a street sign or a fire hydrant |
| `add_raised_bed`, `add_garden_enclosure` | A frame filled with soil; rows of them inside a fence with a gate |
| `add_callout` | A label in the plan with a line to what it names |

```json
{"commands":[
  {"action":"add_deck","points":[[0,-400],[500,-400],[500,0],[0,0]],"height":80,
   "skirting":"lattice","railing":{"style":"cable_rail","height":100},"stairs":{"edge":2,"width":140}},
  {"action":"add_patio","x":900,"y":-200,"width":500,"depth":400,"pattern":"herringbone","border":{"width":25}},
  {"action":"add_shed","x":-900,"y":-600,"angle":90,"width":300,"depth":240,"roof":"gambrel","doors":2},
  {"action":"add_pool","x":1800,"y":-900,"width":800,"depth":400,"deck_width":150},
  {"action":"add_driveway","points":[[2600,0],[2600,1400]],"width":350,"material":"concrete","apron":120,"grade":true},
  {"action":"add_garden_enclosure","x":-900,"y":900,"beds":{"rows":2,"columns":3},
   "fence":{"style":"garden_wire_tpost","height":150}},
  {"action":"add_utility","type":"ac_condenser","x":620,"y":40}
]}
```

![A deck, a patio under a pergola, an arbor, a gazebo, sheds, a greenhouse, a playset, a trampoline and a pool](images/outdoor-structures.jpg)

Details:

- **`add_deck`**: `height` is the height of its boards above the highest ground under it.
  `decking` is `wood` or `composite`, `skirting` is `lattice`, `horizontal_slat`, `solid` or
  `none`. `railing` is a style of fence or `{"style","height",...}`: it is built as a fence around
  the deck, open at the stairs, and has its own id. `stairs` is `{"edge","width","at"}`, the edge 1
  going from the first point to the second one and `at` from 0 to 1 along it. The stairs are treads
  on closed risers between two stringers, the first riser against the rim of the deck, down to a pad
  on the ground: `run` is the depth of a tread (28), and `"handrails":true|false` adds a rail on each
  side (by default when the deck has a railing). `benches` lists edges.
- **`add_patio`**: `pattern` is `running_bond`, `herringbone`, `basket`, `random_ashlar`,
  `flagstone` or `concrete`. It is laid level on the highest ground under it; the answer tells when
  the ground falls under it.
- **`add_shed`**: its doors are on its front, the side of the positive y at the angle 0. `doors`
  is 0, 1 or 2: each one is a leaf of `door_color` (darker than the walls by default) with its
  rails, hinges and handle, in a frame of `trim_color`. `"open":90` (or `true`) shows them open by
  that angle. `window` and `roof_color` are optional.
- **`add_pool`**: `points`, or `x`, `y` with `width` and `depth`, or `diameter` for a round one.
  `type` is `in_ground` or `above_ground` (or `"above_ground":true`). In the ground, the ground
  of the home is cut flat under the pool, its coping and its paving, as `add_pad` does: at the mean
  height of the ground there or at `elevation`, joined to the ground around over `blend_distance`
  (150), and the answer gives the volumes cut and filled. `"excavate":false` leaves the ground as it
  is, as does a home without a ground of `set_terrain`. Above the ground, the pool stands in a wall
  `height` (130) cm high with a ladder over its first side.
- **`add_driveway`**: `material` is `concrete`, `asphalt`, `gravel` or `pavers`. `apron` widens it
  at its last point, where it meets the street. `"grade":true` shapes the ground under it first.
  `polygon` builds any shape as a slab.
- **`add_retaining_wall`**: the ground of the `low_side` (`left` or `right` of the line walked from
  its first point) goes down by `height`, level over `terrace_width` (300), then comes back to what
  it was. The wall is a fence of the style `retaining_wall`, with `stone` and `color`. Without a
  terrain the wall is built alone.
- **`add_steps_on_slope`**: `"points":[[x,y],[x,y]]`, or `"from":[x,y]` and `"to":[x,y]`. The count
  of steps comes from the climb of the ground between the two points, each one `rise` cm high at most (17). `material` is `stone`, `wood` or `concrete`.
- **`add_utility`**: a mailbox has `"style":"post|brick|cluster"`. The wires of a utility pole and
  the text of a street sign aren't drawn.

## Neighbors and context

| Command | What it builds |
| --- | --- |
| `add_context_building` | A neighbor's house as a simple mass with a roof |
| `add_context_vehicle`, `add_context_person` | A car, an SUV, a pickup or a van, and a standing figure, for the scale |
| `set_context_detail` | How much is drawn for the buildings of the home, the ones that exist and the ones added later: `massing`, `textured` or `detailed` |

```json
{"action":"add_context_building","points":[[3000,-800],[4300,-800],[4300,200],[3000,200]],
 "stories":2,"roof":"hip","siding":"brick","owner":"1232 Fernwood",
 "garage_doors":[{"edge":3,"at":0.3,"width":480}]}
```

- Its walls are `stories` x 280 cm high, or `height`, from the lowest ground under it. `roof` is
  `hip`, `gable`, `shed` or `flat` with a `pitch`; `siding` is `siding`, `brick` or `stucco` with a
  `color`, and `roof_color` colors the roof. The roof is the one `add_roof` builds, as a second piece:
  its bottom is on the top of the walls, unless `"overhang":N` gives it eaves, which hang lower
  than the top of the walls as eaves do.
- `massing` draws plain walls under a flat roof, `textured` (the default) siding or bricks under
  a roof, `detailed` adds a window every 3 m on each floor. `set_context_detail` draws again the
  buildings that exist, with the same ids, takes away their roofs for `massing` and gives them back
  otherwise. A building given its own `detail` keeps it, unless `"all":true`.
- Buildings, cars and figures have the tags `neighbor` or `context`:
  `{"action":"hide_layer","tag":"neighbor"}` hides every neighbor at once, and `get_3d_image` with
  `"exclude_tags":["neighbor"]` leaves them out of one picture. `owner` is kept with the building.

![Two neighbor houses, cars and a figure for the scale](images/context-buildings.jpg)

## GIS files and web sources

These commands draw in the plan what a GIS file describes, placed with the georeference of the
home (`set_georeference`). Four of them can also ask a web service, when the user allows it.

| Command | What it does |
| --- | --- |
| `import_geojson`, `import_kml`, `import_shapefile`, `import_dxf` | Draws the points, the lines and the polygons of a file, each kind as the rules say |
| `import_buildings` | The polygons of a file as neighbor buildings, at the height their attributes give |
| `import_roads` | The lines of a file as roads with their names |
| `import_parcels` | The polygons of a file, or of a county parcel service: the lot of the home as its property line, the others as neighbor lots |
| `import_osm` | OpenStreetMap data from a file, or from the Overpass service around the home |
| `fetch_elevation` | The terrain from the heights of the USGS 3DEP service |
| `set_basemap` | An aerial picture or a map behind the plan |
| `web_sources` | Tells whether web services are allowed and what each command sends |

```json
{"commands":[
  {"action":"import_geojson","path":"/home/me/site.geojson","rules":[
    {"where":{"type":"fence"},"as":"fence","style":"chain_link","height":180},
    {"geometry":"polygon","as":"building","height_from":"HEIGHT","roof":"hip"},
    {"geometry":"point","as":"tree","species_from":"SPECIES","height_from":"HT"}]},
  {"action":"import_dxf","path":"/home/me/survey.dxf","units":"ft","x":0,"y":0,"rules":[
    {"where":{"layer":"PROP-LINE"},"as":"property_line"},
    {"where":{"layer":"FENCE"},"as":"fence","style":"privacy_solid"}]},
  {"action":"import_parcels","path":"/home/me/parcels.geojson","subject":{"PARCEL_ID":"18 106 03 045"}},
  {"action":"import_osm","buffer_m":150,"only":["buildings","roads"]},
  {"action":"fetch_elevation","buffer_m":60,"resolution_cm":300,"pin":{"x":250,"y":900,"height":-15}},
  {"action":"set_basemap","source":"esri_world_imagery","buffer_m":80}
]}
```

### Files

- **Formats.** GeoJSON (and Esri JSON), KML (not KMZ: extract its `doc.kml`), shapefiles (`.shp`
  with the `.dbf` beside it), text DXF drawings, and OpenStreetMap data as an `.osm` file or the
  JSON of Overpass. `"geojson":{...}` gives GeoJSON in the command.
- **Place.** GeoJSON, KML and OSM are in longitude and latitude. `"srs":"EPSG:2240"` reads any
  file in one of the [coordinate systems](#north-and-georeference). A DXF or a shapefile without
  `srs` is placed by `x`, `y`, the place in the plan of its origin, and `units` (`m`, `ft`, `cm`,
  `mm`, `in`), its north up the plan.
- **Rules.** Each rule chooses features by `"geometry":"point|line|polygon"` and / or
  `"where":{"<attribute>":"<value>"}` (`"if"` is the same key; `"*"` for any value; the layer of a
  DXF is the attribute `layer`), and tells what they become with `as`. The first rule that fits is
  used, and with rules the features that none chooses are left out.

| A feature | `as` |
| --- | --- |
| polygon | `property_line`, `polyline`, `room`, `slab`, `patio`, `planting_bed`, `building`, `pond`, `pool`, `deck`, `driveway`, `fence`, `hedge` |
| line | `polyline`, `fence`, `hedge`, `path`, `road`, `driveway`, `sidewalk`, `curb` |
| point | `tree`, `shrub`, `label`, `utility`, `furniture` |
| any | `skip` |

- The other keys of a rule are the ones of the command that builds it: `style` for a fence,
  `roof` for a building, `type` for a utility. `<key>_from`, or `<key>_attribute`, names the
  attribute that gives a key: `name_from`, `height_from`, `width_from`, `species_from`, `tag_from`,
  `style_attribute` for the style of a fence (a style of `list_fence_styles` or a `fence_type` of
  OpenStreetMap), and so on. Heights and widths read from attributes are in meters unless
  `"attribute_units":"ft"` or `"cm"`. A key that the command built doesn't read comes back as a
  warning.
- `"buffer_m":N` or `"area":[[x,y],...]` keeps what is within that distance of the walls of the
  home, or in that area: lines are cut at its edge, the other features are kept when their middle
  is in it. The answer gives the area and how many features were outside.
- Without rule a polygon and a line are drawn as lines of the plan and a named point as a label.
- What is built has the tag `imported`. 3000 features at most are drawn by a call, and a feature
  more than 10 km from the plan is refused: the georeference, `srs` or `units` is then wrong.
- **`import_buildings`** reads the height of each building from the attribute that
  `height_attribute` (or `height_from`) names, or from an attribute named `height`, in
  `"height_units":"m|cm|ft"`; without units a value over 100 is taken in centimeters and another
  one in meters. Without height it uses the levels (`levels_attribute`, or an attribute named
  `levels`, `stories`, `num_floors`...) at 280 cm each, then the `height` of the command. The
  answer tells how many buildings took each one. A building whose middle is in a neighbor building
  that exists, or that covers the walls of the home, is left out unless `"keep_existing":true`.
- **`import_roads`** and the roads of `import_osm` are drawn as roads tagged `road`, in pieces of
  `max_segment_m` meters at most (40) that each lie on the ground, with one label for their name.
- **`import_parcels`** draws the parcel that contains the home as its property line. The others
  are **neighbor lots**: gray dash-dot lines of the kind `neighbor_lot`, which the checks of walls
  and of fences never take for the lot of the home. Each lot is named and labelled with its parcel
  number and its address when its attributes have them (`PIN`, `PARCEL_NO`, `SITUS`...), plus its
  owner with `"label_owner":true`, and with its acres; `"label_from":["PIN","SITUS"]` names the
  attributes itself, and the answer lists the attributes when none was recognised.
  `"subject":{"<attribute>":"<value>"}` names the lot of the home when no parcel contains its
  walls. A parcel isn't drawn over a property line that already surrounds the home, nor a neighbor
  lot over itself.
- **`import_osm`** draws buildings with their levels and their roof shape, roads at their `width`,
  their `lanes` or the width of their class, footways, trees, fences with their `fence_type`,
  hedges, walls, water and swimming pools. `only` (or `layers`) limits it to `buildings`, `roads`,
  `paths`, `trees`, `fences` or `water`. Asked from the service, it keeps only what is in the area:
  a street that goes on for 600 m is cut at the edge.
- `check_home` verifies the walls against the lot they stand in, and names it. When a home has
  several closed property lines, the others aren't used.

### Web services

They are **off** until the user ticks **Allow web services** in Tools > Claude MCP server. Each
command then sends the corners of the area it asks for to one service, and nothing else of the home.

| Command | Service | What it gets |
| --- | --- | --- |
| `fetch_elevation` | USGS 3DEP (`elevation.nationalmap.gov`) | The heights around the home every `resolution_cm` (300), 12 000 at most, then the terrain as `set_terrain` builds it, with `pin`, `datum_offset_cm` and `max_points`. The United States only. Heights are above the sea: the lowest one is taken for the height 0 unless `pin` says otherwise |
| `import_osm` without `path` | Overpass (`overpass-api.de`) | What OpenStreetMap has within `buffer_m` meters (150) of the home |
| `import_parcels` with `url` | The ArcGIS REST layer given | The lots that touch the area `buffer_m` meters around the home |
| `set_basemap` | `esri_world_imagery`, `usgs_naip` (`imagery.nationalmap.gov`), `usgs_imagery` (`basemap.nationalmap.gov`), `osm`, or `xyz:<template>` | The tiles around the home at `zoom` (19), turned to the plan and shown as its background image |

- **Around the home** means around its walls, whatever was imported or drawn farther away: a
  street or a neighbor lot 300 m long doesn't widen it. A home without wall uses its property
  line, then the point of its georeference. `"area":[[x,y],...]` gives another zone.
- `fetch_elevation` never changes a `resolution_cm` that was asked: an area that needs more than
  12 000 heights at that resolution is refused, with the resolution that covers it. Without
  `resolution_cm`, a large area is covered more coarsely and the answer says so.
- `set_basemap` replaces the background image of the level, and `remove_background_image` takes
  it away. The picture is 990 m and 4096 pixels across at most: a larger area is reduced to the
  990 m around its middle and a zoom too fine is lowered, which the answer tells. `usgs_naip` is
  the aerial picture of the United States from the image service of the USGS; `usgs_imagery` is
  the tiles of The National Map, which stop at the zoom 16. An `xyz:` template has `{z}`, `{x}`
  and `{y}`, or `{bbox}` for the box of each tile in Web Mercator meters.

### Limits

- Point clouds aren't downloaded: the USGS serves them compressed. A LAS file on disk is read by
  `set_terrain` and `trees_from_lidar`.
- Bing and Google pictures, WMS servers and the dates of pictures aren't available.
- Only the outer ring of a polygon is drawn.
- An EPSG code that isn't built in is given by its PROJ text in `srs`, like
  `+proj=lcc +lat_1=... +units=us-ft` (tmerc, utm, lcc, merc and longlat are read).

## Photos

Photos taken around the house with a phone carry the place, the direction and the lens of the
camera. These commands put them in the plan, look at the home from where each one was taken, and
find the place of what two photos show.

| Command | What it does |
| --- | --- |
| `import_photos` | Places the JPEG photos of a `folder`, or of `paths`, from what their camera recorded |
| `add_photo` | Places one photo by hand: `path`, `x`, `y`, `heading`, `fov` |
| `list_photos`, `remove_photos` | Lists them with their ids; removes some (`ids`) or all of them |
| `photo_viewpoint` | Moves the camera of the 3D view where a photo was taken |
| `refine_photo_pose` | Corrects the place and the direction of a photo from things seen in it |
| `locate_from_photos` | The point of the plan where the lines of sight of two photos cross |

```json
{"commands":[
  {"action":"import_photos","folder":"/home/me/Pictures/yard","tag":"2026-11"},
  {"action":"refine_photo_pose","photo":"PH3","matches":[
    {"u":0.18,"plan":[0,0]},{"u":0.55,"plan":[1200,0]},{"u":0.9,"plan":[1200,900]}]},
  {"action":"locate_from_photos","rays":[{"photo":"PH3","u":0.4},{"photo":"PH7","u":0.72}]}
]}
```

- Each photo gets an id like `PH1` and a mark in the plan: the cone of what it shows, a dashed
  circle of the accuracy its camera recorded, and its id. `get_notes` lists the photos after the
  notes. The files stay where they are: the home keeps their paths.
- `import_photos` needs the georeference of the home. A photo without place is left out; one
  without direction has a mark without cone. `heading` is in degrees clockwise from the top of
  the plan, and the field of view comes from the focal length for a 35 mm film when it is written.
- `get_3d_image` with `"photo":"PH1"` draws the home from where the photo was taken, looking the
  same way, beside the photo; `compare_mode` and `compare_opacity` lay it over instead. The photo
  is turned upright as its camera held it (the orientation it wrote), and without `width` the
  picture takes the shape of the photo: upright for a photo taken upright, with the field of view
  of the short side of its lens across it.
- **`refine_photo_pose`**: `u` is where a thing is across the photo seen upright, 0 at its left
  edge and 1 at its right edge; `plan` is its place. Two matches correct the direction, three or
  more the place too. The answer tells how many degrees the matches are off: more than 3 means a
  wrong match or a wrong field of view.
- The place the GPS recorded counts in that correction as much as its accuracy: the one the photo
  wrote, 8 m without it, or `"gps_accuracy_m":N`. Places in a building are left aside. A result
  farther from the recorded place than this accuracy, or with a match behind the camera, **isn't
  applied**: the answer gives the distance and asks to check the matches. `"force":true` applies
  it anyway, and `"keep_place":true` corrects only the direction.
- **`locate_from_photos`**: one ray by photo, towards the same thing. The answer gives the point
  and the angle at which the lines cross: under 15 degrees the place is uncertain by meters.
- The place a phone records is often 3 to 10 m off, and its compass a few degrees. Heights aren't
  found from photos: only places in the plan.

### Devices under a roof

A device isn't put where it would come out of the wall, of the ceiling or of
the roof:

- **On a wall.** A device whose usual height passes the top of its wall, as a
  switch at 110 cm or a thermostat at 150 cm on a knee wall of 107 cm, is put
  2 cm under that top. The underside of the roof over the device counts when
  it is lower, as under the eaves at the outer side of a wall, and so does
  the ceiling of the room in front of the wall when it has one of its own
  that is lower (`ceiling_height`, `ceiling_slopes`, a ceiling that follows
  the roof). The answer gives the height it got and why. `add_device`,
  `add_symbols`, `auto_layout_systems`, `add_accessory` and a `modify_device`
  that moves a device to another wall do the same. A `height` that is given
  is kept, and the answer warns when it passes the wall (`device_above_wall`).
- **Under a level ceiling.** A device of a ceiling has its top at the ceiling
  over its middle: the height of the room, or its flat part.
- **On a ceiling that slopes.** Under a ceiling that follows a roof, or under
  the slopes of `ceiling_slopes`, a light, a recessed light, a smoke
  detector, a register, a grille, a speaker and the other devices of a
  ceiling lie on the slope: the piece is tilted to the angle and the
  direction of the slope, with its pitch and its roll, and its top is in the
  plane of the ceiling, with no gap and without entering it. Its place, its
  angle and its symbol in the plan don't change. The answer says `it is
  tilted 40 degrees to the slope and lies on it`, and the angle is kept in
  the property `deviceTilt`.
- **A fan hangs plumb.** A ceiling fan isn't tilted. Under a slope it hangs
  from a ball mount on the slope, at the ceiling over its middle, by a rod
  long enough for its blades to stay 25 cm under the ceiling where it comes
  the closest to them: under a slope of 40 degrees a fan of 122 cm gets a rod
  of about 70 cm. The rod and the mount are parts of its model, so they
  follow it when it is moved, copied or deleted. The answer gives the rod
  and the height of the blades (`deviceRod`). Under a level ceiling it keeps
  its rod of 20 cm.
- **Moved.** `modify_device` with `x` and `y` mounts the device again where
  it goes: the tilt and the rod follow the slope there, and go away under a
  level ceiling. A `height` puts it level at that height. Undo and redo give
  back the tilt, and the file of the home keeps it.
- **Over a break.** Where the ceiling isn't one slope over the device, as
  over a ridge or the line where a slope meets the flat part, the device
  stays level under its lowest side, entering the ceiling by 6 cm at most,
  and the answer says so. A roof that comes lower than the ceiling of a room
  that keeps the ceiling of its level does the same.
- **Runs.** A cable ends at the middle of the top of a tilted device, and at
  the mount of a fan.
- **Checked.** `check_systems` reports as warnings the device of a wall that
  passes the top of its wall, the roof over it or the ceiling of its room
  (`device_above_wall`), and the device of a ceiling whose top is above its
  ceiling, that was left level and enters a slope by more than 6 cm, or whose
  tilt or rod no longer fits a ceiling that changed (`device_above_ceiling`),
  as a light left above a ceiling that was lowered. Each line ends with the
  `modify_device` that puts the device back: its `x` and `y` under a slope,
  which mounts it again, or a `height`. A room that
  keeps the ceiling of its level may be open to the level above: only a roof
  limits the devices of its ceiling.

Devices that exist stay where they are, level, until they are moved.

## Furnishing a room by itself

| Command | What it does |
| --- | --- |
| `furnish_room` | Furnishes a room with pieces of the catalog placed by rules. `room` = its id or its name; `"type":"bedroom\|living_room\|dining_room\|kitchen\|office\|bathroom\|kids_room\|entry"`, guessed from the name of the room if missing; `"replace":true` deletes first the furniture that is in the room (not its doors and windows); `"max_items":N`; `"style":"<word>"` prefers the catalog pieces whose name has that word. A piece isn't put where the ceiling of the room or the roof over it is lower than the piece, as a wardrobe against a knee wall: it goes to a wall where it fits, or is left out and the answer says so |
| `suggest_layout` | The same computation, reported without changing the home |

```json
{"commands":[{"action":"suggest_layout","room":"Bedroom"}]}
{"commands":[{"action":"furnish_room","room":"R3","type":"living_room","replace":true}]}
```

The answer lists each piece with its id, its name, its place, its angle and the wall it stands
against; then what was skipped and why (no catalog piece of that name, no free wall long enough, no
place that leaves a passage); then the free floor left. The whole is one step of Edit > Undo.

What is placed, in this order:

| Type | Pieces |
| --- | --- |
| `bedroom` | A bed in the middle of the longest free wall, rather one without window or door; a bedside table on each side; a wardrobe on another wall; a dresser or a chest |
| `kids_room` | A single bed along a corner with a bedside table; a desk under a window and its chair; a wardrobe; a bookcase |
| `living_room` | A sofa on the longest free wall; a TV unit on the opposite wall, in front of the sofa; a coffee table 40 cm in front of the sofa; an armchair at a right angle, turned to the table; a bookcase; a plant in a corner |
| `dining_room` | A table in the middle of the free floor, along the longest wall, with chairs on its long sides and at its ends, turned to it (8 at most); a sideboard; a plant |
| `kitchen` | A run of units from a corner along the walls: fridge, cabinet, cooker, cabinet, sink, dishwasher, cabinet; a table with 4 chairs if the room is larger than 12 m2 |
| `office` | A desk under a window, or on the longest free wall, and its chair; a bookcase; an armchair; a plant |
| `bathroom` | A bath along a corner (or a shower); a washbasin; a toilet in a corner; a clothes washer if the room is larger than 7 m2 |
| `entry` | A wardrobe; a chest; a stool; a plant |

The rules every piece follows:

- It stands **inside the room**, between the faces of its walls, 1 cm from the wall it has its back
  to. At the angle 0 the front of a piece faces the bottom of the plan; a piece against a wall faces
  away from it.
- It **overlaps nothing**: no other piece, placed before or already in the room.
- **Doors** keep free the zone their leaf needs: their width along the wall, and as deep (60 cm at
  least, 100 cm at most). A door is a door or a French window that starts at the floor.
- **Windows** keep free of pieces taller than 100 cm the 35 cm in front of them.
- A **passage of 60 cm** stays from each door to every piece: to its front, or to a side of a bed, a
  sofa or a table; a chair is reached from behind or from a side. A place that would close it is
  refused, and the next best place is tried.
- The same room always gets the same layout.

Limits to know:

- The layouts are tidy and usable, not designed: the pieces are the ones of the catalog at their
  catalog size, chosen by name (`bed`, `wardrobe`, `sofa`, `table`, `chair`, `desk`...) and not by
  style or by the size of the room. A large room gets the same few pieces as a small one, and a
  small room may get no bed at all. The names are looked for in English.
- Walls are found from the sides of the room: a room drawn without walls is furnished along its
  sides. Round walls and rooms with very oblique corners are handled roughly.
- Nothing is hung on walls or put on other pieces: no lamp, no TV on the TV unit, no upper cabinet,
  no curtain, no rug.
- The swing of a door is a rectangle in front of it on the side of the room, whatever the side it
  really opens to.

## Lights, sun, doors and materials

| Command | What it does |
| --- | --- |
| `set_light` | The power of lights, or turns them on and off |
| `set_sun` | The date and the time of the sun, and whether the 3D view is lit from it |
| `set_environment` | The sky, the flat ground, the light and the transparency of walls in the 3D view |
| `open_door` | Turns the leaves of doors and windows on their hinges |
| `list_materials` | The materials of the 3D model of a piece |
| `set_material` | Recolors one material of a model and leaves the others, or gives it a finish: mirror, chrome, polished or brushed metal, glass... |

```json
{"action":"set_light","all":true,"power":60}
{"action":"set_sun","date":"2026-06-21","time":"17:30","follow":true}
{"action":"set_environment","sky_color":"#CCE4FC","walls_transparency":40}
{"action":"open_door","ids":["F1"],"angle":80}
{"action":"list_materials","id":"F21"}
{"action":"set_material","ids":["F21"],"material":"fabric","color":"#336699"}
```

- `set_light`: `power` from 0 to 100, or `"on":true|false`, for `ids`,
  `where` or `"all":true`. Without `power` it lists the lights. The ray
  tracer shows their light.
- `set_sun`: `date` (`YYYY-MM-DD`) and `time` (`HH:MM`, local time) at the
  latitude, longitude and time zone of the compass (`set_compass`). The ray
  tracer always uses them. With `"follow":true` the 3D view and the OpenGL
  pictures are lit and shadowed from where the sun is too, as with
  **3D view > Sun at the date and time of the camera**; at night the view is
  dimmed. The answer gives the height of the sun and its direction (within
  0.01 degree), sunrise, solar noon and sunset (within a minute), the length
  of shadows and the light the ground receives by clear sky. Without `date`
  or `time` it reports them. `"false_colors":true` replaces the colors of the
  3D view and of its pictures by the light each surface receives from the sun
  and the sky, from dark blue (0 lux) to red (120 000 lux); a number sets
  another maximum and `false` gives the colors back. See
  [How exact the sun is](VIEW_3D_NAVIGATION.md#how-exact-the-sun-is).
- `set_environment`: `sky_color`, `ground_color`, `light_color`,
  `walls_transparency` (0 opaque to 100), `all_levels_visible`,
  `sky_texture` and `ground_texture` (a texture name, or `false`). Without
  field it reports the current values.
- `open_door`: `angle` in degrees; a negative angle opens the other way,
  and 0 or `"open":false` closes. The two leaves of a double window turn in
  opposite directions. The box of the piece grows with what its leaves
  sweep, as when a model is modified in the furniture window, and comes back
  when it is closed. Only models made with hinges open - the doors and
  windows of the default catalog do, sliding ones and imported models
  without hinges don't, and the answer names them.
- `set_material` with `"materials":{"Frame":"#A3A7AB","default":"#8E9398"}` changes several
  materials of the pieces given by `ids` or `where`: each key is a name or a part of a name,
  `default` is every other material, and a value is a color or
  `{"color","texture","shininess"}`. `describe_item` lists the materials of a model with the
  colors and the textures they were given.
- `set_material`: `material` is a name given by `list_materials`, or a part
  of one (`"fabric"` matches `fabric_seat` and `fabric_back`). `color`,
  or `texture` (a texture name), and `shininess` from 0 to 100.
  `"visible":false`, or `"opacity":0`, hides the material: it isn't drawn by
  the 3D view, the photos nor the exports, and `identify` of `get_3d_image`
  doesn't see it; `"visible":true` shows it again with the color it had, or
  as the model draws it. `list_materials` marks it `(hidden)`.
  `"opacity"` from 0.05 to 1 makes a colored material translucent (sheer
  curtains, a glass shade, a plastic bin): give it with a `color`, or alone
  for a material that already has one. It is kept in the alpha of the color
  of the material, so it is saved with the home and shows in the 3D view
  and in photos.
  `"finish"` says what the material does with light: `mirror`, `chrome`,
  `polished_metal`, `brushed_metal`, `satin_metal`, `glass`, `frosted_glass`,
  `gloss_paint`, `ceramic`, `matte` or `fabric`.
  - In a ray-traced picture (`get_3d_image` with `"renderer":"raytrace"`),
    a mirror, chrome and polished metal reflect the home sharply; brushed
    and satin metal reflect it blurred. The other finishes set how much the
    material shines.
  - `"tint":"#C9A24A"` is the color of a metal (brass, copper, bronze) or
    of a tinted glass. A finish given alone keeps the color or the texture
    the material has, and the answer says what it kept; a material with
    neither gets the color of the finish (a mirror, chrome and glass have
    one).
  - `"reflectivity"` and `"roughness"` from 0 to 1 set a finish by hand, or
    adjust the one named.
  - Without `material`, the finish goes to every material of the piece: a
    mirror made of one box takes `{"ids":["F12"],"finish":"mirror"}`.
  - The everyday 3D view has no reflection: it shows a finish as a color
    that shines more or less. The finish is kept with the piece and saved
    with the home.
  - The parts of `create_furniture` take `finish`, `tint`, `reflectivity`
    and `roughness` too; each finish is a material of the model, named
    after it (`chrome_D8DCE0`).
  `"reset":true` gives one material, or all of them without `material`,
  the look of the model again. A color given to the whole piece by
  `set_color` hides its materials, so `set_material` removes it.

## Virtual visit: what the visitor changes

During a virtual visit a key acts on the piece the visitor looks at and puts
it in its next state: **E** (or Enter, or a double click) in the 3D view of the
application, **E** in the game mode and **Enter** in the walk-through of
`start_visit`. `docs/VIEW_3D_NAVIGATION.md` describes it for the user. Two
commands do the same from Claude and choose what the key does.

```json
{"action":"use_piece","ids":["F12"]}
{"action":"use_piece","ids":["F12"],"back":true}
{"action":"use_piece","ids":["F12"],"state":"open"}
{"action":"set_visit_action","ids":["F12"],"cycle":["closed","open"]}
{"action":"set_visit_action","ids":["F12"],"cycle":"none"}
{"action":"set_visit_action","ids":["F12"],"angle":-90}
{"action":"set_visit_action","reach":300}
```

| What the visitor looks at | What the key does | The command that makes the change |
| --- | --- | --- |
| A door or a window whose model has leaves on hinges | closed, open by 90 degrees, closed | `open_door` |
| A sliding, pocket, barn or bifold door of `add_door_or_window` | closed, open, closed | `modify_furniture` with `open` |
| A piece with two states or more | its next state, in the order they were added | `set_state` |
| A switch | its lights on, then off | `set_device_state` |
| A light | on, then off (the power it had comes back) | `set_device_state` |

- `use_piece` does on the pieces given what the key does: `"back":true` goes
  to the previous state, as Shift with the key, and `"state"` goes to one
  state of the cycle. The reply tells the state each piece left and the one
  it is in, and names the pieces the key does nothing on.
- `set_visit_action` chooses what the key does on a piece. `"cycle"` lists
  the states it goes through, in their order: some of the states of a piece
  with states, `closed` and `open`, or `off` and `on`. `"cycle":"none"` makes
  a piece inert (a door that should stay closed), `"cycle":"default"` gives
  back what the key did. `"angle"` is the angle the leaves of a door open by:
  give the opposite angle when they open through the wall the wrong way.
  `"reach"` alone is how far the visitor reaches, 250 cm by default, for the
  whole home.
- Each change of the key is one undo step named after the piece, as "Open
  Front door" or "TV down".
- The target is the nearest such piece under the center of the view, on the
  level that is visited and within reach. A wall hides what is behind it, but
  not what is seen through its doors and its windows.
- `describe_item` tells what the key does on a piece. `get_home` marks with
  `visit:` the pieces it changes (`visit:switch`, `visit:states`,
  `visit:light`, `visit:sliding_door`, `visit:door`, `visit:none`); it
  doesn't read the models of the doors, so a hinged door is marked once it
  was opened or once `set_visit_action` was used on it, and `describe_item`
  tells about the others.

Limits: the model of a door must name its leaves and its hinges, as the doors
of the default catalog do, for the key to open it; a model with rails only
(not made by `add_door_or_window`) is not slid. Only doors turn or slide in a
few pictures; states, switches and lights change at once. Lights that have
no switch are every `HomeLight`, lamps included.

## Camera

| Command | What it does |
| --- | --- |
| `set_camera` | Moves the camera of the user, with the keys of the `camera` of `get_3d_image` (which may be given as `"camera":{...}` too): a place `x`, `y`, `height` above the floor of a level or `z` above elevation 0; a point to look at `look_at_x`, `look_at_y`, which sets the yaw, and `look_at_height`, which sets the pitch; or `yaw` and `pitch` in degrees (positive pitch looks down); `fov` from 20 to 120; `mode` `visitor` or `aerial`. Heights are measured from `level` (a name or an id), by default the level with a room at x, y - the selected level first, then the closest one under it; `"select_level":true` selects that level too. What isn't given keeps its value. Otherwise a `view` (`top`, `south`, `north_east`... of the home or of `ids`, or `inside` a room), or a stored `point_of_view`, which comes back as it was stored. The answer gives the camera after the move (x, y, height, yaw, pitch, field of view, level), and reports a key that isn't one of these |
| `store_point_of_view` | Keeps the camera under a `name` in **3D view > Go to point of view**. With `"camera":{"x","y","height","look_at_x","look_at_y","look_at_height"}` or a `view`, it stores that point of view without moving the camera of the user |

The place of the virtual visitor is also where the VR walk-through and the
game mode start. Camera moves aren't undoable.

## Checks, reports and exports

| Command | What it does |
| --- | --- |
| `check_home` | Reports plan defects with ids: walls that don't meet, duplicates, rooms without door, doors out of walls, doors and windows above the underside of the roof, walls beyond a setback or a property line, furniture under the floor or out of rooms, heavy models |
| `fix_home` | Repairs the defects marked fixable; `"types":["wall_gap"]` limits it (`"fix":"ceiling_gap"` is read too). It checks the home again after its repairs and repairs what they left, up to 4 times |
| `home_report` | Floor areas, wall lengths and surfaces, furniture counts and prices; roofs, slabs and the ground are listed apart |
| `set_unit_prices` | `paint`, `flooring`, `ceiling`, `baseboard`, `currency`: the report then ends with a budget |
| `export_elevation` | Writes a SVG elevation drawing: `side`, `path`, `section`. Roofs, slabs, pieces made of parts and the ground are drawn with their real shape, catalog furniture as boxes |

`check_home` doesn't report roofs, slabs, the ground, pieces put on the ground
with `on_terrain`, pieces created with `"structure":true`, or pieces given a
negative elevation on purpose.

Each issue is an `error`, a `warning` or an `info`, the most serious first.
Options, for the command and for the `check_home` tool:

| Option | Effect |
| --- | --- |
| `"min_severity":"warning"` | Leaves out the less serious issues (`info`, `warning` or `error`) |
| `"ignore":["F516","W3"]` | Leaves out the issues about these items |
| `"ignore_tags":["marker"]` | Leaves out the issues about the furniture with these tags |
| `"remember":true` | Keeps `ignore` and `ignore_tags` in the home for the next checks |
| `"forget":true` | Stops ignoring what was remembered |

The answer says how many issues were left out.

`check_home` also reports what shows in 3D: a roof, its overhang or its
gutters inside a room (`roof_in_room`), walls drawn over each other
(`overlapping_wall`), a door or a window that isn't lined up with its wall
(`door_misaligned`), walls above the roof (`wall_above_roof`), a two-story
room that walls don't close up to its ceiling (`open_two_story_room`), a
ceiling above the roof (`ceiling_above_roof`, `roof_at_ceiling`), a gap
between ceilings that shows the roof (`ceiling_gap`, closed by `fix_home`
with a ceiling as `add_ceiling` adds), a wall that stops a little under
the ceilings beside it or under the ceiling of the room it stands in
(`wall_below_ceiling`, raised by `fix_home`; `modify_wall` with
`"half_wall":true` keeps one that stops there on purpose), a tall
room partly under the floor of a room above (`floor_underside_visible`), a
tree whose crown comes into a room (`plant_in_room`), the free end of a wall
that stops short of the wall it runs to (`wall_end_unjoined`, lengthened by
`fix_home`), an end joined to a wall that isn't there (`stale_join`), a wall
top in the floor of a room above (`wall_top_in_floor`), a hidden floor over
the rooms below (`floor_hidden_over_room`), a piece that hangs through a
ceiling (`furniture_through_ceiling`) or comes through the floor of a deck
(`under_floor_outdoors`), a railing over no floor (`railing_unsupported`), a
door above the floors at its sides (`door_above_floor`), a room that stops
short of a slanted wall (`room_wall_gap`), stairs whose top tread isn't at
the floor they reach (`stairs_top_mismatch`, rescaled by `fix_home`), steps
without headroom under a floor (`stair_headroom`), an opening that cuts nothing (`cutout_empty`),
downspouts that stand off the walls (`downspout_off_wall`, built again by
`fix_home`), a dormer whose floor stops short (`dormer_open_below`), a dormer
whose walls don't meet at a corner (`dormer_seam`, its roof built again by
`fix_home`), a roof open under the valleys of its dormers (`roof_seam`, built
again by `fix_home`), a side of a room that nothing closes down to its floor
(`room_open_side`), rooms drawn one over the other (`rooms_overlap`), walls
that end side by side without meeting (`wall_jog_open`), the gap between two
walls that run side by side, open on a room (`wall_cavity_open`), a finish
that crosses the line of a lower roof (`finish_band_crosses_roof`), a ceiling
under a roof that leaves slits over low walls (`ceiling_wall_slit`, built
again by `fix_home`) and the
finishes of wall sides (`wall_outside_finish_indoors`,
`wall_inside_finish_outdoors`, `wall_side_unpainted`). A porch, a deck or a
yard counts as the outside; `modify_room` with `"outdoor":true` or `false`
tells it for a room that its ceiling and its open sides don't tell, and
`null` lets the check decide again. An attic or a crawl space left as it was
built may have the outside material on the walls that face it: a room that
shows no ceiling and whose name has "attic" or "crawl space" is one, and
`modify_room` with `"unfinished":true` or `false` tells it for another room. `"crossings":true`
lists the items that cross another item, level by level; a fireplace, a
chimney or a piece with the tag `built_in` is set in its wall on purpose and
isn't listed as suspect.

Some places are right as they are:

- A door or a window is in a wall when it stands in a wall of any level that
  rises along it, or between the ends of two such walls: a garage door on the
  level of the garage floor, between jambs drawn on the level below.
- A piece just over a room isn't through its ceiling where another room drawn
  at the same place, as a bay window, has a lower ceiling under the piece.
- The floor that a dormer misses doesn't count the walls that come up through
  that floor from a level below. The message gives the outline of the part
  without floor.

`fix_home` cuts a
roof along the walls of the room it comes into (as `clip_to_rooms` does),
keeps one of two overlapping walls, lines doors up, fits walls to the roof
and raises the walls of a two-story room. See
[Checks of what shows in 3D](MCP_SERVER.md).

## Schedules, symbols and framing

### Schedules

A schedule is a table of the home, answered as text: a line of titles, then a
line per row, values separated by ` | `. Schedules change nothing unless
`tag_marks` or `labels` is given.

| Command | What it does |
| --- | --- |
| `door_schedule` | The doors grouped by name and size: mark, type, name, width, height, sill height, count, levels, ids |
| `window_schedule` | The same table for the windows |
| `room_schedule` | The rooms: id, name, level, area, perimeter, ceiling height, floor finish, net wall surface |
| `symbol_schedule` | The electrical and plumbing symbols counted by type, then by room and level, then by circuit |
| `schedule` | Any of them: `"type":"doors"`, `windows`, `doors_and_windows`, `furniture`, `symbols` or `rooms` |
| `export_schedule` | Writes the table of a schedule in a CSV file: `type`, `path`, `replace` |

Every schedule takes `"level":"<id or name>"` to keep one level.

```json
{"action":"door_schedule"}
{"action":"schedule","type":"doors_and_windows","level":"Ground floor","tag_marks":true,"labels":true}
{"action":"export_schedule","type":"rooms","path":"/home/me/house/rooms.csv","replace":true}
```

```
Door schedule (cm):
Mark | Type | Name | Width | Height | Sill height | Count | Levels | Ids
D1 | door | Door | 80 | 205 | 0 | 1 | Ground floor | F12
D2 | door | Door | 90 | 205 | 0 | 2 | Ground floor | F3 F7
Total: 3 doors of 2 types
```

- **Marks.** Doors get `D1`, `D2`..., windows `W1`, `W2`... The doors that
  have the same name, width and height share a mark. Marks are given in the
  order of the table: by name, then width, then height. They are computed
  again at each call, so adding a new kind of door may shift the marks that
  follow it.
- **Door or window.** A piece whose name contains "window" is a window, one
  whose name contains "door" or "gate" is a door; otherwise a piece that
  starts under 30 cm and is at least 150 cm high is a door.
- **Sill height** is the elevation of the piece above the floor of its level.
  Pieces that share a mark at different heights list them: `90 / 110`.
- `"tag_marks":true` writes the mark in the property `scheduleMark` of each
  door and window. `"labels":true` also writes it in the plan, in a label 25 cm
  in front of each piece; asking again replaces the labels written before.
  Both are undone by Edit > Undo.
- **Room schedule.** The ceiling height is the height under the ceiling of the
  level, or the lowest and the highest headroom (`120 to 310`) under a roof
  built by `add_roof`; it is empty for a room without ceiling. The floor
  finish is the name of the floor texture, else its color `#RRGGBB`, else
  `default`. The net wall surface is explained under
  [the report](#what-changed-in-home_report).
- **Furniture schedule.** Grouped by name and size, with the count, the
  levels, the sum of the prices and the ids. Doors, windows, symbols, roofs,
  slabs and the other parts of the building aren't listed.
- **CSV.** `export_schedule` writes the titles and the rows of the table, in
  UTF-8, values separated by commas, lines ended by CR LF. A value that
  contains a comma, a semicolon, a quote or a new line is written between
  quotes, its quotes doubled. `path` must be absolute, end with `.csv` and be
  in a folder that exists; an existing file is kept unless `"replace":true`.
  The remarks under a table (totals, counts by room and circuit) aren't
  written in the file.

### Electrical and plumbing symbols

```json
{"action":"add_symbol","type":"outlet","wall":"W3","offset":120,"circuit":"Kitchen 1"}
{"action":"add_symbol","type":"switch","wall":"W3","offset":20,"side":"right","height":105,"label":"S1"}
{"action":"add_symbol","type":"ceiling_light","x":250,"y":200}
{"action":"add_symbols","room":"R3","type":"outlet","spacing":360}
{"action":"symbol_schedule"}
{"action":"list_symbols"}
```

A symbol is a small piece of furniture. The plan draws it as on an electrical
or plumbing drawing (electrical in red, plumbing in blue); the 3D view shows
a small plate, box or fixture at its real height.

| Type | Is | Fixed | Default height (cm) |
| --- | --- | --- | --- |
| `outlet`, `double_outlet` | Electrical | on a wall | 30 |
| `switch`, `three_way_switch` | Electrical | on a wall | 110 |
| `wall_light` | Electrical | on a wall | 180 |
| `thermostat` | Electrical | on a wall | 150 |
| `data`, `tv` | Electrical | on a wall | 30 |
| `panel` | Electrical | on a wall | 150 |
| `ceiling_light`, `fan`, `smoke_detector` | Electrical | under the ceiling | the ceiling |
| `sink` | Plumbing (supplies and drain) | on a wall | 50 |
| `hose_bib` | Plumbing | on a wall | 45 |
| `toilet_rough`, `shower_drain`, `floor_drain` | Plumbing | on the floor | 0 |
| `water_heater` | Plumbing | on the floor | 0 |

| Field of `add_symbol` | Meaning |
| --- | --- |
| `type` | One of the types above |
| `wall`, `offset` | The wall and the distance in cm from its start point: the symbol stands against the face of the wall, turned to it. Without `offset`, the point of the wall the closest to `x`,`y`, or its middle if they aren't given |
| `side` | `left` or `right` of the wall, seen from its start to its end. Without it: the side of `x`,`y` if given, else the side where a room is, else the left one |
| `x`, `y`, `angle` | The place of the symbol when no `wall` is given; `level` chooses its level |
| `height` | For a wall symbol the height of its **center** above the floor; for a ceiling symbol the height of its top (by default the height of the wall, of the level or of the home); for a floor symbol the height of its bottom |
| `label` | A text that names the piece and is written beside it in the plan |
| `circuit` | The name of its circuit, counted by `symbol_schedule` |

- A symbol has the tag `electrical` or `plumbing`
  ([Tags and layers](#tags-and-layers)): `{"action":"hide_layer","tag":"electrical"}`
  and Furniture > Layers and tags show or hide them all. Its type is in its
  property `symbolType` and its circuit in `symbolCircuit`.
- `check_home` ignores symbols, `home_report` counts them on a line of their
  own, and the furniture schedule leaves them out.
- A symbol is moved, turned, renamed and deleted like any piece of furniture,
  with its `F#` id. It doesn't follow its wall when the wall moves.
- In the plan a wall symbol is drawn 16 cm wide and 12 cm deep (more for a
  panel or a sink) so that it can be read; its plate in 3D is smaller.
- `add_symbols` puts symbols along the straight walls that follow the sides
  of a room: on each wall side `ceil(length / spacing)` of them, evenly
  spaced (the default 360 cm leaves no point of a wall more than 180 cm from
  an outlet). A symbol that would stand in a door, or in a window that goes
  down to its height, moves 20 cm beside the opening, or is left out if
  there is no room. Wall sides shorter than 60 cm get none. The answer gives
  the count and the ids. It takes `height` and `circuit` like `add_symbol`.
- `list_symbols` gives the types of symbols.

### Building systems: devices, circuits and switches

```json
{"action":"add_device","type":"switch","beside":"F66","gang":2,"plate":"brass","height":122,"circuit":"B-12","status":"as_built","source":"photo 152000"}
{"action":"add_device","type":"gfci_outlet","wall":"W3","offset":38,"from":"end","height":107}
{"action":"modify_device","id":"F12","style":"rocker","plate":"white","offset":150}
{"action":"adopt_device","id":"F1390","type":"switch","gang":2,"plate":"brass","circuit":"B-12"}
{"action":"connect","switches":["F1390"],"lights":["F1401"]}
{"action":"set_device_state","id":"F1390","on":true}
{"action":"add_panel","wall":"W9","offset":60,"label":"Main panel","amps":200,"spaces":40}
{"action":"add_circuit","name":"B-12","panel":"Main panel","breaker":12,"amps":15,"afci":true,"description":"Master bedroom"}
{"action":"system_schedule","type":"panel"}
{"action":"auto_layout_systems","room":"R10","dry_run":true}
{"action":"check_systems"}
{"action":"list_devices"}
{"action":"modify_run","id":"F60","size":"Cat6A","move_point":{"index":2,"x":420}}
{"action":"list_runs","system":"lowvoltage"}
```

| Command | What it does |
| --- | --- |
| `add_device` | Adds an outlet, a switch, a light, a low voltage device, a plumbing connection or a register |
| `modify_device` | Moves a device along its wall or to another one, or changes its look, its type and its circuit |
| `adopt_device` | Makes a piece that is already in the home a device |
| `connect`, `set_device_state` | The lights a switch turns on, and turning it on or off |
| `add_panel`, `add_circuit`, `modify_circuit`, `delete_circuit`, `list_circuits` | Panels and circuits |
| `system_schedule` | The panel schedule, the devices by type, room and circuit, the materials, or the low voltage devices with their cables |
| `auto_layout_systems` | Places the devices of a room by the usual rules |
| `check_systems` | Advice about what was placed |
| `set_plan_preset` | What the plan shows of the systems, and its legend |
| `add_run`, `route_circuit` | Cables, pipes and ducts inside the walls, and the cables of a circuit |
| `reroute` | Routes runs again between their ends, and keeps their ids |
| `migrate_low_voltage` | Moves the devices and the runs of `electrical.low_voltage` to the low voltage systems |
| `modify_run` | Changes a run: its size, its system, its status, its circuit, its ends and its points |
| `split_run`, `join_runs` | Cuts a run in two, and makes one run of two that meet |
| `list_runs` | The runs, by system, circuit, status, room or level |
| `list_devices` | The types of devices |
| `import_directory` | Enters the directory of a panel as it reads |
| `add_bath_accessory` | A towel ring, a towel bar or a robe hook on a wall |

A device is a symbol that knows its wall, its system and its circuit.
`add_symbol` and `add_device` are the same command, and the symbols of older
homes are devices.

**Where they go.**
- With `wall` and `offset`, or `beside` a door, a device stands on the face
  of that wall.
- With `x` and `y` and no wall, a device of a wall joins the wall whose face
  is at 30 cm at most from the point, on the side of the point. It gets its
  `wall`, `offset` and `side`, turns to face the room and follows the wall.
  If no wall is in reach the command fails; `"free":true` leaves the device
  at the point, on no wall.
- A device of a ceiling given by `x` and `y` hangs under the ceiling of its
  room at that point: the height the room got with `ceiling_height`, the
  slope of the roof where the ceiling follows it, or the height of the
  level. The answer tells which one was used.
- A device given by `x` and `y` goes to the selected level if it has a room
  at that point, else to the only level that has one there (or, for a device
  of a wall, the only level with a wall in reach). The answer names the
  level; `level` chooses it.
- A device that isn't on a wall and is more than 30 cm outside the rooms and
  the walls of its level gets a warning, as when the pixels of a picture were
  given for centimeters. `"outside":true` says it is meant.
- `modify_device` with `x` and `y` moves a device the same way: a device of
  a wall joins the wall beside the point and reports its `wall`, `side` and
  `offset`; a device of a ceiling goes under the ceiling at that point. If no
  wall is in reach the command fails and the device stays where it was.
- `add_device` and `modify_device` list the keys they didn't read.
- `modify_device` with `"load":false` gives a device back the usual load of
  its type.
- `"snap":"studs"` puts a device of a wall beside the closest stud, as a box
  nailed to its side: a stud of the layout stored by `set_wall_studs`
  ([Studs of walls](#studs-of-walls)), and the answer tells whether it is as
  built. In a wall without layout, studs are counted every 40.64 cm (16 in)
  from the start of the wall, or every `stud_spacing` cm: where they would
  be, not where they are.
- `height` may be negative, down to -300 cm, for a device on the outer side
  of a wall: a hose bib or a weatherproof outlet over a ground lower than
  the floor. `"height_from":"grade"` measures `height` from the ground at
  that point (the terrain, or 0 without one).

**How they look.** Outlets, switches, data, phone, fiber, TV and volume
control plates are drawn as the real thing: a cover plate with its screws,
receptacles with their slots, a GFCI with its two buttons, a toggle, a rocker
or a dimmer, a jack, a coaxial connector or a knob.

| Key | Values |
| --- | --- |
| `plate` | `white`, `ivory`, `almond`, `gray`, `black`, `brass`, `nickel`, `bronze`, `stainless` (the metal ones have a finish for ray-traced pictures) |
| `gang` | 1 to 4 devices side by side under one plate |
| `style` | For a switch: `toggle`, `rocker` or `dimmer` |

More types than the table above: `gfci_outlet`, `usb_outlet`, `outlet_240`,
`weatherproof_outlet`, `floor_outlet`, `four_way_switch`, `recessed_light`,
`exhaust_fan`, `doorbell`, `supply_stub` (hot and cold with their shutoffs),
`cold_stub`, `drain_stub`, `washer_box`, `shower_valve`, `shower_head`,
`gas_stub`, `main_shutoff`, `cleanout`, `register`, `wall_register`,
`ceiling_register`, `return_grille` and `manifold`. `list_devices` gives them
all with their system and their default height.

**Low voltage devices.** They belong to the trade `lowvoltage`, apart from the
electrical one, and each to one of its systems:

| System | Types |
| --- | --- |
| `lowvoltage.data` | `data` (a jack), `media_panel` (the structured media panel, the head end where the low voltage cables come home, as the electrical panel is for the circuits), `patch_panel`, `network_switch`, `router` (both on a small shelf), `access_point` (under a ceiling) |
| `lowvoltage.phone` | `phone` (a jack), `demarc` (the network interface box of the telephone company) |
| `lowvoltage.coax` | `tv` (a coaxial outlet; `coax` is the same) |
| `lowvoltage.fiber` | `fiber` (a duplex LC outlet), `ont` (the optical network terminal) |
| `lowvoltage.security` | `keypad`, `motion_sensor`, `contact` (on a door or a window), `camera` (on a wall), `ceiling_camera` (a dome), `smoke_detector` |
| `lowvoltage.audio` | `speaker` (in a wall), `ceiling_speaker`, `volume_control` |
| `lowvoltage.control` | `thermostat`, `doorbell` (the button), `chime` |

- Each has its symbol in the plan, drawn in purple: an empty triangle for a
  data outlet and a filled one for a phone jack, as on a drawing, and letters
  for the others (AP, SP, NID, ONT, K, CH...).
- `list_devices` gives their default height: 30 cm for the jacks, 150 cm for a
  thermostat and a media panel, 210 cm for a motion sensor, 240 cm for a camera.
- The homes made before low voltage had its own systems keep their devices
  and their runs in the layer `electrical.low_voltage`: it stays valid for
  `hide_layer`, `list_runs` and the presets, and `add_run` still takes it.
  New devices and new runs go to the systems above. Nothing is moved when a
  home is opened; three commands move them:
  - `{"action":"modify_device","ids":["F1496"],"system":"lowvoltage.control"}`
    puts a device on a system of its trade (`"control"` is enough): its
    layer, its tags and the schedules follow, and Undo takes it back. A
    system of another trade is refused with the list of the ones it takes;
  - `modify_device` with the `type` of the device given again - the same
    one too, as `"type":"thermostat"` on a thermostat - moves a device of
    `electrical.low_voltage` to the system of its type, and says so;
  - `{"action":"migrate_low_voltage"}` moves them all in one step of Undo:
    each device to the system of its type, each run to the system of its
    size (Cat5e, Cat6 and Cat6A to `lowvoltage.data`, Cat3 to
    `lowvoltage.phone`, RG6 and RG11 to `lowvoltage.coax`, fiber to
    `lowvoltage.fiber`, 18/5 and 18/2 to `lowvoltage.control`, 22/4, 22/2
    and camera cables to `lowvoltage.security`, 16/2, 14/2 and 16/4 to
    `lowvoltage.audio`). A run whose size tells no system is left and
    listed, for `modify_run` with `system`. `"dry_run":true` lists what
    would move and changes nothing.
- `smoke_detector`, `thermostat`, `doorbell`, `data` and `tv` still take a
  `circuit`, and count on it as before.
- A `smoke_detector` on a circuit of a panel, or at the end of a power
  cable, is a hard-wired 120 V alarm. `system_schedule` with
  `"type":"low_voltage"` lists it as `120 V, interconnect` with its circuit,
  it is counted with the devices and the load of that circuit in the panel
  schedule, and the plan shows it with the `electrical` preset too. Power
  cables (NM) are never listed as low voltage runs.

**Heating and cooling equipment.**

| Type | What it is |
| --- | --- |
| `ceiling_return` | A return grille of 20 x 14 in under a ceiling. `"type":"return_grille","mount":"ceiling"` is the same |
| `air_handler` | A cabinet on its side, 125 x 56 x 56 cm; `height` puts it on a platform in an attic |
| `furnace` | An upright cabinet with its flue |
| `condenser` | The outdoor unit, on the ground |
| `attic_ladder` | The hatch of a pull-down stair in a ceiling |
| `junction_box` | A box with its cover, under a ceiling or at the `height` given |

They take `circuit` as the other devices, so a 2-pole circuit has something
to feed. `add_run` with the id of an air handler or a furnace starts from its
supply collar, or from its return with `"system":"hvac.return"`.

**Where they go.**
- `wall` with `offset` (from the start of the wall, or from its end with
  `"from":"end"`), or `beside` with the id of a door: the device goes to the
  latch side of the door, `distance` cm from its casing (15 by default). The
  latch side is read from the hinge of the door; a door without one gets the
  side with the most wall.
- A device follows its wall. When the wall moves, gets longer or is split,
  the device stays on its face. Moved by hand along a wall, or to another
  wall, it takes that place as its own. If its wall is deleted it stays where
  it was and the answer says so.
- `add_symbols` with a switch type puts one at the latch side of each door of
  the room, not in the middle of each wall. `spacing` gives the old behavior.

**Layers.** A device has two tags: its trade (`electrical`, `lowvoltage`,
`plumbing`, `hvac`) and its system (`electrical.power`, `electrical.lighting`,
`electrical.panels`, `lowvoltage.data`, `lowvoltage.phone`, `lowvoltage.coax`,
`lowvoltage.fiber`, `lowvoltage.security`, `lowvoltage.audio`,
`lowvoltage.control`, `plumbing.supply`,
`plumbing.dwv`, `plumbing.gas`, `hvac.supply`, `hvac.return`). `hide_layer`,
`show_layer` and `select_layer` take either one. In the plan, the symbols are
drawn over the furniture, with the letters of a drawing: S, S3, S4, SD, GFI,
USB, WP, 240.

A layer of the building systems may also be left out of one view only, the
pieces staying visible:

```json
{"action":"hide_layer","system":"electrical.lighting","in":"3d"}
{"action":"show_layer","system":"plumbing","in":"plan_only"}
{"action":"select_layer","system":"hvac.supply"}
```

- `system` is a trade or one of its layers, for its devices and its runs.
- `in` is `plan`, `3d` or `both` (the default). With `show_layer`,
  `plan_only` and `3d_only` show the layer in one view and hide it in the
  other one: the runs in the plan while the 3D view shows the devices only.
- The plan, its pictures and its prints leave out the layers hidden in the
  plan; the 3D view and its pictures leave out the ones hidden in 3D.
- `list_layers` tells where each layer shows. The choice is saved with the
  home, and undone as any command.
- `{"action":"set_plan_preset","lock":true,"system":"electrical"}` locks the
  devices and the runs of one trade or layer: the pointer doesn't move them
  while furniture is arranged. Without `system`, it locks them all.
- `layer_preset` keeps what the two views show under a name, with the home:
  `{"action":"layer_preset","save":"Rough-in"}`, then `"apply":"Rough-in"`
  and `"delete":"Rough-in"`. Without a key it lists the presets. A preset
  keeps the layers left out of the plan and of the 3D view and the preset of
  the plan.
- `set_layer_style`, as `{"action":"set_layer_style","system":"plumbing.dwv","color":"#8E44AD","line":"dashed"}`,
  gives the runs of a layer, or of a trade, a color and a line type (`solid`,
  `dashed`, `dotted`, `dash_dot`) in the plan and in the elevations of walls.
  A layer without its own takes the ones of its trade, and `false` gives the
  usual one again. The symbols of the devices keep the color of their trade,
  and hot supply lines stay red.

**What is kept about a device.** `circuit`, `status` (`as_built`, `proposed`
or `assumed`), `source` (a photo, a measure, a report), `load` in VA, `gfci`
and `notes`. `adopt_device` gives all this to a piece that is already in the
home, which keeps its model and its place.

**Switches and lights.**
- `connect` tells which lights switches turn on. Two switches for the same
  lights are a three-way pair.
- `set_device_state` turns a switch on or off (`"on":"toggle"` toggles it):
  its lever moves, and its lights get their power back or none. Ceiling,
  recessed and wall lights added as devices are real lights, lit in photos.
- A switch may control a piece of furniture that is no light with a power,
  as a chandelier model of the catalog. The link and the state of the switch
  are kept, nothing changes in the pictures, and the answer of
  `set_device_state` names the pieces on which nothing shows.

**Circuits and panels.**
- `add_panel` adds a panel; `add_circuit` a circuit with its `panel`, its
  `breaker` (two numbers for two poles, as `[1,3]` or `"1/3"`), `amps`,
  `poles`, `afci`, `gfci` and a `description`. Several circuits may name the
  same space. `modify_circuit` changes one by its name (`rename` for a new
  name), `delete_circuit` removes it, `list_circuits` lists them.
  `modify_circuit` with `"keepout":["Family Room"]` or `"strategy"` gives a
  circuit what `route_circuit` routes it with, without routing it; `false`
  removes it.
- `system_schedule` with `"type":"panel"` is the panel schedule: breaker,
  circuit, amperes, poles, protection, rooms, count of devices, load in VA and
  the part of the breaker it uses. A circuit over 80 % is told.
  `export_schedule` with the same type writes it as CSV.
- `system_schedule` with `"type":"directory"` prints a panel as its door
  does: odd spaces at the left, even ones at the right, free spaces as `-`,
  and a 2-pole breaker on its two spaces. Circuits that share a space are
  joined with `&`.
- `import_directory` enters a directory as it reads, a line for each
  breaker:
  `{"action":"import_directory","panel":"Main panel","entries":[{"breaker":25,"label":"up bath & hall & foyer","amps":15},{"breaker":"2/4","label":"Heat upstairs","amps":40}]}`.
  - A line changes the circuit that is in its space: its label becomes the
    description, and its amps stay unless the line gives some. If the space
    is free, it adds a circuit named by the space. A `name` in the line
    chooses the circuit, or adds a second one in the same space.
  - The label is matched to the rooms by their names, with the usual short
    words (bath, br, kit). A word that tells the floor at the start of a
    label (`up`, `upstairs`, `down`, ...) holds for every part that follows:
    in `up bath & hall & foyer`, the bath, the hall and the foyer are all
    looked for upstairs first. Each part takes the rooms of that floor whose
    name tells it too ("Upstairs Hallway"), else the other rooms of that
    floor. A room of another floor isn't taken because its name has the
    word ("Hallway Front (under upstairs hallway)" on the ground floor).
    Only a part that finds nothing on that floor is looked for on the other
    ones, as a foyer that is downstairs. A foyer is an entry, a hall a
    hallway, and `bedroom 2` may be a room named "Room 2".
  - When a word names several rooms, the answer says so.
    `"rooms":["R18"]` in a line gives its rooms directly.
  - `"assign":true` puts the electrical devices of those rooms that have no
    circuit on it; `"dry_run":true` lists each line as `added` or `changed`
    and changes nothing. A line gives the ids of those devices, as
    `(1 electrical device without circuit: F52)`.
- The load of a device is the one given with `load`, else 180 VA for each
  receptacle and the usual power of the others. It is an estimate, not a load
  calculation.
- A circuit is reported as overloaded (`circuit_overloaded`) when its known
  loads are over 80 % of its breaker: the ones given with `load`, its lights
  and its fixed devices. The report tells what the figure is made of.
- Receptacles carry whatever is plugged in them. A circuit that is over 80 %
  only when each one counts for its nominal 180 VA gets an info,
  `circuit_load_nominal`, not a warning.

**Layout of a room by the usual rules.** `auto_layout_systems` places:
- outlets so that no point of a wall space 61 cm wide or more is farther than
  183 cm from one (the 6 ft / 12 ft rule), none in a door. The distance is
  measured along the walls and goes on around a corner: a short wall beside
  the outlet of the next wall gets none, and the answer says so.
  `check_systems` measures `outlet_spacing` the same way. An outlet where a
  counter or a vanity stands goes over it, 107 cm high or 15 cm over its top;
- in a bathroom, one outlet by each basin and none along the walls;
- in a bathroom, a kitchen, a laundry or a garage, one GFCI outlet; the
  other outlets of the room are plain ones marked `"gfci":"load"`, protected
  from the load side of that GFCI;
- a 240 V outlet behind an electric dryer or a range, to put on a 2-pole
  circuit of its own;
- a switch at the latch side of each door, three-way when the room has two
  doors or more. A room that has switches gets none: the doors without one
  are listed;
- a ceiling light in the middle of the room, or a grid of recessed lights in
  a kitchen or a living room, connected to the switches. A room where a
  chandelier, a pendant or any light already hangs gets none, and its new
  switches are connected to that fixture;
- a smoke detector in a bedroom and a hall, an exhaust fan in a bathroom;
- supplies and drains behind the sinks, toilets, tubs and washers of the
  room. A fixture is found by its name, its size and where it stands, so a
  toilet paper holder or a towel bar isn't one; the pieces left out this way
  are listed.

It keeps what the room already has, marks what it adds as `proposed`, and
lists the devices that end up behind furniture. `"dry_run":true` lists what
would be placed, each with its reason, and what was left out and why, and
adds nothing.

**Checks.** `check_systems` gives advice, not a check of a code: a device in
a door or a window (`device_in_opening`), one behind furniture
(`device_covered`), one that comes out of its wall or of its ceiling
(`device_above_wall`, `device_above_ceiling`, [below](#devices-under-a-roof)),
a switch far from any door, a room without switch, lights
no switch controls, a wall space too far from an outlet (`outlet_spacing`),
an outlet without GFCI in a wet room (`gfci_missing`), a bedroom without
smoke detector, a device on a circuit that isn't defined, a circuit whose
known loads are over 80 % of its breaker, and the runs that cross a door or a
window (`run_through_opening`), show in a room out of the walls and under the
ceiling (`run_in_room`), follow no wall (`run_diagonal`), hang under the
ceiling of the level below (`run_below_ceiling`), come out of a roof
(`run_through_roof`), go back over the part before (`run_doubles_back`), or
no longer end at their device because it moved (`run_detached`, a run edited
by hand too). `run_through_roof` is a warning that names the run, the roof,
by how much and between which points, as `F1962 "Cable 14/2 NM" is 9 cm above
the top of the roof F440 "Back roof" from point 2 to point 4`, or `lies
inside the roof F440 "Back roof", up to 10 cm above its underside, from point
2 to point 4` for a run in the upper half of the thickness of the roof: a
cable just above the underside, between the rafters, is where it may be and
isn't reported. A part inside a wall that rises higher than it, or under the
floor of an upper level, isn't reported either, nor the upright part of a
vent or of a duct that goes out through the roof. A wall that sticks out of
the roof over it, because it was never fitted to that roof (`wall_above_roof`
of `check_home`), doesn't hide a run: the roof is the limit in it too. Where
roofs overlap, the highest one counts. A run in the thickness of a roof isn't
a run that shows in the room under it (`run_in_room`). `reroute` with the id of the run lays it again under the
roof; `modify_run` tells it at once when its new points come out. A drain with a part that
rises toward its outlet is a warning (`drain_uphill`), with the numbers of
the points and by how much, as `F2011 rises 0.2 cm from point 5 to point 6`:
the outlet is its last point, as `add_run` lays a drain falling to its second
end, or its first point when that one is the lower end; a part more upright
than flat is a stack or a vent. A device whose box overlaps a stud that isn't
cut for it is told with the stud and by how much (`device_on_stud`): a
warning for a stud that was measured, an information for an assumed one. A
box that stands beside its stud isn't told. For low voltage: a cable that runs
beside a power cable inside the same wall for more than 2 m is an information
(`lowvoltage_beside_power`), as it picks up its noise, and a data cable longer
than 90 m is a warning (`data_run_too_long`).

`"severity":"warning"` lists the warnings only; the first line still counts
the warnings and the information lines. A key that `check_systems` doesn't
know is reported, as the other commands do.

```json
{"action":"check_systems","severity":"warning"}
{"action":"check_systems","rooms":["R10"]}
```

`run_diagonal` isn't reported where a run crosses freely: ducts and cables
over the ceiling of the top level, and drains under the floor of the lowest
one.

**The plan.**
- Switch legs are dashed curves from a switch to the lights it controls, and
  the circuit of a device is written beside it. They are drawn with the
  devices, on the screen, in `get_plan_image` and in prints.
- `set_plan_preset` chooses what the plan shows: `architectural` (no device;
  they stay in the 3D view), `electrical`, `lowvoltage`, `plumbing` or `hvac`
  (the devices and the runs of that trade over furniture faded to 20 %),
  `everything`, or `none` for the plan as usual. `"legend":true` draws the
  legend at the right of the plan: the symbol of the devices shown, what they
  are and their count, then the line of each system that has runs. Both are
  kept with the home and can be undone.
- In the plan of a trade (`electrical`, `lowvoltage`, `plumbing` or `hvac`)
  the walls are drawn gray, under the devices and the runs.
- A symbol keeps a size that is read: one drawn smaller than 14 pixels on the
  screen, or 5 mm on paper, is drawn at that size, up to three times its
  real size, growing from the face of its wall. The devices themselves don't
  change.
- `"studs":true` draws the studs of the walls in the plan, and the framing
  in the 3D view while its walls are seen through
  ([Studs of walls](#studs-of-walls)).
- `get_plan_image` takes `"preset"`, `"systems_legend":true` and `"studs"` for one
  picture, whatever the home is set to. With a `target` or an `area`, the
  legend is drawn at the right of that part and the picture gets wider.

**In the window.** Plan > Building systems has:
- *Device palette*: the types by system with a picture of their 3D model, their plan symbol and a search
  box; the cover plate, the style of a switch, the gangs, the height, the
  circuit and the status of what is placed. *Place in the plan* puts a device
  at each click on the wall under the pointer. While the pointer moves, the
  plan shows the device and its distances to the two ends of the wall, and
  the palette tells the distance to the closest door; a switch near a door
  jumps to its latch side. Each device placed is one step of Undo.
- *Draw a run*: the tab *Runs* of the palette. Choose the system, its size
  among the usual ones (or type an other one), where it runs - over the
  ceiling, in the floor or at a height - its circuit and its status, then
  *Draw in the plan* and click its points.
  - A click on a device attaches the run to it: it goes up or down in the wall
    behind the device to the height it runs at. A run that reaches a device
    ends there.
  - A click near a wall goes to the middle of the wall, so that a cable
    follows it.
  - Each point is brought at a right angle from the one before; Shift frees
    the angle.
  - The length of the segment and of the whole run is written beside the
    pointer and in the palette. A double-click or Enter ends the run,
    Backspace removes its last point, Escape gives it up, and Escape again
    puts the tool away.
  - The run is created by `add_run` with its `points`, as one step of Undo.
- A run is selected by a click on its line in the plan, not in the box around
  it. Selected alone, it shows a square handle at each of its points:
  - dragging a handle moves the point, in line with its neighbors when it
    comes close (Shift frees it), into the wall under the pointer, and an end
    on a device is attached to it;
  - dragging a segment pulls a new point out of it;
  - Delete removes the point whose handle was clicked last;
  - a double-click on its line, or *Run properties* in the menu of the plan,
    shows its system, its size, its status, its circuit, the devices of its
    ends, its length and the table of its points, all of which can be changed;
  - *Split the run here* in the menu of the plan cuts it at the pointer.
  Each of these runs `modify_run` or `split_run`, as one step of Undo.
- In the 3D view, a click on a run selects it. A cable is picked 8 pixels
  around it, and through the walls while they are seen through (*X-ray walls
  in the 3D view*).
- *Rough-in of the selected rooms*: shows what `auto_layout_systems` would
  place, then places it if you accept.
- *Device properties*, and a double click on a device in the plan: its name,
  its wall, its side, its distance from an end of the wall and its height,
  its cover plate, its circuit, its load, its status, its source and its
  notes; the lights of a switch and whether it is on; the main breaker and
  the spaces of a panel. With several devices selected, what they share. It
  runs `modify_device` and `set_device_state` as one step of Undo.
- *Circuits and panels*, and a double click on a panel: the directory of a
  panel as the card of its door, odd spaces at the left and even ones at the
  right, with the free ones. Each breaker shows its circuit, its description,
  its amperes, its poles, its protection, the count of its devices and its
  load in VA and in percent of the breaker, marked over 80 %.
  - Typing in a free space adds a circuit (`add_circuit`); the cells of a
    circuit change it (`modify_circuit`), *Delete* removes it
    (`delete_circuit`).
  - Selecting a circuit selects its devices and its cables and highlights it
    in the plan. *Assign selected devices* then puts on it the devices
    selected in the plan, and *Route this circuit* runs `route_circuit`.
  - *Import a directory* takes lines as `1  Kitchen counter 20A` or the
    `entries` of `import_directory`, shows its dry run, then applies it.
  - *Print / copy* is the text of `system_schedule` with `"type":"directory"`,
    its two halves in line.
  - *Add a panel* asks its amperes and its spaces, then one click on a wall.
- *Highlight the circuit of the selected device*: the plan keeps the colors of
  the devices and of the cables of the circuit over a halo and dims the other
  systems, until Escape. It is a state of the plan, not saved with the home.
- *Connect the selected switches and lights*, *Plan preset*, *Legend of the
  devices in the plan*, *Check the systems*, *Panel schedule*, *Materials of
  the systems* and *Low voltage schedule*.
- During a virtual visit in the 3D view, a click on a switch turns the lights
  it controls on or off.

**Runs: cables, pipes and ducts.**

```json
{"action":"add_run","from":"F12","to":"F40"}
{"action":"add_run","from":"F31","to":[120,640]}
{"action":"add_run","from":"F32","via":"vent"}
{"action":"add_run","system":"hvac","size":"8 in duct","points":[[100,100,270],[400,100,270],[400,300,270]]}
{"action":"route_circuit","circuit":"B-12"}
{"action":"system_schedule","type":"materials"}
```

- `add_run` (or `route_run`) puts a cable, a pipe or a duct inside the
  walls, the floor or the ceiling, from a device `from` to a device or a
  point `to`:
  - It goes up or down in the wall behind the device. Where a door or a
    window is over or under the device, it first moves along the wall to the
    side of the opening.
  - It then follows the walls by the shortest way and turns where they turn,
    over the ceiling (`"via":"ceiling"`, electrical and HVAC by default) or
    under the floor (`"via":"floor"`, plumbing by default).
  - Over the ceiling, it travels 10 cm above the height of the level. Where
    every room beside its way has a ceiling of its own that is lower
    (`ceiling_height`, a ceiling that follows the roof or has slopes), it
    travels 5 cm above the highest of these ceilings instead: 248.8 cm over
    rooms whose ceiling is at 243.8 cm in a level of 274.3 cm. `"height"`
    gives the height.
  - It stays under the roof. Where a roof built by `add_roof` or `auto_roof`
    comes lower than its way, as near the eaves of a hip roof or over a knee
    wall, the run follows the slope 3 cm under the underside of the roof;
    over a room whose ceiling follows the roof, out of the walls, it lies
    2 cm above the underside, between the rafters, where it shows neither in
    the room nor on the roof. It does the same over a flat ceiling that
    leaves no place under the roof, as near the eaves of a room that keeps
    the ceiling of its level; where there is place, it lies just over that
    ceiling. The answer names the roof. A roof that is
    hidden counts too, and so does the roof over a wall that was never
    fitted to it. Its two ends stay
    where they are. `route_circuit`, `reroute` and the runs routed again when
    a device moves do the same.
  - Lowered under a roof, the shortest way may cross a door or a window, as
    the window of a gable under the slope, or show in a room. The run then
    takes another way: along other walls than the ones where it would show
    (the answer names them), or, if none hides it, under the floor as
    `"via":"floor"` lays it, unless the command gives `via` or `height`.
    When no way hides it, it stays under the slope and the answer says why
    (`run_no_hidden_way`), with the `run_through_opening` or the
    `run_in_room` it gets. `route_circuit` tries the other walls too and
    counts the cables that took them.
  - An end out of the walls, as a light in the middle of a ceiling, is joined
    straight from the closest wall. Two lights of a ceiling less than 5 m
    apart are joined across the ceiling, along the walls' direction.
  - `"keepout":["Garage",[x1,y1,x2,y2]]` lists the rooms (id or name) and the
    boxes the run stays out of. A wall between such a room and another room
    can still be followed. Pipes avoid the walls of a garage by themselves.
  - `"strategy":"direct"` goes straight across along x then y, as 7.47 did.
    It is also what a run falls back to when the walls don't join its ends;
    the answer says so.
  - The answer lists what is wrong with the way it took, if anything: the
    same `run_through_opening`, `run_in_room`, `run_through_roof` and
    `run_diagonal` that `check_systems` reports.
- A drain falls by `slope` (0.0208 by default, 1/4 in per foot) and ends
  under its second end. `"via":"vent"` goes straight up through the roof.
- Hot and cold. `"temp":"hot"`, `"cold"` or `"pair"` chooses the line of a
  supply. Without it, a run that starts or ends at a `water_heater` is hot; at
  a `supply_stub`, a `shower_valve`, a `washer_box` or a `sink` it is a pair,
  hot and cold side by side; any other is cold. `"size":"3/4 PEX hot"` is a
  hot line of 3/4 PEX. The answer tells what was chosen.
- Under an upper floor, a run with `"via":"floor"` stays inside the floor:
  between the top of the floor and the ceiling of the room below, the
  thickness of the floor of the level at least. On the lowest level it goes
  15 cm under the floor, as in a crawlspace.
  - A drain whose fall doesn't fit in that depth is laid flatter to stay in
    the floor, and the answer says how much fall it needs (`drain_fall`):
    deepen the floor, shorten the drain or add a soffit.
- Between two levels, a run goes up or down in a riser: a wall of the lower
  level under a wall of the upper one, the place that makes the run the
  shortest. It follows the walls of each level to and from it, and the answer
  names the two walls and the point.
  - `"riser":[x,y]` or `"riser":"W12"` chooses the place.
  - An end given by a point is on the level of the other end; `from_level`
    and `to_level` name another one.
  - Without a wall that stands on both levels the run goes straight across
    and the answer says so (`run_no_riser`).
- A duct over the ceiling of the top level goes straight from its start to
  over its end, sagging a little, as flex is laid in an attic.
  `"strategy":"walls"` makes it follow the walls. A `size` with `flex` draws
  the silver jacket of insulated flex.
- An end given by a point more than 30 cm outside the rooms and the walls of
  its level gets a warning (`run_outside`); `"outside":true` says the run
  goes out.
- `points` with `[x, y, height]` draws a run that was seen; it is `as_built`,
  and the routed ones are `assumed`.
- Colors follow the trades: 14 AWG cable white, 12 AWG yellow (chosen from
  the amperes of the circuit), hot red, cold blue, PVC white, ABS black, gas
  yellow, ducts galvanized. `size` names it: `12/2 NM`, `3/4 in PEX`,
  `3 in PVC`, `8 in duct`.
- `route_circuit` joins the devices of a circuit by assumed cables, from its
  panel to the closest device and on to the next closest, each one routed as
  `add_run` does, with the same `keepout` and `strategy`. A cable to a device
  of the level above goes up in a wall. Run again, it replaces the cables it
  made. Its `keepout` and its `strategy` are kept with the circuit and used
  the next time it is routed. A cable joined straight to a light stays over
  the ceilings it passes, the one of a vaulted room of the level below too.
  A cable never crosses the open air of a room with a higher ceiling, as a
  vaulted room: it goes up in a wall that stands on the two levels and along
  the walls of the upper one, or over the ceiling.
- The plan draws the runs as lines: power cables solid and red, cold blue and
  hot red, drains thick and green, gas in yellow dashes, ducts as a double
  line, and each low voltage system with its own color and dashes (see below).
  A plan preset shows the ones of its trade, and the legend lists the line of
  each system that has runs.
  Runs routed in the same wall are stored on the same line: the plan and
  `get_plan_image` draw them side by side, 4 pixels apart as the wires of a
  wiring diagram, in the order of their systems and in the same order around
  the corners. Their points don't change; an end stays on its device, and a
  click picks the line that is drawn.
- In 3D, `get_3d_image` with `"xray_walls":true` draws an X-ray for one
  picture: the walls three quarters transparent, no floor, ceiling or roof,
  and the runs 3.5 cm thick in the color of their trade (`run_width` changes
  it), so that a cable shows from across the house. The answer has a line
  that starts with `X-ray (xray_walls)`.
  - If that line is missing, your MCP client didn't send the option: it
    still holds the list of tools of an older version. Restart the client, or
    run `{"action":"set_plan_preset","xray_walls":true}`: every picture is
    then an X-ray until `"xray_walls":false`.
  - Plan > Building systems > X-ray walls in the 3D view does it in the
    window.
  - `"highlight_circuit":"B-12"` draws the runs of that circuit thick in
    magenta and the other ones in gray.
  - `"studs":true` adds the framing of the straight walls: a bottom plate, a
    double top plate, the studs of the layout stored by `set_wall_studs`
    ([Studs of walls](#studs-of-walls)), and king studs, a header and a sill
    at each door and window. Under the top of a wall that slopes, as a gable
    fitted to its roof, the top plate follows the slope and the studs stop
    under it; the framing of each wall is drawn on the level of the wall. A wall without layout gets studs every 40.64 cm
    (16 in; `stud_spacing` changes it) from its start: where studs would be
    by the usual rules, not where they are.
- `system_schedule` with `"type":"materials"` lists the devices by type and
  plate and the runs by system and size, with their lengths.

**Low voltage runs.** `"system"` takes one of the low voltage systems, or its
short name (`data`, `phone`, `coax`, `fiber`, `security`, `audio`, `control`):

| System | Sizes, the default one first | In the plan |
| --- | --- | --- |
| `lowvoltage.data` | `Cat6`, `Cat6A`, `Cat5e` | purple, dash and dot |
| `lowvoltage.phone` | `Cat3 2-pair`, `Cat3 4-pair` | brown, dashes |
| `lowvoltage.coax` | `RG6`, `RG6 quad`, `RG11` | slate, long dashes |
| `lowvoltage.fiber` | `single-mode`, `multimode OM3`, `multimode OM4`, `duplex LC` | orange, dots |
| `lowvoltage.security` | `alarm 22/4`, `alarm 22/2`, `camera Cat6` | crimson, dash and two dots |
| `lowvoltage.audio` | `speaker 16/2`, `speaker 14/2`, `speaker 16/4` | teal, short dashes |
| `lowvoltage.control` | `thermostat 18/5`, `doorbell 18/2` | olive, dash and dot |

- A run that starts at a low voltage device takes the system of the device,
  and an other `size` is any text.
- They are routed as the power cables are: up in the wall, along the walls
  over the ceiling, and down to their end.
- Without `to`, a low voltage cable goes home to the closest `media_panel`,
  the one of its level first. A home without media panel needs `to`.
- `set_layer_style` gives a layer an other color or line type.
- `system_schedule` with `"type":"low_voltage"` lists the low voltage devices
  by room, each with the cable that ends at it, its size, its length and
  where it goes, then the count and the length of the cables that come home
  to each media panel. `export_schedule` writes it as CSV.

**Changing a run.**

```json
{"action":"list_runs","system":"lowvoltage","where":"R10"}
{"action":"describe_item","id":"F60"}
{"action":"modify_run","id":"F60","size":"Cat6A","status":"as_built","circuit":"B-12"}
{"action":"modify_run","id":"F60","move_point":{"index":2,"x":420,"y":-5}}
{"action":"modify_run","id":"F60","insert_point":{"after":2,"x":300,"y":120},"remove_point":4}
{"action":"modify_run","id":"F60","to":"F40"}
{"action":"modify_run","ids":["F60","F61"],"height":270}
{"action":"split_run","id":"F60","at":250}
{"action":"join_runs","ids":["F60","F72"]}
```

- `list_runs` gives each run with its id, its system, its size, its length,
  its two ends (a device or a point), its status, its circuit and the count of
  its points. Its filters are `system` (a trade or one of its systems),
  `circuit`, `status` and `where`: a room the run goes through, its walls
  included, or a level.
- `describe_item` on a run lists its points, numbered from 1, with their x,
  their y and their height above the floor of their level.
- `modify_run` changes a run and keeps its id:
  - `size`, `system` (the run gets the usual size of its new system unless
    `size` is given too), `status`, `circuit` (`false` removes it), and
    `"temp":"hot"` or `"cold"` for a supply line;
  - `from` and `to` attach an end to a device: the end goes to the device.
    `false` detaches it;
  - `move_point` moves the point `index` to the `x`, the `y` and the `height`
    given, the others kept; `insert_point` adds a point after the point
    `after`, at the height of that point unless `height` is given;
    `remove_point` removes a point, or several with a list; `height` puts
    every point at one height; `points` replaces them all. `move_point` and
    `insert_point` may be lists. In one command, every `index`, every
    `after` and every number of `remove_point` is the number the point has
    **before the command**, as `describe_item` lists them - whatever the
    command adds or removes before it, and with the three keys in one
    command too. The points are numbered again once the command is done,
    and the answer gives the new number of each point it added;
  - `"keep_route":false` lets a run whose points were edited follow its
    devices again: it keeps its points and its status until one of its
    devices moves, then it is routed again if it is `assumed`.
    `"keep_route":true` keeps any run where it is;
  - with `ids`, `size`, `system`, `status`, `circuit` and `height` change
    several runs at once.
- A run whose points were edited becomes `as_built`, unless `status` tells
  otherwise, and the answer says so. Whatever its status, it is no longer
  routed again when its device moves, until `"keep_route":false` or
  `reroute`.
- The answer of `modify_run` tells at once a part that goes back over the
  one before it (`run_doubles_back`), a part that comes out of a roof
  (`run_through_roof`) and, for a drain, a part that rises
  toward its outlet (`drain_uphill`), as `check_systems` does.
- Its model, its length, its name, its description and its tags follow.
- `split_run` cuts a run `at` cm from its start, measured along its way, or
  at one of its points with `"point":3`. The first part keeps the id and the
  start; the second one is a new run with the end. Both keep the system, the
  size, the circuit and the status, and stay where they are when a device
  moves.
- `join_runs` makes one run of two runs of the same system and size whose
  ends meet within `tolerance` cm (5 by default), whatever the end of each
  one. The first one keeps its id and gets the points of both; the second one
  is removed.
  - The two parts of an assumed run that followed its devices, joined again
    with the points and the ends they had at the split, make the run that
    was split: it is routed again when one of its devices moves, and the
    answer says so. This holds for a run split several times, once all its
    parts are joined. `modify_run` on a part ends it.
  - Any other joined run stays where it is when a device moves, and the
    answer says so: `"keep_route":false` on `modify_run` lets it follow them.
- Each of them is undone in one step, named "AI assistant edit" in Edit >
  Undo and in the answers of `undo` and `get_history`, as the other commands.
- When `modify_device` moves a device, the assumed runs that end at it are
  routed again with the options they were routed with, and the circuits of a
  panel with their `keepout`. `"reroute":false` leaves them; `check_systems`
  then reports them as `run_detached`. Runs given by their `points` are as
  built and are never moved.
  - The answer gives the ids of the runs that end at the device and stay
    where they are, as `3 runs edited by hand stay where they are: F1948,
    F1966, F2010`, and the same for the runs as built. `reroute` routes them
    again to the device.
  - A cable that goes up to a device of the level above rises beside the
    doors and the windows of that level, as it does on its own level.
  - A circuit whose new cables would get more warnings than the ones it has
    keeps the ones it has. Every warning `check_systems` gives for a run
    counts, on the level of the run and on the one it goes up to:
    `run_through_opening`, `run_in_room`, `run_below_ceiling`,
    `run_through_roof` and `run_detached`. They are counted by the code of `check_systems`.
    `run_diagonal` is an information, and only settles a tie. The ends that
    the move itself took away from the device don't count against the
    cables it has. The answer names the circuit and the problem, as `the
    circuit "Bonus bath" keeps the runs it had ...: its new way
    [run_through_opening] crosses the opening of F217 "Door"`. Give it a
    `keepout` with `modify_circuit`, then run `route_circuit`.
  - The answer names the new runs by their id, as `check_systems` does.
- `reroute` routes runs again between the ends they have - their devices
  where they are now, or their end points - with the rules of `add_run` as
  they are now. `{"action":"reroute","ids":["F1948"]}` takes runs by their
  id, `{"action":"reroute","circuit":"Bonus bath"}` every run of a circuit,
  one by one. Each run keeps its id, its name, its tags, its system, its
  size, its circuit and its status, and the options it was routed with
  unless `strategy`, `keepout` or `via` give others. A run edited by hand or
  as built is routed too, as it is asked for, and an edited one follows its
  devices again. The answer gives the length and the count of points before
  and after, and what `check_systems` tells about each run. It is undone in
  one step.
- When a wall moves, its devices follow it, and their assumed runs are
  routed again at the next command.
- `check_home` tests a run against the ceilings of the level below segment
  by segment, not by its box.

**Bath accessories.**

```json
{"action":"add_bath_accessory","type":"towel_ring","x":212,"y":8,"towel":"#7FA6C9"}
{"action":"add_bath_accessory","type":"towel_bar","wall":"W31","offset":140,"length":61,"towel":true}
{"action":"add_bath_accessory","type":"robe_hook","wall":"W31","offset":40,"height":168}
```

- `add_bath_accessory` hangs a `towel_ring`, a `towel_bar` (`length` in cm,
  61 by default) or a `robe_hook` on a wall given by `wall` and `offset`, or
  by a point `x`,`y` at 30 cm at most from its face.
- `height` is the height of the mounting plate: 122 cm for a ring and a bar,
  168 cm for a hook.
- They are chrome unless a `color` or another `finish` is given. `"towel"`
  with `true` or a color hangs a hand towel in a ring or a bath towel over a
  bar.
- They are pieces of furniture, not devices: `move`, `set_color` and
  `delete` change them.

**More.**
- `set_plan_preset` with `"lock":true` keeps the devices and the runs from
  being moved with the pointer while furniture is arranged.
- `auto_layout_systems` takes `"heights":"us"` (switches at 122 cm, outlets
  at 30), `"ada"` (107 and 46) or `"metric"` (105 and 30), and puts a GFCI
  outlet every 122 cm over the counters of a kitchen, 107 cm high.
- `check_home` adds the warnings of the building systems to its answer.
- An arrow from the device of a circuit the closest to its panel points to
  the panel: its home run.

**Not there yet.** A color chosen for the symbols of the devices of a layer:
they keep the color of their trade.

### Elevation of a wall

`get_elevation_image` of the MCP server with `"wall":"W12"` draws one side
of a wall with its devices at their height, the runs in it and its studs -
the ones stored by `set_wall_studs`, as-built ones solid - over a ruler
along the floor and one for the heights
([MCP server](MCP_SERVER.md#elevations)). `list_wall_items` gives the same
as text, with the ids and the numbers that the other commands take:

```json
{"action":"list_wall_items","wall":"W3","side":"right"}
{"action":"add_device","type":"outlet","wall":"W3","side":"right","offset":215,"height":30}
{"action":"add_device","type":"switch","wall":"W3","side":"right","offset":25,"from":"end","height":122}
{"action":"modify_device","id":"F7","offset":240,"height":45}
{"action":"modify_device","id":"F7","wall":"W3","side":"left","offset":100,"from":"end"}
{"action":"delete","ids":["F7"]}
{"action":"set_wall_studs","wall":"W3","add":[300],"blocking":[{"from":166.4,"to":203.2,"height":120}]}
```

| Field of `list_wall_items` | Default | Meaning |
| --- | --- | --- |
| `wall` | | The id of a straight wall. Needed |
| `side` | the side of `room`, or the one with the most devices | `left` or `right`, seen from the start point of the wall to its end point |
| `room` | | The id of the room the wall is seen from |

- The answer lists the **devices** of the side with their id, type, name,
  offset, height, size, circuit and status - the ones of the other side are
  marked -, the **doors and windows** with the offsets of their two sides
  and their heights, the **studs** with the ones that are as built, the
  **blocking**, the **runs in the wall** with their points as (offset,
  height), and the **runs that go through** the wall. It changes nothing.
- A cable that goes **straight up** in the wall, from a panel, a switch or
  an outlet, is a run in the wall though it has no length in the plan:
  `F1883 "Cable 10/3 NM" electrical.power: (35, 140) > (35, 284.3), straight
  up in the wall at offset 35`. It is listed with the heights of its own
  points where it goes on past the top of the wall, and drawn up to that
  top. A run is in a wall when two points in a row are within its
  thickness; a part shorter than 1 cm in the elevation, as a cable that
  goes from a face of the wall to its middle, isn't one.
- A run **goes through** the wall when it passes from one of its sides to
  the other without a part along it. A run in the wall that leaves it by a
  side is listed once, with the runs in the wall.
- After the studs come the boxes that are framed as openings, and a line
  `Warning: [device_on_stud]` for each device whose box overlaps a stud.
- An **offset** is the distance in cm from the start point of the wall along
  it, whatever the side: it is what `add_device` and `modify_device` take as
  `offset`. `"from":"end"` in these two commands measures `offset` from the
  end point of the wall instead - seen from its left side, the end point of
  a wall is at the left of the drawing. A **height** is above the floor of
  the wall, to the middle of the item: `height` of a device on a wall.
- These are the commands of the window **Plan > Building systems >
  Elevation of the selected wall...**
  ([Design tools](DESIGN_TOOLS.md#elevation-of-a-wall)): dragging a device
  there is `modify_device` with `wall`, `side`, `offset` and `height`,
  placing one `add_device`, its stud tool `set_wall_studs` with `add` and
  `remove`, its blocking tool `set_wall_studs` with `blocking`.

### Studs of walls

Where the studs of a wall are, as they were built or as they are assumed, is
kept with the wall. The plan, the 3D view, the elevation of a wall, the snap
of devices and the framing estimate all read that one layout.

**Boxes recessed in a wall.** A device whose box doesn't fit beside a stud -
a `panel`, a `media_panel`, and any device wider than 30 cm on its wall, as
a `manifold` or a `return_grille` - is framed as a small opening: the
assumed studs behind it are cut above and below it, with a stud at each of
its sides, a block over it and one under it. The rough-ins of pipes (`sink`,
`supply_stub`) and what hangs on the face of a wall (`patch_panel`,
`network_switch`, `router`) aren't boxes. A stud that was **measured** is
never cut or removed: where one stands behind such a box, the box isn't
framed, and `list_wall_studs`, `list_wall_items`, the text of
`get_elevation_image` and `check_systems` tell `device_on_stud` with the
stud and the centimeters they share. `add_device` with `"snap":"studs"` puts
such a box with its side against a stud, never across a measured one.

```json
{"action":"set_wall_studs","ids":["W3"],"spacing":40.64,"offset":38,"from":"end","size":"2x4","status":"as_built","source":"stud finder, 2026-12"}
{"action":"set_wall_studs","wall":"W3","studs":[12,52.6,93.3,134],"source":"photo of the open wall"}
{"action":"set_wall_studs","wall":"W3","add":[75],"remove":[82.5],"blocking":[{"from":40,"to":81,"height":120}]}
{"action":"set_wall_studs","ids":["W3","W4"],"spacing":16,"offset":15.25,"unit":"in"}
{"action":"set_wall_studs","wall":"W3","reset":true}
{"action":"list_wall_studs","ids":["W3"]}
{"action":"set_plan_preset","studs":true}
```

| Field of `set_wall_studs` | Default | Meaning |
| --- | --- | --- |
| `ids`, `wall`, `where`, `all` | | The walls. One of them is needed; `"all":true` is every wall |
| `spacing` | 40.64 (16 in) | The distance between the centers of the regular studs, from 10 to 200 cm; 60.96 is 24 in |
| `offset` | 1.9 | The distance from the end of the wall to the center of its first regular stud |
| `from` | `start` | The end of the wall the positions are measured from: `start` or `end`. Changing it keeps the studs given one by one where they are |
| `size` | `2x4` | The lumber: `2x4` (8.9 cm across the wall) or `2x6` (14 cm), no deeper than the wall lets it be |
| `studs` | | The positions of a wall measured stud by stud. They **replace** the regular studs; `[]` goes back to the regular ones |
| `add`, `remove` | | Positions of studs added to the regular layout, and of studs that aren't there. A stud to remove is the one less than 2.5 cm from the position given |
| `blocking` | | Horizontal blocks between studs: `{"from","to","height"}`, the height being the one of the middle of the block. The list replaces the one of the wall |
| `status` | `assumed` | `as_built` when the regular studs were checked on site. The studs given by `studs` and `add` are always as built |
| `source` | | A note about where the layout comes from |
| `unit` | `cm` | `in` reads `spacing`, `offset` and every position in inches |
| `reset` | | `true` forgets the layout of the walls: their studs are the assumed regular ones again |

- A position is the distance in cm from the `from` end of the wall, along
  its middle line, to the center of a stud. Half a centimeter is the
  precision of the stud tool; the commands keep two decimals.
- **What is always computed**, whatever the layout: a bottom plate cut at
  the doors, a double top plate, a stud at each end of the wall, king studs
  at the sides of each door and window, a header over each opening, a sill
  under each window, and the cripples of the studs that an opening cuts. A
  stud measured within 3.8 cm of the side of an opening or of an end of the
  wall *is* that king stud or that end stud, where it was measured.
- **Corners.** Of two walls joined at a corner, one has its end stud in the
  corner and the other one against the face of the first, so the corner
  isn't framed twice. A wall that stops against the side of another one has
  its end stud against that side.
- `list_wall_studs` gives for each wall its status, lumber, spacing, offset,
  count and the position of each stud from the start of the wall. Without
  ids it lists the walls that have a stored layout; `"all":true` lists every
  wall. `describe_item` of a wall tells the same, and `get_home` marks the
  walls whose studs are as built or partly measured.
- **Shown.** `{"action":"set_plan_preset","studs":true}` draws the studs in
  the plan, inside their walls at their size: as-built ones solid, assumed
  ones lighter and outlined, blocking as a thin line. The option is kept
  with the home and is off in a new home. With it and X-ray walls
  (`"xray_walls":true`), the 3D view of the window shows the framing behind
  the walls; it is drawn in the scene only, so the home gets no piece of
  furniture for it. `get_plan_image` takes `"studs":true` or `false` for
  one picture.
- **Used by.** `add_device` with `"snap":"studs"` goes beside the closest
  stud of the stored layout; `framing_estimate` counts the studs of a stored
  layout as they are; `get_elevation_image` with `"wall"` and `"studs":true`
  draws them, as-built ones solid, and lists their positions;
  `get_3d_image` with `"studs":true` builds the framing from them.
- `split_wall` and `remove_wall_part` give each part of the wall the studs
  that stand in it.
- Each command is one step of undo.

**What is stored.** A wall with a layout has the property `wallStuds`, a
JSON text; a wall without it has the assumed regular studs. The home has the
property `wallStudsShown` while the plan draws the studs. Both are saved in
the file of the home and ignored by the programs that don't know them.

```json
{"spacing":40.64,"offset":1.9,"from":"start","size":"2x4","added":[75],"removed":[82.5],
 "blocking":[{"from":40,"to":81,"height":120}],"status":"as_built","source":"stud finder"}
```

**In the window.** Plan > Building systems has:
- *Studs in the plan*: the option above.
- *Studs of the selected walls...*: the spacing with 16 in, 24 in, 40 cm and
  60 cm at a click, the place of the first stud and the end it is measured
  from, the lumber, *As built*, the source, and for one wall the list of its
  studs with *Add*, *Remove*, *Only the studs listed* and *Reset to regular
  spacing*. A drawing of the wall with its openings and its studs follows
  what is typed. A length may be typed in inches, as `16 in`.
- *Stud tool*: with it, a click on a wall of the plan adds an as-built stud
  at that place, snapped to half a centimeter; a click on a stud selects it,
  dragging moves it along its wall, and a right click or Delete removes it.
  The distances to the two ends of the wall follow the pointer. Escape ends
  the tool. Each action is one step of undo. A regular stud that is moved
  becomes a measured one; the studs of the ends of a wall and the king studs
  of the openings can't be moved.

**Limits.**
- Round walls have no studs. A wall shorter than 10 cm or lower than 30 cm
  has none either.
- A wall whose top slopes is framed at its mean height in the 3D view; the
  elevation of a wall draws the studs up to the slope.
- A layout is the one of the whole thickness of a wall: staggered studs and
  double walls aren't described. Jack studs, bracing and the studs of a
  corner beyond the two above aren't drawn.
- The plan doesn't draw the studs at a scale where they are thinner than
  about half a pixel.
- The framing of the 3D view is the one of the window: the photos and the
  pictures made from the 3D view don't have it, except `get_3d_image` with
  `"studs":true`.
- When a wall gets longer or shorter, the positions stay measured from the
  same end: the studs past the new end aren't drawn, and come back with the
  length.

### Framing estimate

`framing_estimate` counts the studs, plates and headers of straight walls
for a budget:

```json
{"action":"framing_estimate"}
{"action":"framing_estimate","ids":["W1","W2"],"stud_spacing":60.96,"stud":"2x6","plates":3,"header":"2x8","waste":0.1}
```

Estimates the lumber of walls framed in wood. **It is an estimate for a
budget, not a structural design**: sizes, spacing, headers and bracing are
decided by a building code or an engineer.

| Field | Default | Meaning |
| --- | --- | --- |
| `ids`, `where` | every wall | The walls to estimate; `level` keeps one level. Round walls are left out |
| `stud_spacing` | 40.64 (16 in) | The distance between studs in cm; 60.96 is 24 in |
| `stud` | `2x4` | The lumber of the studs and plates, like `2x6` |
| `plates` | 3 | The plates along each wall: one at the bottom, two at the top |
| `header` | `2x8` | The lumber of the headers, which are doubled |
| `waste` | 0.1 | The share added for waste |

How it counts:

- **Studs**: for each wall `ceil(length / stud_spacing) + 1`, plus 2 for each
  door or window in it (king and jack), plus 2 for each corner where two
  walls are joined. A stud is as long as its wall is high. A wall that has a
  layout stored by `set_wall_studs` ([Studs of walls](#studs-of-walls)) is
  counted as it is there: its studs, the ones of its ends and its king
  studs; the line of the wall says so.
- **Plates**: `plates` x the length of the walls.
- **Headers**: one for each opening, as long as the opening is wide plus
  2 x 7.6 cm.
- **Sheathing and drywall**: the surface of the two sides of the walls,
  openings deducted, also given for one side and in sheets of 4 ft x 8 ft.
- Totals are given in pieces, meters, feet and board feet (1 in x 12 in x
  1 ft), then again with the waste, then wall by wall.

Not counted: blocking, cripple studs, sills under windows, bracing and
hardware. The lengths of the walls are the ones of their middle lines, so the
thickness of a wall is counted twice at a corner.

### Unit prices of a room or a wall

```json
{"action":"set_unit_prices","paint":8,"flooring":35,"ceiling":6,"baseboard":7,"currency":"EUR"}
{"action":"set_unit_prices","room":"R3","flooring":60,"paint":12}
{"action":"set_unit_prices","ids":["W3"],"paint":25,"side":"left"}
{"action":"set_unit_prices","room":"R3","clear":true}
```

`set_unit_prices` without a room or a wall still sets the prices of the whole
home. With `room` (an id or a name), `ids`, `where` or `"target":"selection"`
it gives rooms and walls a price of their own:

| Item | Prices | Applies to |
| --- | --- | --- |
| A room | `flooring`, `ceiling` (per m2 of its area), `baseboard` (per m of its perimeter), `paint` (per m2) | Its floor, its ceiling, its perimeter, and the wall sides that face it |
| A wall | `paint` (per m2) | Its two sides, or one of them with `"side":"left"` or `"right"` |

- The price of a wall side wins over the price of the room it faces, which
  wins over the price of the home.
- A negative price removes that price from the room or the wall.
  `"clear":true` removes all the prices of the items given; with no item, of
  every room and every wall. The prices of the home are kept.
- These changes are undone by Edit > Undo. They are stored in the properties
  `budgetUnitPrice.<key>` of the room or the wall and saved with the home.

### What changed in `home_report`

The report (also Tools > Home report and budget...) now deducts doors and windows:

```
- Level "Ground floor": floor 20.0 m2, 4 walls, 18.4 m long, 92.0 m2 of wall surface on both sides, 3.7 m2 of openings, 88.3 m2 net
    - Living: 20.0 m2, perimeter 18.0 m, walls 43.2 m2 net (1.8 m2 of openings deducted) [own prices: flooring 50.0]
- Total: floor 20.0 m2, walls 18.4 m long, 92.0 m2 of wall surface on both sides, 3.7 m2 of openings of doors and windows deducted, 88.3 m2 net
- Walls with their own price: W1: paint right 30.0
- Electrical and plumbing symbols: 9 (8 x outlet, 1 x switch); symbol_schedule lists them
- Budget from the unit prices (walls on both sides, openings of doors and windows deducted):
    - Wall paint or covering, per m2 of wall side: 44.9 m2 x 10.0 = 449.00 EUR
        - W1, right side, own price: 10.9 m2 x 30.0 = 327.00 EUR
        - Living (R1), own price: 32.5 m2 x 12.0 = 390.00 EUR
    - Flooring, per m2 of floor: no price for the whole home
        - Living (R1), own price: 20.0 m2 x 50.0 = 1000.00 EUR
```

- **Openings.** A door or a window is deducted from the wall of its level
  that contains its center. Its opening is its width by its height, clipped
  to the length and the height of the wall, and it is deducted on both sides
  of the wall. A door that stands in no wall deducts nothing.
- **Gross, openings, net.** Each level and the total give the three
  surfaces. The paint of the budget is now computed on the **net** surface,
  so a budget is lower than before for the same prices.
- **Rooms.** Each room gives the net surface of the wall sides that face it:
  the straight walls of its level that run along its sides, within their
  thickness. It is left out when no wall follows the room. A wall between two
  rooms counts one side for each.
- **Own prices.** Rooms and walls that have their own price are marked, and
  the budget gives a line for each under the line of the home, which then
  covers only what is left.
- **Symbols** are counted on their own line, not with the furniture.

Limits: round walls deduct their openings but aren't attributed to rooms; a
sloping wall is measured with its mean height; the baseboard is the whole
perimeter of the rooms, door widths included.

## Undo groups

```json
{"action":"begin_group","name":"Back yard fences"}
{"action":"end_group"}
```

With a `name`, the group is listed under that name by `get_history` once it is ended.

One call of `apply_commands` is one step of undo. `begin_group` makes one
step of every call that follows, until `end_group`: a house built in ten
calls is then undone at once. The `undo` tool ends an open group and undoes
it, and a group left open ends by itself after 10 minutes without a command.

## Help

```json
{"action":"help"}
{"action":"help","command":"add_fence"}
{"action":"help","command":"add_fence","style":"chain_link"}
{"action":"help","search":"gate"}
{"action":"get_capabilities"}
```

`help` reads the same text as this page, inside the program: Claude doesn't need the files of
the program to find a command.

- Without argument: every command by area, with a line on each.
- `command`: the syntax of a command, what its parameters do, and the other commands of its area.
  For `add_fence` it lists the styles too, and with `style` the options of one style and what
  they are when the command doesn't give them.
- `search`: the commands whose syntax or description mentions a word, with the words around it,
  and the styles of fence that have it.

`get_capabilities` gives the version, what this version has and doesn't have, and its limits:
commands per call, points of a terrain, parts of a piece, sizes of files.

Both change nothing, and both are tools of the MCP server too, usable without the permission to edit.
