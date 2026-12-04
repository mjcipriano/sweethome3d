# Game Mode

**Tools > Game mode...** opens the home in the browser of the computer and lets
you move in it as in a video game: walk, run, jump, climb, fly, in first or
third person, open the doors, and break things - for the time of the game
only. Nothing is changed in the home.

![Flying over the house in third person](images/game-flying.jpg)

It uses the same export as the WebXR preview (`docs/WEBXR_VR.md`), with the
same reduction of heavy homes, and the two pages link to each other. It is
made for a keyboard and a mouse; in a headset, use the walk-through.

## Controls

| Control | Action |
| --- | --- |
| Click | Take the mouse to look around (Esc gives it back) |
| Mouse | Look |
| W A S D / arrows | Move; Shift to run |
| Space | Jump (about 1.1 m) |
| Space kept pressed while pushing against a wall or a piece of furniture | Climb it, up to its top |
| F, or Space twice | Fly on / off; then Space goes up and C down |
| E | Open / close the door in front of you - in the page only. On a switch, a light or a piece with states the cross aims at: flip it, light it or put it in its next state (Shift+E: the previous one) - in the home itself |
| Left click | Break what the cross aims at |
| B | Rebuild everything, and close the doors |
| N | Write a note on what the cross aims at, for Claude (`docs/REVIEW_NOTES.md`); T lists the notes |
| V | First / third person view: in the third person the camera follows a figure over its right shoulder |
| X | X-ray: walls and roofs are seen through |
| M | Map of the level in a corner: rooms, walls, doors (green when open) and the player |
| L | Night: the home is lit by its lights that are on. E on a switch or a light turns them on and off |
| G | Flashlight |
| O | Doors open by themselves when the player comes near, and close behind |
| Q | Shadows of the sun on / off |
| P | Photo of the view, saved in the downloads of the browser |
| R | Back to the start (where the virtual visitor stands in the home) |
| H | Hide / show the help |

| The page when it opens | A closed door |
| --- | --- |
| ![The game page with its help](images/game-start.jpg) | ![In front of a closed door](images/game-door-closed.jpg) |

| The door opened with E | First person view |
| --- | --- |
| ![The door open](images/game-door-open.jpg) | ![The dining room in first person](images/game-first-person.jpg) |

| Third person view (V) | A table broken with a click |
| --- | --- |
| ![Outdoors in third person](images/game-third-person.jpg) | ![A broken table](images/game-broken.jpg) |

The game starts where the virtual visitor stands in the home: place him in
the plan first (**3D view > Virtual visit**, then drag him), or ask Claude to
"put the visitor in the hall".

## What E changes

The doors of the game open and close in the page: the home doesn't change,
and **B** closes them again. The other things the home lets a visitor change
(`docs/VIEW_3D_NAVIGATION.md`, "Using what the visitor looks at") are changed
in the home itself: a switch and its lights, a light, a piece with states, a
window with leaves on hinges. A line under the cross tells which: "E - open
the door (in this page only)" or "E - TV down (changes the home)". Sweet
Home 3D makes the change in one undo step and writes the model of that piece
alone; the page shows it in place of the one it had, and moves the box that
stops the player. Nothing is loaded again: on a small test home a light
changed in 0.1 second and a table that its state moves in 0.1 to 0.3 second
(headless Chrome; not measured on a large home, where the time is the one of
one piece, not of the home). A page opened later asks which pieces changed
since the home was exported, and shows them as they are.

Only the page open on the computer that runs Sweet Home 3D changes the home;
from another device the line says so and nothing changes. The lights of the
home don't light the page, so a switch shows only by its lever.

## Playing in the home

- **Doorways.** A door opens with E, or by itself with O. An open door stops
  no one, and a door 62 cm wide is wide enough for the player (44 cm). A
  doorway without any leaf (an arch, a door frame) is walked through without
  opening anything, and a door left open in the home is open in the game.
- **Stairs and levels.** Stairs are climbed step by step; the status line
  names the level and the room the player is in.
- **X-ray** makes the walls and the roofs nearly transparent, to see the
  rooms behind them and to find the way; floors and ceilings stay.
- **Night** dims the sky. Up to six lit lights of the home, the nearest ones
  on the level of the player, light the rooms around them, and the flashlight
  lights what the player looks at. Turning off a light of the home with E
  makes its room dark.
- **Third person.** The player is a figure with a head, a torso, arms with
  elbows and legs with knees: it walks and runs with its real speed (it
  doesn't walk on the spot against a wall), bends its knees in a jump,
  reaches up when it climbs and stretches forward when it flies. The camera
  stays 3 m behind it, over its right shoulder; the walls and the furniture
  that would hide it are seen through for that time, so it stays in view in
  a small room. The camera stays between the floor and the ceiling.
- **Light.** The sun casts the shadows of the home and of the figure around
  the player, the sky is lighter at the horizon, and a soft light at the
  camera gives their shape to the rooms the sun doesn't reach. Q turns the
  shadows off; they turn off by themselves when the game falls under 20
  pictures per second for 3 seconds.
- **Sounds** for doors, jumps and switches, once the page was clicked.

Tried in headless Chrome on a two-room home with a door and a lamp: the
closed door stops the player, E opens it and the player walks through, O
opens it and closes it behind, the lamp lights its room at night and E turns
it off; the figure was looked at in pictures of it standing, walking,
running, jumping, flying, indoors and at night. The pictures of this page
are older than the figure and the light. Not tried with a real mouse, on
Windows, or on a large home.

## What the world is made of

- **Walls stop you**, on their real height: you can climb one and walk on its
  top, or fly over it. Each door and window cuts its hole in its wall.
- **Doors are closed** until you open them with E; a door isn't closed on
  someone standing in it. When the model of the door names its leaf and its
  hinge (the doors of the default catalog do), only the leaf turns, on its
  hinge; otherwise the whole door turns around one of its ends.
- **Windows** are seen through, as their glass is in the home, and stop you
  until you break them.
- **Furniture** stops you and carries you: what is lower than 45 cm is walked
  onto, the rest is jumped or climbed onto. A piece is the box of its size,
  so you stand on the box of a chair, not on its seat.
- **Floors** are where rooms are drawn: an upper level carries you over its
  rooms, and you fall from its edge. Floors are also ceilings: a jump or a
  flight stops under them. The ground goes on around the home: flat, or with
  the slopes of the ground built by `set_terrain`, which you walk up and down,
  as you do on sloped slabs (a driveway, a ramp).
- **Stairs** made by `add_stairs` are climbed step by step (spiral ones too),
  and catalog staircases as one flight, as in the walk-through.
- **Breaking** takes away one item: a piece of furniture, a door, a window,
  stairs, or a whole wall with its doors and windows. It bursts into pieces
  that fall and fade, and it no longer stops anyone. Rooms (floors and
  ceilings) and the ground can't be broken. **B** puts everything back, and
  so does reloading the page.

## Limits

- Not tried on Windows nor with a real mouse: it was played by a script in
  headless Chrome (keyboard events and direct calls), which checked that walls
  stop the player, a door opens with E and is walked through, a wall is
  climbed, flight starts with Space twice, a table breaks and is walked
  through, and B rebuilds - on a small test home and on the 435-piece
  reference home (24,565 parts drawn as 1,925 meshes; 0.2 ms per physics step).
- The collisions use boxes: a round table is a square one, an L shaped sofa
  fills its whole rectangle, and round walls are a few straight ones without
  their doors.
- Sloping ceilings, roofs and the underside of stairs don't stop anyone.
- Roofs built by `add_roof` stop no one: the player walks under them and
  flies through them.
- A wall breaks as a whole, from end to end.
- The three.js library (0.155.0, MIT license) comes with the page, as for the
  walk-through: no Internet access is needed.

## Implementation

`pluginsrc/com/eteks/sweethome3d/plugin/webxr/`:

- `webxr-game-physics.js` - the world built from `scene.json` (walls cut by
  their openings, door and window panels, furniture boxes, floors, stairs)
  and the player: `createWorld`, `step`, `groundAt`, `ceilingAt`, `collide`,
  `findDoor`, `toggleDoor`, `breakObject`, `rebuild`. No three.js: tested with
  Node by `make test-webxr-walk` (`test/webxr/game.test.mjs`).
- `webxr-game.js` / `webxr-game.html` - the page: one group of meshes per item
  of the home (its parts merged by material), door hinges, the avatar, the
  camera of both views, aiming and debris.
- `webxr-game-avatar.js` - the figure of the third person and its poses.
- `webxr-game-play.js` - the room at a point, the lights of the
  night, the doors that open by themselves and the map
  (`test/webxr/play.test.mjs`, which also checks the doorways).
- `webxr-use.js` - what the player looks at among the pieces that the
  description marks with a `use`, and the request that changes it
  (`test/webxr/use.test.mjs`); `WebXRPreviewServer.UseHandler` receives it.
- `WebXRSceneDescription` - `lights`, the `name` of rooms, `passage` and
  `open` of doors, `furniture`, `rooms`, wall `height`, the `door`
  flag of openings, and a `key` per item; `WebXRPreviewPlugin` names the
  shapes of the exported model `piece_<key>_...` and `wall_<key>_...`, which
  is how the page knows what a shape belongs to.
- `WebXRPreviewPlugin.GameModeAction` - the menu item.
