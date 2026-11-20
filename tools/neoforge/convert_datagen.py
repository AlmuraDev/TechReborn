"""Turn TechReborn's Fabric datagen output into NeoForge data, in place.

TechReborn's resources (recipes, models, loot tables, tags, worldgen...) are not in the repository: upstream
generates them with Fabric datagen at build time. The NeoForge branch can't run that datagen, so the output is
generated once on the Fabric branch and committed here under src/main/generated, then run through this script.

To refresh it after an upstream merge:
  1. on the Fabric branch (26.3):  ./gradlew runDatagen
  2. copy src/main/generated over to this branch (delete the old folder first)
  3. python tools/neoforge/convert_datagen.py

What it changes:
  - "fabric:load_conditions" -> "neoforge:conditions" (all_mods_loaded, any_mods_loaded, tags_populated, not,
    and, or; other conditions such as techreborn:worldgen_config only get "condition" renamed to "type")
  - custom ingredients: "fabric:type" -> "neoforge:ingredient_type"
  - data/<ns>/fabric/biome_modifier/*.json -> data/<ns>/neoforge/biome_modifier/*.json with
    "fabric:add_features" -> "neoforge:add_features" (same fields)
  - removes the datagen .cache folder

It is safe to run more than once.
"""

import json
import os
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
GENERATED = ROOT / "src" / "main" / "generated"
if os.name == "nt":
    # Some recipe names make paths longer than Windows' 260 character limit
    GENERATED = Path("\\\\?\\" + str(GENERATED))


def convert_condition(cond):
    """Returns a list of NeoForge conditions for one Fabric condition."""
    kind = cond.get("condition")
    if kind is None:
        # Already a NeoForge condition
        return [cond]
    if kind == "fabric:all_mods_loaded":
        return [{"type": "neoforge:mod_loaded", "modid": mod} for mod in cond["values"]]
    if kind == "fabric:any_mods_loaded":
        return [{"type": "neoforge:or", "values": [{"type": "neoforge:mod_loaded", "modid": mod} for mod in cond["values"]]}]
    if kind == "fabric:tags_populated":
        registry = cond.get("registry", "minecraft:item")
        out = []
        for tag in cond["values"]:
            empty = {"type": "neoforge:tag_empty", "tag": tag}
            if registry != "minecraft:item":
                empty["registry"] = registry
            out.append({"type": "neoforge:not", "value": empty})
        return out
    if kind == "fabric:not":
        inner = convert_condition(cond["value"])
        value = inner[0] if len(inner) == 1 else {"type": "neoforge:and", "values": inner}
        return [{"type": "neoforge:not", "value": value}]
    if kind in ("fabric:and", "fabric:or"):
        values = [c for child in cond["values"] for c in convert_condition(child)]
        return [{"type": "neoforge:" + kind.split(":")[1], "values": values}]
    if kind.startswith("fabric:"):
        raise ValueError("Unknown Fabric condition " + kind)
    converted = {"type": kind}
    converted.update({k: v for k, v in cond.items() if k != "condition"})
    return [converted]


def convert(node):
    """Converts a JSON value; returns (new value, changed)."""
    changed = False
    if isinstance(node, dict):
        out = {}
        for key, value in node.items():
            if key == "fabric:load_conditions":
                out["neoforge:conditions"] = [c for cond in value for c in convert_condition(cond)]
                changed = True
                continue
            if key == "fabric:type":
                key = "neoforge:ingredient_type"
                changed = True
            if key == "type" and value == "fabric:add_features":
                value = "neoforge:add_features"
                changed = True
            value, child_changed = convert(value)
            changed |= child_changed
            out[key] = value
        # Keep the conditions first, like NeoForge's own datagen
        if "neoforge:conditions" in out:
            out = {"neoforge:conditions": out.pop("neoforge:conditions"), **out}
        return out, changed
    if isinstance(node, list):
        out = []
        for value in node:
            value, child_changed = convert(value)
            changed |= child_changed
            out.append(value)
        return out, changed
    return node, False


def main():
    if not GENERATED.is_dir():
        sys.exit(f"{GENERATED} not found: run the Fabric datagen first (see the top of this file)")

    cache = GENERATED / ".cache"
    if cache.is_dir():
        shutil.rmtree(cache)

    moved = 0
    for fabric_dir in GENERATED.glob("data/*/fabric/biome_modifier"):
        target = fabric_dir.parent.parent / "neoforge" / "biome_modifier"
        target.mkdir(parents=True, exist_ok=True)
        for file in fabric_dir.glob("*.json"):
            shutil.move(str(file), str(target / file.name))
            moved += 1
        shutil.rmtree(fabric_dir.parent)

    changed_files = 0
    for file in GENERATED.rglob("*.json"):
        text = file.read_text(encoding="utf-8")
        if "fabric:" not in text:
            continue
        data, changed = convert(json.loads(text))
        if changed:
            file.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
            changed_files += 1

    left = [str(f.relative_to(GENERATED)) for f in GENERATED.rglob("*.json") if '"fabric:' in f.read_text(encoding="utf-8")]
    print(f"moved {moved} biome modifiers, converted {changed_files} files")
    if left:
        print("still mention fabric:", *left, sep="\n  ")
        sys.exit(1)


if __name__ == "__main__":
    main()
