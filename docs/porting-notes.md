# Porting notes: 1.12.2 Forge → Fabric 26.2

This file records the concrete API mappings the port uses. It is meant for anyone continuing the
work, so the old 1.12.2 call and its 26.2 replacement sit next to each other.

## Bootstrap

| 1.12.2 | 26.2 / Fabric |
| --- | --- |
| `@Mod(modid = "cfm", version = …)` + `@EventHandler` proxies | `ModInitializer` (`FurnitureMod`) and `ClientModInitializer` (`FurnitureModClient`) declared in `fabric.mod.json` |
| `RegistryEvent.Register<Block>` / `<Item>` | direct `Registry.register(BuiltInRegistries.BLOCK/ITEM, Identifier, value)` |
| `GameRegistry.findRegistry(...).getValue(new ResourceLocation(...))` | `BuiltInRegistries.BLOCK.getValue(Identifier)` |
| `new ResourceLocation("cfm", id)` | `Identifier.fromNamespaceAndPath("cfm", id)` |
| `ResourceLocation` in general | `net.minecraft.resources.Identifier` (same package rename happened in 1.21.9x) |
| `setRegistryName(id)` on the block | the registry key is passed to `Registry.register` |
| `Block.Properties`-less blocks | `BlockBehaviour.Properties.of()` **and** `properties.setId(ResourceKey.create(Registries.BLOCK, id))` — without the id `effectiveDrops` throws `NullPointerException: Block id not set` |
| `new Item.Properties()` | same, but always `.setId(ResourceKey.create(Registries.ITEM, id))` |

## Blocks and state

The port keeps the 1.12 state space by rebuilding it from the converted `furniture.json`:

* every state property becomes a `StringProperty` (`com.mrcrayfish.furniture.block.StringProperty`)
  because `EnumProperty` only accepts enums implementing `StringRepresentable`, and 1.12 states use
  arbitrary values such as `type=corner_left` or `colour=12`;
* `FurnitureBlock.create()` uses a `ThreadLocal` handshake: `Block`'s constructor calls
  `createBlockStateDefinition` before any instance field is initialised, so the definition is handed
  over through `CURRENT_DEFINITION` / `CURRENT_PROPERTIES` and copied into the instance afterwards;
* `getStateForPlacement` maps `context.getHorizontalDirection().getOpposite().getName()` onto the
  `facing` property, which reproduces the 1.12 `BlockFurniture#getStateForPlacement` behaviour;
* collision and outline shapes are pre-computed per state from the model elements (including element
  rotation and blockstate `x`/`y` rotation) and cached in an `IdentityHashMap<BlockState, VoxelShape>`.

| 1.12.2 | 26.2 |
| --- | --- |
| `PropertyBool` / `PropertyEnum` | `BooleanProperty` / `EnumProperty`, or `StringProperty` for free-form values |
| `blockstate.getActualState(...)` | `getStateForPlacement` + per-state data only; no extra state resolution |
| `IBlockState#getCollisionBoundingBox` | `getShape` / `getCollisionShape` / `getInteractionShape` |
| `onBlockActivated` | `useItemOn(ItemStack, BlockState, Level, BlockPos, Player, InteractionHand, BlockHitResult)` and `useWithoutItem(...)` |
| `onBlockPlacedBy` | `setPlacedBy(Level, BlockPos, BlockState, LivingEntity, ItemStack)` |
| `breakBlock` | `affectNeighborsAfterRemoval(BlockState, ServerLevel, BlockPos, boolean)` |
| `updateTick` (`Blocks.FIRE` scan every tick) | `onPlace` + `scheduleTick(pos, this, delay)` + `tick(BlockState, ServerLevel, BlockPos, RandomSource)` |
| `getStrongPower` (1.12 signature with `side`) | `getSignal(BlockState, BlockGetter, BlockPos, Direction)` + `isSignalSource(BlockState)` |

## Block entities and menus

* `TileEntity` → `BlockEntity` with the 26.2 storage format: `saveAdditional(ValueOutput)` and
  `loadAdditional(ValueInput)`; inventories use `ContainerHelper.saveAllItems` / `loadAllItems`.
  There is no long-array writer any more, so linked positions use
  `store("Lights", Codec.LONG_STREAM, positions)`.
* `ITickable` → `EntityBlock#getTicker` returning `(level, pos, state, blockEntity) -> …`.
* `IGuiHandler` + `GuiContainer` → `MenuProvider` opened with `ServerPlayer#openMenu`. `MenuType`
  has a private constructor and no factory in 26.2, so the port reuses
  `MenuType.GENERIC_9x1..GENERIC_9x6` together with `new ChestMenu(type, id, inventory, container, rows)`.
  That gives working container screens (and hopper interaction) without a custom screen.
* `TileEntityFurniture(name, size)` inventories → `StorageBlockEntity` with a row count per block
  family (`FurnitureStorage.ROWS`).

## Entities, items, effects

| 1.12.2 | 26.2 |
| --- | --- |
| `EntityRegistry.registerModEntity` | `EntityType.Builder.of(factory, MobCategory.MISC).sized(...).build(ResourceKey)` |
| `Entity#setPositionAndUpdate` seat mounting | `player.startRiding(seat, true, true)` with `noPhysics = true` |
| `ItemFood` | `Item.Properties#food(FoodProperties)` / `#usingConvertsTo(item)` |
| `ItemSword` | `new Item(properties.sword(ToolMaterial.IRON, 1.0F, -1.8F))` |
| `Entity#attackEntityFrom` from a block | `entity.hurtServer(serverLevel, level.damageSources().lightningBolt(), amount)` |
| `Entity#setFire(seconds)` | `entity.igniteForSeconds(float)` |
| `Block#onFallenUpon` / `onEntityWalk` | `entityInside(BlockState, Level, BlockPos, Entity, InsideBlockEffectApplier, boolean)` |

## Assets

* `forge_marker: 1` blockstates (per-property maps, `multipart`, `inventory` variants) are flattened by
  `tools/convert_assets.py` into plain `variants` / `multipart` files where each variant points at a
  standalone baked model under `models/block/gen/` (textures inlined, parent chains resolved).
* `models/item/*.json` parents plus 1.12 item textures become `assets/cfm/items/<id>.json`
  (`{"model": {"type": "minecraft:model", "model": …}}`) and `assets/cfm/models/item/<id>.json`.
* 101 flattened texture names (`log_oak`, `hardened_clay_stained_silver`, `wool_colored_red`, …) are
  renamed to their modern equivalents (`oak_log`, `light_gray_terracotta`, `red_wool`, …).
* `sounds.json` keys are bare paths (`door_bell`), not identifiers: `SoundManager` prefixes the pack
  namespace itself and rejects `:` inside the key.
* `lang` files become JSON with modern keys (`block.cfm.<id>`, `item.cfm.<id>`, `itemGroup.cfm.furniture`,
  `cfm.subtitle.<sound>`).

## Testing

`FurnitureSelfTest` runs on `ServerLifecycleEvents.SERVER_STARTED` and validates the data driven
content (state counts, shapes, items, loot tables, recipes, block entity wiring, container logic).

`tools/itest/run.sh` boots a dedicated server with the `tools/itest/cfmtest` data pack, which places a
toaster, a cabinet and a fire alarm, waits 300 ticks and asserts the results in the server log
(toast popped out with the right id, inventory persisted, alarm ringing and lighting a redstone lamp).

## Information screens without menu types

`net.minecraft.client.gui.screens.MenuScreens.register` is private in 26.2, so a mod that wants its own
menu screen needs an access widener. The 1.12 guis of this mod (MineBay, the television value editor,
the stereo) only show text and buttons, so the port avoids menus entirely:

1. the block server side builds the panel contents and sends `cfm:open_panel` with a title, text lines
   and one label per action;
2. the client opens `PanelScreen`, which draws the card and the buttons in `extractRenderState`;
3. pressing a button sends `cfm:panel_action` back with the button index and the server performs the
   action (buy from MineBay, switch channel) and refreshes the panel.

`Panels` (main source set) owns the text, `FurniturePayloads` the two payloads and their receivers.
The catalogue lives in `data/cfm/minebay.json` and the blender recipes in `data/cfm/blender.json`, so a
data pack can replace them without touching code.

## Custom menus and block entity renderers

`MenuType` still has a private constructor in 26.2 and `MenuScreens.register` is private upstream,
but Fabric ships `fabric-menu-api-v1` and a transitive access widener for `MenuScreens`, so the port
uses:

* `ExtendedMenuType<T, D>` with `D = BlockPos` and `BlockPos.STREAM_CODEC` for the four appliance
  menus (`cfm:blender`, `cfm:stereo`, `cfm:tv`, `cfm:computer`);
* an `ExtendedMenuProvider<BlockPos>` created per click that hands the position to
  `ServerPlayer#openMenu`, so both sides build the same menu for the same block entity;
* `ContainerData` implementations on the block entities (`progressData()`, `menuData()`) for the
  synced values, and `AbstractContainerMenu#clickMenuButton` for the buttons;
* `AbstractContainerScreen` subclasses that draw their panel in `extractBackground` and their text
  in `extractLabels` — `renderBg`/`renderLabels` no longer exist.

Block entity renderers follow `CampfireRenderer`: `createRenderState()`, `extractRenderState(...)`
filling `ItemStackRenderState`s through `ItemModelResolver#updateForTopItem`, and `submit(...)`
with `ItemStackRenderState#submit`. The toaster, the oven family and the new plate/cup display
block entity (`cfm:display`) are registered in the client initializer.
