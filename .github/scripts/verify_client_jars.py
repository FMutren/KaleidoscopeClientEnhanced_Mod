#!/usr/bin/env python3
"""Audit all 10 KaleidoscopeClientEnhanced Fabric client JARs and optionally emit SHA256SUMS + release notes."""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import shutil
import struct
import subprocess
import zipfile
from dataclasses import dataclass
from pathlib import Path

EXPECTED_TARGETS: list[tuple[str, str, str, str, int, bool, str, str]] = [
    # (mc_tag, expected_depends_mc, expected_depends_loader, expected_depends_java, max_major, require_refmap, covers_label, loader_desc)
    ("1.21.1", ">=1.21 <=1.21.1", ">=0.16.0", ">=21", 65, True, "`1.21` / `1.21.1`", "Fabric Loader `>=0.16.0`"),
    ("1.21.3", ">=1.21.2 <=1.21.3", ">=0.16.7", ">=21", 65, True, "`1.21.2` / `1.21.3`", "Fabric Loader `>=0.16.7`"),
    ("1.21.4", "1.21.4", ">=0.16.14", ">=21", 65, True, "`1.21.4`", "Fabric Loader `>=0.16.14`"),
    ("1.21.5", "1.21.5", ">=0.16.10", ">=21", 65, True, "`1.21.5`", "Fabric Loader `>=0.16.10`"),
    ("1.21.8", ">=1.21.6 <=1.21.8", ">=0.16.14", ">=21", 65, True, "`1.21.6`–`1.21.8`", "Fabric Loader `>=0.16.14`"),
    ("1.21.10", ">=1.21.9 <=1.21.10", ">=0.17.2", ">=21", 65, True, "`1.21.9` / `1.21.10`", "Fabric Loader `>=0.17.2`"),
    ("1.21.11", "1.21.11", ">=0.18.4", ">=21", 65, True, "`1.21.11`", "Fabric Loader `>=0.18.4`"),
    ("26.1", "~26.1", ">=0.18.5", ">=25", 69, False, "`26.1`–`26.1.2` (`~26.1`)", "Fabric Loader `>=0.18.5`"),
    ("26.2", "~26.2", ">=0.19.0", ">=25", 69, False, "`26.2` (`~26.2`)", "Fabric Loader `>=0.19.0`"),
    ("26.3", "26.3", ">=0.19.3", ">=25", 69, False, "`26.3`", "Fabric Loader `>=0.19.3`"),
]

REQUIRED_COMMON_CLASSES = [
    "ict/minesunshineone/kaleido/enhanced/wire/EnhancedWire.class",
    "ict/minesunshineone/kaleido/enhanced/wire/EnhancedConfigData.class",
    "ict/minesunshineone/kaleido/enhanced/wire/EnhancedEffectNames.class",
    "ict/minesunshineone/kaleido/enhanced/wire/EffectStatusLayout.class",
    "ict/minesunshineone/kaleido/enhanced/wire/EnhancedMath.class",
]

REQUIRED_TEXTURES = [
    "assets/kaleidoscopecookery/textures/gui/trash_can_overlay.png",
    "assets/kaleidoscope_cookery/textures/gui/trash_can_overlay.png",
    "assets/smc/textures/mob_effect/ohh_ye_ye.png",
]

PNG_MAGIC = b"\x89PNG\r\n\x1a\n"
UNMAPPED_MC_PATTERN = re.compile(r"net/minecraft/(?!class_\d+)")
JAR_NAME_PATTERN = re.compile(r"^KaleidoscopeClientEnhanced-([0-9A-Za-z._-]+)\+mc([0-9.]+)\.jar$")


@dataclass
class JarAudit:
    mc_tag: str
    covers_label: str
    path: Path
    size_bytes: int
    sha256: str
    max_major: int
    class_count: int
    refmap_entries: int
    loader_desc: str


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def detect_version(libs_dir: Path, explicit_version: str | None) -> str:
    if explicit_version:
        return explicit_version
    versions: set[str] = set()
    for jar in sorted(libs_dir.glob("*.jar")):
        match = JAR_NAME_PATTERN.match(jar.name)
        if match:
            versions.add(match.group(1))
    if len(versions) != 1:
        raise SystemExit(
            f"ERROR: Could not uniquely detect mod version from JARs in {libs_dir}; found versions={sorted(versions)}"
        )
    return next(iter(versions))


def audit_refmap(zf: zipfile.ZipFile, jar_name: str) -> int:
    refmap_name = "kaleidoscope-client-enhanced.refmap.json"
    if refmap_name not in zf.namelist():
        raise SystemExit(f"ERROR: {jar_name}: missing {refmap_name}")
    data = json.loads(zf.read(refmap_name).decode("utf-8"))
    mappings = data.get("mappings")
    if not isinstance(mappings, dict) or not mappings:
        raise SystemExit(f"ERROR: {jar_name}: {refmap_name} has empty or invalid 'mappings'")

    sections: list[tuple[str, dict]] = [("mappings", mappings)]
    named_intermediary = data.get("data", {}).get("named:intermediary")
    if isinstance(named_intermediary, dict):
        sections.append(("data.named:intermediary", named_intermediary))

    unmapped: list[str] = []
    entry_count = 0
    for section_name, section in sections:
        for mixin_cls, entries in section.items():
            if not isinstance(entries, dict):
                raise SystemExit(f"ERROR: {jar_name}: invalid refmap block {section_name}.{mixin_cls}")
            for key, mapped in entries.items():
                if section_name == "mappings":
                    entry_count += 1
                if not isinstance(mapped, str) or not mapped.strip():
                    unmapped.append(f"{section_name}:{mixin_cls}:{key} -> <empty>")
                    continue
                if UNMAPPED_MC_PATTERN.search(mapped):
                    unmapped.append(f"{section_name}:{mixin_cls}:{key} -> {mapped}")

    if entry_count == 0:
        raise SystemExit(f"ERROR: {jar_name}: {refmap_name} has 0 mapping entries")
    if unmapped:
        preview = "\n  ".join(unmapped[:10])
        raise SystemExit(
            f"ERROR: {jar_name}: found {len(unmapped)} unmapped Intermediary refmap entries:\n  {preview}"
        )
    return entry_count


def find_javap() -> str | None:
    java_home = os.environ.get("JAVA_HOME")
    if java_home:
        for exe in ("javap.exe", "javap"):
            cand = Path(java_home) / "bin" / exe
            if cand.is_file():
                return str(cand)
    return shutil.which("javap")


def find_loom_mc_client_jar(mc_tag: str) -> Path | None:
    gradle_home = Path(os.environ.get("GRADLE_USER_HOME", str(Path.home() / ".gradle")))
    cand = gradle_home / "caches" / "fabric-loom" / mc_tag / "minecraft-client.jar"
    return cand if cand.is_file() else None


def _run_javap(javap: str, cp: Path, args: list[str]) -> str:
    res = subprocess.run(
        [javap, "-J-Duser.language=en", "-cp", str(cp), *args],
        capture_output=True,
        text=True,
        encoding="utf-8",
        errors="replace",
    )
    if res.returncode != 0:
        raise SystemExit(f"ERROR: javap failed on {cp.name}: {res.stderr.strip()}")
    return res.stdout


def _extract_balanced_call(text: str, marker: str) -> list[str]:
    results: list[str] = []
    pos = 0
    while True:
        idx = text.find(marker, pos)
        if idx == -1:
            break
        open_idx = idx + len(marker) - 1
        depth = 0
        in_str = False
        esc = False
        end = -1
        for i in range(open_idx, len(text)):
            ch = text[i]
            if in_str:
                if esc:
                    esc = False
                elif ch == "\\":
                    esc = True
                elif ch == '"':
                    in_str = False
            else:
                if ch == '"':
                    in_str = True
                elif ch == "(":
                    depth += 1
                elif ch == ")":
                    depth -= 1
                    if depth == 0:
                        end = i + 1
                        break
        if end == -1:
            break
        results.append(text[open_idx + 1 : end - 1])
        pos = end
    return results


def _split_batch_classes(javap_out: str) -> dict[str, str]:
    blocks: dict[str, str] = {}
    for chunk in re.split(r"(?m)^(?=Classfile |Compiled from )", javap_out):
        if not chunk.strip():
            continue
        m = re.search(
            r"(?m)^(?:public |protected |private |abstract |final |static |sealed |non-sealed )*(?:class|interface|enum|record)\s+([A-Za-z0-9_.$]+)",
            chunk,
        )
        if m:
            blocks[m.group(1).replace(".", "/")] = chunk
    return blocks


def _parse_mc_info(chunk: str, internal: str) -> dict:
    lines = chunk.splitlines()
    super_cls = None
    fields: dict[str, str] = {}
    methods: list[tuple[str, str]] = []
    for line in lines[:8]:
        m = re.search(r"\bextends\s+([A-Za-z0-9_.$]+)", line)
        if m:
            super_cls = m.group(1).replace(".", "/")
            break
    i = 0
    while i < len(lines):
        line = lines[i].strip()
        if i + 1 < len(lines) and lines[i + 1].strip().startswith("descriptor:"):
            desc = lines[i + 1].strip().split("descriptor:", 1)[1].strip()
            if "(" in line or line.startswith("static {}"):
                if line.startswith("static {}"):
                    mname = "<clinit>"
                else:
                    mm = re.search(r"([A-Za-z0-9_.$]+)\s*\(", line)
                    raw = mm.group(1) if mm else "?"
                    mname = "<init>" if raw == internal.replace("/", ".") else raw.split(".")[-1]
                methods.append((mname, desc))
            else:
                fm = re.search(r"([A-Za-z0-9_$]+)\s*;", line)
                if fm:
                    fields[fm.group(1)] = desc
            i += 2
        else:
            i += 1
    return {"super": super_cls, "fields": fields, "methods": methods}


def _parse_mc_bytecode(chunk: str, internal: str) -> dict[str, str]:
    blocks: dict[str, str] = {}
    lines = chunk.splitlines()
    cur_key = None
    cur_buf: list[str] = []
    i = 0
    while i < len(lines):
        line = lines[i]
        if i + 1 < len(lines) and lines[i + 1].strip().startswith("descriptor:"):
            if cur_key is not None:
                blocks[cur_key] = "\n".join(cur_buf)
            decl = line.strip()
            desc = lines[i + 1].strip().split("descriptor:", 1)[1].strip()
            if "(" in decl or decl.startswith("static {}"):
                if decl.startswith("static {}"):
                    name = "<clinit>"
                else:
                    mm = re.search(r"([A-Za-z0-9_.$]+)\s*\(", decl)
                    raw = mm.group(1) if mm else "?"
                    name = "<init>" if raw == internal.replace("/", ".") else raw.split(".")[-1]
                cur_key = f"{name}{desc}"
                cur_buf = [decl, lines[i + 1]]
            else:
                cur_key = None
                cur_buf = []
            i += 2
            continue
        if cur_key is not None:
            cur_buf.append(line)
        i += 1
    if cur_key is not None:
        blocks[cur_key] = "\n".join(cur_buf)
    return blocks


def _split_jvm_params(desc: str) -> tuple[list[str], str]:
    end = desc.index(")")
    raw = desc[1:end]
    ret = desc[end + 1 :]
    params: list[str] = []
    i = 0
    while i < len(raw):
        start = i
        while raw[i] == "[":
            i += 1
        if raw[i] == "L":
            i = raw.index(";", i) + 1
        else:
            i += 1
        params.append(raw[start:i])
    return params, ret


def audit_unobf_mixins(mod_jar: Path, mc_jar: Path, mixin_pkg: str, client_mixins: list[str]) -> str:
    """Statically verify every unobfuscated 26.x Mixin target, shadow/accessor/invoker, injector & @At against mc_jar."""
    javap = find_javap()
    if not javap:
        return "unobf-mixins=skipped(no-javap)"

    with zipfile.ZipFile(mc_jar) as zf:
        mc_entries = set(zf.namelist())

    mixin_internals = [f"{mixin_pkg}/{m.replace('.', '/')}" for m in client_mixins]
    mod_chunks = _split_batch_classes(_run_javap(javap, mod_jar, ["-v", "-p", "-s", *[c.replace("/", ".") for c in mixin_internals]]))

    errors: list[str] = []
    parsed_mixins: dict[str, dict] = {}
    needed_targets: set[str] = set()
    need_bytecode: set[str] = set()

    for mname, internal in zip(client_mixins, mixin_internals):
        chunk = mod_chunks.get(internal)
        if not chunk:
            errors.append(f"{mname}: class missing from javap output")
            continue
        lines = chunk.splitlines()
        class_end = next((i for i, l in enumerate(lines) if l == "}"), len(lines))
        tail = "\n".join(lines[class_end:])

        targets: list[str] = []
        for body in _extract_balanced_call(tail, "org.spongepowered.asm.mixin.Mixin("):
            for cm in re.finditer(r"class L([^;]+);", body):
                targets.append(cm.group(1))
        if not targets:
            errors.append(f"{mname}: could not resolve @Mixin target classes")

        body_start = next((i for i, l in enumerate(lines) if l.endswith("{") and ("class " in l or "interface " in l)), 0)
        member_blocks: list[list[str]] = []
        cur: list[str] = []
        for l in lines[body_start + 1 : class_end]:
            if re.match(r"^  [^\s]", l):
                if cur:
                    member_blocks.append(cur)
                cur = [l]
            elif cur:
                cur.append(l)
        if cur:
            member_blocks.append(cur)

        shadows_fields: list[tuple[str, str]] = []
        shadows_methods: list[tuple[str, str]] = []
        accessors: list[tuple[str, str]] = []
        invokers: list[tuple[str, str]] = []
        injectors: list[dict] = []

        for blk in member_blocks:
            decl = blk[0].strip()
            desc = ""
            for l in blk[1:6]:
                if l.strip().startswith("descriptor:"):
                    desc = l.strip().split("descriptor:", 1)[1].strip()
                    break
            is_method = "(" in decl
            mm = re.search(r"([A-Za-z0-9_$]+)\s*\(", decl) if is_method else re.search(r"([A-Za-z0-9_$]+)\s*;", decl)
            member_name = mm.group(1) if mm else "?"
            txt = "\n".join(blk)

            if re.search(r"\borg\.spongepowered\.asm\.mixin\.Shadow\b", txt):
                (shadows_methods if is_method else shadows_fields).append((member_name, desc))
            for acc_body in _extract_balanced_call(txt, "org.spongepowered.asm.mixin.gen.Accessor("):
                vm = re.search(r'value="([^"]+)"', acc_body)
                if vm:
                    accessors.append((vm.group(1), desc))
            for inv_body in _extract_balanced_call(txt, "org.spongepowered.asm.mixin.gen.Invoker("):
                vm = re.search(r'value="([^"]+)"', inv_body)
                if vm:
                    invokers.append((vm.group(1), desc))
            injector_specs = [
                (kind, f"org.spongepowered.asm.mixin.injection.{kind}(")
                for kind in ("Inject", "Redirect", "ModifyArg", "ModifyArgs", "ModifyVariable", "ModifyReturnValue")
            ] + [
                ("ModifyExpressionValue", "com.llamalad7.mixinextras.injector.ModifyExpressionValue("),
                ("WrapOperation", "com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation("),
            ]
            for kind, prefix in injector_specs:
                for ann_body in _extract_balanced_call(txt, prefix):
                    mm_arr = re.search(r"method=\[([^\]]+)\]", ann_body)
                    if mm_arr:
                        target_methods = re.findall(r'"([^"]+)"', mm_arr.group(1))
                    else:
                        mm_s = re.search(r'method="([^"]+)"', ann_body)
                        target_methods = [mm_s.group(1)] if mm_s else []
                    ats = []
                    for at_body in _extract_balanced_call(ann_body, "@org.spongepowered.asm.mixin.injection.At("):
                        val_m = re.search(r'value="([^"]+)"', at_body)
                        tgt_m = re.search(r'target="([^"]+)"', at_body)
                        ats.append({"value": val_m.group(1) if val_m else None, "target": tgt_m.group(1) if tgt_m else None})
                    injectors.append({"kind": kind, "handler": member_name, "handler_desc": desc, "methods": target_methods, "ats": ats})

        parsed_mixins[mname] = {
            "targets": targets,
            "shadows_fields": shadows_fields,
            "shadows_methods": shadows_methods,
            "accessors": accessors,
            "invokers": invokers,
            "injectors": injectors,
        }
        for t in targets:
            if f"{t}.class" in mc_entries:
                needed_targets.add(t)
                if any(at["value"] in ("INVOKE", "FIELD") and at["target"] for inj in injectors for at in inj["ats"]):
                    need_bytecode.add(t)
            else:
                errors.append(f"{mname}: target class missing in {mc_jar.name}: {t}")

    mc_info: dict[str, dict] = {}
    queue = set(needed_targets)
    while queue:
        batch = sorted(c for c in queue if c not in mc_info and f"{c}.class" in mc_entries)
        queue.clear()
        if not batch:
            break
        chunks = _split_batch_classes(_run_javap(javap, mc_jar, ["-p", "-s", *[c.replace("/", ".") for c in batch]]))
        for c in batch:
            info = _parse_mc_info(chunks[c], c)
            mc_info[c] = info
            if info["super"] and f"{info['super']}.class" in mc_entries and info["super"] not in mc_info:
                queue.add(info["super"])

    mc_bc: dict[str, dict[str, str]] = {}
    if need_bytecode:
        batch = sorted(need_bytecode)
        chunks = _split_batch_classes(_run_javap(javap, mc_jar, ["-c", "-p", "-s", *[c.replace("/", ".") for c in batch]]))
        for c in batch:
            mc_bc[c] = _parse_mc_bytecode(chunks[c], c)

    def find_field(cls: str, name: str) -> str | None:
        cur_cls: str | None = cls
        while cur_cls and cur_cls in mc_info:
            if name in mc_info[cur_cls]["fields"]:
                return mc_info[cur_cls]["fields"][name]
            cur_cls = mc_info[cur_cls]["super"]
        return None

    def find_methods(cls: str, name: str, desc: str | None = None, check_super: bool = False) -> list[tuple[str, str]]:
        cur_cls: str | None = cls
        hits: list[tuple[str, str]] = []
        while cur_cls and cur_cls in mc_info:
            for mn, md in mc_info[cur_cls]["methods"]:
                if mn == name and (desc is None or md == desc):
                    hits.append((cur_cls, md))
            if not check_super or hits:
                break
            cur_cls = mc_info[cur_cls]["super"]
        return hits

    checked_members = 0
    checked_injectors = 0
    checked_ats = 0
    for mname, p in parsed_mixins.items():
        for target in p["targets"]:
            if target not in mc_info:
                continue
            for fname, fdesc in p["shadows_fields"]:
                checked_members += 1
                actual = find_field(target, fname)
                if actual != fdesc:
                    errors.append(f"{mname}: @Shadow field {target}.{fname} ({fdesc}) != {actual}")
            for sm_name, sm_desc in p["shadows_methods"]:
                checked_members += 1
                if not find_methods(target, sm_name, sm_desc, check_super=True):
                    errors.append(f"{mname}: @Shadow method {target}.{sm_name}{sm_desc} NOT FOUND")
            for field_name, mdesc in p["accessors"]:
                checked_members += 1
                actual = find_field(target, field_name)
                ret = mdesc.split(")", 1)[1]
                if actual is None or (ret != "V" and ret != actual):
                    errors.append(f"{mname}: @Accessor('{field_name}') {mdesc} mismatch on {target} (mc={actual})")
            for inv_name, mdesc in p["invokers"]:
                checked_members += 1
                if not find_methods(target, inv_name, mdesc, check_super=True):
                    errors.append(f"{mname}: @Invoker('{inv_name}') {mdesc} NOT FOUND on {target}")
            for inj in p["injectors"]:
                for mref in inj["methods"]:
                    checked_injectors += 1
                    tm_name, tm_desc = (mref[: mref.index("(")], mref[mref.index("(") :]) if "(" in mref else (mref, None)
                    hits = find_methods(target, tm_name, tm_desc, check_super=False)
                    if not hits:
                        errors.append(f"{mname}.{inj['handler']}: @{inj['kind']} target {target}.{mref} NOT FOUND")
                        continue
                    if inj["kind"] == "Inject":
                        h_params, _ = _split_jvm_params(inj["handler_desc"])
                        if not h_params or h_params[-1] not in (
                            "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;",
                            "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;",
                        ):
                            errors.append(f"{mname}.{inj['handler']}: @Inject missing CallbackInfo: {inj['handler_desc']}")
                        else:
                            cb_type = h_params[-1]
                            want_prefix = h_params[:-1]
                            if not any(
                                (
                                    (t_ret == "V" and cb_type.endswith("CallbackInfo;"))
                                    or (t_ret != "V" and cb_type.endswith("CallbackInfoReturnable;"))
                                )
                                and (len(want_prefix) == 0 or t_params == want_prefix)
                                for _, hd in hits
                                for t_params, t_ret in [_split_jvm_params(hd)]
                            ):
                                errors.append(f"{mname}.{inj['handler']}: @Inject params {inj['handler_desc']} mismatch {target}.{mref}")
                    for at in inj["ats"]:
                        if at["value"] in ("INVOKE", "FIELD") and at["target"]:
                            checked_ats += 1
                            bc_map = mc_bc.get(target, {})
                            bc = bc_map.get(f"{tm_name}{tm_desc}", "") if tm_desc else "\n".join(v for k, v in bc_map.items() if k.startswith(f"{tm_name}("))
                            t = at["target"]
                            if at["value"] == "INVOKE":
                                m = re.match(r"^L([^;]+);([^(]+)(\(.*\)\S+)$", t)
                                if m:
                                    owner, iname, idesc = m.group(1), m.group(2), m.group(3)
                                    if (
                                        f"{owner}.{iname}:{idesc}" not in bc
                                        and f'{owner}."{iname}":{idesc}' not in bc
                                        and (owner != target or (f"Method {iname}:{idesc}" not in bc and f'Method "{iname}":{idesc}' not in bc))
                                    ):
                                        errors.append(f"{mname}.{inj['handler']}: @At(INVOKE, target='{t}') NOT FOUND in {target}.{mref}")
                            elif at["value"] == "FIELD":
                                m = re.match(r"^L([^;]+);([^:]+):(\S+)$", t)
                                if m:
                                    owner, fname, fdesc = m.group(1), m.group(2), m.group(3)
                                    if f"{owner}.{fname}:{fdesc}" not in bc and (owner != target or f"Field {fname}:{fdesc}" not in bc):
                                        errors.append(f"{mname}.{inj['handler']}: @At(FIELD, target='{t}') NOT FOUND in {target}.{mref}")

    if errors:
        preview = "\n  ".join(errors[:15])
        raise SystemExit(f"ERROR: {mod_jar.name}: {len(errors)} Mixin bytecode audit failure(s) against {mc_jar}:\n  {preview}")
    return f"mixins={len(client_mixins)}/members={checked_members}/injectors={checked_injectors}/at={checked_ats}(OK)"


def audit_jar(
    jar_path: Path,
    mod_version: str,
    mc_tag: str,
    expected_mc: str,
    expected_loader: str,
    expected_java: str,
    max_allowed_major: int,
    require_refmap: bool,
    covers_label: str,
    loader_desc: str,
) -> JarAudit:
    if not jar_path.is_file():
        raise SystemExit(f"ERROR: missing expected JAR: {jar_path}")

    with zipfile.ZipFile(jar_path) as zf:
        entries = set(zf.namelist())

        # 1. fabric.mod.json metadata
        if "fabric.mod.json" not in entries:
            raise SystemExit(f"ERROR: {jar_path.name}: missing fabric.mod.json")
        meta = json.loads(zf.read("fabric.mod.json").decode("utf-8"))
        if meta.get("id") != "kaleidoscope_client_enhanced":
            raise SystemExit(f"ERROR: {jar_path.name}: unexpected mod id {meta.get('id')!r}")
        if meta.get("version") != mod_version or "${" in str(meta.get("version", "")):
            raise SystemExit(
                f"ERROR: {jar_path.name}: expected fabric.mod.json version={mod_version!r}, got {meta.get('version')!r}"
            )
        if meta.get("license") != "MIT":
            raise SystemExit(f"ERROR: {jar_path.name}: expected license='MIT', got {meta.get('license')!r}")
        if meta.get("environment") != "client":
            raise SystemExit(f"ERROR: {jar_path.name}: expected environment='client', got {meta.get('environment')!r}")

        depends = meta.get("depends", {})
        if depends.get("minecraft") != expected_mc:
            raise SystemExit(
                f"ERROR: {jar_path.name}: expected depends.minecraft={expected_mc!r}, got {depends.get('minecraft')!r}"
            )
        if depends.get("fabricloader") != expected_loader:
            raise SystemExit(
                f"ERROR: {jar_path.name}: expected depends.fabricloader={expected_loader!r}, got {depends.get('fabricloader')!r}"
            )
        if depends.get("java") != expected_java:
            raise SystemExit(
                f"ERROR: {jar_path.name}: expected depends.java={expected_java!r}, got {depends.get('java')!r}"
            )

        conflicts = meta.get("conflicts", {})
        for legacy_mod in ("kaleido_tundra_prediction", "kaleido_private_companion"):
            if legacy_mod not in conflicts:
                raise SystemExit(f"ERROR: {jar_path.name}: missing conflict entry for {legacy_mod}")

        # 2. Mixin config & referenced mixin classes
        mixin_cfg_name = "kaleidoscope-client-enhanced.mixins.json"
        if mixin_cfg_name not in entries:
            raise SystemExit(f"ERROR: {jar_path.name}: missing {mixin_cfg_name}")
        mixin_cfg = json.loads(zf.read(mixin_cfg_name).decode("utf-8"))
        mixin_pkg = mixin_cfg.get("package", "").replace(".", "/")
        client_mixins = mixin_cfg.get("client", [])
        if not mixin_pkg or not client_mixins:
            raise SystemExit(f"ERROR: {jar_path.name}: invalid mixin config {mixin_cfg_name}")
        for mixin_name in client_mixins:
            cls_path = f"{mixin_pkg}/{mixin_name.replace('.', '/')}.class"
            if cls_path not in entries:
                raise SystemExit(f"ERROR: {jar_path.name}: missing declared mixin class {cls_path}")
            cls_bytes = zf.read(cls_path)
            if b"Lorg/spongepowered/asm/mixin/injection/Redirect;" in cls_bytes:
                raise SystemExit(
                    f"ERROR: {jar_path.name}: forbidden @Redirect found in {cls_path} "
                    "(use MixinExtras @ModifyExpressionValue/@WrapOperation or @Inject for mod compatibility)"
                )

        # 3. Bundled :common classes & shared textures
        missing_common = [c for c in REQUIRED_COMMON_CLASSES if c not in entries]
        if missing_common:
            raise SystemExit(f"ERROR: {jar_path.name}: missing bundled :common classes: {missing_common}")

        for tex in REQUIRED_TEXTURES:
            if tex not in entries:
                raise SystemExit(f"ERROR: {jar_path.name}: missing bundled texture {tex}")
            if not zf.read(tex).startswith(PNG_MAGIC):
                raise SystemExit(f"ERROR: {jar_path.name}: invalid PNG header in {tex}")

        # 4. Intermediary refmap verification for 1.21.x
        refmap_entries = audit_refmap(zf, jar_path.name) if require_refmap else 0

        # 5. Bytecode major version check across all classes
        max_major = 0
        class_count = 0
        for info in zf.infolist():
            if not info.filename.endswith(".class"):
                continue
            class_count += 1
            with zf.open(info) as stream:
                header = stream.read(8)
            if len(header) != 8 or header[:4] != b"\xca\xfe\xba\xbe":
                raise SystemExit(f"ERROR: {jar_path.name}: invalid class header in {info.filename}")
            major = struct.unpack(">H", header[6:8])[0]
            limit = 65 if "/wire/" in info.filename else max_allowed_major
            if major > limit:
                raise SystemExit(
                    f"ERROR: {jar_path.name}: {info.filename} has class major {major} > allowed {limit}"
                )
            max_major = max(max_major, major)

        if class_count == 0:
            raise SystemExit(f"ERROR: {jar_path.name}: contains no .class files")
        if max_major != max_allowed_major:
            raise SystemExit(
                f"ERROR: {jar_path.name}: expected max class major {max_allowed_major}, got {max_major}"
            )

    # 6. Static Mixin bytecode audit for unobfuscated 26.x JARs against Loom's cached Mojang client JAR
    unobf_msg = ""
    if not require_refmap:
        mc_jar = find_loom_mc_client_jar(mc_tag)
        if mc_jar is not None:
            unobf_msg = ", " + audit_unobf_mixins(jar_path, mc_jar, mixin_pkg, client_mixins)
        else:
            unobf_msg = ", refmap=n/a(unobfuscated)"

    digest = sha256_file(jar_path)
    size_bytes = jar_path.stat().st_size
    refmap_msg = f", refmap_entries={refmap_entries}" if require_refmap else unobf_msg
    print(
        f"OK {jar_path.name}: size={size_bytes / 1024:.1f} KiB, "
        f"classes={class_count}, maxMajor={max_major}{refmap_msg}"
    )
    return JarAudit(
        mc_tag=mc_tag,
        covers_label=covers_label,
        path=jar_path,
        size_bytes=size_bytes,
        sha256=digest,
        max_major=max_major,
        class_count=class_count,
        refmap_entries=refmap_entries,
        loader_desc=loader_desc,
    )


def git_out(*args: str) -> str:
    res = subprocess.run(["git", *args], capture_output=True, text=True)
    return res.stdout.strip() if res.returncode == 0 else ""


def collect_changelog(current_tag: str, repo_slug: str) -> tuple[str, str]:
    tags = [t for t in git_out("tag", "--sort=-v:refname", "--merged", "HEAD").splitlines() if t]
    prev_tag = next((t for t in tags if t != current_tag), "")
    if prev_tag:
        raw = git_out("log", "--no-merges", "--pretty=format:%h\t%s", f"{prev_tag}..HEAD")
    else:
        raw = git_out("log", "--no-merges", "-n", "25", "--pretty=format:%h\t%s")

    groups: dict[str, list[str]] = {"feat": [], "fix": [], "perf": [], "build": [], "other": []}
    for line in raw.splitlines():
        if "\t" not in line:
            continue
        sha, subj = line.split("\t", 1)
        s_low = subj.lower()
        link = f"[`{sha}`](https://github.com/{repo_slug}/commit/{sha})" if repo_slug else f"`{sha}`"
        entry = f"- {subj} ({link})"
        if re.match(r"^(feat|feature)(\(|:|\s)", s_low):
            groups["feat"].append(entry)
        elif re.match(r"^fix(\(|:|\s)", s_low) or "fix " in s_low or "修复" in subj:
            groups["fix"].append(entry)
        elif re.match(r"^perf(\(|:|\s)", s_low) or "optimiz" in s_low or "性能" in subj:
            groups["perf"].append(entry)
        elif re.match(r"^(build|ci|chore|docs|refactor)(\(|:|\s)", s_low):
            groups["build"].append(entry)
        else:
            groups["other"].append(entry)

    sections = []
    for key, title in [
        ("feat", "### Features / 新特性"),
        ("fix", "### Bug Fixes / 问题修复"),
        ("perf", "### Performance / 性能优化"),
        ("build", "### Build, CI & Maintenance / 构建与维护"),
        ("other", "### Other Changes / 其他变更"),
    ]:
        if groups[key]:
            sections.append(title + "\n" + "\n".join(groups[key]))
    if not sections:
        sections.append("- Initial multi-version release.")

    compare_line = ""
    if prev_tag and repo_slug:
        compare_line = f"**Full Changelog**: https://github.com/{repo_slug}/compare/{prev_tag}...{current_tag}"
    elif repo_slug:
        compare_line = f"**Commits**: https://github.com/{repo_slug}/commits/{current_tag}"
    return "\n\n".join(sections), compare_line


def write_release_notes(out_path: Path, mod_version: str, audits: list[JarAudit]) -> None:
    repo_slug = os.environ.get("GITHUB_REPOSITORY", "")
    tag_name = f"v{mod_version}"
    rows = []
    for item in audits:
        size_kib = item.size_bytes / 1024.0
        java_desc = "Java 21 (`major 65`)" if item.max_major == 65 else "Java 25 (`major 69`)"
        rows.append(
            f"| {item.covers_label} | `{item.path.name}` | {size_kib:.1f} KiB | "
            f"{item.loader_desc} / {java_desc} | `{item.sha256[:16]}...` |"
        )
    changelog_md, compare_line = collect_changelog(tag_name, repo_slug)
    notes = f"""# Kaleidoscope Client Enhanced `{tag_name}`

## 运行环境 / Compatibility
- **支持版本**: 无缝覆盖 Minecraft `1.21`–`26.3` 全部 **17 个官方正式版**（10 个独立版本 JAR：`1.21`–`1.21.1`、`1.21.2`–`1.21.3`、`1.21.4`、`1.21.5`、`1.21.6`–`1.21.8`、`1.21.9`–`1.21.10`、`1.21.11`、`26.1`–`26.1.2`、`26.2`、`26.3`，Fabric 客户端，**零 Fabric API 依赖**）
- **替代说明**: 单 JAR 即插即用，完全替代旧版 `KaleidoscopeTundraPrediction` 与 `KaleidoscopePrivateCompanion`（安装前请移除旧版）
- **配置文件**: `config/kaleidoscope_client_enhanced.json`（支持 `F3+T` 热重载）

## 发布产物 / Artifacts
| MC 版本 | 文件 | 大小 | 运行要求 | SHA-256 (前 16 位) |
| --- | --- | ---: | --- | --- |
{chr(10).join(rows)}

完整校验值见附件 `SHA256SUMS.txt`。

## 变更日志 / Changelog
{changelog_md}

{compare_line}
"""
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(notes.strip() + "\n", encoding="utf-8")
    print(f"Generated release notes: {out_path}")


def main() -> None:
    parser = argparse.ArgumentParser(description="Verify all 10 KaleidoscopeClientEnhanced JARs.")
    parser.add_argument("--libs", type=Path, default=Path("build/libs"), help="Directory containing built JARs.")
    parser.add_argument("--version", default=None, help="Expected mod version (auto-detected if omitted).")
    parser.add_argument("--sha256-out", type=Path, default=None, help="Optional path to write SHA256SUMS.txt.")
    parser.add_argument("--release-notes-out", type=Path, default=None, help="Optional path to write release notes.")
    args = parser.parse_args()

    libs_dir = args.libs.resolve()
    if not libs_dir.is_dir():
        raise SystemExit(f"ERROR: libs directory does not exist: {libs_dir}")

    mod_version = detect_version(libs_dir, args.version)
    expected_names = {f"KaleidoscopeClientEnhanced-{mod_version}+mc{mc}.jar" for mc, *_ in EXPECTED_TARGETS}
    actual_names = {p.name for p in libs_dir.glob("*.jar")}
    if actual_names != expected_names:
        missing = sorted(expected_names - actual_names)
        extra = sorted(actual_names - expected_names)
        raise SystemExit(
            f"ERROR: exact {len(EXPECTED_TARGETS)} JARs mismatch in {libs_dir}\n  missing={missing}\n  extra={extra}"
        )

    audits: list[JarAudit] = []
    for (
        mc_tag,
        expected_mc,
        expected_loader,
        expected_java,
        max_major,
        require_refmap,
        covers_label,
        loader_desc,
    ) in EXPECTED_TARGETS:
        jar_path = libs_dir / f"KaleidoscopeClientEnhanced-{mod_version}+mc{mc_tag}.jar"
        audits.append(
            audit_jar(
                jar_path=jar_path,
                mod_version=mod_version,
                mc_tag=mc_tag,
                expected_mc=expected_mc,
                expected_loader=expected_loader,
                expected_java=expected_java,
                max_allowed_major=max_major,
                require_refmap=require_refmap,
                covers_label=covers_label,
                loader_desc=loader_desc,
            )
        )

    if args.sha256_out is not None:
        args.sha256_out.parent.mkdir(parents=True, exist_ok=True)
        sha_lines = [f"{a.sha256}  {a.path.name}" for a in audits]
        args.sha256_out.write_text("\n".join(sha_lines) + "\n", encoding="utf-8")
        print(f"Generated checksums: {args.sha256_out}")

    if args.release_notes_out is not None:
        write_release_notes(args.release_notes_out, mod_version, audits)

    print(f"ALL {len(EXPECTED_TARGETS)} CLIENT JARS VERIFIED (version={mod_version})")


if __name__ == "__main__":
    main()
