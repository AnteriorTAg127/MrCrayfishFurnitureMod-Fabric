#!/usr/bin/env python3
"""Port the 1.12.2 sound assets of MrCrayfish's Furniture Mod to the 26.2 layout.

Inputs (read only):
    <upstream>/src/main/resources/assets/cfm/sounds.json
    <upstream>/src/main/resources/assets/cfm/sounds/**.ogg
    <upstream>/src/main/resources/assets/cfm/lang/en_us.lang

<upstream> defaults to the sibling checkout ../upstream-1.12.2 and can be overridden with
the CFM_UPSTREAM environment variable.

Outputs:
    src/main/resources/assets/cfm/sounds.json       modern sound event registry
    src/main/resources/assets/cfm/sounds/**.ogg     copied sound files (same relative path)
    src/main/resources/assets/cfm/lang/en_us.json   merged subtitle keys

Format notes, verified against the 26.2 runtime (no assets/minecraft/sounds.json is
shipped in the local loom client jar, so the loader itself was decompiled instead):

  * sounds.json keys are *bare* paths: the namespace comes from the file location
    (assets/<ns>/sounds.json). SoundManager.prepare() builds the event id with
    Identifier.fromNamespaceAndPath(packNamespace, key), and that path validator
    rejects ':'.  A key like "cfm:door_bell" would therefore throw
    "Non [a-z0-9/._-] character in path of location: cfm:cfm:door_bell" while the
    sound list is loaded, so only paths are written here.
  * every sound "name" is a fully qualified identifier without the leading
    "sounds/" directory and without the ".ogg" extension: Sound.SOUND_LISTER is
    new FileToIdConverter("sounds", ".ogg"), so "cfm:door_bell" resolves to
    assets/cfm/sounds/door_bell.ogg.
  * "category" no longer exists in sounds.json; the SoundSource is chosen by the
    playSound() call site, so the 1.12 "category" field is dropped.
  * keys accepted per sound entry: name, volume, pitch, weight, stream, preload,
    attenuation_distance, type (SoundEventRegistrationSerializer).
"""
from __future__ import annotations

import json
import shutil
from pathlib import Path

import os

PROJECT = Path(__file__).resolve().parent.parent
UPSTREAM_ROOT = Path(os.environ.get("CFM_UPSTREAM") or (PROJECT.parent / "upstream-1.12.2"))
UPSTREAM_ASSETS = UPSTREAM_ROOT / "src/main/resources/assets/cfm"
PROJECT_ASSETS = PROJECT / "src/main/resources/assets/cfm"
SOUNDS_JAVA = PROJECT / "src/main/java/com/mrcrayfish/furniture/sound/FurnitureSounds.java"

MOD_ID = "cfm"
DEFAULT_NAMESPACE = "minecraft"

# 1.12 subtitle keys that can be reused verbatim, most specific first.
SUBTITLE_CANDIDATES = ("subtitles.{ns}.{path}", "subtitles.{path}")


def read_json(path: Path):
    with path.open(encoding="utf-8-sig") as handle:
        return json.load(handle)


def write_json(path: Path, data) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8") as handle:
        json.dump(data, handle, indent=2, ensure_ascii=False, sort_keys=True)
        handle.write("\n")


def write_sounds_json(path: Path, events: dict[str, dict]) -> None:
    """Write sounds.json in the compact vanilla style (one sound entry per line)."""
    lines = ["{"]
    names = list(events)
    for index, name in enumerate(names):
        sounds = events[name]["sounds"]
        lines.append(f'  {json.dumps(name)}: {{')
        lines.append(f'    "subtitle": {json.dumps(events[name]["subtitle"], ensure_ascii=False)},')
        if len(sounds) == 1:
            lines.append(f'    "sounds": [{json.dumps(sounds[0], ensure_ascii=False)}]')
        else:
            lines.append('    "sounds": [')
            for sound_index, sound in enumerate(sounds):
                comma = "," if sound_index < len(sounds) - 1 else ""
                lines.append(f'      {json.dumps(sound, ensure_ascii=False)}{comma}')
            lines.append("    ]")
        lines.append("  }" + ("," if index < len(names) - 1 else ""))
    lines.append("}")
    text = "\n".join(lines) + "\n"
    if json.loads(text) != events:  # never emit something the loader would read differently
        raise SystemExit("internal error: sounds.json round-trip mismatch")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def read_lang(path: Path) -> dict[str, str]:
    """Read a 1.12 .lang file (key=value, '#' comments)."""
    entries: dict[str, str] = {}
    if not path.exists():
        return entries
    with path.open(encoding="utf-8-sig") as handle:
        for line in handle:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            entries[key.strip()] = value.strip()
    return entries


def split_identifier(identifier: str) -> tuple[str, str]:
    """Split "cfm:door_bell" into (namespace, path); a bare name is vanilla's."""
    if ":" in identifier:
        namespace, path = identifier.split(":", 1)
        return namespace, path
    return DEFAULT_NAMESPACE, identifier


def sound_path(identifier: str) -> str:
    """Normalise a 1.12 sound reference to the modern path form ("sounds/" and ".ogg" gone)."""
    namespace, path = split_identifier(identifier)
    if path.startswith("sounds/"):
        path = path[len("sounds/"):]
    for suffix in (".ogg", ".wav"):
        if path.endswith(suffix):
            path = path[: -len(suffix)]
    return f"{namespace}:{path}"


def humanize(path: str) -> str:
    """Fallback subtitle text: the last id segment, underscored words title-cased."""
    words = path.rsplit(".", 1)[-1].replace("_", " ").split()
    return " ".join(word.capitalize() for word in words)


def subtitle_key(lang: dict[str, str], path: str) -> tuple[str, str, bool]:
    """Return (translation key, display text, reused_from_upstream)."""
    for template in SUBTITLE_CANDIDATES:
        key = template.format(ns=MOD_ID, path=path)
        if key in lang:
            return key, lang[key], True
    key = f"cfm.subtitle.{path}"
    return key, humanize(path), False


def convert_sounds(entry) -> list[dict]:
    """Convert the sound list of one 1.12 sounds.json value to the modern form."""
    sounds = []
    for raw in entry.get("sounds", []):
        if isinstance(raw, str):
            sounds.append({"name": sound_path(raw), "stream": False})
            continue
        sound = {"name": sound_path(raw["name"]), "stream": bool(raw.get("stream", False))}
        for field in ("volume", "pitch", "weight"):
            if field in raw:
                sound[field] = raw[field]
        sounds.append(sound)
    return sounds


def main() -> int:
    upstream_sounds = read_json(UPSTREAM_ASSETS / "sounds.json")
    upstream_lang = read_lang(UPSTREAM_ASSETS / "lang/en_us.lang")

    events: dict[str, dict] = {}
    missing: list[str] = []
    foreign: list[str] = []
    subtitles: dict[str, str] = {}
    reused_subtitles = 0

    for raw_key, entry in upstream_sounds.items():
        _, path = split_identifier(raw_key)
        subtitle, text, reused = subtitle_key(upstream_lang, path)
        converted = {"subtitle": subtitle, "sounds": convert_sounds(entry)}
        events[path] = converted
        subtitles[subtitle] = text
        reused_subtitles += int(reused)

        for sound in converted["sounds"]:
            namespace, sound_file = split_identifier(sound["name"])
            if namespace != MOD_ID:
                foreign.append(sound["name"])
                continue
            if not (UPSTREAM_ASSETS / "sounds" / f"{sound_file}.ogg").is_file():
                missing.append(sound["name"])

    # Copy every .ogg, preserving its path below assets/cfm/sounds/.
    copied = 0
    for ogg in sorted((UPSTREAM_ASSETS / "sounds").rglob("*.ogg")):
        target = PROJECT_ASSETS / "sounds" / ogg.relative_to(UPSTREAM_ASSETS / "sounds")
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(ogg, target)
        copied += 1

    write_sounds_json(PROJECT_ASSETS / "sounds.json", events)

    # Merge the subtitle keys into the existing language file, keeping everything else.
    lang_file = PROJECT_ASSETS / "lang/en_us.json"
    lang = read_json(lang_file) if lang_file.exists() else {}
    added = replaced = 0
    for key, value in subtitles.items():
        if key not in lang:
            lang[key] = value
            added += 1
        elif lang[key] != value:
            lang[key] = value
            replaced += 1
    write_json(lang_file, lang)

    # Cross-check the hand written registry against the converted json.
    java_state = "missing java file"
    if SOUNDS_JAVA.exists():
        text = SOUNDS_JAVA.read_text(encoding="utf-8")
        start = text.find("PATHS")
        block = text[start : text.find("};", start)] if start >= 0 else ""
        java_ids = {token.strip('"') for token in block.split('"')[1::2]}
        if java_ids == set(events):
            java_state = f"ok ({len(java_ids)} ids match)"
        else:
            java_state = "MISMATCH " + str(sorted(java_ids ^ set(events)))

    print(f"sound events:          {len(events)}")
    print(f"sound files referenced: {sum(len(event['sounds']) for event in events.values())}")
    print(f"ogg files copied:      {copied}")
    print(f"missing ogg files:     {len(missing)}" + (f" -> {', '.join(sorted(set(missing)))}" if missing else ""))
    print(f"foreign namespaces:    {len(foreign)}" + (f" -> {', '.join(sorted(set(foreign)))}" if foreign else ""))
    print(f"subtitle keys:         {len(subtitles)} (reused from 1.12 lang: {reused_subtitles}, added: {added}, updated: {replaced})")
    print(f"FurnitureSounds.java:  {java_state}")
    print(
        f"SUMMARY: events={len(events)} ogg_copied={copied} missing={len(missing)} "
        f"subtitles={len(subtitles)}"
    )
    return 1 if missing else 0


if __name__ == "__main__":
    raise SystemExit(main())