# MrCrayfish's Furniture Mod — Fabric port (Minecraft 26.2)

Fabric port of [MrCrayfish's Furniture Mod](https://github.com/MrCrayfish/MrCrayfishFurnitureMod)
(upstream branch `1.12.2`, mod version 6.3.2) targeting **Minecraft 26.2**, **Fabric Loader 0.20.1** and
**Fabric API 0.161.x**.

Licensed under the **GNU General Public License v3.0** — see [LICENSE](LICENSE). The upstream project is
also GPLv3; the original Forge-specific license notes are kept in
[MinecraftForge-Credits.txt](MinecraftForge-Credits.txt) and [LICENSE-Forge.txt](LICENSE-Forge.txt).

## Status

This is an in-progress port. The current build targets a data-driven reconstruction of the mod's content:

| Area | State |
| --- | --- |
| 216 furniture blocks registered with their full 1.12 state space (5 354 block states) | done |
| Converted blockstate / model / texture assets (vanilla model format, baked per variant) | done |
| Per-state collision & outline shapes derived from the original models | done |
| Creative inventory tab with all blocks and items | done |
| Item models (`items/*.json`, `minecraft:model`) | done |
| Crafting recipes (430) converted from the 1.12 JSON format | done |
| Loot tables (blocks drop themselves) | done |
| Translations (15 locales) converted from `.lang` to JSON | done |
| Sittable blocks (24 chairs, stools, couches, benches) riding an invisible seat entity | done |
| Toggle blocks (lights, blinds, doors, taps, bins, toasters …) with their original sounds | done |
| Dyeable furniture (16 colours collapsed onto one block per family) | done |
| Storage blocks (47 cabinets, fridges, freezers, crates …) backed by one generic block entity and container menu | done |
| Sound effects (28 `sounds.json` events, ogg files, subtitles) | done |
| Runtime self test (states, shapes, items, loot tables, recipes, containers) | done |
| Washing machine and dishwasher (soapy water bucket, five thousand tick wash, cycle sound, comparator) | done |
| Appliance simulation (blender, television, computer, stereo) | done |
| Custom block entity renderers (toaster bread slices, oven/grill/microwave food, plate and cup contents) | done — `ToasterRenderer`, `OvenRenderer` and `DisplayRenderer` use the 26.2 `BlockEntityRenderState` + `ItemModelResolver` + `SubmitNodeCollector` pipeline; a display-less environment can only verify that they compile and register |
| Custom menus and screens (blender, stereo, television, MineBay computer) | done — four `ExtendedMenuType`s opened through `ExtendedMenuProvider<BlockPos>`, with `BlenderScreen`, `StereoScreen`, `TvScreen` and `ComputerScreen` registered through the access-widened `MenuScreens` |
| Tool and food items (hammer rotates furniture, knife is a sword, meals carry food components, drinks consume into a cup) | done |
| Block tags (`mineable/axe` 166 blocks, `mineable/pickaxe` 50 blocks, `needs_stone_tool`) | done |
| Toaster (inserts bread slices, toasts for 200 ticks, pops out toast, comparator output) | done |
| Blender (four ingredients, 200 tick blend, drink count/colour/heal from recipes, cup filling, comparator) | done |
| Computer + MineBay shop screen (local `data/cfm/minebay.json` catalogue paid with coin items, balance synced through menu data slots) | done |
| Television (channel cycling plus a channel screen with six buttons, channel saved in the block entity) | done |
| Stereo (plays any jukebox song item, jump-in screen shows the record and stops it, comparator follows the song) | done |
| Mail boxes (six boxes, one row container GUI for storing letters) | done |
| Oven (three input slots, fuel slot, four output slots, cooks vanilla smelting recipes in 100 ticks) | done |
| Grill (same cooker with a 140 tick cooking time) and microwave (40 ticks, no fuel needed) | done |
| Trampoline bounce, fire pit ignition, electric fence damage | done |
| Light switch (links up to 16 blocks of lamps, switch item stores the positions, sneak-click clears) | done |
| Fire alarm (9x9x9 fire scan, 34 tick siren, powers the block below while ringing) | done |
| 1.12 → modern vanilla texture flattening (101 renamed texture names) | done |
| In-game integration test data pack (`tools/itest`) | done |

## How the conversion works

Everything under `src/main/resources/assets/cfm` and `src/main/resources/data/cfm` is generated from the
upstream 1.12.2 resources by the scripts in `tools/`:

`tools/itest/run.sh` needs no environment setup: it uses `$JAVA_HOME`, a sibling `../jdk25`, and
`../gradle-home` when present.

The generators read the original 1.12.2 checkout from `../upstream-1.12.2` (override with the
`CFM_UPSTREAM` environment variable) and only write inside this repository:

```bash
python3 tools/convert_assets.py        # blockstates, models, textures, shapes, loot tables
python3 tools/convert_recipes_lang.py  # recipes and lang files
python3 tools/convert_sounds.py        # sounds.json, ogg files and subtitles
python3 tools/convert_tags.py          # mineable/needs_stone_tool block tags
python3 tools/validate_assets.py       # consistency checks (coverage, models, textures, loot, recipes)
```

Each generator wipes the files it owns before writing, so a re-run never leaves stale variants behind.
`tools/validate_assets.py` additionally resolves every cfm and vanilla texture reference and every recipe
item/tag against the Minecraft client jar that Loom downloads, which is what keeps the generated pack
self-consistent. `tools/convert_assets.py` reads the upstream `blockstates/*.json` (including Forge's
`forge_marker`/per-property variant style and `multipart` fences), flattens every model parent chain,
resolves texture variables (including the 1.13 flattening of the 1.12 vanilla texture names), bakes one
standalone model per variant and writes a compact
`data/cfm/furniture.json` describing each block's state properties and its per-state collision boxes.
`FurnitureBlock` then builds its `StateDefinition` from that data at registration time, so the Java state
space always matches the JSON asset state space.

## Building

Requires JDK 25. A local Gradle distribution is used through the wrapper:

```bash
./gradlew build          # jar in build/libs
./gradlew runClient      # dev client
./gradlew runServer      # dev server
```

The build is configured so that the JDK, Gradle home and caches can all live inside a single parent
directory (`org.gradle.java.home` and `GRADLE_USER_HOME`), which keeps the host system untouched.

## Known deviations from the 1.12.2 original

* Items cannot carry block states in modern Minecraft, so coloured furniture (couch, counter, present,
  lamp, …) is crafted as a single block and re-coloured in game with dye. Colour-specific recipes are
  therefore collapsed into one recipe per shape.
* The custom `cfm:cutting_shapeless` recipe type is replaced by a shapeless recipe using the
  `minecraft:logs` tag (the tool requirement is dropped).
* Blocks whose 1.12 models relied on Forge-only `submodel` entries (e.g. `castle_netting`) fall back to a
  simple cube model.
* Storage blocks, the toaster, the oven, the grill, the microwave, sitting, toggles, dyeing and the
  trampoline/fire pit/electric fence effects are implemented. The remaining appliance GUIs (blender, TV,
  computer, stereo) and the client side rendering of items held by furniture are still missing; 1.12 fed
  those GUIs from recipe files generated at runtime, so their defaults were empty anyway.

## Credits

* MrCrayfish and the MCFM contributors — original mod, assets and code (GPLv3).
* Fabric, Fabric API and Loom teams — toolchain.
## In-game integration test

`tools/itest` holds a data pack that exercises the runtime behaviour on a dedicated server:

```bash
export JAVA_HOME=/path/to/jdk-25
tools/itest/run.sh
```

The pack places a toaster (with a bread slice merged into its block entity) and a cabinet
(with a stone stack), lets the world tick for fifteen seconds and then asserts that the
toaster popped out `cfm:item_toast`, that the block survived the save cycle and that the
storage block entity kept its inventory. Every assertion prints a `CFMTEST_PASS_*` line,
`tools/itest/run.sh` fails when a `CFMTEST_FAIL_*` line appears or a pass line is missing.
