#!/usr/bin/env python3
"""Convert MrCrayfish's Furniture Mod 1.12.2 recipes and lang files to Minecraft 26.2 formats.

Recipe changes:
  * 1.12 "item + data" ingredient/result entries are mapped to their modern registry ids
    (e.g. minecraft:planks/0 -> minecraft:oak_planks, minecraft:wool/14 -> minecraft:red_wool).
  * forge:ore_dict logWood -> the minecraft:logs item tag.
  * cfm:cutting_shapeless (custom 1.12 recipe type) is converted to a shapeless recipe that
    accepts the logs tag and yields cfm:item_log; the tool requirement is dropped.
  * Results that target a coloured cfm block (blockstate property "colour") produce the base
    block item, since modern items cannot carry block states. Colours are applied in game by
    right clicking the placed block with a dye.
"""
import json
import os
import glob

HERE = os.path.dirname(os.path.abspath(__file__))
UPSTREAM = os.environ.get("CFM_UPSTREAM") or os.path.join(HERE, "..", "..", "upstream-1.12.2")
SRC = os.path.join(UPSTREAM, "src", "main", "resources", "assets", "cfm")
OUT = os.path.join(HERE, "..", "src", "main", "resources")

COLOURS = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
           "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"]

WOODS = ["oak", "spruce", "birch", "jungle", "acacia", "dark_oak"]
LOGS = ["oak", "spruce", "birch", "jungle"]  # minecraft:log
LOGS2 = ["acacia", "dark_oak"]  # minecraft:log2
STONES = ["stone", "granite", "polished_granite", "diorite", "polished_diorite", "andesite", "polished_andesite"]

SIMPLE = {
    "minecraft:brick_block": "minecraft:bricks",
    "minecraft:noteblock": "minecraft:note_block",
    "minecraft:nether_brick": "minecraft:nether_bricks",
    "minecraft:heavy_weighted_pressure_plate": "minecraft:heavy_weighted_pressure_plate",
    "minecraft:redstone_torch": "minecraft:redstone_torch",
    "minecraft:daylight_detector": "minecraft:daylight_detector",
    "minecraft:sea_lantern": "minecraft:sea_lantern",
    "minecraft:jukebox": "minecraft:jukebox",
    "minecraft:glass_pane": "minecraft:glass_pane",
    "minecraft:iron_bars": "minecraft:iron_bars",
    "minecraft:item_frame": "minecraft:item_frame",
    "minecraft:flower_pot": "minecraft:flower_pot",
    "minecraft:wooden_slab": "minecraft:oak_slab",
}


def vanilla(item, data):
    """Maps a 1.12 (item, data) pair to a modern item id."""
    if item == "minecraft:planks":
        return "minecraft:%s_planks" % WOODS[data]
    if item == "minecraft:log":
        return "minecraft:%s_log" % LOGS[data]
    if item == "minecraft:log2":
        return "minecraft:%s_log" % LOGS2[data]
    if item == "minecraft:leaves":
        return "minecraft:%s_leaves" % LOGS[data]
    if item == "minecraft:leaves2":
        return "minecraft:%s_leaves" % LOGS2[data]
    if item == "minecraft:wool":
        return "minecraft:%s_wool" % COLOURS[data]
    if item == "minecraft:carpet":
        return "minecraft:%s_carpet" % COLOURS[data]
    if item == "minecraft:concrete":
        return "minecraft:%s_concrete" % COLOURS[data]
    if item == "minecraft:concrete_powder":
        return "minecraft:%s_concrete_powder" % COLOURS[data]
    if item == "minecraft:stained_hardened_clay":
        return "minecraft:%s_terracotta" % COLOURS[data]
    if item == "minecraft:stained_glass":
        return "minecraft:%s_stained_glass" % COLOURS[data]
    if item == "minecraft:stained_glass_pane":
        return "minecraft:%s_stained_glass_pane" % COLOURS[data]
    if item == "minecraft:dye":
        return "minecraft:%s_dye" % COLOURS[data]
    if item == "minecraft:bed":
        return "minecraft:%s_bed" % COLOURS[data]
    if item == "minecraft:stone":
        return "minecraft:%s" % STONES[data]
    if item == "minecraft:quartz_block":
        return "minecraft:quartz_block"
    if item == "minecraft:fence":
        return "minecraft:%s_fence" % WOODS[data]
    if item == "minecraft:fence_gate":
        return "minecraft:%s_fence_gate" % WOODS[data]
    if item == "minecraft:wooden_slab":
        return "minecraft:%s_slab" % WOODS[data]
    if item in SIMPLE:
        return SIMPLE[item]
    return item


def load_block_data():
    with open(os.path.join(OUT, "data", "cfm", "furniture.json"), encoding="utf-8") as fh:
        data = json.load(fh)
    props = {}
    for block in data["blocks"]:
        props[block["id"]] = {p["n"]: p["v"] for p in block["props"]}
    return props


def ingredient(entry, props, warnings):
    if not isinstance(entry, dict):
        warnings.append("unsupported ingredient %r" % (entry,))
        return None
    if entry.get("type") == "forge:ore_dict":
        ore = entry.get("ore")
        if ore == "logWood":
            return "#minecraft:logs"
        warnings.append("unsupported ore dict %s" % ore)
        return None
    item = entry.get("item")
    if item is None:
        warnings.append("ingredient without item %r" % (entry,))
        return None
    data = entry.get("data", 0)
    if data == 32767:  # "any damage" tool
        data = 0
    if item.startswith("cfm:"):
        name = item[4:]
        return "cfm:%s" % name
    return vanilla(item, data)


COLOUR_SUFFIXES = ("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
                   "light_gray", "silver", "cyan", "purple", "blue", "brown", "green", "red", "black")


def base_coloured_block(name, props):
    """Maps an upstream coloured item variant (e.g. bar_stool_black) onto its single coloured block."""
    for suffix in COLOUR_SUFFIXES:
        if name.endswith("_" + suffix):
            base = name[:-(len(suffix) + 1)]
            if base in props and "colour" in props[base]:
                return base
    return None


def result(entry, props, warnings):
    item = entry["item"]
    count = entry.get("count", 1)
    data = entry.get("data", 0)
    if item.startswith("cfm:"):
        base = base_coloured_block(item[4:], props)
        if base is not None:
            return {"id": "cfm:" + base, "count": count}
        name = item[4:]
        if data:
            known = props.get(name, {})
            values = known.get("colour", [])
            if values and all(value.isdigit() for value in values) and str(data) not in values:
                warnings.append("colour %s out of range for %s" % (data, name))
        return {"id": "cfm:%s" % name, "count": count}
    return {"id": vanilla(item, data), "count": count}


def convert():
    props = load_block_data()
    warnings = []
    written = 0
    skipped = []
    seen = {}
    outdir = os.path.join(OUT, "data", "cfm", "recipe")
    os.makedirs(outdir, exist_ok=True)
    for old in os.listdir(outdir):
        if old.endswith(".json"):
            os.remove(os.path.join(outdir, old))
    for path in sorted(glob.glob(os.path.join(SRC, "recipes", "*.json"))):
        name = os.path.basename(path)
        with open(path, encoding="utf-8") as fh:
            recipe = json.load(fh)
        rtype = recipe.get("type")
        if rtype == "minecraft:crafting_shaped":
            key = {}
            ok = True
            for symbol, entry in recipe.get("key", {}).items():
                converted = ingredient(entry, props, warnings)
                if converted is None:
                    ok = False
                    break
                key[symbol] = converted
            if not ok:
                skipped.append(name)
                continue
            pattern = recipe["pattern"]
            used = {char for row in pattern for char in row if char != " "}
            if not used.issubset(key.keys()):
                skipped.append(name)
                continue
            key = {symbol: value for symbol, value in key.items() if symbol in used}
            out = {"type": "minecraft:crafting_shaped", "pattern": pattern, "key": key,
                   "result": result(recipe["result"], props, warnings)}
            if "group" in recipe:
                out["group"] = recipe["group"]
        elif rtype == "minecraft:crafting_shapeless":
            ingredients = []
            ok = True
            for entry in recipe.get("ingredients", []):
                converted = ingredient(entry, props, warnings)
                if converted is None:
                    ok = False
                    break
                ingredients.append(converted)
            if not ok:
                skipped.append(name)
                continue
            out = {"type": "minecraft:crafting_shapeless", "ingredients": ingredients,
                   "result": result(recipe["result"], props, warnings)}
            if "group" in recipe:
                out["group"] = recipe["group"]
        elif rtype == "cfm:cutting_shapeless":
            ingredients = ["#minecraft:logs"]
            out = {"type": "minecraft:crafting_shapeless", "ingredients": ingredients,
                   "result": result(recipe["result"], props, warnings), "group": "cfm:item_log"}
        else:
            skipped.append(name)
            continue
        signature = json.dumps([out.get("pattern"), out.get("ingredients"), out.get("result"), out.get("key")], sort_keys=True)
        if signature in seen:
            skipped.append(name)
            continue
        seen[signature] = name
        with open(os.path.join(outdir, name), "w", encoding="utf-8") as fh:
            json.dump(out, fh, indent=2)
            fh.write("\n")
        written += 1
    print("recipes written:", written, "skipped:", len(skipped))
    if skipped:
        print("  skipped sample:", skipped[:6])
    for warning in sorted(set(warnings)):
        print("  WARN:", warning)


def read_lang(path):
    """Legacy .lang files are not all UTF-8; fall back to cp1252 for the stragglers."""
    raw = open(path, "rb").read()
    for encoding in ("utf-8", "cp1252", "latin-1"):
        try:
            return raw.decode(encoding)
        except UnicodeDecodeError:
            continue
    return raw.decode("utf-8", errors="replace")


COLOUR_NAMES = ["White", "Orange", "Magenta", "Light Blue", "Yellow", "Lime", "Pink", "Gray",
                "Light Gray", "Cyan", "Purple", "Blue", "Brown", "Green", "Red", "Black"]

# Items whose 1.12 registry name differs from the generated id, or which never had a name at all.
ITEM_NAMES = {
    "item_drink": "Drink",
    "item_money": "Money",
    "item_hey": "Hey",
    "item_crayfish": "Crayfish",
    "item_envelope_signed": "Signed Envelope",
    "item_package_signed": "Signed Package",
    "hey": "Hey",
    "drink": "Drink",
    "modern_bed": "Modern Bed",
    "thin_fence": "Thin Fence",
    "thin_gate": "Thin Gate",
    "upgraded_fence": "Upgraded Fence",
    "upgraded_gate": "Upgraded Gate",
    "ceiling_fan_fans": "Ceiling Fan Blades",
}

STRIPPED_SUFFIXES = ["_powered", "_open", "_closed", "_top", "_bottom", "_fans", "_plank"]


def title_case(identifier):
    return " ".join(word.capitalize() for word in identifier.split("_"))


def strip_colour(value):
    for colour in COLOUR_NAMES:
        if value.startswith(colour + " "):
            return value[len(colour) + 1:]
    return value


def family_name(mapped, block_id):
    """Names a collapsed colour family after its white variant, or after a sibling suffix."""
    candidates = [key for key in mapped if key.startswith("block.cfm." + block_id + "_")]
    if candidates:
        candidates.sort(key=lambda key: (not key.endswith("_white"), key))
        return strip_colour(mapped[candidates[0]])
    for suffix in STRIPPED_SUFFIXES:
        base = block_id[:-len(suffix)] if block_id.endswith(suffix) else None
        if base and "block.cfm." + base in mapped:
            return mapped["block.cfm." + base]
        if base:
            parent = family_name(mapped, base)
            if parent:
                return parent
    return None


def fill_missing_names(mapped):
    """Adds an English name for every generated block and item that has none."""
    data_path = os.path.join(OUT, "data", "cfm", "furniture.json")
    if not os.path.exists(data_path):
        return
    with open(data_path, encoding="utf-8") as fh:
        data = json.load(fh)
    for block in data["blocks"]:
        block_id = block["id"]
        key = "block.cfm." + block_id
        if key in mapped:
            continue
        name = family_name(mapped, block_id)
        if name is None and "item.cfm.item_" + block_id in mapped:
            name = mapped["item.cfm.item_" + block_id]
        mapped[key] = name or title_case(block_id)
    sounds_path = os.path.join(OUT, "assets", "cfm", "sounds.json")
    if os.path.exists(sounds_path):
        with open(sounds_path, encoding="utf-8") as fh:
            sounds = json.load(fh)
        for event, definition in sounds.items():
            key = definition.get("subtitle") or ("cfm.subtitle." + event)
            if key not in mapped:
                mapped[key] = title_case(event)
            definition["subtitle"] = key
        with open(sounds_path, "w", encoding="utf-8") as fh:
            json.dump(sounds, fh, indent=2, ensure_ascii=False, sort_keys=True)
            fh.write("\n")
    for item_id in data["items"]:
        key = "item.cfm." + item_id
        if key in mapped:
            continue
        name = ITEM_NAMES.get(item_id)
        if name is None and "item.cfm.item_" + item_id in mapped:
            name = mapped["item.cfm.item_" + item_id]
        if name is None and "block.cfm." + item_id in mapped:
            name = mapped["block.cfm." + item_id]
        if name is None and item_id.endswith("_signed") and "item.cfm." + item_id[:-7] in mapped:
            name = mapped["item.cfm." + item_id[:-7]] + " (Signed)"
        mapped[key] = name or title_case(item_id)


GUI_KEYS = {
    "gui.cfm.close": "Close",
    "gui.cfm.minebay.title": "MineBay",
    "gui.cfm.minebay.balance": "Coins: %s",
    "gui.cfm.minebay.empty": "The catalogue is empty",
    "gui.cfm.minebay.poor": "Not enough coins",
    "gui.cfm.minebay.bought": "Bought %s x%s",
    "gui.cfm.tv.title": "Television",
    "gui.cfm.tv.channel": "Channel: %s",
}


def convert_lang():
    outdir = os.path.join(OUT, "assets", "cfm", "lang")
    os.makedirs(outdir, exist_ok=True)
    for lang_file in sorted(glob.glob(os.path.join(SRC, "lang", "*.lang"))):
        locale = os.path.basename(lang_file)[:-5]
        entries = {}
        for line in read_lang(lang_file).splitlines():
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            entries[key.strip()] = value.strip()
        mapped = {}
        for key, value in entries.items():
            if key == "itemGroup.tabFurniture":
                mapped["itemGroup.cfm.furniture"] = value
            elif key.startswith("tile.") and key.endswith(".name"):
                mapped["block.cfm." + key[5:-5]] = value
            elif key.startswith("item.") and key.endswith(".name"):
                mapped["item.cfm." + key[5:-5]] = value
            elif key.startswith("cfm.filter.") or key.startswith("entity.") or key.startswith("gui."):
                mapped[key] = value
        if locale == "en_us":
            mapped.setdefault("itemGroup.cfm.furniture", "MrCrayfish's Furniture Mod")
            fill_missing_names(mapped)
            mapped.update(GUI_KEYS)
        with open(os.path.join(outdir, locale + ".json"), "w", encoding="utf-8") as fh:
            json.dump(mapped, fh, indent=2, ensure_ascii=False, sort_keys=True)
            fh.write("\n")
        print("lang:", locale, len(mapped), "keys")


if __name__ == "__main__":
    convert()
    convert_lang()