# State of the agent work

Updated 2026-12-07, after the release of 7.52.3. This is a snapshot: trust
`gh issue list`, `gh pr list` and `gh release list` over it, and bring it up
to date in the same pull request as your work. The method is in
`docs/AGENT_WORKFLOW.md`.

## In progress

Nothing. The last round (pull request #350) was released as 7.52.3.

## Open issues

| Issue | State | Waiting for |
|---|---|---|
| #336 plug-in listeners, Screenshot here, fence | Fixed in 7.52.0. The fence part passed on the house. | The plug-in part can't be tested while `Pan3dView.sh3p` is in the owner's `plugins-disabled` folder: the owner puts it back, or closes the issue without that check. |

## Released, with checks on the house still wanted

- **7.52.3** (#350, no issue: an audit after #347): what a command places
  under a roof or a sloped ceiling stays under it. Runs take another way
  (`run_no_hidden_way`); devices stay under a knee wall or the eaves
  (`device_above_wall`, `device_above_ceiling`); ceiling devices are tilted
  to the slope and a fan hangs plumb on a rod; 3D framing stops under a
  sloped wall top; `furnish_room` keeps tall furniture out of the slopes; a
  wainscot follows the rake under a cap rail and a chair rail ends with a
  return. Tested on scratch homes only: nobody has asked the testing agent
  for a retest on the house yet, and `check_home` / `check_systems` may now
  report new findings there.
- **7.52.2** (#346, #347): a run split and joined again follows its devices;
  runs over a ceiling stay under the roof; `run_through_roof`. Retest lists
  are in the last comment of each issue. Tested on scratch homes only.
- **7.52.1**: a door lite that only grazes a row of panels shortens it.
  Checked on a scratch home only.
- **#310** (building systems, closed): the MCP half passed on the house. The
  half by hand was never checked by anyone: the five windows of
  Plan > Building systems, the boxes of the Systems table with their undo,
  the click on a switch in a 3D visit, and `highlight_circuit` on
  `get_plan_image`.

## Known and not done

Each of these is a candidate for an issue when it matters to the owner.

- **Slow first shadowed `get_3d_image`** (54 s on the house in #336). It
  draws from a second OpenGL context that loads a copy of the home. Only
  right-click > Screenshot here was made to use the view on screen. A fresh
  timing on the house was asked for and not given yet.
- **Railings** (#338): the handrail is a straight bar that ends in the
  newels, no easing or gooseneck; no railing continues along the upper
  floor; spiral and curved stairs are refused or partly handled; the
  handrail of `add_stairs` stairs and of the default catalog staircase can't
  be hidden alone. **Stair runner**: plain colour, the turn on a landing is
  two rectangles.
- **Doors and windows** (#338): beveled glass looks close to leaded glass;
  lites and sidelights for swing doors only; windows have no sill or casing;
  a door or window taller than its wall is built without a word
  (`door_through_roof` reports it afterwards).
- **Runs under roofs** (#347, #350): a vent pipe ends 60 cm above its wall
  whatever the roof; a window across two wall pieces is not seen by
  `run_through_opening`; stud blocking, `add_ceiling`, soffits and headers
  were not examined by the audit.
- **Devices and moldings under a slope** (#350): a device over a ridge or
  the break between a slope and a flat part stays level; the mount of a fan
  is a ball, not a canopy cut to the slope; a tilted device resized in the
  furniture dialog gets its size in the plan computed again; the return of
  a chair rail looks like a square end from the front; a window above the
  raked part of a wainscot cuts it as if it were at full height.
- **Building systems by hand**: no menu items for `reroute`,
  `migrate_low_voltage`, the stair commands or the door and window options;
  the strings of the newer windows are in English only; no highlight of a
  circuit in the 3D view; framing isn't in photos or prints.
- **Fences** (#336): a fence built earlier on the floor of a porch reads the
  terrain now and is reported as "ground changed" until it is rebuilt or
  given an `elevation`.
- **Housekeeping**: finished helper worktrees pile up under
  `.claude/worktrees` (ask the owner before removing them); the screenshots
  of `docs/GAME_MODE.md` are older than the current avatar.

## Recent releases

| Version | What |
|---|---|
| 7.52.3 | #350: devices, framing, furniture, moldings and runs kept under roofs and sloped ceilings |
| 7.52.2 | #346, #347: runs under roofs, split and join of runs |
| 7.52.1 | Door lite and grazed panels |
| 7.52.0 | #336 plug-in listeners, Screenshot here, fences; #338 door lites, round-top windows, railings and runners on any staircase |
| 7.51.1 | #335 acceptance findings of the building systems |
| 7.51.0 | Building systems: runs by hand, low voltage, studs, circuits, wall elevation editor |
| 7.50.0 | #325 the key of the virtual visit; the game view of the browser |
