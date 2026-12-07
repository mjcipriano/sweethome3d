# Changelog

## [7.52.3](https://github.com/mjcipriano/sweethome3d/compare/v7.52.2...v7.52.3) (2026-12-07)


### Bug Fixes

* a run lowered under a roof takes another way than across a window, and unfitted walls no longer hide a run above the roof ([2bbe348](https://github.com/mjcipriano/sweethome3d/commit/2bbe348d302dd6a32a6667e40d22d14142b17db8))
* a wainscot follows the rake of a wall under a cap rail, and a chair rail ends with a return ([9dc797b](https://github.com/mjcipriano/sweethome3d/commit/9dc797bc39fd24c2d9209a0e480c0245c9533835))
* devices stay under a knee wall, the eaves and a sloped or lowered ceiling, and check_systems tells the ones that don't ([8e1c3a8](https://github.com/mjcipriano/sweethome3d/commit/8e1c3a8efb95a25e575c6c5c67ab3f7e41aa9317))
* devices, framing, furniture and moldings stay under roofs and sloped ceilings, and runs take another way ([ec00188](https://github.com/mjcipriano/sweethome3d/commit/ec00188384244efca9ed3a7609e19148ed2c41c8))
* furnish_room keeps tall furniture out of the slopes, and check_home tells furniture above a sloped or lowered ceiling ([a10dde0](https://github.com/mjcipriano/sweethome3d/commit/a10dde0be6a6d505e6ee413e15d90e1554443933))
* moldings stop where their wall is lower than them, and curtain rods and valances stay under a slope ([bbcf559](https://github.com/mjcipriano/sweethome3d/commit/bbcf559e56e21d6e1d67bdb1c868d99c0f2ea95e))
* the devices of a ceiling that slopes lie on the slope, and a fan hangs plumb from it on a rod ([74702e6](https://github.com/mjcipriano/sweethome3d/commit/74702e693ee6faa75ec3ed976b3e7208bae4050a))
* the framing shown in 3D stops under the sloped top of a wall, and each wall is framed on its own level in the X-ray picture ([51f9739](https://github.com/mjcipriano/sweethome3d/commit/51f97399d2dc1a79685614931006779a48d737c0))

## [7.52.2](https://github.com/mjcipriano/sweethome3d/compare/v7.52.1...v7.52.2) (2026-12-07)


### Bug Fixes

* a run split and joined again follows its devices, and split_run and join_runs have a name in Undo ([4fcf5fb](https://github.com/mjcipriano/sweethome3d/commit/4fcf5fb1688453fcab8b4d17cf62f3173d0404cf)), closes [#346](https://github.com/mjcipriano/sweethome3d/issues/346)
* runs over the ceiling stay under the roof, and a run split and joined again follows its devices ([665bf8c](https://github.com/mjcipriano/sweethome3d/commit/665bf8c55da448932042171e136dd01df1ec182c))
* runs over the ceiling stay under the roof, and check_systems tells a run that comes out of it ([97254ca](https://github.com/mjcipriano/sweethome3d/commit/97254cac94856a83acee9831c18a9817fd47aa03)), closes [#347](https://github.com/mjcipriano/sweethome3d/issues/347)

## [7.52.1](https://github.com/mjcipriano/sweethome3d/compare/v7.52.0...v7.52.1) (2026-12-07)


### Bug Fixes

* a lite that only grazes a row of panels shortens it, and the answer tells the panels that gave way ([73891c6](https://github.com/mjcipriano/sweethome3d/commit/73891c6d1e4417161006cd49b680e76607eccb7f))
* a lite that only grazes a row of panels shortens it, and the answer tells the panels that gave way ([972d246](https://github.com/mjcipriano/sweethome3d/commit/972d246eaf946ed68b28c9533868c6c368e5cf0c)), closes [#338](https://github.com/mjcipriano/sweethome3d/issues/338)

## [7.52.0](https://github.com/mjcipriano/sweethome3d/compare/v7.51.1...v7.52.0) (2026-12-06)


### Features

* lites and sidelights in built doors, windows with a round top and grilles ([5de6551](https://github.com/mjcipriano/sweethome3d/commit/5de65514553feb04c4fc9d85641c527d09055f27))
* lites and sidelights in built doors, windows with a round top and grilles ([407dcef](https://github.com/mjcipriano/sweethome3d/commit/407dcefa05f24108b4b9b0a5444e107a6bb62d6a))
* railings and runners on any staircase, and stairs that miss their floor are reported ([dde4fd1](https://github.com/mjcipriano/sweethome3d/commit/dde4fd18dfb2e69be8f918ab91e548e5c3370a39))
* railings and runners on any staircase, hidden materials and the check of the height stairs climb ([f054f81](https://github.com/mjcipriano/sweethome3d/commit/f054f817e081e3bc30b018372404e38621d833cc)), closes [#338](https://github.com/mjcipriano/sweethome3d/issues/338)


### Bug Fixes

* fences stand on the terrain only, and a span that climbs is told ([796dc20](https://github.com/mjcipriano/sweethome3d/commit/796dc2090722645340da43dd3cd8a2e3b422020a)), closes [#336](https://github.com/mjcipriano/sweethome3d/issues/336)
* plug-in listeners that fail in the 3D view, Screenshot here, and fences on the terrain only ([3872d7c](https://github.com/mjcipriano/sweethome3d/commit/3872d7c711b1989765b8d7d32b9088e1f074b7ee))
* plug-in mouse listeners that fail in the 3D view are disabled, and Screenshot here answers at once ([94c514a](https://github.com/mjcipriano/sweethome3d/commit/94c514a3f9292d555a000619f1be632f31bcaabe)), closes [#336](https://github.com/mjcipriano/sweethome3d/issues/336)

## [7.51.1](https://github.com/mjcipriano/sweethome3d/compare/v7.51.0...v7.51.1) (2026-12-05)


### Bug Fixes

* cables that go up in a wall, studs behind a panel, old low voltage and lists of run points ([c2bdc82](https://github.com/mjcipriano/sweethome3d/commit/c2bdc828bf44abdf5519ab646788db10c715419e)), closes [#335](https://github.com/mjcipriano/sweethome3d/issues/335)
* the acceptance run of 7.51.0 - cables that go up in a wall, studs around a panel, old low-voltage devices, point lists of modify_run ([15094d7](https://github.com/mjcipriano/sweethome3d/commit/15094d799646b6dbca98ccb9241d0509dd2df6a1))

## [7.51.0](https://github.com/mjcipriano/sweethome3d/compare/v7.50.0...v7.51.0) (2026-12-05)


### Features

* a window that edits what is on and in a wall in elevation, and list_wall_items ([7418753](https://github.com/mjcipriano/sweethome3d/commit/7418753a59926da3f569b57c05470982e65cc93d))
* an elevation of a wall to place and move its devices, its studs and its blocking ([1a9be56](https://github.com/mjcipriano/sweethome3d/commit/1a9be5657b88cc047d0f0eb4a0ee97ca25883037))
* circuits, panels and devices edited by hand, and a circuit highlighted in the plan ([5d2ec39](https://github.com/mjcipriano/sweethome3d/commit/5d2ec39566aaba0d1a7561ede23d15af7ff9e9a9))
* runs drawn and edited by hand and by commands, and low voltage as systems of its own ([0bd596f](https://github.com/mjcipriano/sweethome3d/commit/0bd596f986afda71975d10ebb2e3097feab4b8d5))
* runs drawn and edited by hand, low voltage as systems of its own, and circuits, panels and devices edited in windows ([ed2fe2c](https://github.com/mjcipriano/sweethome3d/commit/ed2fe2c7b497c5933129ba787156fc09e8a450a2))
* the studs of walls kept as built, drawn in the plan and behind X-ray walls in the 3D view, with a form and a stud tool ([2466379](https://github.com/mjcipriano/sweethome3d/commit/246637921b97d919af817de87c81b3fba0319656))
* the studs of walls stored as built, shown in the plan and in the 3D view, with a form and a stud tool ([92fc784](https://github.com/mjcipriano/sweethome3d/commit/92fc78489588f034886900c2fedfab859c58cbc5))


### Bug Fixes

* a cable that goes up beside the doors of the upper level, runs named by their id when a device moves, and a directory label whose floor holds for all its parts ([5b646b0](https://github.com/mjcipriano/sweethome3d/commit/5b646b05d67992c97282e8bb967b7ef78b1e9b6b))
* a cable that goes up beside the doors of the upper level, runs named by their id when a device moves, and a directory label whose floor holds for all its parts ([193598e](https://github.com/mjcipriano/sweethome3d/commit/193598e3f8c5aab50156356cf3d27bb7dafcbad9)), closes [#328](https://github.com/mjcipriano/sweethome3d/issues/328)
* runs that share a wall drawn side by side in the plan, each picked by the line that is drawn ([9834bc9](https://github.com/mjcipriano/sweethome3d/commit/9834bc9976955146a1d1730f21f1dff87e00fdd0))

## [7.50.0](https://github.com/mjcipriano/sweethome3d/compare/v7.49.1...v7.50.0) (2026-12-04)


### Features

* a figure with a body that walks, runs, jumps and flies for the third person of the game mode, with shadows and a sky, and no coin hunt ([e273b14](https://github.com/mjcipriano/sweethome3d/commit/e273b140dca083d61b2e0563c57c7e72ba9614f1)), closes [#325](https://github.com/mjcipriano/sweethome3d/issues/325)
* a key of the virtual visit that opens doors, flips switches and cycles the states of what the visitor looks at ([b8603cb](https://github.com/mjcipriano/sweethome3d/commit/b8603cb62c6efefa603cf2522f674442d7737d51))
* a key of the virtual visit that opens the door, flips the switch, lights the light or changes the state of the piece the visitor looks at ([97d2cb1](https://github.com/mjcipriano/sweethome3d/commit/97d2cb183962995132bcc9f95fe00f182fff69be)), closes [#325](https://github.com/mjcipriano/sweethome3d/issues/325)
* the game mode of the visit gets x-ray, a map, night with the lights of the home, a flashlight, doors that open by themselves and a coin hunt ([40f4f4c](https://github.com/mjcipriano/sweethome3d/commit/40f4f4c12e6c8567422f123d189717f1f2639268)), closes [#325](https://github.com/mjcipriano/sweethome3d/issues/325)
* the pages of the visit show the piece that the key changed without loading the home again ([1100f62](https://github.com/mjcipriano/sweethome3d/commit/1100f6287838eb39f8119490b377524e236d04c9)), closes [#325](https://github.com/mjcipriano/sweethome3d/issues/325)

## [7.49.1](https://github.com/mjcipriano/sweethome3d/compare/v7.49.0...v7.49.1) (2026-12-04)


### Bug Fixes

* the acceptance run of 7.49.0 - a cable that goes around a vaulted room, a circuit that keeps its runs rather than a worse way, and a directory that changes the circuits of its spaces ([49a403f](https://github.com/mjcipriano/sweethome3d/commit/49a403f9a7f62f5399d0fce935abd0e05bfe335d)), closes [#322](https://github.com/mjcipriano/sweethome3d/issues/322)
* the acceptance run of 7.49.0 - cables around a vaulted room, and a directory that changes the circuits of its spaces ([ce14d70](https://github.com/mjcipriano/sweethome3d/commit/ce14d70f2d98133070317879fb9a00e96e20f524))

## [7.49.0](https://github.com/mjcipriano/sweethome3d/compare/v7.48.0...v7.49.0) (2026-12-04)


### Features

* a color and a line type for the runs of a layer of the building systems, layer changes that are undone, and no selection mark for what a layer hides in the plan ([c7ccf0d](https://github.com/mjcipriano/sweethome3d/commit/c7ccf0d2e4ab7770f90c20e677f213a260b63031))
* eave spans, layers of the building systems per view, wall elevations, device pictures, and the fixes of the 7.48.0 acceptance run ([dacba5a](https://github.com/mjcipriano/sweethome3d/commit/dacba5a36a8f87d408e951bd82e5f47d20ba1b3d))
* eave_spans - the eave of a roof that comes down along a part of an edge only ([7d9bcb9](https://github.com/mjcipriano/sweethome3d/commit/7d9bcb94402288028933044e1f6b7d2fc4257149))
* layers of the building systems shown in the plan or in the 3D view only, with their group in the Layers window, and outlet spacing around several corners ([ad54a0f](https://github.com/mjcipriano/sweethome3d/commit/ad54a0f49331efd17e2997f9d29e8773221ac56b))
* pictures of the 3D models of the devices in their palette ([ff8e718](https://github.com/mjcipriano/sweethome3d/commit/ff8e718eaa6b32d739df4d1937ad1562ba140c8f))
* the elevation of a side of a wall with its devices, the runs in it and its studs ([7b98b39](https://github.com/mjcipriano/sweethome3d/commit/7b98b39970d69cce0e725e44869722cd68c35e38))


### Bug Fixes

* the acceptance run of 7.48.0 - diagonal runs over a crawlspace and in an attic of a house with outdoor and empty levels, colors in modify_room, every shape in the help of create_furniture, and a note when the client keeps an old list of tools ([02f8c94](https://github.com/mjcipriano/sweethome3d/commit/02f8c9438c5d5c5e1cd507f2587f38e77cdf7ce1))

## [7.48.0](https://github.com/mjcipriano/sweethome3d/compare/v7.47.1...v7.48.0) (2026-12-03)


### Features

* building systems after a second real house - a delete that can be tried, runs inside upper floors and up risers, hot lines, heating equipment, a panel directory, X-ray pictures with framing, and runs that follow what moves ([cab81bd](https://github.com/mjcipriano/sweethome3d/commit/cab81bd94af214fe6dcb2fdd1ca50b0ea7a06e7b)), closes [#309](https://github.com/mjcipriano/sweethome3d/issues/309) [#314](https://github.com/mjcipriano/sweethome3d/issues/314) [#315](https://github.com/mjcipriano/sweethome3d/issues/315) [#310](https://github.com/mjcipriano/sweethome3d/issues/310)
* building systems after a second real house ([#314](https://github.com/mjcipriano/sweethome3d/issues/314), [#315](https://github.com/mjcipriano/sweethome3d/issues/315)), finishes ([#316](https://github.com/mjcipriano/sweethome3d/issues/316)), leftovers of [#309](https://github.com/mjcipriano/sweethome3d/issues/309) and part of [#310](https://github.com/mjcipriano/sweethome3d/issues/310) ([b9701f4](https://github.com/mjcipriano/sweethome3d/commit/b9701f44163d612d8e9b4ed04af7b9e305627974))


### Bug Fixes

* finishes of an upstairs - the eave height of one edge that stays, ceilings that follow the roof, the color of railing posts, bath accessories and a tint for textures ([33656fa](https://github.com/mjcipriano/sweethome3d/commit/33656fa82ee2d573f3bbe8e23de7cdf3bc73f615)), closes [#316](https://github.com/mjcipriano/sweethome3d/issues/316)

## [7.47.1](https://github.com/mjcipriano/sweethome3d/compare/v7.47.0...v7.47.1) (2026-12-03)


### Bug Fixes

* building systems after a real house - devices given by a point join their wall, room ceilings, heights outdoors, a layout that counts what a room has, runs that follow the walls, and loads told apart ([6b3c3dc](https://github.com/mjcipriano/sweethome3d/commit/6b3c3dc634514c6062bd9e0cc4d590a449aac579)), closes [#311](https://github.com/mjcipriano/sweethome3d/issues/311)
* building systems after a real house ([#311](https://github.com/mjcipriano/sweethome3d/issues/311)) ([70b59c5](https://github.com/mjcipriano/sweethome3d/commit/70b59c5de4b193876d2d5abc3f69a4e0444e1a44))

## [7.47.0](https://github.com/mjcipriano/sweethome3d/compare/v7.46.0...v7.47.0) (2026-12-03)


### Features

* building systems, part 1 - devices that follow their wall, circuits, panels and switched lights ([b7a6208](https://github.com/mjcipriano/sweethome3d/commit/b7a6208deb41738f8db372ef82d02b04cfd0677f))
* cables, pipes and ducts inside the walls, X-ray pictures, a materials schedule, counter outlets and a lock of the devices ([d814af6](https://github.com/mjcipriano/sweethome3d/commit/d814af6ce74a75fd90765fbb57b17775a16a75e1)), closes [#305](https://github.com/mjcipriano/sweethome3d/issues/305)
* device palette with click-to-place, plan presets, switch legs, circuit tags, legend, and switches clicked in a visit ([65c6b5e](https://github.com/mjcipriano/sweethome3d/commit/65c6b5e03681d362bc948242d7080d92e0d066b7)), closes [#305](https://github.com/mjcipriano/sweethome3d/issues/305)
* devices of the building systems - outlets and switches as the real thing that follow their wall, circuits, panels and switched lights ([e881c3a](https://github.com/mjcipriano/sweethome3d/commit/e881c3afbd7a77c1db65e885209c2ed8e4195c70)), closes [#305](https://github.com/mjcipriano/sweethome3d/issues/305)


### Bug Fixes

* ceiling slopes on hand-drawn rooms, finishes keep textures, downspouts end on a lower roof, partitions short of the ceiling ([76e21c1](https://github.com/mjcipriano/sweethome3d/commit/76e21c1166b9f7e15ea791f0d083e02cdb9e9890))
* ceiling slopes on rooms drawn by hand, finishes that keep textures, downspouts that end on a lower roof, partitions short of the ceiling ([88dc3bc](https://github.com/mjcipriano/sweethome3d/commit/88dc3bc7137077e1ccbe549b81ffbb83c76de82f))

## [7.46.0](https://github.com/mjcipriano/sweethome3d/compare/v7.45.0...v7.46.0) (2026-12-02)


### Features

* baseboards along the walls of rooms, panelled doors, and doors that go to the level of their wall ([dceb4af](https://github.com/mjcipriano/sweethome3d/commit/dceb4af76aade0cad5690ae799ab1148a2e6e541)), closes [#295](https://github.com/mjcipriano/sweethome3d/issues/295)
* baseboards, panelled, sliding, pocket, barn and bifold doors, and doors that go to the level of their wall ([89934fa](https://github.com/mjcipriano/sweethome3d/commit/89934fab32452b3b0b8c3dbd293c61333cacc4f5))
* material finishes (mirror, chrome, metals, glass) that the ray tracer reflects the home in ([7341d30](https://github.com/mjcipriano/sweethome3d/commit/7341d3089fedefa83e248726144af6d93437dcd3))
* materials take a finish - mirror, chrome, polished or brushed metal, glass - that the ray tracer reflects the home in ([ed96ecc](https://github.com/mjcipriano/sweethome3d/commit/ed96ecc6cd2cd3f8a613c9d4ce0135c9339092a6)), closes [#298](https://github.com/mjcipriano/sweethome3d/issues/298)
* sliding, pocket, barn and bifold doors, built at the size of their opening and fitted to their wall ([7c23034](https://github.com/mjcipriano/sweethome3d/commit/7c230343c6693732eeab1b8a3e1bef94420bc8da)), closes [#295](https://github.com/mjcipriano/sweethome3d/issues/295)


### Bug Fixes

* an open lathe or sweep is drawn on both its sides, and a picture can be a decal without a box ([41a5e6a](https://github.com/mjcipriano/sweethome3d/commit/41a5e6ae389317d92a0c656f1980ae6bdb067a5a)), closes [#297](https://github.com/mjcipriano/sweethome3d/issues/297)
* open lathes and sweeps are drawn on both sides; add_picture gets a decal mode ([222b518](https://github.com/mjcipriano/sweethome3d/commit/222b518c8761daa603b57516920aa294f60eb91f))

## [7.45.0](https://github.com/mjcipriano/sweethome3d/compare/v7.44.0...v7.45.0) (2026-12-02)


### Features

* a room takes a sloped ceiling of its own (ceiling_slopes) ([dbdae43](https://github.com/mjcipriano/sweethome3d/commit/dbdae43b6896821c044be1441c827fd9f529ccc8))
* a room takes a sloped ceiling of its own, for a knee wall under a roof that isn't modeled ([181af8a](https://github.com/mjcipriano/sweethome3d/commit/181af8a4daa117b877e2887907022cd40ab21ea5)), closes [#289](https://github.com/mjcipriano/sweethome3d/issues/289)
* an edge of a roof takes its own eave height (knee wall on one side) ([41b3cf5](https://github.com/mjcipriano/sweethome3d/commit/41b3cf50fb57741fd0f5c868a9e2050f5f2708b1))
* an edge of a roof takes its own eave height, for a roof that comes down to a knee wall on one side ([73af2c9](https://github.com/mjcipriano/sweethome3d/commit/73af2c94dd87807f3fb7aa325dda1f2a1a584b4c)), closes [#289](https://github.com/mjcipriano/sweethome3d/issues/289)


### Bug Fixes

* a catalog piece is found by the whole form a search prints ([e483d78](https://github.com/mjcipriano/sweethome3d/commit/e483d78895d0240a6418d34c3a2553583c47a021))
* a catalog piece is found by the whole form a search prints, name and handle between brackets ([208109f](https://github.com/mjcipriano/sweethome3d/commit/208109fb6e29e619829c11c79524b9872afbd811))
* textures wrap around curved parts, treatments are built at windows kept in the level under theirs ([818633c](https://github.com/mjcipriano/sweethome3d/commit/818633c7376583d9e24ee8025dbf3a31867c89ee)), closes [#288](https://github.com/mjcipriano/sweethome3d/issues/288)
* textures wrap around curved parts; treatments, move_to_level and check_home handle a window kept in the wrong level ([afaf272](https://github.com/mjcipriano/sweethome3d/commit/afaf2721ea10f97a5bba6d7c28865294ccf74be7))

## [7.44.0](https://github.com/mjcipriano/sweethome3d/compare/v7.43.0...v7.44.0) (2026-12-01)


### Features

* create_furniture builds smooth curved parts: sweep, lathe, torus, capsule, cushion, rounded edges ([af2438c](https://github.com/mjcipriano/sweethome3d/commit/af2438c3e604cecf3239693bded39901921f329c))
* create_furniture builds smooth curved parts: sweep, lathe, torus, capsule, cushion, rounded edges ([2098b79](https://github.com/mjcipriano/sweethome3d/commit/2098b79490cfbb80d5d19df32674325839044b6d)), closes [#284](https://github.com/mjcipriano/sweethome3d/issues/284)


### Bug Fixes

* blinds close, curtains hang in folds and span windows, unknown keys of treatments are refused ([f3d2b21](https://github.com/mjcipriano/sweethome3d/commit/f3d2b212dd57e59ba60a88e6b88267b32c8851b3))
* blinds close, curtains hang in folds and span windows, unknown keys of treatments are refused ([4105fa7](https://github.com/mjcipriano/sweethome3d/commit/4105fa76d498341e309ff38d026e619b7a3eab44)), closes [#283](https://github.com/mjcipriano/sweethome3d/issues/283)

## [7.43.0](https://github.com/mjcipriano/sweethome3d/compare/v7.42.1...v7.43.0) (2026-12-01)


### Features

* moldings of the walls of a room, window treatments, a level for created pieces, translucent parts ([f9156f2](https://github.com/mjcipriano/sweethome3d/commit/f9156f2d1bc8803914eaf0cf68e47a23fb2d00b7)), closes [#274](https://github.com/mjcipriano/sweethome3d/issues/274)
* moldings, window treatments, level for created pieces, translucent parts ([08de54a](https://github.com/mjcipriano/sweethome3d/commit/08de54afaaad375c664577502e91f0a31ce297a0))
* set_material makes a material of a model translucent with opacity ([b214500](https://github.com/mjcipriano/sweethome3d/commit/b2145009c50e4725f3965a1785f2c0839c83853e))
* set_material makes a material of a model translucent with opacity ([f7e6a7e](https://github.com/mjcipriano/sweethome3d/commit/f7e6a7ea605e0b8716cbce8623b71b745eafe27a)), closes [#274](https://github.com/mjcipriano/sweethome3d/issues/274)
* the moldings of a room are mitred at its corners ([3f1af6c](https://github.com/mjcipriano/sweethome3d/commit/3f1af6c43289f6abca8cab38bcc1b5b0227fc230)), closes [#274](https://github.com/mjcipriano/sweethome3d/issues/274)
* the Sketchfab token is typed in the application (Model libraries dialog) ([6992e28](https://github.com/mjcipriano/sweethome3d/commit/6992e28ffee361c9bd3edeb0c85da8745040da35))
* the user types the token of a model library in the application, where it is tested ([ffd10d4](https://github.com/mjcipriano/sweethome3d/commit/ffd10d4832a2b3a3359bc22fbd6ebb025d1f4817)), closes [#275](https://github.com/mjcipriano/sweethome3d/issues/275)


### Bug Fixes

* a file with two walls of the same id keeps its joins, and check_home follow-ups ([66e363a](https://github.com/mjcipriano/sweethome3d/commit/66e363a9c425648cd4ed7f74d7f67c0f648d5750))
* duplicate wall ids in a file keep their joins; check_home follow-ups ([#267](https://github.com/mjcipriano/sweethome3d/issues/267)) ([6604691](https://github.com/mjcipriano/sweethome3d/commit/6604691dc0822cc0d322efcb165dbe3ee71e0df8))
* mouse look snapping back when the pointer is recentered, with a navigation log ([53970e6](https://github.com/mjcipriano/sweethome3d/commit/53970e62ef67204238274d7bcaa6f1903814b494))
* search_catalog matches words not letters; modify_wall moves an end with its joins; mulled dormer windows ([689c640](https://github.com/mjcipriano/sweethome3d/commit/689c640b03f88eab4dc182ab791301eed04f0edc))
* search_catalog matches words, not letters; modify_wall moves an end with its joins; mulled dormer windows ([d075bfb](https://github.com/mjcipriano/sweethome3d/commit/d075bfba255951716d8a0d2b3a0a5c12c0bb33b3))
* the mouse look doesn't take the pointer brought back to the center for a move, and logs its moves ([5f4bee0](https://github.com/mjcipriano/sweethome3d/commit/5f4bee058c644b28a5c039c8af7663e3a63c1244)), closes [#271](https://github.com/mjcipriano/sweethome3d/issues/271)

## [7.42.1](https://github.com/mjcipriano/sweethome3d/compare/v7.42.0...v7.42.1) (2026-11-30)


### Bug Fixes

* mouse look after full screen, smoother pointer capture, screenshots copied to the clipboard ([2e427e8](https://github.com/mjcipriano/sweethome3d/commit/2e427e84c5c33207cb58e4a7e8598e3390da8c8c))
* mouse look after the 3D view was full screen, smoother pointer capture, screenshots copied to the clipboard ([1de4931](https://github.com/mjcipriano/sweethome3d/commit/1de493194a6831a53bb99324f412591ea4d54990))

## [7.42.0](https://github.com/mjcipriano/sweethome3d/compare/v7.41.0...v7.42.0) (2026-11-30)


### Features

* 3D view on the whole screen, and a minimap of the visitor's level during a virtual visit ([08941b9](https://github.com/mjcipriano/sweethome3d/commit/08941b9b713cc1f90f80bd15d1a7997ee9c1ab05))
* adopt_roof replaces a roof made of catalog pieces by a roof that the checks measure ([f9ada7c](https://github.com/mjcipriano/sweethome3d/commit/f9ada7cbbc2ea8d3dd6e204ea4cbd27bab949515))
* adopt_roof replaces a roof made of catalog pieces by an add_roof roof ([caf74ff](https://github.com/mjcipriano/sweethome3d/commit/caf74ff224facb8f065814c0ee63dda0a95069de))
* check_home finds open roof ends, roofs at ceiling height in a room and ceilings that pass a wall ([0cd5e07](https://github.com/mjcipriano/sweethome3d/commit/0cd5e07974b00fcad80ac2d510feefd5dcd63bdd))
* check_home finds open roof ends, roofs at ceiling height in a room, ceilings that pass a wall ([ca1593f](https://github.com/mjcipriano/sweethome3d/commit/ca1593f5c79801d8ba2613c3703e2eff23f38b2d))
* check_home finds the line between two rooms drawn a hair apart (ceiling_seam) ([7b19089](https://github.com/mjcipriano/sweethome3d/commit/7b190899eaa99b0c5fcff637ff991d57e0532f2f))
* check_home finds the line between two rooms drawn a hair apart, and fix_home joins them ([e96ef04](https://github.com/mjcipriano/sweethome3d/commit/e96ef04ed3b7020cc2dbab9cf13db0ec8526b287)), closes [#252](https://github.com/mjcipriano/sweethome3d/issues/252)
* check_home finds the line between walls of two levels in line, and the sweep looks at each open roof end ([0084d6e](https://github.com/mjcipriano/sweethome3d/commit/0084d6ed9214c24d7837c528d62dd56ccb4e54e4))
* located screenshots of the 3D view (camera and item under the pointer kept with the picture) ([1532cc9](https://github.com/mjcipriano/sweethome3d/commit/1532cc9faa1e76cbc436c226529299feb82b6f1a))
* located screenshots of the 3D view, kept with their camera and what was under the pointer ([bcf0e6a](https://github.com/mjcipriano/sweethome3d/commit/bcf0e6a560db7b81bff2eb8cf0da9cb5d6282cc8)), closes [#254](https://github.com/mjcipriano/sweethome3d/issues/254)
* options of located screenshots and of the map of the virtual visit ([1872cd8](https://github.com/mjcipriano/sweethome3d/commit/1872cd854b865b2849362f344bbdea2bb588a14c))
* options of located screenshots and of the virtual visit map ([8f99f75](https://github.com/mjcipriano/sweethome3d/commit/8f99f75343e5bfc4d5e8f00b39ab4a3ebf463a10))
* the 3D view on the whole screen, and a map of the level of the visitor during a virtual visit ([cb6f23f](https://github.com/mjcipriano/sweethome3d/commit/cb6f23fd08541996afb7c3fb1d32b1298bf70076)), closes [#255](https://github.com/mjcipriano/sweethome3d/issues/255)
* wall_seam between levels, and the sweep looks at each open roof end ([b247348](https://github.com/mjcipriano/sweethome3d/commit/b247348a7b6e6ba3174ee863140ded0e32ea1dac))


### Bug Fixes

* check_home drops false alarms on enclosed cavities, balconies and painted dormer sides, and sees alcoves ([13a1cad](https://github.com/mjcipriano/sweethome3d/commit/13a1cad3d0ad33058b9859370f21f0728c076c6a))
* check_home false alarms (enclosed cavities, balconies, painted dormer sides), sweep camera and alcoves ([f588f96](https://github.com/mjcipriano/sweethome3d/commit/f588f9616c4529ef9734a6d60eeafaa23d08fbb2))
* fit_walls_to_roof only raises taller walls, split_wall bands and ids, roof ends closed at clipping walls ([b89ca0a](https://github.com/mjcipriano/sweethome3d/commit/b89ca0a1200e6c3c24401804140babefcccd145b))
* fit_walls_to_roof only raises taller walls, split_wall shares bands, roofs closed at the walls that cut them ([da55850](https://github.com/mjcipriano/sweethome3d/commit/da55850c8dae6ad477b3d3ad1c8663df3d6a215b))

## [7.41.0](https://github.com/mjcipriano/sweethome3d/compare/v7.40.0...v7.41.0) (2026-11-30)


### Features

* check_home and its visual sweep find see-through openings ([c8c6190](https://github.com/mjcipriano/sweethome3d/commit/c8c619095b5ca912b67a3cadd542f6a139ccf38e))
* check_home finds open sides of rooms, rooms that overlap and slots between walls ([85f3107](https://github.com/mjcipriano/sweethome3d/commit/85f31072d92ba8b4d676e4de085da18970fc685c))
* the visual sweep finds the outside seen where no door nor window opens ([02ec970](https://github.com/mjcipriano/sweethome3d/commit/02ec970ea2be097ed030a170b3faf3e54bb5369c))


### Bug Fixes

* a roof and its dormers are closed under their valleys ([c33b41e](https://github.com/mjcipriano/sweethome3d/commit/c33b41e55c06c8a24e12c80a62a40e0aefb1ed20)), closes [#246](https://github.com/mjcipriano/sweethome3d/issues/246)
* add_wall honors its level, fix_home keeps the walls of a corner on their line ([89f7d28](https://github.com/mjcipriano/sweethome3d/commit/89f7d28772af688aa132b5de2c2f88b6b2b753ae)), closes [#246](https://github.com/mjcipriano/sweethome3d/issues/246)
* roof valleys closed under dormers, add_wall level, corner joins and T-junctions ([2d31c77](https://github.com/mjcipriano/sweethome3d/commit/2d31c770438b347befadc9d5f817c328eab4e15e))
* the application renews the program that clients launch ([007e32f](https://github.com/mjcipriano/sweethome3d/commit/007e32fe75463289314d655b631fe79fd5363459))
* the application renews the program that clients launch ([e12fae3](https://github.com/mjcipriano/sweethome3d/commit/e12fae35f8ce8560c6e39e26e63a18b32182c2bc)), closes [#244](https://github.com/mjcipriano/sweethome3d/issues/244)

## [7.40.0](https://github.com/mjcipriano/sweethome3d/compare/v7.39.0...v7.40.0) (2026-11-30)


### Features

* gates that follow the slope of the ground ([cbe03ac](https://github.com/mjcipriano/sweethome3d/commit/cbe03ac25622e2b4c7ae1ecb8b3a819414365a1b))
* gates that follow the slope of the ground ([37aefa9](https://github.com/mjcipriano/sweethome3d/commit/37aefa9f3bfe60a52f6fed5d7dfadd04f8819bf8)), closes [#239](https://github.com/mjcipriano/sweethome3d/issues/239)


### Bug Fixes

* the front wall and the cheeks of a dormer meet at its corners ([4090fc5](https://github.com/mjcipriano/sweethome3d/commit/4090fc5cd2f9da70a41905f44e5cdd30304f740c))
* the front wall and the cheeks of a dormer meet at its corners ([4be3ad4](https://github.com/mjcipriano/sweethome3d/commit/4be3ad41715e6ce735deb352223f672e14a761b7)), closes [#240](https://github.com/mjcipriano/sweethome3d/issues/240)

## [7.39.0](https://github.com/mjcipriano/sweethome3d/compare/v7.38.0...v7.39.0) (2026-11-30)


### Features

* every version runs from the same program path ([329a11c](https://github.com/mjcipriano/sweethome3d/commit/329a11c25299afce7e3210987f21d9050b1896a9)), closes [#236](https://github.com/mjcipriano/sweethome3d/issues/236)


### Bug Fixes

* a save that the system refuses tells why and names the program to allow ([b9a48dd](https://github.com/mjcipriano/sweethome3d/commit/b9a48ddaf8a91df44606a78bd3d89110cfe218cc)), closes [#235](https://github.com/mjcipriano/sweethome3d/issues/235)
* check_home false alarms on doors between jambs, bay roofs, dormers and fireplaces ([91d18f8](https://github.com/mjcipriano/sweethome3d/commit/91d18f8cd402d36cb6b467ca40b952aad6226679)), closes [#235](https://github.com/mjcipriano/sweethome3d/issues/235)
* check_home false alarms, fix_home passes, refused saves; one program path for every version ([5ad30df](https://github.com/mjcipriano/sweethome3d/commit/5ad30df9d9c87f64fac1be31460107fe3be3a993))

## [7.38.0](https://github.com/mjcipriano/sweethome3d/compare/v7.37.0...v7.38.0) (2026-11-29)


### Features

* a hole cut in a roof by the opening of a piece follows that opening ([62e31a7](https://github.com/mjcipriano/sweethome3d/commit/62e31a7a109bfc548556d5aef6140c00ec8f66dd)), closes [#218](https://github.com/mjcipriano/sweethome3d/issues/218)
* holes of roofs follow the piece that cut them, and the right-click menus offer the opening of stairs ([02c532e](https://github.com/mjcipriano/sweethome3d/commit/02c532e04bf4170eefb396f2bc1be61bbfff10d6))
* the right-click menus of a piece offer the opening of stairs ([78a94e4](https://github.com/mjcipriano/sweethome3d/commit/78a94e490be814217e16e8d98e254c5c0e9c1ee7)), closes [#218](https://github.com/mjcipriano/sweethome3d/issues/218)

## [7.37.0](https://github.com/mjcipriano/sweethome3d/compare/v7.36.0...v7.37.0) (2026-11-29)


### Features

* a ceiling without room can follow the height of the ceiling of a room ([24a3547](https://github.com/mjcipriano/sweethome3d/commit/24a3547b157d62aa06446efc2567581aa03173bd)), closes [#217](https://github.com/mjcipriano/sweethome3d/issues/217)
* a furniture state can tilt the piece, with the pitch and the roll it adds ([3d5dbac](https://github.com/mjcipriano/sweethome3d/commit/3d5dbacabbc22f9adc1ce65db0143d3dd78fe9cd)), closes [#219](https://github.com/mjcipriano/sweethome3d/issues/219)
* a piece can cut several volumes, each with its outline, its heights and what it cuts ([66149c8](https://github.com/mjcipriano/sweethome3d/commit/66149c8d37aecd1bd1e865219a93b8a8976155ee)), closes [#218](https://github.com/mjcipriano/sweethome3d/issues/218)
* check_home finds the gaps between ceilings that show the roof, and fix_home closes them ([446f2ce](https://github.com/mjcipriano/sweethome3d/commit/446f2ce25dbc38bf1877b9aa95f4f482fa9194fe)), closes [#217](https://github.com/mjcipriano/sweethome3d/issues/217)
* check_home finds unjoined wall ends, stale joins, wall tops in floors, pieces through ceilings and decks, railings over no floor and doors above the floor ([5ccc07c](https://github.com/mjcipriano/sweethome3d/commit/5ccc07cc1295127e69b6b78b3c32da6bb591ec45))
* check_home reports rooms that stop short of a slanted wall, and names the suspect crossings ([40a5166](https://github.com/mjcipriano/sweethome3d/commit/40a51661072b1d1f0fe022af5672803cc498de5c)), closes [#221](https://github.com/mjcipriano/sweethome3d/issues/221)
* check_home reports the ceilings under a roof that leave slits over low walls, and fix_home builds them again ([cdec8f0](https://github.com/mjcipriano/sweethome3d/commit/cdec8f096a1eecfc235584fdada116662d908d53))
* check_home reports the dormers that open on a room whose floor stops short of them ([244ca58](https://github.com/mjcipriano/sweethome3d/commit/244ca58cd6096f4d45e779783806cdcedebf3623)), closes [#221](https://github.com/mjcipriano/sweethome3d/issues/221)
* check_home reports the finishes of walls that stop above or under the line of a lower roof ([ae62c7e](https://github.com/mjcipriano/sweethome3d/commit/ae62c7e17b3ad58da04ca3730001463a8ec1423e)), closes [#221](https://github.com/mjcipriano/sweethome3d/issues/221)
* check_home reports the roofs whose downspouts were placed under the corners of their overhang, and fix_home builds them again ([6bc0bf2](https://github.com/mjcipriano/sweethome3d/commit/6bc0bf2cac7a142bca0c734a8d30ab54f37d1526)), closes [#221](https://github.com/mjcipriano/sweethome3d/issues/221)
* check_home reports walls under ceilings, floors over tall rooms and trees in rooms ([1333ac4](https://github.com/mjcipriano/sweethome3d/commit/1333ac471312c89eadd7576846d6944d5daddf8b)), closes [#221](https://github.com/mjcipriano/sweethome3d/issues/221)
* check_home with visual looks at each room in pictures and reports the sky, a roof or a floor underside that shows ([df01a7e](https://github.com/mjcipriano/sweethome3d/commit/df01a7eb07eb45ee751db9ff88cb963da80d57f1)), closes [#221](https://github.com/mjcipriano/sweethome3d/issues/221)
* dialogs for the place of a furniture state and for the opening of stairs ([4f19dc7](https://github.com/mjcipriano/sweethome3d/commit/4f19dc7b1211b043c618dc91bf33b42d136e3148))
* each state of a piece keeps what it cuts in floors and ceilings ([1fd8aaf](https://github.com/mjcipriano/sweethome3d/commit/1fd8aaf26263967083e5832bafa29edc46553cc6))
* fit_walls_to_roof and the wall_above_roof check work on auto_roof roofs, convert_roof makes one editable ([9e33998](https://github.com/mjcipriano/sweethome3d/commit/9e3399846a4daa90c7f5aa46e2f1844d0d7b8d86))
* follow-ups to the review of [#216](https://github.com/mjcipriano/sweethome3d/issues/216)-[#224](https://github.com/mjcipriano/sweethome3d/issues/224), with the eight PRs merged together ([fb0f6cf](https://github.com/mjcipriano/sweethome3d/commit/fb0f6cf065a75307a773a9dc93b032f968ef3d5c))
* furniture libraries keep the heights and the volumes that a piece cuts ([96164f8](https://github.com/mjcipriano/sweethome3d/commit/96164f8e23e2fcc8c822c1399d06d28735d830e9)), closes [#218](https://github.com/mjcipriano/sweethome3d/issues/218)
* furniture states can move, raise and turn the piece ([8e92c98](https://github.com/mjcipriano/sweethome3d/commit/8e92c98d1021b4964f593e9a3321661139ab1ccc)), closes [#219](https://github.com/mjcipriano/sweethome3d/issues/219)
* get_plan_image draws the ceilings of a level by height, with the gaps between them in red ([9039e47](https://github.com/mjcipriano/sweethome3d/commit/9039e479256b614381cf1bb1d22640b90158f606)), closes [#217](https://github.com/mjcipriano/sweethome3d/issues/217)
* get_plan_image draws the openings that stairs cut in the floors ([c2a7ec0](https://github.com/mjcipriano/sweethome3d/commit/c2a7ec0dd80d998e9cbc528168aded821ecc4c0a)), closes [#218](https://github.com/mjcipriano/sweethome3d/issues/218)
* headroom lists every room, with the distance from its ceiling to the roof or the floor above ([27478b0](https://github.com/mjcipriano/sweethome3d/commit/27478b09c9da7919f6884d4978212701639a931e)), closes [#222](https://github.com/mjcipriano/sweethome3d/issues/222)
* remove_wall_part keeps the wall above an opening as a header ([2999ac3](https://github.com/mjcipriano/sweethome3d/commit/2999ac3159135deee9bd4a955a0d0d2461a6973d)), closes [#224](https://github.com/mjcipriano/sweethome3d/issues/224)
* remove_wall_part opens a wall under a door, over its width ([4f874ed](https://github.com/mjcipriano/sweethome3d/commit/4f874ed913c5968197f1468acc56811d46da141a)), closes [#224](https://github.com/mjcipriano/sweethome3d/issues/224)
* roofs take holes, and set_cutout cuts the roofs over an opening ([18f14bb](https://github.com/mjcipriano/sweethome3d/commit/18f14bb759e345ca8be6493231c8d07f5a36ded8)), closes [#218](https://github.com/mjcipriano/sweethome3d/issues/218)
* set_cutout computes the opening of stairs from the headroom over their steps, and check_home reports steps without headroom ([c64fbad](https://github.com/mjcipriano/sweethome3d/commit/c64fbadf9bf1de2852271224e5eccd2f7e3f68ca)), closes [#218](https://github.com/mjcipriano/sweethome3d/issues/218)
* set_cutout limits the heights between which a piece cuts, and what it cuts ([d71bea2](https://github.com/mjcipriano/sweethome3d/commit/d71bea298873239fac6edb33aae56fe2c252b45c)), closes [#218](https://github.com/mjcipriano/sweethome3d/issues/218)
* set_cutout sets the opening that stairs cut in the floors above them ([3ff5df0](https://github.com/mjcipriano/sweethome3d/commit/3ff5df016e67384265c8db05d750caeb9e73970d)), closes [#218](https://github.com/mjcipriano/sweethome3d/issues/218)
* split_wall, remove_wall_part and join_walls ([78d7f19](https://github.com/mjcipriano/sweethome3d/commit/78d7f196215a002ba52f768e6c5da46ac1583f5f)), closes [#224](https://github.com/mjcipriano/sweethome3d/issues/224)
* the opening of stairs can be an outline drawn in the plan and selected with them ([108ed78](https://github.com/mjcipriano/sweethome3d/commit/108ed7887722cce4524618aa1df93973dfd9d3de)), closes [#218](https://github.com/mjcipriano/sweethome3d/issues/218)
* the plan of a level draws the openings that stairs cut in its floor ([c017121](https://github.com/mjcipriano/sweethome3d/commit/c0171215bd81cf1cb4bbce1778511a5f2cf37249)), closes [#218](https://github.com/mjcipriano/sweethome3d/issues/218)
* the visual sweep looks at the home from its sides and reports the sides of walls indoors seen from outside ([8e22fc7](https://github.com/mjcipriano/sweethome3d/commit/8e22fc7e86e36141b93e29748dbba96f44e9135e)), closes [#221](https://github.com/mjcipriano/sweethome3d/issues/221)


### Bug Fixes

* a ceiling that follows the roof is closed down to the walls that stop a little under it ([734ec86](https://github.com/mjcipriano/sweethome3d/commit/734ec86f7cf0d838c3a98d80e430673a24d23fb0)), closes [#222](https://github.com/mjcipriano/sweethome3d/issues/222)
* answers of the MCP tools that misled during a review of a home ([445381a](https://github.com/mjcipriano/sweethome3d/commit/445381adffea66e628610431f7d4ab92958f38b2)), closes [#222](https://github.com/mjcipriano/sweethome3d/issues/222)
* identify passes through the faces that aren't drawn, and a picture tells when its camera stands in an item ([bc14861](https://github.com/mjcipriano/sweethome3d/commit/bc1486127920ccfc408f03865a4e249b974f66f6)), closes [#222](https://github.com/mjcipriano/sweethome3d/issues/222)
* set_camera aims the 3D view like the camera of get_3d_image ([a873e24](https://github.com/mjcipriano/sweethome3d/commit/a873e24d872f76f5eaba7e7348578d280da5f5c7)), closes [#216](https://github.com/mjcipriano/sweethome3d/issues/216)
* the dormer check looks at the rooms of the level the dormer opens on, and at connected parts without floor ([f7a2471](https://github.com/mjcipriano/sweethome3d/commit/f7a2471d89a5e5a5f40967311dbdb2c3080cfa27)), closes [#221](https://github.com/mjcipriano/sweethome3d/issues/221)
* the downspouts of a roof with an overhang come down against its walls, not under the corner of the overhang ([46d9d0f](https://github.com/mjcipriano/sweethome3d/commit/46d9d0f13ec867d85aea919e77e38e01c6a560f0)), closes [#222](https://github.com/mjcipriano/sweethome3d/issues/222)


### Performance Improvements

* the visual sweep draws nothing and identifies pixels through trees of shapes and triangles, with a quality option ([c394c99](https://github.com/mjcipriano/sweethome3d/commit/c394c991d289683dfd7c24db70aadc7bb2f827a6)), closes [#221](https://github.com/mjcipriano/sweethome3d/issues/221)

## [7.36.0](https://github.com/mjcipriano/sweethome3d/compare/v7.35.0...v7.36.0) (2026-11-29)


### Features

* public key that checks the signature of releases ([2b93dab](https://github.com/mjcipriano/sweethome3d/commit/2b93dabb0e058829c3bf4fbaee44d8799b480067))
* public key that checks the signature of releases, so app_update can install them ([7cdb66f](https://github.com/mjcipriano/sweethome3d/commit/7cdb66fa97adba8f12d13ae187d0c0aeb34e0596))

## [7.35.0](https://github.com/mjcipriano/sweethome3d/compare/v7.34.2...v7.35.0) (2026-11-29)


### Features

* Claude can launch, restart and update Sweet Home 3D (supervisor in the MCP bridge) ([702bd57](https://github.com/mjcipriano/sweethome3d/commit/702bd57358a2fbcaee8b317a3bf8ec5b00c2d01e))
* Claude can launch, restart and update Sweet Home 3D (supervisor in the MCP bridge) ([b2ffe58](https://github.com/mjcipriano/sweethome3d/commit/b2ffe58ef4c5f62493c18bce3385a6f7044783b0)), closes [#209](https://github.com/mjcipriano/sweethome3d/issues/209)
* furniture states - several models or poses per piece, switchable ([03c61d0](https://github.com/mjcipriano/sweethome3d/commit/03c61d0b7df72adebf89c71bedb21224c9d42515))
* furniture states - several models or poses per piece, switched by set_state ([7e2bce7](https://github.com/mjcipriano/sweethome3d/commit/7e2bce706139de66d39b9edf91378675aa369841)), closes [#208](https://github.com/mjcipriano/sweethome3d/issues/208)
* install for automatic updates, permissions kept across restarts, signed release checksums ([2a2ad63](https://github.com/mjcipriano/sweethome3d/commit/2a2ad63a371513903003bf597d779da0f01139a0)), closes [#209](https://github.com/mjcipriano/sweethome3d/issues/209)
* State menu for furniture, joints of models with one rail, states guide ([186e6c3](https://github.com/mjcipriano/sweethome3d/commit/186e6c37a33afef87cc4e5262d521b6020bc39f0)), closes [#208](https://github.com/mjcipriano/sweethome3d/issues/208)


### Bug Fixes

* check_home compares furniture with the ceiling of its room, not with the height of its level ([b9fde4d](https://github.com/mjcipriano/sweethome3d/commit/b9fde4df9b8960e8fc7c53a1b72f25d7b6a2e9de)), closes [#207](https://github.com/mjcipriano/sweethome3d/issues/207)
* furniture checked against its room's ceiling; window layout no longer saved from a minimized window ([bf6a963](https://github.com/mjcipriano/sweethome3d/commit/bf6a9630c4d8db153d60df13fd936326ddb692fc))
* window layout isn't recorded from a minimized or squeezed window, and bad saved layouts are repaired ([7d6cbfb](https://github.com/mjcipriano/sweethome3d/commit/7d6cbfbd9298f30c5cd3df2a67bf986978237fd4)), closes [#206](https://github.com/mjcipriano/sweethome3d/issues/206)

## [7.34.2](https://github.com/mjcipriano/sweethome3d/compare/v7.34.1...v7.34.2) (2026-11-28)


### Bug Fixes

* check_home leaves out wall sides in another wall, at the end of a cavity and behind knee walls under a roof ([be06206](https://github.com/mjcipriano/sweethome3d/commit/be062063b68c7c2b8997845d8b35fb5c48466840)), closes [#203](https://github.com/mjcipriano/sweethome3d/issues/203)
* check_home leaves out wall sides nobody sees (stub in a wall, end of a cavity, knee wall under a roof) ([98cb2ea](https://github.com/mjcipriano/sweethome3d/commit/98cb2eabcb9a5426dba8043c566ce46f54308e29))

## [7.34.1](https://github.com/mjcipriano/sweethome3d/compare/v7.34.0...v7.34.1) (2026-11-28)


### Bug Fixes

* ask the focus again for the view when its window gets the keyboard back late ([c1238cb](https://github.com/mjcipriano/sweethome3d/commit/c1238cb1228811b7df14d44029c8d52fb20c5f79))
* check_home doesn't report porches, taller walls, hidden sides and walls inside two-story spaces ([50d1ade](https://github.com/mjcipriano/sweethome3d/commit/50d1ade9dd97d839438898b7b4cbb1940d015671)), closes [#199](https://github.com/mjcipriano/sweethome3d/issues/199)
* dormers kept on clipped roofs, gable roofs clipped by rooms, clip edges that keep the shape ([995927f](https://github.com/mjcipriano/sweethome3d/commit/995927fc9f4b6f148112a0f02227c36a080eaa11)), closes [#199](https://github.com/mjcipriano/sweethome3d/issues/199)
* finishes that a room sees, rooms drawn beyond their walls, neighbors of deleted walls, walls of a taller part beside a roof ([d45638f](https://github.com/mjcipriano/sweethome3d/commit/d45638f60f41598ae14c8cd36eaf31a11beb0c7c))
* keep the keyboard after a dialog that gives the focus to one of its fields ([5730700](https://github.com/mjcipriano/sweethome3d/commit/573070011ffc4ef4e60e20ae9a8f7418579cb308)), closes [#200](https://github.com/mjcipriano/sweethome3d/issues/200)
* keyboard lost after a dialog, and the defects found on a real house with 7.34.0 ([127ff07](https://github.com/mjcipriano/sweethome3d/commit/127ff0741d8b86c9e1532e4629a54e386457ad0f))
* modify_wall changes nothing when it fails, finishes stop under roofs of any kind, identify names the finish drawn ([42bd044](https://github.com/mjcipriano/sweethome3d/commit/42bd0447b70e87c7e4875bd0410460847776082b))
* rooms opened to the level above, ceilings, headers and room inspection on a real house ([5445d79](https://github.com/mjcipriano/sweethome3d/commit/5445d797414b69d455ade8b968d89ed4893c2432))
* the line of modify_room that marks rooms outdoor, put back in its place after the merge ([503f2b2](https://github.com/mjcipriano/sweethome3d/commit/503f2b24fb9e767b99ff0faaf157c0893dcdf929))

## [7.34.0](https://github.com/mjcipriano/sweethome3d/compare/v7.33.1...v7.34.0) (2026-11-25)


### Features

* ceiling height per room, level height without moving walls, and open_to_above ([ac76086](https://github.com/mjcipriano/sweethome3d/commit/ac7608682d86b5be00b8bde8fa8f0abb1bfb885e))
* change the finish of one area of the ground and keep its grading when the ground is rebuilt ([3bbe215](https://github.com/mjcipriano/sweethome3d/commit/3bbe2153801bbe55baa5c58affedc94b84f4e512)), closes [#196](https://github.com/mjcipriano/sweethome3d/issues/196)
* check_home reports what shows in 3D, and fix_home repairs it ([5536c41](https://github.com/mjcipriano/sweethome3d/commit/5536c413f258c12ced6cc9939d54e3c98c04df73)), closes [#196](https://github.com/mjcipriano/sweethome3d/issues/196)
* commands for modeling a real house (issue [#196](https://github.com/mjcipriano/sweethome3d/issues/196)) ([c4d2868](https://github.com/mjcipriano/sweethome3d/commit/c4d2868fc454bb16f5ccb285fcc949e53bb71867))
* find and import 3D models of online libraries, with their credits ([b5ad6d1](https://github.com/mjcipriano/sweethome3d/commit/b5ad6d18a3aef789dc1c699e94d48a1f74deddfb)), closes [#196](https://github.com/mjcipriano/sweethome3d/issues/196)
* identify items in 3D pictures, draw saved versions, inspect rooms and scratch homes for MCP clients ([5b33245](https://github.com/mjcipriano/sweethome3d/commit/5b33245bb50b744cb97e35d95af1f372858d38fb))
* import glTF and GLB models, with options to simplify, turn, recolor and place them, and preview_model ([af5a44e](https://github.com/mjcipriano/sweethome3d/commit/af5a44ed52d9c8877de09c2a9e338094aae67d28)), closes [#196](https://github.com/mjcipriano/sweethome3d/issues/196)
* paint walls from their rooms, finishes by height, wall openings, headers and railings ([98a8b0b](https://github.com/mjcipriano/sweethome3d/commit/98a8b0b04078ef7545da3ca4618aa965380b4a15))
* repair roofs that come into a room, overlook railings built by add_railing, reference of the new commands ([56ab644](https://github.com/mjcipriano/sweethome3d/commit/56ab644c1590c2482d572d7be0b2e82821392a16))
* roofs clipped at taller walls, gutters by edge and span, dormers that stay in place ([e8bb024](https://github.com/mjcipriano/sweethome3d/commit/e8bb0244b5313c2808c3c2c2b5f417955579ad4e))


### Bug Fixes

* defects found by building a two-story house with the new commands together ([7571814](https://github.com/mjcipriano/sweethome3d/commit/7571814deea8840e3036cdaa3100058fe6fba8c4))
* modify_room keeps a ceiling height given with a wall color ([287814b](https://github.com/mjcipriano/sweethome3d/commit/287814b56b0d1c647b1985da99380d1d82ae6316))

## [7.33.1](https://github.com/mjcipriano/sweethome3d/compare/v7.33.0...v7.33.1) (2026-11-25)


### Bug Fixes

* capture the mouse pointer during mouse look ([5f9a97d](https://github.com/mjcipriano/sweethome3d/commit/5f9a97d2b098b56125745843f0dee0a5d7d30356))
* keep MCP pictures working with plug-in image writers and refuse calls meant for another home ([f0b008b](https://github.com/mjcipriano/sweethome3d/commit/f0b008b867ba1de8b403cede6f0582c9bf528734)), closes [#192](https://github.com/mjcipriano/sweethome3d/issues/192) [#193](https://github.com/mjcipriano/sweethome3d/issues/193)
* MCP pictures with plug-in image writers, calls meant for another home, mouse capture in mouse look ([7d0f050](https://github.com/mjcipriano/sweethome3d/commit/7d0f0503bbbb1e963918f50b95dae186c689dcc3))

## [7.33.0](https://github.com/mjcipriano/sweethome3d/compare/v7.32.1...v7.33.0) (2026-11-24)


### Features

* 3D view moved as in other 3D programs, and a smooth virtual visit with mouse look ([88c8062](https://github.com/mjcipriano/sweethome3d/commit/88c80628159312d15c820bf47422081c2b4644ca))
* 3D view moved as in other 3D programs, and a smooth virtual visit with mouse look ([299aa68](https://github.com/mjcipriano/sweethome3d/commit/299aa6808e60f1d0dd56429c9a911b0db1428c33))

## [7.32.1](https://github.com/mjcipriano/sweethome3d/compare/v7.32.0...v7.32.1) (2026-11-24)


### Bug Fixes

* generated trees with clusters of real size, open crowns and limbs that show ([0060f4f](https://github.com/mjcipriano/sweethome3d/commit/0060f4f3d2af5fe4a8591ed6bd740340ce47628d))
* generated trees with clusters of real size, open crowns, limbs that show and colors that keep their hue ([ed2bb66](https://github.com/mjcipriano/sweethome3d/commit/ed2bb666d6b549612c5508a27a13c23e638d0479))

## [7.32.0](https://github.com/mjcipriano/sweethome3d/compare/v7.31.0...v7.32.0) (2026-11-24)


### Features

* tree impostors, generated models kept on disk, plants drawn from the top in the plan ([2e58258](https://github.com/mjcipriano/sweethome3d/commit/2e5825827238845fbb9d484448b44649d163bcac))
* tree impostors, generated models kept on disk, plants drawn from the top in the plan ([c554fd0](https://github.com/mjcipriano/sweethome3d/commit/c554fd0867ea43e012a0ddd8bb73746208a565ec))

## [7.31.0](https://github.com/mjcipriano/sweethome3d/compare/v7.30.1...v7.31.0) (2026-11-24)


### Features

* natural generated trees with branches, leaf cards, bark and catalog models ([718d8d3](https://github.com/mjcipriano/sweethome3d/commit/718d8d3603adad66f26b8b763198599e7daa7115)), closes [#181](https://github.com/mjcipriano/sweethome3d/issues/181)
* natural generated trees, and fixes for replaced furniture and gate checks ([2c58ea3](https://github.com/mjcipriano/sweethome3d/commit/2c58ea3cad62c508ab6679c96cfb5f2f347caff5))


### Bug Fixes

* replaced furniture stays outdoors, gates open in to what a fence encloses, catalog trees block by their trunk ([a775047](https://github.com/mjcipriano/sweethome3d/commit/a775047ffd0cde54b516fd18fcd6678646bb4fc8)), closes [#179](https://github.com/mjcipriano/sweethome3d/issues/179) [#180](https://github.com/mjcipriano/sweethome3d/issues/180)

## [7.30.1](https://github.com/mjcipriano/sweethome3d/compare/v7.30.0...v7.30.1) (2026-11-24)


### Bug Fixes

* duplicates by height, pieces within the walls, size in plan, last id, occluders of a 3D view ([4458b8b](https://github.com/mjcipriano/sweethome3d/commit/4458b8b27dba32388b7afb1295aa5008aec0c4de)), closes [#143](https://github.com/mjcipriano/sweethome3d/issues/143) [#144](https://github.com/mjcipriano/sweethome3d/issues/144) [#169](https://github.com/mjcipriano/sweethome3d/issues/169) [#170](https://github.com/mjcipriano/sweethome3d/issues/170) [#171](https://github.com/mjcipriano/sweethome3d/issues/171) [#176](https://github.com/mjcipriano/sweethome3d/issues/176)
* fence checks, gate places, lengths with gates and named fence materials ([a6a748a](https://github.com/mjcipriano/sweethome3d/commit/a6a748ae77186ea6901d30d8247852b796a88302)), closes [#140](https://github.com/mjcipriano/sweethome3d/issues/140) [#141](https://github.com/mjcipriano/sweethome3d/issues/141) [#142](https://github.com/mjcipriano/sweethome3d/issues/142) [#145](https://github.com/mjcipriano/sweethome3d/issues/145) [#146](https://github.com/mjcipriano/sweethome3d/issues/146) [#147](https://github.com/mjcipriano/sweethome3d/issues/147) [#148](https://github.com/mjcipriano/sweethome3d/issues/148) [#149](https://github.com/mjcipriano/sweethome3d/issues/149) [#150](https://github.com/mjcipriano/sweethome3d/issues/150) [#173](https://github.com/mjcipriano/sweethome3d/issues/173)
* GIS imports around the home, the lot among parcels, building heights, the USGS basemap and photo poses ([51d0254](https://github.com/mjcipriano/sweethome3d/commit/51d02549b9e6acc0ebc6c1ff004904a442620a15)), closes [#135](https://github.com/mjcipriano/sweethome3d/issues/135) [#136](https://github.com/mjcipriano/sweethome3d/issues/136) [#137](https://github.com/mjcipriano/sweethome3d/issues/137) [#151](https://github.com/mjcipriano/sweethome3d/issues/151) [#152](https://github.com/mjcipriano/sweethome3d/issues/152) [#153](https://github.com/mjcipriano/sweethome3d/issues/153) [#154](https://github.com/mjcipriano/sweethome3d/issues/154) [#155](https://github.com/mjcipriano/sweethome3d/issues/155) [#156](https://github.com/mjcipriano/sweethome3d/issues/156)
* help text of shift_terrain, add_steps_on_slope and the tools of the MCP server ([75e251b](https://github.com/mjcipriano/sweethome3d/commit/75e251b8ed251a1d419ae95f92db0eb8a1c49e03)), closes [#172](https://github.com/mjcipriano/sweethome3d/issues/172)
* plant names, forest density, growth, deck stairs, shed doors, pool ground and context detail ([7180781](https://github.com/mjcipriano/sweethome3d/commit/7180781bad9d1225d54f640a6ce1c7a0f248808c)), closes [#133](https://github.com/mjcipriano/sweethome3d/issues/133) [#157](https://github.com/mjcipriano/sweethome3d/issues/157) [#158](https://github.com/mjcipriano/sweethome3d/issues/158) [#159](https://github.com/mjcipriano/sweethome3d/issues/159) [#160](https://github.com/mjcipriano/sweethome3d/issues/160) [#161](https://github.com/mjcipriano/sweethome3d/issues/161) [#162](https://github.com/mjcipriano/sweethome3d/issues/162) [#163](https://github.com/mjcipriano/sweethome3d/issues/163) [#174](https://github.com/mjcipriano/sweethome3d/issues/174) [#175](https://github.com/mjcipriano/sweethome3d/issues/175) [#172](https://github.com/mjcipriano/sweethome3d/issues/172)
* terrain edges, areas and reseating, LiDAR trees, site report and exports ([cfd9e18](https://github.com/mjcipriano/sweethome3d/commit/cfd9e182d78ce1f6dd169ddd1bb7ae94f8020ee3)), closes [#134](https://github.com/mjcipriano/sweethome3d/issues/134) [#138](https://github.com/mjcipriano/sweethome3d/issues/138) [#139](https://github.com/mjcipriano/sweethome3d/issues/139) [#164](https://github.com/mjcipriano/sweethome3d/issues/164) [#165](https://github.com/mjcipriano/sweethome3d/issues/165) [#166](https://github.com/mjcipriano/sweethome3d/issues/166) [#167](https://github.com/mjcipriano/sweethome3d/issues/167) [#168](https://github.com/mjcipriano/sweethome3d/issues/168)
* the 44 issues of the 7.30.0 site and connector test report ([2bb54ce](https://github.com/mjcipriano/sweethome3d/commit/2bb54cebcf648d5130e909083a31a4c26db7f3b9))

## [7.30.0](https://github.com/mjcipriano/sweethome3d/compare/v7.29.0...v7.30.0) (2026-11-24)


### Features

* fence style library with gates, placement helpers, checks and quantities, and built-in help ([31b92e9](https://github.com/mjcipriano/sweethome3d/commit/31b92e9e01e6c6c1ae5761810f9e7b9c25a6b8a0))
* geotagged photos placed in the plan, viewpoints from photos, and places found from two photos ([90352f6](https://github.com/mjcipriano/sweethome3d/commit/90352f6dfe51c8bec8d96cadc457084969235382))
* GeoTIFF and LAS files for the ground, trees found in a point cloud, terrain patches and slope alignment ([bbc415f](https://github.com/mjcipriano/sweethome3d/commit/bbc415fb011de83f465de5c4219663beb32c7c8b))
* GIS file imports, OpenStreetMap, and web sources for elevation, parcels and aerial pictures ([be99e58](https://github.com/mjcipriano/sweethome3d/commit/be99e581b6fe6fb29cf3760ff36a304104665644))
* ground from a raster or a file, up to 100000 points, grading commands and terrain measures ([68145da](https://github.com/mjcipriano/sweethome3d/commit/68145da2afdab8d9bf85e68ab575497ddf1223c6))
* modify_furniture, results by command, find_duplicates, find_floating and more criteria for where ([2c3dbb4](https://github.com/mjcipriano/sweethome3d/commit/2c3dbb4329e79c057f0e39030ec67c9b91143a40))
* outdoor structures, site items, retaining walls that cut the ground, and neighbor buildings ([2a2aec4](https://github.com/mjcipriano/sweethome3d/commit/2a2aec45b158376a70434ff2e228eeaa56496afb))
* pictures without trees or tagged items, site report, GeoJSON export of the site and geo_to_plan ([dc1b54f](https://github.com/mjcipriano/sweethome3d/commit/dc1b54f5b47f363b2d2ab1bced98a3c570f7aacd))
* plan pictures with layers, glTF export, sun date for 3D pictures, site diff of versions and optimize_models ([d5ca228](https://github.com/mjcipriano/sweethome3d/commit/d5ca2284d03fde83e096adea0e8ad48286ea54a1))
* site and landscape commands from the connector spec ([bfe24ab](https://github.com/mjcipriano/sweethome3d/commit/bfe24ab0da3a6bbae37e9e46b172c11dcab29f32))
* trees and shrubs built from a species, with seasons, growth, lists and forests ([8b3031b](https://github.com/mjcipriano/sweethome3d/commit/8b3031b6f1233b2ce2dd34f7e258c8a168e1ccdc))

## [7.29.0](https://github.com/mjcipriano/sweethome3d/compare/v7.28.2...v7.29.0) (2026-11-23)


### Features

* hours of sun map, pictures of the day and of the year, and sun place checked against the GPS position of the home ([a6ff6d0](https://github.com/mjcipriano/sweethome3d/commit/a6ff6d05c03dc802ccf1db7ad436a15ed86694d8))
* MCP tools for the sun study window, its animations and day or year pictures ([684d2fe](https://github.com/mjcipriano/sweethome3d/commit/684d2fea62c817b59be28ef7ffa94ed6f3ba0520))
* sun study with exact sun position, calendar and sliders, and false colors of the light level ([864fc64](https://github.com/mjcipriano/sweethome3d/commit/864fc64237e440a8e8ab813f570dff6ed9084b20))
* sun study with exact sun position, calendar and sliders, and false colors of the light level ([f7eacc3](https://github.com/mjcipriano/sweethome3d/commit/f7eacc3d3af4573b66c34b379d01c2fe412f6980))

## [7.28.2](https://github.com/mjcipriano/sweethome3d/compare/v7.28.1...v7.28.2) (2026-11-22)


### Bug Fixes

* window shrunk to its title bar buttons when leaving the maximized state ([118f5d2](https://github.com/mjcipriano/sweethome3d/commit/118f5d228c7e96162e3c374e9c12dcf06bd15b97))
* window shrunk to its title bar buttons when leaving the maximized state ([c051d97](https://github.com/mjcipriano/sweethome3d/commit/c051d9749b6b2ca3389c976277bf98f71ed0bc1e))

## [7.28.1](https://github.com/mjcipriano/sweethome3d/compare/v7.28.0...v7.28.1) (2026-11-21)


### Bug Fixes

* in-app help, assistant examples and MCP instructions describe the 7.28 menus and tools ([ecc0490](https://github.com/mjcipriano/sweethome3d/commit/ecc0490cafca5f41e8db7831a39ea8eee924f8ad))

## [7.28.0](https://github.com/mjcipriano/sweethome3d/compare/v7.27.0...v7.28.0) (2026-11-21)


### Features

* agent control (versions, saving, exports, history) and garden, schedules, sun, elevations ([862de32](https://github.com/mjcipriano/sweethome3d/commit/862de32376eb3b2c693897b2d9a955afb266a6a2))
* elevation pictures from the 3D models with dimensions ([4732944](https://github.com/mjcipriano/sweethome3d/commit/4732944001aec826a9bebcadbcb1866db911ef56))
* garden commands and automatic room furnishing ([e3415d9](https://github.com/mjcipriano/sweethome3d/commit/e3415d994254fac2ff7458f3502693b3b5467594))
* group, align, distribute, mirror, lock and measure commands ([b4160a6](https://github.com/mjcipriano/sweethome3d/commit/b4160a61d1e737f2add8e9fdd78dbefd3471ebe9))
* lights, sun by date and time in the 3D view, doors that open and model materials ([0b54efa](https://github.com/mjcipriano/sweethome3d/commit/0b54efaed07122427ccd32054c96afe70077f96c))
* MCP tools for versions, saving, homes, exports, history, hand changes and notes ([ab1e8af](https://github.com/mjcipriano/sweethome3d/commit/ab1e8affe3e66a4578ccbce797f4112c2c094355))
* menu items for the new commands, and a reorganized menu bar ([8fade56](https://github.com/mjcipriano/sweethome3d/commit/8fade56e50572c01baee202c40ad16216f7e8f0f))
* schedules, symbols, framing estimate, and prices per room with openings deducted ([8fb64ca](https://github.com/mjcipriano/sweethome3d/commit/8fb64ca30c56da011e1b20ddd8781a6e233fb0be))

## [7.27.0](https://github.com/mjcipriano/sweethome3d/compare/v7.26.0...v7.27.0) (2026-11-21)


### Features

* one-key standard views of the house and sideways moves of the 3D view ([cff5f1b](https://github.com/mjcipriano/sweethome3d/commit/cff5f1ba457709d618389ac566fed5c9f7dc1fa2))
* one-key standard views of the house and sideways moves of the 3D view ([2d24661](https://github.com/mjcipriano/sweethome3d/commit/2d2466106a18ec71bc18cac4867461b5543fd21a))
* site lines, georeference, roof and dormer edits, and MCP connector fixes ([d61a32c](https://github.com/mjcipriano/sweethome3d/commit/d61a32cc24863d7a24615497f8f918be063f652f))
* site lines, georeference, roof and dormer edits, and MCP connector fixes ([b5cfe24](https://github.com/mjcipriano/sweethome3d/commit/b5cfe2404057924374f872dadd8463fccef434eb))

## [7.26.0](https://github.com/mjcipriano/sweethome3d/compare/v7.25.0...v7.26.0) (2026-11-20)


### Features

* slabs walked at their slope, ground that follows the rooms, offline 3D pages ([6484bb1](https://github.com/mjcipriano/sweethome3d/commit/6484bb16439e36759c972251ca6a68417096b985))
* walk on the ground in game mode and VR, real shapes in elevation drawings ([740ec76](https://github.com/mjcipriano/sweethome3d/commit/740ec76096cd95a7cc8ef5106b805ac3e3425563))


### Bug Fixes

* ground open under rooms, outdoor pieces in check_home, style floor textures, roofs and ground in game mode ([67eea8c](https://github.com/mjcipriano/sweethome3d/commit/67eea8c048f044fadbcd469f093ad9005ad1a767))

## [7.25.0](https://github.com/mjcipriano/sweethome3d/compare/v7.24.0...v7.25.0) (2026-11-20)


### Features

* model a whole house through the MCP server without helper levels ([950d604](https://github.com/mjcipriano/sweethome3d/commit/950d6045b8de4548208bbbd1bdeb7ee73ce2d45d))
* model a whole house through the MCP server without helper levels ([ed83fa4](https://github.com/mjcipriano/sweethome3d/commit/ed83fa4480a466c727e52c9e11560eb36c9bd050))
* persistent ids, level, wall, slab, terrain and roof commands for the MCP server ([6acce68](https://github.com/mjcipriano/sweethome3d/commit/6acce68fd20bd7f5232cae28d6dcfd927a4722d7))


### Bug Fixes

* check_home doesn't report the window of a dormer as out of a wall ([7ce5282](https://github.com/mjcipriano/sweethome3d/commit/7ce5282587b4520c52a9ffebf624f34d8d5fc588))

## [7.24.0](https://github.com/mjcipriano/sweethome3d/compare/v7.23.1...v7.24.0) (2026-11-19)


### Features

* MCP pictures drawn by the OpenGL renderer, from chosen views ([6884402](https://github.com/mjcipriano/sweethome3d/commit/6884402b9af0fbc9981430cb070ce9ecea391305))
* MCP pictures drawn by the OpenGL renderer, from chosen views ([840ae3b](https://github.com/mjcipriano/sweethome3d/commit/840ae3bffecc1a2ee24397e31132134f6ee87c98))
* modify_room MCP command, get_home filters and stale id errors ([f4c0c22](https://github.com/mjcipriano/sweethome3d/commit/f4c0c22a6541828bc5cfbf06e7cc5d7e1772f376))
* modify_room MCP command, get_home filters and stale id errors ([7f6c497](https://github.com/mjcipriano/sweethome3d/commit/7f6c4973f1961828adc3fece87e7c27846bee6f7))

## [7.23.1](https://github.com/mjcipriano/sweethome3d/compare/v7.23.0...v7.23.1) (2026-11-18)


### Bug Fixes

* menus and 3D view lost with the modern theme and the OpenGL renderer ([ac26476](https://github.com/mjcipriano/sweethome3d/commit/ac26476ac498775688692b5f9fdbd4a5d171fadc))
* menus and 3D view lost with the modern theme and the OpenGL renderer ([f8761d6](https://github.com/mjcipriano/sweethome3d/commit/f8761d67549c1322000191138bad31077f0c790d))

## [7.23.0](https://github.com/mjcipriano/sweethome3d/compare/v7.22.0...v7.23.0) (2026-11-18)


### Features

* heavy furniture models display their reduced version automatically ([f5d5a97](https://github.com/mjcipriano/sweethome3d/commit/f5d5a97abda5c0701c2d6473d2308d21c1fcfa9c))
* heavy furniture models display their reduced version automatically ([bef434f](https://github.com/mjcipriano/sweethome3d/commit/bef434fd78630cc374733443dafd9700e712c445))
* OpenGL renderer draws in its own thread, with lamps, shadows and images ([4e78513](https://github.com/mjcipriano/sweethome3d/commit/4e78513dd14d0f12a257fd69c8fb21502297efa0))
* OpenGL renderer draws in its own thread, with lamps, shadows and images ([e5c02e2](https://github.com/mjcipriano/sweethome3d/commit/e5c02e259f56ea7810929c625aa563dea497fed0))
* optional OpenGL renderer for the 3D view ([dfb3d92](https://github.com/mjcipriano/sweethome3d/commit/dfb3d928d33b3a3ed237a6bba676b71b9c28d421))
* optional OpenGL renderer for the 3D view ([d88aefe](https://github.com/mjcipriano/sweethome3d/commit/d88aefebf29110671d0d0a4f0a605bbd67c8f3eb))


### Bug Fixes

* complete images, no wait on worker threads and antialiasing by default ([8dfbc26](https://github.com/mjcipriano/sweethome3d/commit/8dfbc2699eab318ffa65c110179f347124260d1e))


### Performance Improvements

* furniture models are prepared before being attached to the 3D scene ([98c2a50](https://github.com/mjcipriano/sweethome3d/commit/98c2a503ea82cbe457548186829abc248488e68c))
* furniture models are prepared before being attached to the 3D scene ([8c1327a](https://github.com/mjcipriano/sweethome3d/commit/8c1327a0eaffc704204304ca54e6773282e849a8))

## [7.22.0](https://github.com/mjcipriano/sweethome3d/compare/v7.21.0...v7.22.0) (2026-11-16)


### Features

* exported web folders are viewed without installing a web server ([17e50cf](https://github.com/mjcipriano/sweethome3d/commit/17e50cf7407d8658f35cdeb21be40c0498b79dfa))
* exported web folders are viewed without installing a web server ([2ce9fcc](https://github.com/mjcipriano/sweethome3d/commit/2ce9fcce3f8233dce43f82dca105deefcd0b2109))

## [7.21.0](https://github.com/mjcipriano/sweethome3d/compare/v7.20.0...v7.21.0) (2026-11-16)


### Features

* game mode - walk, jump, climb and fly in the home, open doors, break things ([6df4b3f](https://github.com/mjcipriano/sweethome3d/commit/6df4b3f825edd9331e76cf080d0f452982b6e07f))
* game mode - walk, jump, climb and fly in the home, open doors, break things ([52da941](https://github.com/mjcipriano/sweethome3d/commit/52da941df648d428fb20d1d3884ffe68c0c3d2a7))
* review notes pinned to walls, furniture and rooms, read by Claude ([119af5a](https://github.com/mjcipriano/sweethome3d/commit/119af5ac6cd608e63a0f69d040fb16f1b08af11f))
* review notes pinned to walls, furniture and rooms, read by Claude ([bb349c6](https://github.com/mjcipriano/sweethome3d/commit/bb349c6a327688fd1f1da127ae3de77bd96ab8c5))

## [7.20.0](https://github.com/mjcipriano/sweethome3d/compare/v7.19.0...v7.20.0) (2026-11-16)


### Features

* budget from unit prices, versions of a home, elevation drawings ([b136315](https://github.com/mjcipriano/sweethome3d/commit/b13631588f0bbffcdcf9110c741ed77b3902026a))
* budget, versions, elevations, spiral stairs, 360 panorama, doll house display ([41629f3](https://github.com/mjcipriano/sweethome3d/commit/41629f34b83d1dbcca9ace44447b334d4d358c51))
* design tools from a gap analysis against comparable programs ([d41f051](https://github.com/mjcipriano/sweethome3d/commit/d41f051b4c6a899b2e868aa295f64bd8158f458c))
* design tools from a gap analysis against comparable programs ([9692a75](https://github.com/mjcipriano/sweethome3d/commit/9692a75e5b16ef5be47d8f3910c23d857369d960))
* fast zoom and zoom buttons for the 3D view, standard views, room dimensions ([6f6d960](https://github.com/mjcipriano/sweethome3d/commit/6f6d9603c1a9baa4a067612bafad796164233beb))
* fast zoom and zoom buttons for the 3D view, standard views, room dimensions ([d59bf10](https://github.com/mjcipriano/sweethome3d/commit/d59bf10eff68266da8e0c29b3dbd9f41b54e319a))
* spiral stairs, walkable catalog staircases, 360 degree panorama, doll house display ([349a71d](https://github.com/mjcipriano/sweethome3d/commit/349a71da890b7bf5b56aa9821340a78a171df154))
* tags and layers for furniture, and furniture made by the assistant ([95024df](https://github.com/mjcipriano/sweethome3d/commit/95024dfa0a741117122343cbc9c8ac3125dd7db6))
* tags and layers for furniture, and furniture made by the assistant ([9fca338](https://github.com/mjcipriano/sweethome3d/commit/9fca338ccfb628f291f655e69ec49878a51489dd))


### Bug Fixes

* **mcp:** register the bridge in the settings folder Claude Desktop really reads under Windows ([b535a0e](https://github.com/mjcipriano/sweethome3d/commit/b535a0eb5750658a220f8067d1078f117de24d6c))
* **mcp:** register the bridge in the settings folder Claude Desktop really reads under Windows ([a996fe0](https://github.com/mjcipriano/sweethome3d/commit/a996fe037263bf41e18a654b35fd5a1c71f5edf6))
* **webxr:** build the preview into the application and merge its meshes ([98af686](https://github.com/mjcipriano/sweethome3d/commit/98af686fef88ac1e1abe86ece5b6457065fb1fbb))
* **webxr:** build the preview into the application and merge its meshes ([81fa444](https://github.com/mjcipriano/sweethome3d/commit/81fa4449134772115d717e47e92c56afae1f05fd))
* **webxr:** draw only what is in sight in VR and log the visit of a headset ([d1e5c0e](https://github.com/mjcipriano/sweethome3d/commit/d1e5c0ea5b9b4b462652bbb0dfd679282a48ad0c))
* **webxr:** draw only what is in sight in VR and log the visit of a headset ([a67fd9e](https://github.com/mjcipriano/sweethome3d/commit/a67fd9e07cc8d68e795dcdf49b33ff6e6d86afcd))
* **webxr:** keep the mesh arrays on a computer, whose graphics may be created again when VR starts ([be250a4](https://github.com/mjcipriano/sweethome3d/commit/be250a4d097ec11fc4fd3dee1435e8e4c1b203b1))
* **webxr:** keep the same port for headsets and explain a blocked connection ([6867467](https://github.com/mjcipriano/sweethome3d/commit/6867467d7c7a5e3da1eb95c8de0c8a671500ca55))
* **webxr:** keep the same port for headsets and explain a blocked connection ([1b9db9e](https://github.com/mjcipriano/sweethome3d/commit/1b9db9e5f8e91d02da525a6d3807a74f8ab9000e))
* **webxr:** start VR on the graphics card of the headset and report each step ([03efa6d](https://github.com/mjcipriano/sweethome3d/commit/03efa6d57bae5a57cd9da1315b152221a496decc))
* **webxr:** start VR on the graphics card of the headset and report each step ([03e7b78](https://github.com/mjcipriano/sweethome3d/commit/03e7b7815be44e13678793f6f022e92646a254b3))

## [7.19.0](https://github.com/mjcipriano/sweethome3d/compare/v7.18.0...v7.19.0) (2026-11-14)


### Features

* **mcp:** bridge program and one-click connection for Claude Desktop and Claude Code ([8838c2e](https://github.com/mjcipriano/sweethome3d/commit/8838c2ea7a56d0be7449911b3001c902e99d618b))
* **mcp:** bridge program and one-click connection for Claude Desktop and Claude Code ([98defa8](https://github.com/mjcipriano/sweethome3d/commit/98defa8df0550326bd46b51a0dd31be4a6e520ae))

## [7.18.0](https://github.com/mjcipriano/sweethome3d/compare/v7.17.0...v7.18.0) (2026-11-14)


### Features

* **ai:** L and U stairs with handrails, walkable stairs in VR, level moves, floor plan image and quantities report ([f529789](https://github.com/mjcipriano/sweethome3d/commit/f52978974e85980ed7ccae46d01612f535e77ff4))
* **ai:** L and U stairs with handrails, walkable stairs in VR, level moves, floor plan image and quantities report ([3af0c8d](https://github.com/mjcipriano/sweethome3d/commit/3af0c8d738f41198971105086cb7e38d55d082f4))

## [7.17.0](https://github.com/mjcipriano/sweethome3d/compare/v7.16.0...v7.17.0) (2026-11-13)


### Features

* **ai:** auto roof, rooms with walls, levels, textures, home check and repair for the assistant and MCP ([a79cf11](https://github.com/mjcipriano/sweethome3d/commit/a79cf1197fd77cc6381f7ad860cc0e51fee7db59))
* **ai:** auto roof, rooms with walls, levels, textures, home check and repair for the assistant and MCP ([f28758c](https://github.com/mjcipriano/sweethome3d/commit/f28758c595e68318be23484c3c20e760c5f5eff9))
* **ai:** stairs, picture furniture, model and texture import, Blender export and pictures for the assistant ([324897b](https://github.com/mjcipriano/sweethome3d/commit/324897b87ea05c36558cf6b711aa58d3974dc2fc))
* **ai:** stairs, picture furniture, model and texture import, Blender export and pictures for the assistant ([ed5b7d0](https://github.com/mjcipriano/sweethome3d/commit/ed5b7d07c9eb47e6fc3f9779bcd1f10d8d259957))

## [7.16.0](https://github.com/mjcipriano/sweethome3d/compare/v7.15.0...v7.16.0) (2026-11-13)


### Features

* **ai:** local MCP server so Claude can read and edit the open home ([9db997b](https://github.com/mjcipriano/sweethome3d/commit/9db997ba5973ce029a13f88b13cf4c4b824366d0))
* **ai:** MCP server for Claude, plus the review follow-ups ([3cf4792](https://github.com/mjcipriano/sweethome3d/commit/3cf47920a76941c5e66dc8677e127a25f9b3ec86))
* **vr:** life-size WebXR walk-through for Quest with collisions, doorways, teleport and levels ([c2e50a7](https://github.com/mjcipriano/sweethome3d/commit/c2e50a757308f6f2f9410e36bb345b789fbef7de))
* **vr:** life-size WebXR walk-through with wall collisions, doorways, teleport and levels ([f16af55](https://github.com/mjcipriano/sweethome3d/commit/f16af55abc03821696a61a34669d07762b2c91db))


### Bug Fixes

* **ai:** harden assistant undo, ids, parsing, streaming and cancellation ([3a2ed00](https://github.com/mjcipriano/sweethome3d/commit/3a2ed0021c6e6380d06ace5ecf934b5249d2891c))
* **io:** read opened homes from a private copy so saving over them keeps contents ([8b6f7a5](https://github.com/mjcipriano/sweethome3d/commit/8b6f7a583ed71b8940716ba1c6fdc601e476444d))
* plan repaint validity, LOD robustness, undoable visibility and review cleanups ([a25a984](https://github.com/mjcipriano/sweethome3d/commit/a25a984a6e8ec8b75f619d7581ce4459623da08d))
* save-over content corruption, faster home loading, assistant and WebXR hardening ([fa6bfc6](https://github.com/mjcipriano/sweethome3d/commit/fa6bfc63c8a344f60cf2fd7fc81ba92a04498615))
* undoable reduced detail, LOD pruning on save, assistant id snapshots and API key handling ([24ddd4f](https://github.com/mjcipriano/sweethome3d/commit/24ddd4f4cde9320b3150ff535421f5ecf7598275))
* **vr:** stop previous WebXR previews, stream files and tighten path checks ([a0999b6](https://github.com/mjcipriano/sweethome3d/commit/a0999b6850c68626088aa0e50aadd57cd6f5b72f))


### Performance Improvements

* **io:** verify home content digests in parallel while loading ([47101cf](https://github.com/mjcipriano/sweethome3d/commit/47101cf18b936b20be2780a45d088616929bc214))

## [7.15.0](https://github.com/mjcipriano/sweethome3d/compare/v7.14.0...v7.15.0) (2026-06-13)


### Features

* **ai:** phase 4a - catalog grounding, search_catalog and safety limits ([e5eb49e](https://github.com/mjcipriano/sweethome3d/commit/e5eb49ec0e70536170eb43ee6ec03114e028dc68))
* **ai:** phase 4a - catalog grounding, search_catalog and safety limits ([d307f8c](https://github.com/mjcipriano/sweethome3d/commit/d307f8ccc59622016cac2de0e69011b7f23b47fc))
* **ai:** phase 4b - reduce_detail/restore_detail commands ([0bdc750](https://github.com/mjcipriano/sweethome3d/commit/0bdc7504639dbafd610b3098118feffa9c4ca3e4))
* **ai:** phase 4b - reduce_detail/restore_detail commands ([faf5bef](https://github.com/mjcipriano/sweethome3d/commit/faf5bef08dd0ede635ace0d35ad95abd2c40582e))
* **vr:** Quest 2 / SteamVR access to the WebXR preview plugin ([cc53ea5](https://github.com/mjcipriano/sweethome3d/commit/cc53ea566b3f54b18cc1c51d03d61feaea17563a))
* **vr:** Quest 2 / SteamVR access to the WebXR preview plugin ([d59be75](https://github.com/mjcipriano/sweethome3d/commit/d59be75f00918c74fc1ed873ff225d05d5e111ba))


### Performance Improvements

* **3d:** declare writable appearance capabilities infrequent to fix render-bin scans ([dc7fbee](https://github.com/mjcipriano/sweethome3d/commit/dc7fbee32843d8de195cf949ede15b0446b839db))
* **3d:** declare writable appearance capabilities infrequent to fix render-bin scans ([6dd1dc6](https://github.com/mjcipriano/sweethome3d/commit/6dd1dc6deba80cc2ad6e0d4796bc27a8b206d74c))

## [7.14.0](https://github.com/mjcipriano/sweethome3d/compare/v7.13.0...v7.14.0) (2026-06-10)


### Features

* AI design assistant phase 3 - modify/delete, agentic loop, streaming ([cc5408b](https://github.com/mjcipriano/sweethome3d/commit/cc5408bfec38c04a13dc35264468c9692c6e3e85))
* **ai:** phase 3a - modify and delete existing items ([2d3712c](https://github.com/mjcipriano/sweethome3d/commit/2d3712c9cdf86eb01fa9e8d6484d316e81cd6f57))
* **ai:** phase 3b/3c - agentic multi-step loop and streaming replies ([8275c35](https://github.com/mjcipriano/sweethome3d/commit/8275c35c756799168f38fd34d88918b1cf6eeda7))

## [7.8.0-beta.3](https://github.com/mjcipriano/sweethome3d/compare/v7.7.0-beta.3...v7.8.0-beta.3) (2026-06-08)


### Features

* add Visible On / Visible Off to furniture table right-click menu ([067f0a2](https://github.com/mjcipriano/sweethome3d/commit/067f0a2acc56c4e4b7e0a8d516293feadd7b2144))
* Visible On / Visible Off for multi-selected furniture rows ([a037853](https://github.com/mjcipriano/sweethome3d/commit/a03785337a3451072bd20892a2b1b831b3b3b971))

## [7.7.0-beta.3](https://github.com/mjcipriano/sweethome3d/compare/v7.7.0-beta.2...v7.7.0-beta.3) (2026-06-08)


### Bug Fixes

* don't compile the live interactive 3D scene (restores editing) ([9fa73b7](https://github.com/mjcipriano/sweethome3d/commit/9fa73b770021d6fa25e803c2ed7753dd0a23b58b))
* don't compile the live interactive 3D scene (restores Visible toggle + separate window) ([cd88968](https://github.com/mjcipriano/sweethome3d/commit/cd8896894f50d7da692911527c5ad7ecd6101e25))

## [7.7.0-beta.2](https://github.com/mjcipriano/sweethome3d/compare/v7.7.0-beta.1...v7.7.0-beta.2) (2026-06-08)


### Bug Fixes

* persist model LOD cache in the Home.xml entry ([bcf941f](https://github.com/mjcipriano/sweethome3d/commit/bcf941f00eaabcacbbc4d15bc0a08c500b736d21))
* persist model LOD cache in the Home.xml entry ([0e9448b](https://github.com/mjcipriano/sweethome3d/commit/0e9448b5a90f54dfa44054528c5a514875ae30ef))

## [7.7.0-beta.1](https://github.com/mjcipriano/sweethome3d/compare/v7.6.2-beta.1...v7.7.0-beta.1) (2026-06-08)


### Features

* add persistent model LOD caches ([37784f5](https://github.com/mjcipriano/sweethome3d/commit/37784f5409032bd5cc4eba633daa2c7bcc916b80))

## [7.6.2-beta.1](https://github.com/mjcipriano/sweethome3d/compare/v7.6.0-beta.1...v7.6.2-beta.1) (2026-06-08)


### Features

* vertex count feedback + menu fix + load-time simplification ([9877760](https://github.com/mjcipriano/sweethome3d/commit/98777600adf79f84bf639e8c762e98b05658bbd4))
* vertex count feedback, menu fix, load-time simplification ([6bcaf66](https://github.com/mjcipriano/sweethome3d/commit/6bcaf66f37fa325a703f63f2d67c081735f22b84))


### Bug Fixes

* restore model complexity feedback ([86bd098](https://github.com/mjcipriano/sweethome3d/commit/86bd09857476655c154b7ee3da742a5a7c24d6b7))
* restore model complexity feedback ([9fa57c4](https://github.com/mjcipriano/sweethome3d/commit/9fa57c4ebd77096b68642b65318d6893f7d72b48))

## [7.6.0-beta.1](https://github.com/mjcipriano/sweethome3d/compare/v7.5.4-beta.1...v7.6.0-beta.1) (2026-06-07)


### Features

* model simplification for 3D performance (D4) ([3523071](https://github.com/mjcipriano/sweethome3d/commit/35230716d24086cb520c8b1ef6743e1ffea2703b))

## [7.5.4-beta.1](https://github.com/mjcipriano/sweethome3d/compare/v7.5.3-beta.7...v7.5.4-beta.1) (2026-06-07)


### Performance Improvements

* render 3D with vertex arrays instead of display lists on the speed path ([41cb8a5](https://github.com/mjcipriano/sweethome3d/commit/41cb8a58d3692186be84bc6bf2374418c1bdc3f6))
* vertex arrays over display lists on speed path (D4 investigated/redirected) + native-NVIDIA test docs ([6d8c106](https://github.com/mjcipriano/sweethome3d/commit/6d8c1062d591591679733e3a283fffc5deebda90))

## [7.5.3-beta.7](https://github.com/mjcipriano/sweethome3d/compare/v7.5.2-beta.7...v7.5.3-beta.7) (2026-06-07)


### Performance Improvements

* tune WSLg rendering and align release version ([35e7a4e](https://github.com/mjcipriano/sweethome3d/commit/35e7a4ec7054181c217ef70d53f8e38fcf4f4cb8))
* tune WSLg rendering and align release version ([9268779](https://github.com/mjcipriano/sweethome3d/commit/92687793cbc32894b2429eabbe9bf84b8883d500))

## [7.5.2-beta.7](https://github.com/mjcipriano/sweethome3d/compare/v7.5.1-beta.7...v7.5.2-beta.7) (2026-06-07)


### Performance Improvements

* fix broken bounds cache (D1) and reduce scene-update allocations (D3) ([1a6d6ae](https://github.com/mjcipriano/sweethome3d/commit/1a6d6aecacc20d621b946dd97b8b55077b235619))
* fix broken bounds cache and reduce scene-update allocations ([ad287cb](https://github.com/mjcipriano/sweethome3d/commit/ad287cbc9718046f814bccaf36c98bb18b227640))

## [7.5.1-beta.7](https://github.com/mjcipriano/sweethome3d/compare/v7.5.1-beta.6...v7.5.1-beta.7) (2026-06-07)


### Performance Improvements

* compile 3D scene + skip transparency sort (fix ~1 FPS render loop) ([f4e493b](https://github.com/mjcipriano/sweethome3d/commit/f4e493b0a8b09e567033e99e6459e411bf28b54e))
* compile 3D scene graph and skip transparency sort for speed ([cbd46f0](https://github.com/mjcipriano/sweethome3d/commit/cbd46f05b9af3c13ee9164befd86db190dc1baf8))

## [7.5.1-beta.6](https://github.com/mjcipriano/sweethome3d/compare/v7.5.1-beta.5...v7.5.1-beta.6) (2026-06-07)


### Features

* 3D rendering diagnostics — GPU + live FPS (Help → 3D rendering information) ([23c1cd6](https://github.com/mjcipriano/sweethome3d/commit/23c1cd62fab2ddf21a97c99fab7a0e9743eecf9b))
* add 3D rendering diagnostics (GPU and live FPS) ([a7e890b](https://github.com/mjcipriano/sweethome3d/commit/a7e890b80c5642efc187c86473ba4dfe0137d89e))

## [7.5.1-beta.5](https://github.com/mjcipriano/sweethome3d/compare/v7.5.1-beta.4...v7.5.1-beta.5) (2026-06-07)


### Performance Improvements

* default Windows 3D rendering to speed (no antialiasing) ([70070fa](https://github.com/mjcipriano/sweethome3d/commit/70070fa3a76010b73ba1abb36dfa11da4bb57394))
* Windows 3D fast path — speed-default rendering + Optimus GPU guidance (E1) ([34f892f](https://github.com/mjcipriano/sweethome3d/commit/34f892f7147041027228d1bfa83c93e25f8708f3))

## [7.5.1-beta.4](https://github.com/mjcipriano/sweethome3d/compare/v7.5.1-beta.3...v7.5.1-beta.4) (2026-06-07)


### Bug Fixes

* rebuild on source change + model-preload kill-switch (D2 verification) ([0073c75](https://github.com/mjcipriano/sweethome3d/commit/0073c751a8e763877c08cb5e89529baae0d81be0))
* rebuild on source change and add model-preload kill-switch ([c4c9368](https://github.com/mjcipriano/sweethome3d/commit/c4c9368953d809ee96fef65eb482cdede1d94deb))

## [7.5.1-beta.3](https://github.com/mjcipriano/sweethome3d/compare/v7.5.1-beta.2...v7.5.1-beta.3) (2026-06-07)


### Performance Improvements

* parallel furniture-model preload for scene builds (D2) — ~51% faster ([c6d2d01](https://github.com/mjcipriano/sweethome3d/commit/c6d2d017faf28160490a4461600139613efbd1aa))
* preload furniture models in parallel for synchronous scene builds ([bf3c802](https://github.com/mjcipriano/sweethome3d/commit/bf3c8026774806783db6be4830007934a44fdd7a))

## [7.5.1-beta.2](https://github.com/mjcipriano/sweethome3d/compare/v7.5.0...v7.5.1-beta.2) (2026-06-07)


### Features

* automate semantic versioning and release assets ([5fd6b39](https://github.com/mjcipriano/sweethome3d/commit/5fd6b393b3eb80d16edb8195407c866ec26ee90c))
* automate semantic versioning and release assets ([c02cd3e](https://github.com/mjcipriano/sweethome3d/commit/c02cd3e0588702e864f1e561ed74a44834052602))


### Bug Fixes

* read the canonical version in CI ([1915608](https://github.com/mjcipriano/sweethome3d/commit/1915608e68dfbd2aeccd8e965842559476505bc3))


### Performance Improvements

* add 2D interaction benchmark ([5a14abc](https://github.com/mjcipriano/sweethome3d/commit/5a14abcab2345cf4f8297415ab3be2f305c5187c))
* add 2D interaction benchmark (task A2) ([e2e7388](https://github.com/mjcipriano/sweethome3d/commit/e2e7388230ac9cdfed0707db1d516490cedf019e))
* add cold-start phase benchmark ([70b5e30](https://github.com/mjcipriano/sweethome3d/commit/70b5e30af4301e609275698519ff140927f1d9ef))
* add cold-start phase benchmark (task A1) ([e4f22af](https://github.com/mjcipriano/sweethome3d/commit/e4f22afcbe0ad9de8b55e1cdb90eb0f090c02250))
* add repeatable 2d plan render benchmark ([35585b7](https://github.com/mjcipriano/sweethome3d/commit/35585b7beda068aeed6d65b9b8a91cc1bcf9bd27))
* avoid redundant home archive inflation ([4d5d8c3](https://github.com/mjcipriano/sweethome3d/commit/4d5d8c35e2380090a29d2872609b579e3a7fbe69))
* reduce memory used while loading homes ([0b00814](https://github.com/mjcipriano/sweethome3d/commit/0b00814b36f7b3f94883db7020c2ac864b0a2c47))
* reduce OBJ parsing overhead ([3573e1b](https://github.com/mjcipriano/sweethome3d/commit/3573e1b7e0c9f4cab4f49c0e28f49b2c7a622451))
* repaint only the selection area on selection change ([4d616fb](https://github.com/mjcipriano/sweethome3d/commit/4d616fb444cc77fdb00cb649615638350c713792))
* repaint only the selection area on selection change (C1) ([01efb9a](https://github.com/mjcipriano/sweethome3d/commit/01efb9ac3f83367ef136596d1a869dbc4f772d3d))


### Tests

* add 3D scene-update benchmark mode ([bf8380b](https://github.com/mjcipriano/sweethome3d/commit/bf8380bea9466f222c93c5d1007145bdfb4b6022))

## Changelog

Release notes are generated from conventional commits by release-please.
