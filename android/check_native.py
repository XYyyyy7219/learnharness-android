"""Check the final AArch64 ELF imports against the NDK's API 31 stub libraries."""
import re
import struct
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

SYSTEM = {"libc.so", "libdl.so", "libm.so", "liblog.so", "libandroid.so"}


def readelf(path, option):
    return subprocess.check_output(["readelf", "-W", option, str(path)], text=True)


def symbols(path):
    provided, required = set(), set()
    for line in readelf(path, "--dyn-syms").splitlines():
        fields = line.split()
        if len(fields) < 8 or not fields[0].rstrip(":").isdigit():
            continue
        name = fields[7].split("@")[0]
        if fields[6] != "UND" and fields[4] in {"GLOBAL", "WEAK", "UNIQUE"}:
            provided.add(name)
        elif fields[6] == "UND" and fields[4] == "GLOBAL":
            required.add(name)
    return provided, required


def android_note(path):
    # NDK emits an NT_VERSION note with owner Android, then a little-endian API level.
    data = path.read_bytes()
    note = re.search(rb"\x08\0\0\0....\x01\0\0\0Android\0(.{4})", data, re.DOTALL)
    return struct.unpack("<I", note.group(1))[0] if note else None


def audit(apk_path, ndk):
    stubs = Path(ndk) / "toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/31"
    with tempfile.TemporaryDirectory() as temp, zipfile.ZipFile(apk_path) as apk:
        libs = {}
        for name in apk.namelist():
            if re.fullmatch(r"lib/arm64-v8a/lib[^/]+\.so", name):
                path = Path(temp) / Path(name).name
                path.write_bytes(apk.read(name))
                libs[path.name] = path
        if not {"libnode.so", "liblh_canvas.so", "liblh_resvg.so"} <= libs.keys():
            raise ValueError("missing Node, canvas or resvg")
        available, imports, system = set(), {}, set()
        for name, path in sorted(libs.items()):
            deps = set(re.findall(r"\(NEEDED\).*?\[(.*?)\]", readelf(path, "-d")))
            missing = deps - libs.keys() - SYSTEM
            if missing:
                raise ValueError(f"{name} missing dependencies: {sorted(missing)}")
            system.update(deps & SYSTEM)
            api = android_note(path)
            if api is not None and api > 31:
                raise ValueError(f"{name} targets API {api} above 31")
            exports, imports[name] = symbols(path)
            available.update(exports)
            print(f"{name}: NDK note={api or 'absent'}, needs={','.join(sorted(deps))}")
        for name in sorted(system):
            available.update(symbols(stubs / name)[0])
        for name, required in imports.items():
            if missing := required - available:
                raise ValueError(f"{name} unresolved against API 31 + bundled exports: {sorted(missing)[:25]}")
        print(f"API 31 static import check passed for {len(libs)} libraries. Device loading still needs testing.")


if __name__ == "__main__":
    audit(*sys.argv[1:])
