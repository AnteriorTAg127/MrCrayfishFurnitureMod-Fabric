#!/usr/bin/env python3
"""Generates the vanilla block tags used by the furniture blocks.

The 1.12 mod relied on Forge's ``setHarvestLevel`` and on the vanilla ``wooden``/``rock``
material types, neither of which exists on 26.2. Block tags are the modern replacement:
they decide which tool breaks a block quickly and whether the block needs a tool at all.

The heuristics below only look at the registry name, which mirrors the material of the
original block:

* stone, metal, ceramic and glass appliance parts are mined with a pickaxe;
* everything else (wood, wool, plants) is mined with an axe.

Run from the project root::

    python3 tools/convert_tags.py
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BLOCKS = os.path.join(ROOT, "src", "main", "resources", "assets", "cfm", "blockstates")
TAGS = os.path.join(ROOT, "src", "main", "resources", "data", "minecraft", "tags", "block")

PICKAXE = (
    "granite", "diorite", "andesite", "stone", "chimney", "counter", "sink", "bath",
    "toilet", "basin", "fire_pit", "fireplace", "grill", "oven", "microwave", "fridge",
    "freezer", "dishwasher", "washing_machine", "electric_fence", "mirror", "kitchen",
)


def block_ids():
    return sorted(name[:-5] for name in os.listdir(BLOCKS) if name.endswith(".json"))


def tool_for(block_id):
    for token in PICKAXE:
        if token in block_id:
            return "pickaxe"
    return "axe"


def write(path, values):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    data = {"replace": False, "values": values}
    with open(path, "w", encoding="utf-8") as handle:
        json.dump(data, handle, indent=2, sort_keys=False)
        handle.write("\n")


def main():
    groups = {"axe": [], "pickaxe": []}
    for block_id in block_ids():
        groups[tool_for(block_id)].append("cfm:" + block_id)
    for tool, values in groups.items():
        write(os.path.join(TAGS, "mineable", tool + ".json"), values)
    write(os.path.join(TAGS, "needs_stone_tool.json"), groups["pickaxe"])
    print("SUMMARY: axe=%d pickaxe=%d needs_stone_tool=%d"
          % (len(groups["axe"]), len(groups["pickaxe"]), len(groups["pickaxe"])))


if __name__ == "__main__":
    main()