#!/usr/bin/env python3
"""
Solar Icons generator for Compose Multiplatform.
Fetches official SVGs from https://github.com/480-Design/Solar-Icon-Set,
separates duotone (opacity < 1.0) and primary layers, and generates Compose Kotlin code.

Usage:
    python3 scripts/generate_solar_icons.py "Settings"
    python3 scripts/generate_solar_icons.py "Bell"
"""

import sys
import json
import urllib.request
import urllib.parse
import xml.etree.ElementTree as ET

REPO_BASE = "https://raw.githubusercontent.com/480-Design/Solar-Icon-Set/main"
TREE_API = "https://api.github.com/repos/480-Design/Solar-Icon-Set/git/trees/main?recursive=1"

def fetch_url(url: str) -> str:
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
    with urllib.request.urlopen(req) as resp:
        return resp.read().decode("utf-8")

def parse_svg(svg_text: str):
    root = ET.fromstring(svg_text)
    for elem in root.iter():
        if "}" in elem.tag:
            elem.tag = elem.tag.split("}", 1)[1]

    primary = []
    secondary = []

    for elem in root.iter():
        if elem.tag == "path":
            d = elem.attrib.get("d")
            if not d:
                continue
            opacity = float(elem.attrib.get("opacity", "1.0"))
            fill_rule = elem.attrib.get("fill-rule", "nonzero").lower()
            fill_type = "PathFillType.EvenOdd" if fill_rule == "evenodd" else "PathFillType.NonZero"
            if opacity < 1.0:
                secondary.append((d, fill_type))
            else:
                primary.append((d, fill_type))
        elif elem.tag == "circle":
            cx = float(elem.attrib.get("cx", 0))
            cy = float(elem.attrib.get("cy", 0))
            r = float(elem.attrib.get("r", 0))
            opacity = float(elem.attrib.get("opacity", "1.0"))
            d = f"M{cx} {cy-r} a{r} {r} 0 1 0 0 {2*r} a{r} {r} 0 1 0 0 {-2*r}z"
            if opacity < 1.0:
                secondary.append((d, "PathFillType.NonZero"))
            else:
                primary.append((d, "PathFillType.NonZero"))

    return primary, secondary

def format_kotlin_icon(icon_name: str, primary: list, secondary: list) -> str:
    lines = []
    lines.append(f"        val {icon_name}: SolarIcon by lazy {{")
    lines.append(f"            SolarIcon(")
    lines.append(f"                name = \"Solar.{icon_name}\",")
    if secondary:
        lines.append("                secondaryPaths = listOf(")
        for d, ft in secondary:
            if ft == "PathFillType.EvenOdd":
                lines.append(f"                    IconPath(\"{d}\", PathFillType.EvenOdd),")
            else:
                lines.append(f"                    IconPath(\"{d}\"),")
        lines.append("                ),")
    if primary:
        lines.append("                primaryPaths = listOf(")
        for d, ft in primary:
            if ft == "PathFillType.EvenOdd":
                lines.append(f"                    IconPath(\"{d}\", PathFillType.EvenOdd),")
            else:
                lines.append(f"                    IconPath(\"{d}\"),")
        lines.append("                ),")
    lines.append("            )")
    lines.append("        }")
    return "\n".join(lines)

def main():
    if len(sys.argv) < 2:
        print("Usage: python3 scripts/generate_solar_icons.py <IconName>")
        sys.exit(1)

    query = sys.argv[1].strip()
    print(f"Searching Solar Icon Set for: {query}...")

    tree_data = json.loads(fetch_url(TREE_API))
    tree = tree_data.get("tree", [])

    bold_duotone_paths = []
    bold_paths = []

    for item in tree:
        path = item.get("path", "")
        if not path.endswith(".svg"):
            continue
        filename = path.split("/")[-1].replace(".svg", "")
        if query.lower() == filename.lower():
            if "Bold Duotone" in path:
                bold_duotone_paths.append(path)
            elif "Bold" in path:
                bold_paths.append(path)

    if not bold_duotone_paths and not bold_paths:
        print(f"No exact match found for {query}. Matching files:")
        matches = [item.get("path") for item in tree if query.lower() in item.get("path", "").lower() and item.get("path", "").endswith(".svg")]
        for m in matches[:10]:
            print("  ", m)
        sys.exit(1)

    if bold_duotone_paths:
        duotone_rel = bold_duotone_paths[0]
        svg_text = fetch_url(f"{REPO_BASE}/{urllib.parse.quote(duotone_rel)}")
        pri, sec = parse_svg(svg_text)
        print(f"\n// --- Bold Duotone ({duotone_rel}) ---")
        print(format_kotlin_icon(query, pri, sec))

    if bold_paths:
        bold_rel = bold_paths[0]
        svg_text = fetch_url(f"{REPO_BASE}/{urllib.parse.quote(bold_rel)}")
        pri, sec = parse_svg(svg_text)
        print(f"\n// --- Bold ({bold_rel}) ---")
        print(format_kotlin_icon(query, pri, sec))

if __name__ == "__main__":
    main()
