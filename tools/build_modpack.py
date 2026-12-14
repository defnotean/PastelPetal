"""Build and audit the PastelPetal Cozy Cooking + Massive Optimization Modpack (MC 26.4 Fabric)."""

from __future__ import annotations

import json
from hashlib import sha512
import os
import tempfile
import re
import shutil
import urllib.parse
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CACHE_DIR = ROOT / "build" / "modpack_cache"
SERVER_MODS_DIR = ROOT / "build" / "dist" / "server-mods"
CLIENT_PACK_DIR = ROOT / "build" / "dist" / "client-pack"
CLIENT_MODS_DIR = CLIENT_PACK_DIR / "mods"
CLIENT_CONFIG_DIR = CLIENT_PACK_DIR / "config"
MOD_VERSION = next(line.split("=", 1)[1].strip() for line in
                   (ROOT / "gradle.properties").read_text().splitlines() if line.startswith("mod_version="))
LOCAL_PASTEL_JAR = ROOT / "build" / "libs" / f"pastelpetal-{MOD_VERSION}.jar"
ZIP_OUT = ROOT / "build" / "dist" / "pastelpetal-client.zip"

MC_VERSION = "26.4"
LOADER = "fabric"
UA = "PastelPetalModpackBuilder/1.0"

# (slug, side_target) where side_target in {"both", "server", "client"}
MANIFEST: list[tuple[str, str]] = [
    # Core API
    ("fabric-api", "both"),

    # Cooking & Cozy Kitchen Suite
    ("farmers-delight-refabricated", "both"),
    ("cooking-for-blockheads", "both"),
    ("pantry-for-blockheads", "both"),
    ("farming-for-blockheads", "both"),
    ("cultural-delights", "both"),
    ("spanish-delight-refabricated", "both"),
    ("my-nethers-delight-refabricated", "both"),
    ("balm", "both"),
    ("jei", "both"),
    ("mezzconfig", "both"),
    ("jade", "both"),
    ("rightclickharvest", "server"),
    ("jamlib", "server"),

    # Dual-side Core Engine Optimizations
    ("lithium", "both"),
    ("ferrite-core", "both"),
    ("modernfix-mvus", "both"),
    ("scalablelux", "both"),
    ("c2me-fabric", "both"),
    ("vmp-fabric", "both"),
    ("krypton", "both"),
    ("packet-fixer", "both"),
    ("debugify", "both"),
    ("clumps", "both"),

    # Server-only Optimization & Profiling Powerhouse
    ("servercore", "server"),
    ("alternate-current", "server"),
    ("structure-layout-optimizer", "server"),
    ("resourceful-config", "server"),
    ("cerulean-advancements", "server"),
    ("does-it-tick", "server"),
    ("chunk-activity-tracker", "server"),
    ("txnilib", "server"),
    ("ksyxis", "server"),
    ("chunky", "server"),
    ("spark", "server"),

    # Client-only Rendering, Culling, Particles, Input & UI Optimizations
    ("sodium", "client"),
    ("sodium-extra", "client"),
    ("reeses-sodium-options", "client"),
    ("iris", "client"),
    ("immediatelyfast", "client"),
    ("entityculling", "client"),
    ("moreculling", "client"),
    ("cloth-config", "client"),
    ("better-block-entities", "client"),
    ("badoptimizations", "client"),
    ("particle-core", "client"),
    ("fzzy-config", "client"),
    ("fabric-language-kotlin", "client"),
    ("asyncparticles", "client"),
    ("ixeris", "client"),
    ("dynamic-fps", "client"),
    ("fast-ip-ping", "client"),
    ("modmenu", "client"),
    ("placeholder-api", "client"),
]


def http_json(url: str):
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=20) as resp:
        return json.loads(resp.read().decode("utf-8"))


def download_file(url: str, dest: Path):
    dest.parent.mkdir(parents=True, exist_ok=True)
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=60) as resp, dest.open("wb") as out:
        shutil.copyfileobj(resp, out)


def resolve_and_cache(slug: str) -> Path:
    loaders = urllib.parse.quote(json.dumps([LOADER]))
    gvers = urllib.parse.quote(json.dumps([MC_VERSION]))
    versions = http_json(
        f"https://api.modrinth.com/v2/project/{slug}/version?loaders={loaders}&game_versions={gvers}"
    )
    if not versions:
        raise RuntimeError(f"No {LOADER} {MC_VERSION} version found on Modrinth for {slug}")
    ver = versions[0]
    files = ver.get("files", [])
    if not files:
        raise ValueError(f"No release files for {slug}")
    primary = next((f for f in files if f.get("primary")), files[0])
    fname = primary["filename"]
    if (not fname or Path(fname).name != fname or not fname.lower().endswith(".jar")
            or any(ch in fname for ch in ("/", "\\", ":", "\n", "\r"))):
        raise ValueError(f"Invalid JAR filename for {slug}")
    from pack_outputs import direct
    direct(CACHE_DIR, CACHE_DIR.parent)
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    cached = direct(CACHE_DIR / fname, CACHE_DIR)
    expected = primary["hashes"]["sha512"].lower()

    def valid(path):
        return (path.is_file() and path.stat().st_size == primary["size"]
                and sha512(path.read_bytes()).hexdigest() == expected)

    if valid(cached):
        return cached
    print(f"Downloading {slug:32s} -> {fname} ({primary['size']:,} B)")
    with tempfile.NamedTemporaryFile(dir=CACHE_DIR, suffix=".part", delete=False) as output:
        draft = Path(output.name)
    try:
        download_file(primary["url"], draft)
        if not valid(draft):
            raise ValueError(f"Checksum or size mismatch for {slug}")
        os.replace(draft, cached)
    finally:
        draft.unlink(missing_ok=True)
    return cached


def read_mod_metas_recursive(jar_bytes_or_path, is_root=True, seen_name=""):
    """Extract all fabric.mod.json dicts including nested META-INF/jars/*.jar."""
    metas = []
    if is_root:
        zf = zipfile.ZipFile(jar_bytes_or_path, "r")
    else:
        import io
        zf = zipfile.ZipFile(io.BytesIO(jar_bytes_or_path), "r")
    with zf:
        if "fabric.mod.json" in zf.namelist():
            raw = zf.read("fabric.mod.json").decode("utf-8", errors="replace")
            try:
                meta = json.loads(raw)
                meta["_source_jar"] = seen_name or str(jar_bytes_or_path.name)
                meta["_is_nested"] = not is_root
                metas.append(meta)
            except json.JSONDecodeError as e:
                print(f"WARN: Failed to parse fabric.mod.json in {seen_name}: {e}")
        for name in zf.namelist():
            if name.startswith("META-INF/jars/") and name.endswith(".jar"):
                metas.extend(read_mod_metas_recursive(zf.read(name), is_root=False, seen_name=f"{seen_name or jar_bytes_or_path.name}!/{name}"))
    return metas


def _parse_ver(v: str) -> tuple[tuple[int, ...], int, str]:
    core = v.split("+", 1)[0]
    pre = ""
    if "-" in core:
        core, pre = core.split("-", 1)
    nums = tuple(int(p) if p.isdigit() else 0 for p in re.split(r"[._]", core) if p != "")
    is_stable = 1 if not pre else 0
    return nums, is_stable, pre


def _cmp_ver(a: str, b: str) -> int:
    na, sa, pa = _parse_ver(a)
    nb, sb, pb = _parse_ver(b)
    mlen = max(len(na), len(nb))
    na = na + (0,) * (mlen - len(na))
    nb = nb + (0,) * (mlen - len(nb))
    if na != nb:
        return -1 if na < nb else 1
    if sa != sb:
        return -1 if sa < sb else 1
    if pa != pb:
        return -1 if pa < pb else 1
    return 0


def _matches_predicate(actual: str, pred) -> bool:
    if isinstance(pred, list):
        return any(_matches_predicate(actual, p) for p in pred)
    if not isinstance(pred, str) or pred == "*":
        return True
    for token in pred.strip().split():
        m = re.match(r"^(<=|>=|<|>|=|~|\^)?(.+)$", token)
        if not m:
            continue
        op, target = m.group(1) or "=", m.group(2)
        if op == "=" and actual.startswith(target):
            continue
        if op in ("~", "^"):
            if _cmp_ver(actual, target) < 0:
                return False
            continue
        c = _cmp_ver(actual, target)
        if op == "<" and not (c < 0):
            return False
        if op == "<=" and not (c <= 0):
            return False
        if op == ">" and not (c > 0):
            return False
        if op == ">=" and not (c >= 0):
            return False
        if op == "=" and c != 0:
            return False
    return True


def audit_mod_folder(label: str, mod_dir: Path, forbidden_env: str):
    jars = sorted(mod_dir.glob("*.jar"))
    all_metas = []
    for jar in jars:
        all_metas.extend(read_mod_metas_recursive(jar, is_root=True, seen_name=jar.name))

    provided_versions: dict[str, str] = {
        "minecraft": "26.4",
        "java": "25.0.0",
        "fabricloader": "0.20.1",
        "fabric": "0.169.3+26.4.1",
        "mixinextras": "0.5.5",
    }
    for m in all_metas:
        mid = m.get("id")
        mver = str(m.get("version", "0.0.0"))
        if mid and mid not in provided_versions:
            provided_versions[mid] = mver
        for p in m.get("provides", []) or []:
            provided_versions.setdefault(p, mver)

    errors = []
    for m in all_metas:
        env = m.get("environment", "*")
        if not m.get("_is_nested") and env == forbidden_env:
            errors.append(f"[{label}] Forbidden env='{env}' in {m['_source_jar']} (mod id: {m.get('id')})")

        deps = m.get("depends") or {}
        for dep_id, dep_pred in deps.items():
            if dep_id == "*" or dep_id.startswith("fabric-"):
                continue
            if dep_id not in provided_versions:
                errors.append(f"[{label}] Missing required dep '{dep_id}' for {m.get('id')} ({m['_source_jar']})")
            elif not _matches_predicate(provided_versions[dep_id], dep_pred):
                errors.append(
                    f"[{label}] Version mismatch for dep '{dep_id}' (have {provided_versions[dep_id]}, need {dep_pred}) in {m.get('id')}"
                )

        for brk_key in ("breaks", "conflicts"):
            brk = m.get(brk_key) or {}
            for bid, bpred in brk.items():
                if bid in provided_versions and _matches_predicate(provided_versions[bid], bpred):
                    errors.append(
                        f"[{label}] {brk_key} '{bid} ({bpred})' triggered against installed {provided_versions[bid]} by {m.get('id')} ({m['_source_jar']})"
                    )

    print(f"=== AUDIT {label}: {len(jars)} JARs, {len(all_metas)} mod entries, {len(errors)} issues ===")
    for e in errors:
        print("  ERROR:", e)
    return errors


def write_client_configs_and_readme(client=CLIENT_PACK_DIR):
    config = client / "config"
    config.mkdir(parents=True, exist_ok=True)
    # Leave optional ModernFix rules at the installed version's defaults.
    (config / "modernfix-mixins.properties").write_text(
        "# Use the bundled ModernFix defaults.\n",encoding="utf-8"
    )
    # Use the installed format. Iris disables experimental sign text buffering.
    (config / "immediatelyfast.json").write_text(
        json.dumps(
            {
                "font_atlas_resizing": True,
                "map_atlas_generation": True,
                "enhanced_batching": True,
                "fast_text_lookup": True,
                "fast_gui_layer_lookup": True,
                "experimental_sign_text_buffering": False,
            },
            indent=2,
        )
        + "\n",
        encoding="utf-8",
    )
    # EntityCulling v9. Keep safe mode and the bundled exception lists.
    (config / "entityculling.json").write_text(
        json.dumps(
            {
                "configVersion": 9,
                "safeMode": True,
                "renderNametagsThroughWalls": True,
                "tracingDistance": 96,
                "sleepDelay": 10,
                "hitboxLimit": 50,
                "tickCulling": True,
                "disableF3": False,
            },
            indent=2,
        )
        + "\n",
        encoding="utf-8",
    )
    # 4. MoreCulling: aggressive block face, item frame, sign & smart leaf culling
    (config / "moreculling.toml").write_text(
        "version = 1\n"
        "enableSodiumMenu = true\n"
        "useCustomItemFrameRenderer = true\n"
        "itemFrameMapCulling = true\n"
        "useItemFrameLOD = true\n"
        "itemFrameLODRange = 16\n"
        "useItemFrame3FaceCulling = true\n"
        "itemFrame3FaceCullingRange = 12.0\n"
        "leavesCullingMode = 'DEFAULT'\n"
        "leavesCullingAmount = 2\n"
        "includeMangroveRoots = true\n"
        "useBlockStateCulling = true\n"
        "useOnModdedBlocksByDefault = true\n"
        "paintingCulling = true\n"
        "signTextCulling = true\n",
        encoding="utf-8",
    )
    # 5. Dynamic FPS: low power idle/unfocused
    (config / "dynamic_fps.json").write_text(
        json.dumps(
            {
                "states": {
                    "hovered": {"frame_rate_target": 30},
                    "unfocused": {"frame_rate_target": 10, "volume_multipliers": {"master": 0.5}},
                    "invisible": {"frame_rate_target": 1, "volume_multipliers": {"master": 0.0}},
                }
            },
            indent=2,
        )
        + "\n",
        encoding="utf-8",
    )
    write_client_readme(client)


def write_client_readme(client=CLIENT_PACK_DIR):
    (client / "README-INSTALL.txt").write_text(
        f"PastelPetal {MOD_VERSION} for Fabric 26.4\n\n"
        "1. Use a separate Minecraft 26.4 profile with Fabric Loader 0.20.1 and Java 25.\n"
        "2. Back up your world and existing instance before upgrading.\n"
        "3. Copy the mods folder into the new instance. It includes Fabric API and PastelPetal.\n"
        "4. Use the supplied config folder in a fresh instance. Keep any custom settings in your old one.\n"
        "5. Use the matching PastelPetal version on a multiplayer server.\n"
        "6. In your world, press J for the journal. Choose Profile, then Starter Basket.\n"
        "Use M for photos and Z for a worn backpack. Check Settings > Controls in the journal for your current keys.\n"
        "Petalborn is optional. Choose it under J, or press V to visit the wishing pool.\n"
        "Use V and Sneak + V for gifts. See GUIDE.md for your first day, MIXING.md for drinks and PETALBORN.md for origins.\n",
        encoding="utf-8",
    )


def build():
    """Refresh the Full dependencies without clearing an existing distribution."""
    from package_local import archive
    from pack_outputs import FULL, prepare, activate
    from verify_release import CLIENT_ZIP, SERVER_ZIP, DOCS, contents, verify, verify_dist

    verify()
    candidate = prepare()
    client = candidate / "client-pack"
    mods = client / "mods"
    server = candidate / "server-mods"
    for dest in (mods, server):
        dest.mkdir(parents=True)
        shutil.copy2(LOCAL_PASTEL_JAR, dest / LOCAL_PASTEL_JAR.name)
    for slug, side in MANIFEST:
        path = resolve_and_cache(slug)
        for dest, role in ((server, "server"), (mods, "client")):
            if side in ("both", role):
                if (dest / path.name).exists():
                    raise ValueError(f"Duplicate mod file {path.name}")
                shutil.copy2(path, dest / path.name)
    write_client_configs_and_readme(client)
    for guide in DOCS:
        shutil.copyfile(ROOT / guide, client / guide)
    archive(candidate / CLIENT_ZIP.name, contents(client))
    archive(candidate / SERVER_ZIP.name, contents(server))
    verify_dist(candidate, full_only=True)
    activate(candidate, FULL)
    print(f"Full client and server archives verified. Client size {ZIP_OUT.stat().st_size:,} bytes.")


if __name__ == "__main__":
    build()
