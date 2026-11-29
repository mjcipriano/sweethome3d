# Furniture states

A piece of furniture can have several **states**: the shapes it takes, like a
recliner closed or reclined, a table folded or open, a sofa or the bed it turns
into, a drawer shut or pulled out. One state is shown at a time. Switching
keeps the piece itself: its id, name, tags, level, angle and place in groups.

## Two kinds of state

| Kind | What it stores | Good for |
| --- | --- | --- |
| **Pose** | The same 3D model with its hinges and rails set to given values | Models made with hinges or rails (doors, cabinets, drawers, the catalog fridge) |
| **Model** | Another 3D model file, with its own size and materials | A sofa bed, a downloaded model that is one mesh, anything that isn't a rotation |

A state also has a size, and may have an **anchor**: the side of the piece that
stays in place when the piece takes this state.

| Anchor | What stays in place |
| --- | --- |
| `back` | The back of the piece: a recliner against a wall grows toward its front |
| `front` | Its front |
| `left`, `right` | That side, as the plan shows it when the angle of the piece is 0 |
| `center` | Its center (the default) |

The front of a piece is the side its model faces: down the plan when its angle
is 0. When a state has no anchor, the anchor of the state the piece leaves is
used, so going to a state and back puts the piece where it was.

## In the application

**Furniture > State**, and the same submenu in the right-click menus of the
plan, the furniture list and the 3D view:

- one item per state of the selected furniture: choose one to switch. A group
  puts in that state its pieces that have it;
- **Keep the shape shown as a state...** names the shape the selected piece
  shows. To make a pose by hand: turn the doors of the piece with
  **Modify furniture > Modify openings...**, then keep the shape under a name.
  The state the piece was in keeps the shape it had;
- **Rename the state** and **Delete the state** act on the state the piece is
  in. A piece left with one state has no states any more;
- **Place of the state...** sets where the piece is in the state it shows, from
  its place of reference: the centimeters to its right, to its front and up,
  the degrees it turns by, and the pitch and the roll it adds. It is the
  `modify_state` command with `offset`, `angle`, `pitch` and `roll`. A fixed
  place or elevation that the state had is replaced.

Each change is one step of **Edit > Undo**.

A state keeps what the piece cuts in the floors and the ceilings
([`set_cutout`](MCP_COMMANDS.md)): attic stairs cut the ceiling when they are
unfolded and nothing when folded. Put the piece in a state, set its opening or
remove it with `"mode":"none"`, and the piece gets it back each time it
enters that state.

Not available yet: a State list in the Modify furniture window, a State column
in the furniture list, and the outlines of the other states in the plan.

## With Claude or the design assistant

| Command | What it does |
| --- | --- |
| `add_state` | Gives a piece another state, without changing what it shows: `id`, `name`, then `model` (a model file, read as `import_furniture` reads it), or `hinges` and `rails` (a pose), or nothing (a copy of the shape shown). `anchor`, `size`, `current_name` (the name of the state the piece is in, `default` otherwise), `"switch":true`, and where the state puts the piece (see below) |
| `modify_state` | Changes where a state puts the piece: `id`, `state`, then `offset`, `angle`, `pitch`, `roll`, `elevation`, `x`, `y`, `position`, `absolute`, `anchor`, or `"reference":true` |
| `set_state` | Puts pieces in a state: `ids`, `state`. The answer gives the new size and corners, and the elevation and the angle of a piece its states move |
| `rename_state` | `id`, `state`, `new_name` |
| `remove_state` | `id`, `state` |
| `set_joints` | Sets hinges and rails one by one: `ids`, `hinges` (degrees), `rails` (cm), `joint_names` |

```json
{"action":"add_state","id":"F12","name":"reclined","model":"C:/models/recliner-open.glb","width":200,"anchor":"back","current_name":"closed"}
{"action":"set_state","ids":["F12"],"state":"reclined"}
{"action":"set_joints","ids":["F7"],"joint_names":{"door":"hinge_1"},"hinges":{"door":70}}
{"action":"add_state","id":"F7","name":"ajar","hinges":{"door":20},"current_name":"open"}
```

### States that move the piece

A state can put the piece somewhere else: a TV on a pull-down mount raised
above the mantel or lowered in front of it, a pendant lamp pulled down over a
table, a chair turned to the desk.

```json
{"action":"add_state","id":"F1063","name":"raised","current_name":"lowered",
 "model":"C:/models/tv_raised.obj","anchor":"back","offset":{"up":71.1}}
{"action":"set_state","ids":["F1063"],"state":"raised"}
```

| Key | Meaning |
| --- | --- |
| `offset` | `{"right":N,"front":N,"up":N}` in cm (or `left`, `back`, `down`): how far the piece is in this state from its place of reference, in its own directions. It turns and mirrors with the piece |
| `angle` | Degrees added to the angle of the piece in this state |
| `pitch`, `roll` | Degrees added to the pitch and to the roll of the piece in this state: a TV that leans down when it is raised (`"pitch":-15`). Not for a door, a window, a staircase or a piece with lights, which can't be tilted |
| `anchor` | The side kept in place when the size changes, and after a comma the part kept at its height: `bottom` (the default), `top` or `middle`. `"center,top"` keeps the top of a piece hung from the ceiling when it gets taller |
| `position` | `relative` (the default) or `absolute`: a fixed place given by `x`, `y`, `angle` and `elevation`, by default where the piece is |
| `elevation` | A fixed elevation above the floor of the level. Alone, it fixes only the height: the rest stays relative. With `offset` `up` it is refused, unless `"absolute":["elevation"]` says the elevation wins |
| `absolute` | `["elevation"]`, `["place"]` or both: what is fixed in this state |
| `from_current` | `true` keeps what the piece shows and where it is now as the new state |

How positions work:

- **Relative is the default.** The place of reference is the place of the
  piece in its first state. Each other state is stored as a difference from
  it. Move, turn or raise the piece in any state, and it is moved the same in
  the others.
- **The anchor applies first, then the offset.** A state with a new size
  grows from its anchored side, then moves by its offset.
- **A fixed place doesn't follow the piece.** A folding table moved while it
  is open is still put away at the same place in the closet. When the piece
  leaves a fixed state, it goes back where it was before it entered it.
  A piece moved while it is in a fixed state changes that fixed place.
- **`from_current` captures a place.** Move the piece by hand, then
  `{"action":"add_state","id":"F1","name":"raised","from_current":true}`: the
  new state is where the piece is, and the state it was in is back where the
  piece entered it. With `"position":"absolute"` the place itself is kept.
- **`"reference":true`** in `modify_state` makes the place of a state the
  place of reference. The other states are told from it. Nothing moves.
- `describe_item` gives each state both ways: its difference from the place of
  reference, and where it puts the piece now.

Other places where states appear:

- `import_furniture` takes `"states":{"closed":"a.glb","reclined":"b.glb"}`.
  Without `path`, the first one is the shape the piece shows. Give `width`
  rather than `length` or `height` when the states don't have the same depth
  or height: every model is scaled with the same option.
- `create_furniture` takes `"states":{"open":{"parts":[...]}}` and `"state"`,
  the name of the state built by its own `parts`.
- `describe_item` lists the states of a piece and the joints of its model with
  their values.
- `get_3d_image` takes `"states":{"F12":"reclined"}` to draw pieces in another
  state for one picture, without changing the home.
- `check_home` with `"states":"all"` lists the states that would cross a wall
  or another piece, like a footrest that would hit a table.
- `export_furniture_library` keeps the states of the pieces it writes.

### Joints

A model made for Sweet Home 3D names its moving parts `sweethome3d_hinge_1`,
`sweethome3d_opening_on_hinge_1`, `sweethome3d_rail_1` and so on. `set_joints`
names them `hinge_1`, `rail_1`, or just `1`, and `joint_names` gives them names
of yours, kept with the piece.

- A hinge takes an angle from -180 to 180 degrees; a rail a distance in cm.
- The joints left out keep their place; 0 puts one back.
- `open_door` still turns every hinge by the same angle.
- A model without hinges or rails has no joints: use a model state.

## In the file of a home

The state shown is stored as the piece always was: its model, rotation, size,
place, transformations and materials. The other states are stored in
properties of the piece, so nothing changes in the format of the file.

| Property | Value |
| --- | --- |
| `com.eteks.sweethome3d.states` | The names of the states, separated by commas |
| `com.eteks.sweethome3d.state` | The name of the state shown |
| `...state.<name>.kind` | `pose` or `model` |
| `...state.<name>.model` | The model, a content of the file (`type="CONTENT"`) |
| `...state.<name>.modelRotation` | 9 numbers |
| `...state.<name>.size` | Width, depth, height |
| `...state.<name>.anchor` | `back`, `front`, `left`, `right` or `center`, then `top` or `middle` after a comma if the bottom isn't what keeps its height |
| `...state.<name>.move` | How far the piece is from its place of reference: right, front, up |
| `...state.<name>.turn` | Degrees added to the angle of the piece |
| `...state.<name>.tilt` | Degrees added to the pitch and to the roll of the piece (`-15,0`) |
| `...state.<name>.cutOut` | What the piece cuts in floors and ceilings in this state: its cut out shape or `none`, then the heights, the parts and the volumes of its opening, separated by ` ## `. Kept when the piece or one of its states cuts something |
| `...state.<name>.fixed` | `place`, `elevation` or both, for a state that doesn't follow the piece |
| `...state.<name>.place` | The fixed x, y and angle in degrees |
| `...state.<name>.elevation` | The fixed elevation |
| `com.eteks.sweethome3d.stateEntered` | Where the piece was when it entered its state: x, y, angle, elevation |
| `com.eteks.sweethome3d.stateBasePlace`, `...stateBaseElevation` | Where a piece in a fixed state goes back, and the state it was in |
| `...state.<name>.offset` | Where the center of a pose is from the one of the model at rest |
| `...state.<name>.modelTransformations` | `name:12 numbers`, separated by semicolons |
| `...state.<name>.modelMaterials` | The materials changed in this state, at JSON format |

What other programs do with such a file:

- **Sweet Home 3D 7.2 and later, and versions of this fork without states:**
  the piece shows in the state it was saved in. The properties and the models
  are kept when the file is saved again, so the states are still there when
  the file comes back.
- **Versions before 7.2:** the piece shows in the state it was saved in. The
  models of the other states aren't saved again. When such a file comes back,
  a state that lost its model is removed, and `check_home` says which one.
  Poses are kept: they are text.

A piece that has only poses stores no extra model. Once a piece has a model
state, each of its states stores its model; the same model is written once in
the file.

## In a furniture library

A library gives the same properties without the prefix, with the index of the
piece:

```properties
states#3=closed,reclined
state#3=closed
state.reclined.kind#3=model
state.reclined.model#3\:CONTENT=/3/state-reclined-model/model.obj
state.reclined.size#3=200,165,104
state.reclined.anchor#3=back
```

A piece added from the catalog has its states already. Readers that don't know
these keys ignore them and get the plain piece.

## Limits

- Materials changed in a state aren't written in furniture libraries.
- A glTF file with several scenes isn't read as several states.
- A rail distance is in cm at the scale of the width of the piece.
- States don't animate: a piece jumps from one to the other.
- A state doesn't change the pitch, the roll or the level of a piece.
- The Furniture > State menu switches states and names what the piece shows;
  the offsets and fixed places are set by commands only.
- A piece moved by a state isn't followed by the pieces that stand on it.
- A state stored by 7.35 or 7.36 has no position: it keeps the elevation and
  the anchored side of the piece, as before. A version older than this one
  that opens a home with positions shows the piece where it was saved, and
  switches states without moving it.
