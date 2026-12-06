#!/usr/bin/env python3
"""Validates the converted assets: blockstate coverage against the data driven state definitions,
model/texture resolution and item model references. Exits non zero if any problem is found."""
import itertools
import json
import os
import sys
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "cfm")
MODELS = os.path.join(ASSETS, "models")
TEXTURES = os.path.join(ASSETS, "textures")

problems = []
checked_models = set()
checked_textures = set()


def find_minecraft_jar():
    """Locates the vanilla client jar so vanilla ids can be validated against the real registry contents."""
    candidates = []
    if os.environ.get("MC_JAR"):
        candidates.append(os.environ["MC_JAR"])
    roots = [os.environ["GRADLE_USER_HOME"]] if os.environ.get("GRADLE_USER_HOME") else []
    roots.append(os.path.join(os.path.expanduser("~"), ".gradle"))
    for root in roots:
        base = os.path.join(root, "caches", "fabric-loom")
        if not os.path.isdir(base):
            continue
        for version in sorted(os.listdir(base), reverse=True):
            candidates.append(os.path.join(base, version, "minecraft-client.jar"))
    return next((path for path in candidates if os.path.exists(path)), None)


def vanilla_ids(jar):
    """Returns the ids of vanilla items, blocks and item tags shipped in the jar."""
    items, blocks, tags = set(), set(), set()
    with zipfile.ZipFile(jar) as archive:
        for name in archive.namelist():
            if name.startswith("assets/minecraft/items/") and name.endswith(".json"):
                items.add("minecraft:" + name[len("assets/minecraft/items/"):-5])
            elif name.startswith("assets/minecraft/blockstates/") and name.endswith(".json"):
                blocks.add("minecraft:" + name[len("assets/minecraft/blockstates/"):-5])
            elif name.startswith("data/minecraft/tags/item/") and name.endswith(".json"):
                tags.add("#minecraft:" + name[len("data/minecraft/tags/item/"):-5])
    return items, blocks, tags


_VANILLA_TEXTURES = []


def vanilla_textures():
    """Returns the texture paths shipped in the vanilla client jar, when it is available."""
    if _VANILLA_TEXTURES:
        return _VANILLA_TEXTURES[0]
    jar = find_minecraft_jar()
    textures = None
    if jar:
        prefix = "assets/minecraft/textures/"
        with zipfile.ZipFile(jar) as archive:
            textures = set(name[len(prefix):-4] for name in archive.namelist()
                           if name.startswith(prefix) and name.endswith(".png"))
    _VANILLA_TEXTURES.append(textures)
    return textures


def rel(path, root):
    return os.path.relpath(path, root).replace(os.sep, "/")


def texture_exists(ref):
    if ref in checked_textures:
        return ref not in problems
    namespace, _, path = ref.partition(":")
    if not path:
        namespace, path = "minecraft", namespace
    if namespace != "cfm":
        textures = vanilla_textures()
        checked_textures.add(ref)
        if textures is None:
            return True  # vanilla textures cannot be inspected without the client jar
        if path not in textures:
            problems.append("missing vanilla texture " + ref)
            return False
        return True
    full = os.path.join(TEXTURES, path + ".png")
    checked_textures.add(ref)
    if not os.path.exists(full):
        problems.append("missing texture " + ref)
        return False
    return True


_VANILLA_MODELS = []


def vanilla_models():
    """Returns the model paths shipped in the vanilla client jar, when it is available."""
    if _VANILLA_MODELS:
        return _VANILLA_MODELS[0]
    jar = find_minecraft_jar()
    models = None
    if jar:
        prefix = "assets/minecraft/models/"
        with zipfile.ZipFile(jar) as archive:
            models = set(name[len(prefix):-5] for name in archive.namelist()
                         if name.startswith(prefix) and name.endswith(".json"))
    _VANILLA_MODELS.append(models)
    return models


def check_model(ref, state_file):
    if ref in checked_models:
        return
    checked_models.add(ref)
    namespace, _, path = ref.partition(":")
    if not path:
        namespace, path = "minecraft", namespace
    if namespace != "cfm":
        models = vanilla_models()
        if models is not None:
            key = path
            if key.endswith(".json"):
                key = key[:-5]
            if key not in models:
                problems.append("missing vanilla model %s referenced by %s" % (ref, state_file))
        return
    candidates = [os.path.join(MODELS, "block", path + ".json"), os.path.join(MODELS, path + ".json")]
    found = next((c for c in candidates if os.path.exists(c)), None)
    if found is None:
        problems.append("missing model %s referenced by %s" % (ref, state_file))
        return
    with open(found, encoding="utf-8") as fh:
        model = json.load(fh)
    parent = model.get("parent")
    if isinstance(parent, str):
        check_model(parent, found)
    for key, value in (model.get("textures") or {}).items():
        if isinstance(value, str) and not value.startswith("#"):
            texture_exists(value)
    for element in model.get("elements") or []:
        for face in (element.get("faces") or {}).values():
            texture = face.get("texture")
            if isinstance(texture, str) and not texture.startswith("#"):
                texture_exists(texture)


def variant_key(combination):
    return ",".join("%s=%s" % (name, value) for name, value in sorted(combination.items()))


def expected_states(props):
    names = sorted(props)
    for values in itertools.product(*[props[name] for name in names]):
        yield variant_key(dict(zip(names, values)))


def resolve_variant(entry):
    """A variant value may be a single model dict, a list of model dicts or a weights dict."""
    entries = entry if isinstance(entry, list) else [entry]
    for item in entries:
        if "model" in item:
            check_model(item["model"], "variant")
        if "submodel" in item:
            check_model(item["submodel"], "variant")


def validate():
    with open(os.path.join(RES, "data", "cfm", "furniture.json"), encoding="utf-8") as fh:
        data = json.load(fh)
    blocks = {block["id"]: {prop["n"]: prop["v"] for prop in block["props"]} for block in data["blocks"]}
    state_files = {name[:-5] for name in os.listdir(os.path.join(ASSETS, "blockstates"))}
    for block_id in sorted(set(blocks) - state_files):
        problems.append("no blockstate for " + block_id)
    for state_file in sorted(state_files - set(blocks)):
        problems.append("blockstate without block " + state_file)
    for block_id, props in sorted(blocks.items()):
        path = os.path.join(ASSETS, "blockstates", block_id + ".json")
        if not os.path.exists(path):
            continue
        with open(path, encoding="utf-8") as fh:
            state = json.load(fh)
        if "multipart" in state:
            for part in state["multipart"]:
                when = part.get("when") or {}
                for name, value in when.items():
                    if name in props:
                        if isinstance(value, bool):
                            expected = ["true" if value else "false"]
                        elif isinstance(value, str):
                            expected = [value]
                        else:
                            expected = [str(v).lower() if isinstance(v, bool) else str(v) for v in value]
                        missing = [v for v in expected if v not in props[name]]
                        if missing:
                            problems.append("%s: multipart when %s has values %s outside %s"
                                            % (block_id, name, missing, props[name]))
                resolve_variant(part.get("apply"))
            continue
        variants = state.get("variants") or {}
        actual = set(variants)
        expected = set(expected_states(props)) if props else {""}
        for missing in sorted(expected - actual)[:3]:
            problems.append("%s: missing variant %s" % (block_id, missing))
        for extra in sorted(actual - expected)[:3]:
            problems.append("%s: unexpected variant %s" % (block_id, extra))
        for entry in variants.values():
            resolve_variant(entry)

    item_dir = os.path.join(ASSETS, "items")
    for name in sorted(os.listdir(item_dir)):
        with open(os.path.join(item_dir, name), encoding="utf-8") as fh:
            definition = json.load(fh)
        model = definition.get("model", {}).get("model")
        if model:
            check_model(model, "items/" + name)
    validate_data_files(blocks, data, vanilla_ids(find_minecraft_jar()) if find_minecraft_jar() else None)
    validate_translations(blocks, data)
    validate_sounds()

    print("checked %d blockstates, %d models, %d textures" % (len(state_files), len(checked_models), len(checked_textures)))
    if problems:
        print("PROBLEMS: %d" % len(problems))
        for problem in problems[:40]:
            print("  -", problem)
        return 1
    print("OK: all assets resolve")
    return 0


def validate_data_files(blocks, data, vanilla):
    """Checks loot tables and recipes against the converted content and the vanilla registries."""
    loot_dir = os.path.join(RES, "data", "cfm", "loot_table", "blocks")
    loot_files = {name[:-5] for name in os.listdir(loot_dir)} if os.path.isdir(loot_dir) else set()
    for missing in sorted(set(blocks) - loot_files):
        problems.append("no loot table for " + missing)
    for name in sorted(loot_files):
        with open(os.path.join(loot_dir, name + ".json"), encoding="utf-8") as fh:
            loot = json.load(fh)
        entries = [entry for pool in loot.get("pools") or [] for entry in pool.get("entries") or []]
        names = [entry.get("name") for entry in entries]
        if not names or not all(entry == "cfm:" + name for entry in names):
            problems.append("loot table %s does not drop cfm:%s (found %s)" % (name, name, names))

    if vanilla is None:
        return
    vanilla_items, _, vanilla_tags = vanilla
    known_items = set(vanilla_items) | {"cfm:" + name for name in blocks} | {"cfm:" + name for name in data["items"]}
    recipe_dir = os.path.join(RES, "data", "cfm", "recipe")
    for name in sorted(os.listdir(recipe_dir)):
        with open(os.path.join(recipe_dir, name), encoding="utf-8") as fh:
            recipe = json.load(fh)
        ingredients = list((recipe.get("ingredients") or []))
        for entry in (recipe.get("key") or {}).values():
            ingredients.append(entry)
        for ingredient in ingredients:
            values = ingredient if isinstance(ingredient, list) else [ingredient]
            for value in values:
                if not isinstance(value, str):
                    problems.append("%s: unsupported ingredient %r" % (name, value))
                elif value.startswith("#"):
                    if value not in vanilla_tags:
                        problems.append("%s: unknown tag %s" % (name, value))
                elif value not in known_items:
                    problems.append("%s: unknown ingredient %s" % (name, value))
        result = (recipe.get("result") or {}).get("id")
        if result not in known_items:
            problems.append("%s: unknown result %s" % (name, result))


def validate_translations(blocks, data):
    """Checks that every block and item has an English name and every sound event a subtitle."""
    path = os.path.join(ASSETS, "lang", "en_us.json")
    with open(path, encoding="utf-8") as fh:
        lang = json.load(fh)
    for block_id in sorted(blocks):
        if "block.cfm." + block_id not in lang:
            problems.append("no en_us name for block " + block_id)
    for item_id in sorted(data["items"]):
        if "item.cfm." + item_id not in lang:
            problems.append("no en_us name for item " + item_id)
    sounds_path = os.path.join(ASSETS, "sounds.json")
    with open(sounds_path, encoding="utf-8") as fh:
        sounds = json.load(fh)
    for event, definition in sorted(sounds.items()):
        subtitle = definition.get("subtitle")
        if not subtitle:
            problems.append("sound event %s has no subtitle" % event)
        elif subtitle not in lang:
            problems.append("sound event %s uses unknown subtitle %s" % (event, subtitle))


def validate_sounds():
    """Checks that every sound event points at an existing ogg file."""
    sounds_path = os.path.join(ASSETS, "sounds.json")
    with open(sounds_path, encoding="utf-8") as fh:
        sounds = json.load(fh)
    for event, definition in sorted(sounds.items()):
        for entry in definition.get("sounds") or []:
            name = entry.get("name") if isinstance(entry, dict) else entry
            if not isinstance(name, str):
                problems.append("sound event %s has an unsupported entry" % event)
                continue
            namespace, _, sound_path = name.partition(":")
            if namespace != "cfm":
                continue
            full = os.path.join(ASSETS, "sounds", sound_path + ".ogg")
            if not os.path.exists(full):
                problems.append("sound event %s points at missing %s" % (event, name))


if __name__ == "__main__":
    sys.exit(validate())