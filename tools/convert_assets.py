#!/usr/bin/env python3
"""Convert MrCrayfish's Furniture Mod 1.12.2 assets to 26.2 (1.21.11) data-driven format."""
import json
import shutil, os, glob, hashlib, shutil, itertools, math, sys, collections

PROJ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
UPSTREAM = os.environ.get("CFM_UPSTREAM") or os.path.join(os.path.dirname(PROJ), "upstream-1.12.2")
SRC = os.path.join(UPSTREAM, "src/main/resources/assets/cfm")
OUT_ASSETS = os.path.join(PROJ, "src/main/resources/assets/cfm")
OUT_DATA = os.path.join(PROJ, "src/main/resources/data/cfm")

STALE = {"blinds_oak_open", "blinds_oak_closed", "wooden_chair", "water_tank", "tree"}

warnings = collections.Counter()
warn_samples = collections.defaultdict(list)

def warn(kind, detail):
    warnings[kind] += 1
    if len(warn_samples[kind]) < 12:
        warn_samples[kind].append(detail)

def load_json(path):
    with open(path, encoding="utf-8-sig") as f:
        txt = f.read().strip()
    if not txt:
        return None
    return json.loads(txt)

# ---------------------------------------------------------------- textures
def conv_texture(ref):
    if not isinstance(ref, str):
        return ref
    if ref.startswith("#"):
        return ref
    if ":" in ref:
        ns, p = ref.split(":", 1)
    else:
        ns, p = "minecraft", ref
    p = p.replace("blocks/", "block/").replace("items/", "item/")
    if ns == "cfm":
        p = p.replace("block/", "block/")
    return f"{ns}:{p}"

# ---------------------------------------------------------------- model loading / flattening
_block_models = {}
def load_block_model(name):
    if name in _block_models:
        return _block_models[name]
    path = os.path.join(SRC, "models/block", name + ".json")
    data = load_json(path) if os.path.exists(path) else None
    if data is None:
        warn("missing_model", name)
        data = {"parent": "minecraft:block/block"}
    merged = {"textures": {}, "elements": None, "display": None}
    parent = data.get("parent")
    if parent:
        pns, pp = (parent.split(":", 1) if ":" in parent else ("minecraft", parent))
        if pns == "cfm" and pp.startswith("block/"):
            parent_data = load_block_model(pp[len("block/"):])
        elif pns == "minecraft":
            parent_data = load_vanilla_block_model(pp[len("block/"):] if pp.startswith("block/") else pp)
        else:
            parent_data = {"textures": {}, "elements": None, "display": None}
        merged["textures"].update(parent_data.get("textures") or {})
        merged["elements"] = parent_data.get("elements")
        merged["display"] = parent_data.get("display")
    merged["textures"].update(data.get("textures") or {})
    if "elements" in data:
        merged["elements"] = data.get("elements")
    if "display" in data:
        merged["display"] = data.get("display")
    _block_models[name] = merged
    return merged

_vanilla_models = {}
def load_vanilla_block_model(name):
    if name in _vanilla_models:
        return _vanilla_models[name]
    path = os.path.join(MCDATA, "assets/minecraft/models/block", name + ".json")
    data = load_json(path) if os.path.exists(path) else None
    if data is None:
        warn("missing_vanilla_model", name)
        data = {}
    merged = {"textures": {}, "elements": None, "display": None}
    parent = data.get("parent")
    if parent:
        pns, pp = (parent.split(":", 1) if ":" in parent else ("minecraft", parent))
        if pns == "minecraft":
            pm = load_vanilla_block_model(pp[len("block/"):] if pp.startswith("block/") else pp)
            merged["textures"].update(pm.get("textures") or {})
            merged["elements"] = pm.get("elements")
            merged["display"] = pm.get("display")
    merged["textures"].update(data.get("textures") or {})
    if "elements" in data:
        merged["elements"] = data.get("elements")
    if "display" in data:
        merged["display"] = data.get("display")
    _vanilla_models[name] = merged
    return merged

# Optional unpacked vanilla resources (only the model JSONs are read, if present).
MCDATA = os.environ.get("CFM_MC_DATA") or os.path.join(os.path.dirname(PROJ), "mc-src/client")

def resolve_var(var, var_map, depth=0):
    if depth > 12:
        return None
    if var in var_map:
        v = var_map[var]
        if isinstance(v, str) and v.startswith("#"):
            return resolve_var(v[1:], var_map, depth + 1)
        if isinstance(v, str):
            return conv_texture(v)
    return None


COLORS = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
          "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"]
COLOR_RENAMES = {"silver": "light_gray"}
WOOD_RENAMES = {"big_oak": "dark_oak"}

VANILLA_TEXTURE_RENAMES = {
    "block/anvil_base": "block/anvil",
    "block/brick": "block/bricks",
    "block/concrete_powder_gray": "block/gray_concrete_powder",
    "block/fire_layer_0": "block/fire_0",
    "block/hardened_clay": "block/terracotta",
    "block/itemframe_background": "block/item_frame",
    "block/nether_brick": "block/nether_bricks",
    "block/stone_andesite": "block/andesite",
    "block/stone_andesite_smooth": "block/polished_andesite",
    "block/stone_diorite": "block/diorite",
    "block/stone_diorite_smooth": "block/polished_diorite",
    "block/stone_granite": "block/granite",
    "block/stone_granite_smooth": "block/polished_granite",
    "block/stone_slab_top": "block/smooth_stone",
}
for _color in COLORS:
    VANILLA_TEXTURE_RENAMES["block/concrete_" + _color] = "block/" + _color + "_concrete"
    VANILLA_TEXTURE_RENAMES["block/hardened_clay_stained_" + _color] = "block/" + _color + "_terracotta"
    VANILLA_TEXTURE_RENAMES["block/wool_colored_" + _color] = "block/" + _color + "_wool"
    VANILLA_TEXTURE_RENAMES["block/shulker_top_" + _color] = "block/" + _color + "_shulker_box"
for _old, _new in COLOR_RENAMES.items():
    VANILLA_TEXTURE_RENAMES["block/concrete_" + _old] = "block/" + _new + "_concrete"
    VANILLA_TEXTURE_RENAMES["block/hardened_clay_stained_" + _old] = "block/" + _new + "_terracotta"
    VANILLA_TEXTURE_RENAMES["block/wool_colored_" + _old] = "block/" + _new + "_wool"
    VANILLA_TEXTURE_RENAMES["block/shulker_top_" + _old] = "block/" + _new + "_shulker_box"
    VANILLA_TEXTURE_RENAMES["block/glass_" + _old] = "block/" + _new + "_stained_glass"
for _color in COLORS:
    VANILLA_TEXTURE_RENAMES["block/glass_" + _color] = "block/" + _color + "_stained_glass"
for _old_wood, _new_wood in WOOD_RENAMES.items():
    VANILLA_TEXTURE_RENAMES["block/log_" + _old_wood] = "block/" + _new_wood + "_log"
    VANILLA_TEXTURE_RENAMES["block/leaves_" + _old_wood] = "block/" + _new_wood + "_leaves"
    VANILLA_TEXTURE_RENAMES["block/planks_" + _old_wood] = "block/" + _new_wood + "_planks"
for _wood in ["oak", "spruce", "birch", "jungle", "acacia"]:
    VANILLA_TEXTURE_RENAMES["block/log_" + _wood] = "block/" + _wood + "_log"
    VANILLA_TEXTURE_RENAMES["block/leaves_" + _wood] = "block/" + _wood + "_leaves"
    VANILLA_TEXTURE_RENAMES["block/planks_" + _wood] = "block/" + _wood + "_planks"


def rename_vanilla_texture(ref):
    """Maps a 1.12 flattened texture name onto its 1.13+ name."""
    if not isinstance(ref, str):
        return ref
    namespace, _, path = ref.partition(":")
    if path and namespace != "minecraft":
        return ref
    if not path:
        path = namespace
    return "minecraft:" + VANILLA_TEXTURE_RENAMES.get(path, path)


def fix_texture_ref(ref):
    """Substitutes cfm texture references that do not exist in the converted resource pack."""
    if not isinstance(ref, str):
        return ref
    if ref.startswith("#"):
        return "minecraft:block/white_wool"
    namespace, _, path = ref.partition(":")
    if not path:
        namespace, path = "minecraft", namespace
    if namespace != "cfm":
        return rename_vanilla_texture(ref)
    if os.path.exists(os.path.join(OUT_ASSETS, "textures", path + ".png")):
        return ref
    head, _, tail = path.partition("/")
    candidates = []
    if tail.startswith("item"):
        candidates.append(head + "/" + tail[4:])
    if head == "item":
        candidates.append("item/" + tail.replace("item", ""))
    for candidate in candidates:
        if candidate and os.path.exists(os.path.join(OUT_ASSETS, "textures", candidate + ".png")):
            return "cfm:" + candidate
    warn("missing_texture", ref)
    return "minecraft:item/paper" if head == "item" else "minecraft:block/white_wool"


def bake_model(model_name, variant_textures):
    """Flatten a cfm block model into a standalone model dict with absolute texture refs."""
    m = load_block_model(model_name)
    var_map = dict(m.get("textures") or {})
    var_map.update(variant_textures or {})
    out = {}
    if m.get("display"):
        out["display"] = m["display"]
    if m.get("elements"):
        out["elements"] = m["elements"]
    # resolve every texture var, keep only ones actually used
    used = set()
    for el in out.get("elements") or []:
        for face in (el.get("faces") or {}).values():
            t = face.get("texture")
            if isinstance(t, str) and t.startswith("#"):
                used.add(t[1:])
    textures = {}
    for key in sorted(used):
        resolved = resolve_var(key, var_map)
        if resolved:
            textures[key] = resolved
        else:
            textures[key] = "minecraft:block/stone"
            warn("unresolved_texture", f"{model_name}:{key}")
    if "particle" not in textures:
        textures["particle"] = next((v for k, v in textures.items() if k != "particle"), "minecraft:block/stone")
    textures = {key: fix_texture_ref(value) for key, value in textures.items()}
    out["textures"] = textures
    if "elements" not in out:
        out["elements"] = []
    return out

# ---------------------------------------------------------------- model rotation helpers (0..16 box space)
def rot_point(x, y, z, angle, axis):
    a = math.radians(angle)
    ca, sa = math.cos(a), math.sin(a)
    if axis == "y":
        return (x * ca + z * sa, y, -x * sa + z * ca)
    if axis == "x":
        return (x, y * ca - z * sa, y * sa + z * ca)
    if axis == "z":
        return (x * ca - y * sa, x * sa + y * ca, z)
    return (x, y, z)

FULL_CUBE = [0.0, 0.0, 0.0, 16.0, 16.0, 16.0]
MIN_THICKNESS = 0.5  # pixels; flat model planes become thin boxes instead of vanishing


def hash12(value):
    """Stable short hash used to name generated models."""
    blob = value if isinstance(value, str) else json.dumps(value, sort_keys=True)
    return hashlib.sha1(blob.encode()).hexdigest()[:12]


def boxes_from_elements(elements, x_rot=0, y_rot=0):
    boxes = []
    for el in elements or []:
        f = el.get("from")
        t = el.get("to")
        if not f or not t:
            continue
        # element-internal rotation: approximate by rotating corners
        pts = [(px, py, pz) for px in (f[0], t[0]) for py in (f[1], t[1]) for pz in (f[2], t[2])]
        rotated = []
        for (px, py, pz) in pts:
            p = (px - 8, py - 8, pz - 8)
            r = el.get("rotation")
            if r:
                p = rot_point(*p, r.get("angle", 0), r.get("axis", "y"))
                org = r.get("origin", [8, 8, 8])
                p = (p[0] + org[0] - 8, p[1] + org[1] - 8, p[2] + org[2] - 8)
                p = (p[0], p[1], p[2])
            rotated.append(p)
        if x_rot:
            rotated = [rot_point(*p, x_rot, "x") for p in rotated]
        if y_rot:
            rotated = [rot_point(*p, y_rot, "y") for p in rotated]
        xs = [p[0] + 8 for p in rotated]
        ys = [p[1] + 8 for p in rotated]
        zs = [p[2] + 8 for p in rotated]
        boxes.append([round(min(xs), 3), round(min(ys), 3), round(min(zs), 3),
                      round(max(xs), 3), round(max(ys), 3), round(max(zs), 3)])
    # clamp to block, giving flat planes a minimum thickness so they still contribute a shape
    clamped = []
    for b in boxes:
        b = [max(0.0, b[0]), max(0.0, b[1]), max(0.0, b[2]), min(16.0, b[3]), min(16.0, b[4]), min(16.0, b[5])]
        for axis in range(3):
            if b[axis + 3] - b[axis] < MIN_THICKNESS:
                centre = (b[axis] + b[axis + 3]) / 2
                b[axis] = max(0.0, centre - MIN_THICKNESS / 2)
                b[axis + 3] = min(16.0, b[axis] + MIN_THICKNESS)
        if b[3] > b[0] and b[4] > b[1] and b[5] > b[2]:
            clamped.append([round(v, 3) for v in b])
    return clamped

# ---------------------------------------------------------------- blockstate conversion
def merge_dict(a, b):
    out = dict(a)
    for k, v in b.items():
        if isinstance(v, dict) and isinstance(out.get(k), dict):
            out[k] = merge_dict(out[k], v)
        else:
            out[k] = v
    return out

def norm_apply(apply_entry):
    a = dict(apply_entry)
    if "model" in a and a["model"].startswith("cfm:") and not a["model"].startswith("cfm:block/"):
        a["model"] = "cfm:block/" + a["model"].split(":", 1)[1]
    return a

def norm_when(when):
    if not isinstance(when, dict):
        return when
    out = {}
    for k, v in when.items():
        if k in ("OR", "AND"):
            out[k] = [norm_when(x) for x in v]
        else:
            if isinstance(v, str):
                if v in ("true", "false"):
                    v = v == "true"
            out[k] = v
    return out

def props_from_variant_key(key):
    props = {}
    for part in key.split(","):
        if not part:
            continue
        if "=" not in part:
            props["__single__"] = part
            continue
        k, v = part.split("=", 1)
        props[k] = v
    return props

def value_kind(values):
    if values and all(v in ("true", "false") for v in values):
        return "bool"
    if values and all(v.lstrip("-").isdigit() for v in values):
        return "int"
    return "string"

def walk_when(when, note):
    """Records every property value used in a multipart condition."""
    if not isinstance(when, dict):
        return
    for key, value in when.items():
        if key in ("OR", "AND"):
            for child in value:
                walk_when(child, note)
        elif isinstance(value, bool) or (isinstance(value, str) and value in ("true", "false")):
            # boolean properties always have both values, even when only one is tested
            note(key, "true")
            note(key, "false")
        elif isinstance(value, list):
            for child in value:
                note(key, child)
        else:
            note(key, value)


def emit_variant(name, key, merged, model_cache):
    """Bakes one variant description into a standalone model and returns (variant, boxes)."""
    if "submodel" in merged:
        # forge "submodel" entries (glass panes inside a block) are not portable, use a cube model
        texs = {k: conv_texture(v) for k, v in (merged.get("textures") or {}).items()}
        allt = texs.get("pane") or texs.get("all") or texs.get("particle") or "minecraft:block/oak_planks"
        gen_name = "gen/cube_%s_%s" % (name, hash12(key))
        model_cache[gen_name] = {"parent": "minecraft:block/cube_all", "textures": {"all": allt}}
        return {"model": "cfm:block/" + gen_name}, [FULL_CUBE]
    mdl = merged.get("model")
    if not mdl:
        warn("no_model_in_variant", "%s:%s" % (name, key))
        return None, []
    mname = mdl.split(":", 1)[-1]
    if mname.startswith("block/"):
        mname = mname[len("block/"):]
    if os.path.exists(os.path.join(SRC, "models/block", mname + ".json")):
        baked = bake_model(mname, merged.get("textures"))
        gen_name = "gen/%s_%s" % (mname, hash12(baked))
        model_cache[gen_name] = baked
        variant = {"model": "cfm:block/" + gen_name}
        for field in ("x", "y", "uvlock", "weight"):
            if field in merged:
                variant[field] = merged[field]
        return variant, boxes_from_elements(baked.get("elements"), merged.get("x", 0), merged.get("y", 0))
    # vanilla model passthrough: the game resolves the parent, keep the variant textures
    parent = mdl if ":" in mdl else "minecraft:block/" + mdl
    if parent.startswith("minecraft:") and "/" not in parent.split(":", 1)[1]:
        parent = "minecraft:block/" + parent.split(":", 1)[1]
    texs = {k: conv_texture(v) for k, v in (merged.get("textures") or {}).items()}
    gen_name = "gen/vanilla_%s_%s" % (parent.split(":", 1)[1].replace("/", "_"), hash12(texs))
    model_cache[gen_name] = {"parent": parent, "textures": texs}
    variant = {"model": "cfm:block/" + gen_name}
    for field in ("x", "y", "uvlock"):
        if field in merged:
            variant[field] = merged[field]
    return variant, [FULL_CUBE]


def convert_blockstate(name):
    data = load_json(os.path.join(SRC, "blockstates", name + ".json"))
    if data is None:
        return None
    result = {"id": name, "properties": [], "variants": [], "is_multipart": False}
    prop_values = collections.OrderedDict()

    def note(pname, value):
        bucket = prop_values.setdefault(pname, [])
        if str(value) not in bucket:
            bucket.append(str(value))

    if "multipart" in data:
        result["is_multipart"] = True
        parts = []
        for part in data["multipart"]:
            when = part.get("when")
            apply_ = norm_apply(part.get("apply", {}))
            walk_when(when, note)
            new_part = {"apply": apply_}
            if when is not None:
                new_part["when"] = norm_when(when)
            parts.append(new_part)
        shapes = []
        multipart_models = {}
        for part in parts:
            apply_ = part["apply"]
            model = apply_.get("model", "")
            if not model.startswith("cfm:block/"):
                continue
            model_name = model.split(":", 1)[1][len("block/"):]
            baked = bake_model(model_name, apply_.get("textures"))
            gen_name = "gen/%s_%s" % (model_name, hash12(baked))
            multipart_models[gen_name] = baked
            apply_["model"] = "cfm:block/" + gen_name
            shapes.extend(boxes_from_elements(baked.get("elements"), apply_.get("x", 0), apply_.get("y", 0)))
        result["multipart"] = parts
        result["shapes"] = shapes or [FULL_CUBE]
        result["variant_models"] = multipart_models
        result["item_model_source"] = None
    else:
        variants = data.get("variants") or {}
        defaults = data.get("defaults") or {}
        inventory = variants.get("inventory")
        entries = []  # (variant key, [ merged variant description ])
        normalised = {k: v for k, v in variants.items() if k != "inventory"}
        property_style = bool(normalised) and all(
            isinstance(v, dict) and v and all(isinstance(x, dict) for x in v.values()) and "=" not in k
            for k, v in normalised.items())
        if property_style:
            properties = list(normalised.keys())
            for pname in properties:
                for value in normalised[pname].keys():
                    note(pname, value)
            for combo in itertools.product(*[list(normalised[p].keys()) for p in properties]):
                merged = json.loads(json.dumps(defaults))
                for pname, value in zip(properties, combo):
                    merged = merge_dict(merged, normalised[pname][value])
                entries.append((",".join("%s=%s" % (p, v) for p, v in sorted(zip(properties, combo))), [merged]))
        else:
            for key, value in normalised.items():
                merged_list = [merge_dict(defaults, v) for v in value] if isinstance(value, list)                     else [merge_dict(defaults, value)]
                entries.append((key, merged_list))
                for pname, pvalue in props_from_variant_key(key).items():
                    if pname != "__single__":
                        note(pname, pvalue)

        vanilla_variants = collections.OrderedDict()
        shapes_by_key = {}
        model_cache = {}
        for key, merged_list in entries:
            out_list = []
            boxes = []
            for merged in merged_list:
                variant, variant_boxes = emit_variant(name, key, merged, model_cache)
                if variant is None:
                    continue
                out_list.append(variant)
                boxes.extend(variant_boxes)
            if not out_list:
                continue
            unique = []
            for variant in out_list:
                if variant not in unique:
                    unique.append(variant)
            vanilla_variants[key] = unique[0] if len(unique) == 1 else unique
            shapes_by_key[key] = boxes or [FULL_CUBE]
        if not [p for p in prop_values if p != "__single__"] and len(vanilla_variants) == 1:
            # a block without properties has exactly one state, addressed by the empty variant key
            vanilla_variants = collections.OrderedDict([("", next(iter(vanilla_variants.values())))])
            shapes_by_key = {"": next(iter(shapes_by_key.values()))}
        result["variants"] = list(vanilla_variants.items())
        result["shapes"] = shapes_by_key
        result["variant_models"] = model_cache
        result["item_model_source"] = None
        if inventory:
            item_variant = inventory if not isinstance(inventory, list) else inventory[0]
            item_variant = merge_dict(defaults, item_variant)
            model = item_variant.get("model", "")
            model_name = model.split(":", 1)[-1]
            if model_name.startswith("block/"):
                model_name = model_name[len("block/"):]
            result["item_model_source"] = (model_name, item_variant.get("textures"))

    properties_out = []
    for pname, values in prop_values.items():
        if pname == "__single__":
            continue
        if set(values) == {"true"}:
            values = ["true", "false"]
        elif set(values) == {"false"}:
            values = ["false", "true"]
        if value_kind(values) == "bool":
            ordered = [v for v in ("true", "false") if v in values] or ["false", "true"]
            kind = "bool"
        elif pname == "facing" and set(values) >= {"north", "south", "east", "west"}:
            ordered = ["north", "south", "east", "west"] + [v for v in values if v not in ("north", "south", "east", "west")]
            kind = "facing"
        else:
            ordered = list(values)
            kind = value_kind(values)
        properties_out.append({"name": pname, "type": kind, "values": ordered})
    result["properties"] = properties_out
    return result

# ---------------------------------------------------------------- main
def clean_generated_directories():
    """Removes output files from earlier runs so stale variants cannot leak into the mod."""
    for relative in ("blockstates", "models/item", "models/block/gen", "items", "../data/cfm/loot_table/blocks"):
        directory = os.path.normpath(os.path.join(OUT_ASSETS, relative))
        if not os.path.isdir(directory):
            continue
        for name in os.listdir(directory):
            path = os.path.join(directory, name)
            if os.path.isdir(path):
                shutil.rmtree(path)
            else:
                os.remove(path)


def main():
    clean_generated_directories()
    os.makedirs(os.path.join(OUT_ASSETS, "blockstates"), exist_ok=True)
    os.makedirs(os.path.join(OUT_ASSETS, "models/block/gen"), exist_ok=True)
    os.makedirs(os.path.join(OUT_ASSETS, "models/item"), exist_ok=True)
    os.makedirs(os.path.join(OUT_ASSETS, "items"), exist_ok=True)
    os.makedirs(os.path.join(OUT_DATA, "loot_table/blocks"), exist_ok=True)
    os.makedirs(os.path.join(OUT_DATA, "recipe"), exist_ok=True)

    # textures
    for sub in ("blocks", "items", "gui"):
        src = os.path.join(SRC, "textures", sub)
        if not os.path.isdir(src):
            continue
        dst_sub = {"blocks": "block", "items": "item", "gui": "gui"}[sub]
        for p in glob.glob(os.path.join(src, "**", "*.png"), recursive=True):
            rel = os.path.relpath(p, src)
            dst = os.path.join(OUT_ASSETS, "textures", dst_sub, rel)
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            shutil.copy2(p, dst)

    blockdata = []
    blocks = sorted(os.path.splitext(os.path.basename(f))[0]
                    for f in glob.glob(os.path.join(SRC, "blockstates", "*.json")))
    for name in blocks:
        if name in STALE:
            continue
        try:
            info = convert_blockstate(name)
        except Exception as e:
            warn("convert_error", f"{name}: {e}")
            continue
        if info is None:
            continue
        blockdata.append(info)

        # write blockstate
        if info["is_multipart"]:
            bs = {"multipart": info["multipart"]}
        elif not info["properties"] and len(info["variants"]) == 1:
            only = info["variants"][0][1]
            bs = {"variants": {"": only}}
        else:
            bs = {"variants": collections.OrderedDict(info["variants"])}
        with open(os.path.join(OUT_ASSETS, "blockstates", name + ".json"), "w", encoding="utf-8") as f:
            json.dump(bs, f, indent=2)

        # write generated models
        for gen_name, baked in (info.get("variant_models") or {}).items():
            p = os.path.join(OUT_ASSETS, "models/block", gen_name + ".json")
            os.makedirs(os.path.dirname(p), exist_ok=True)
            with open(p, "w", encoding="utf-8") as f:
                json.dump(baked, f, separators=(",", ":"))
        info.pop("variant_models", None)

        # loot table
        loot = {
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1,
                "bonus_rolls": 0,
                "entries": [{"type": "minecraft:item", "name": "cfm:" + name}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]
            }]
        }
        with open(os.path.join(OUT_DATA, "loot_table/blocks", name + ".json"), "w", encoding="utf-8") as f:
            json.dump(loot, f, indent=2)

        # block item model
        item_model = None
        src_model = info.get("item_model_source")
        if src_model:
            baked = bake_model(src_model[0], src_model[1])
            blob = json.dumps(baked, sort_keys=True)
            h = hashlib.sha1(blob.encode()).hexdigest()[:12]
            gen_name = f"gen/{src_model[0]}_{h}"
            p = os.path.join(OUT_ASSETS, "models/block", gen_name + ".json")
            os.makedirs(os.path.dirname(p), exist_ok=True)
            with open(p, "w", encoding="utf-8") as f:
                json.dump(baked, f, separators=(",", ":"))
            item_model = "cfm:block/" + gen_name
        elif info["is_multipart"]:
            # pick first apply model
            for part in info["multipart"]:
                mdl = part["apply"].get("model")
                if mdl:
                    item_model = mdl
                    break
        else:
            if info["variants"]:
                v = info["variants"][0][1]
                if isinstance(v, list):
                    v = v[0]
                item_model = v.get("model")
        if item_model:
            with open(os.path.join(OUT_ASSETS, "items", name + ".json"), "w", encoding="utf-8") as f:
                json.dump({"model": {"type": "minecraft:model", "model": item_model}}, f, indent=2)

    # item models (standalone items)
    item_names = []
    for p in sorted(glob.glob(os.path.join(SRC, "models/item/*.json"))):
        iname = os.path.splitext(os.path.basename(p))[0]
        if iname + ".json" in [os.path.basename(x) for x in glob.glob(os.path.join(SRC, "blockstates", "*.json"))]:
            continue
        d = load_json(p) or {}
        parent = d.get("parent", "")
        pns, pp = (parent.split(":", 1) if ":" in parent else ("minecraft", parent))
        if pns == "cfm" and pp.startswith("block/"):
            # block item, already handled through blockstates
            continue
        textures = {k: fix_texture_ref(conv_texture(v)) for k, v in (d.get("textures") or {}).items()}
        model = {"parent": "minecraft:item/generated", "textures": textures}
        if "display" in d:
            model["display"] = d["display"]
        with open(os.path.join(OUT_ASSETS, "models/item", iname + ".json"), "w", encoding="utf-8") as f:
            json.dump(model, f, indent=2)
        with open(os.path.join(OUT_ASSETS, "items", iname + ".json"), "w", encoding="utf-8") as f:
            json.dump({"model": {"type": "minecraft:model", "model": "cfm:item/" + iname}}, f, indent=2)
        item_names.append(iname)

    # items that only exist as textures upstream (no item model json)
    for iname, texture in {"item_log": "itemlog"}.items():
        if iname in item_names:
            continue
        with open(os.path.join(OUT_ASSETS, "models/item", iname + ".json"), "w", encoding="utf-8") as f:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "cfm:item/" + texture}}, f, indent=2)
        with open(os.path.join(OUT_ASSETS, "items", iname + ".json"), "w", encoding="utf-8") as f:
            json.dump({"model": {"type": "minecraft:model", "model": "cfm:item/" + iname}}, f, indent=2)
        item_names.append(iname)

    # copy item textures that live in the item-model folder as separate files
    runtime_blocks = []
    for b in blockdata:
        boxes = b["shapes"]
        if isinstance(boxes, list):
            boxes = {"": boxes}
        runtime_blocks.append({
            "id": b["id"],
            "props": [{"n": p["name"], "v": p["values"]} for p in b["properties"]],
            "boxes": boxes,
        })
    colour_suffixes = ("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
                       "light_gray", "silver", "cyan", "purple", "blue", "brown", "green", "red", "black")
    colour_blocks = {b["id"] for b in blockdata
                     if any(p["name"] == "colour" for p in b["properties"])}

    def is_colour_variant(name):
        for suffix in colour_suffixes:
            if name.endswith("_" + suffix) and name[:-(len(suffix) + 1)] in colour_blocks:
                return True
        return False

    block_ids = {b["id"] for b in blockdata}
    runtime = {"blocks": runtime_blocks,
               "items": sorted(n for n in set(item_names) if n not in block_ids and not is_colour_variant(n))}
    with open(os.path.join(PROJ, "tools", "blockdata.json"), "w", encoding="utf-8") as f:
        json.dump(runtime, f, separators=(",", ":"), ensure_ascii=False)
    with open(os.path.join(OUT_DATA, "furniture.json"), "w", encoding="utf-8") as f:
        json.dump(runtime, f, separators=(",", ":"), ensure_ascii=False)

    print(f"blocks={len(blockdata)} items={len(item_names)} variants={sum(len(b['variants']) for b in blockdata)}")
    for k, c in warnings.most_common():
        print(f"WARN {k}: {c} e.g. {warn_samples[k][:5]}")

if __name__ == "__main__":
    main()