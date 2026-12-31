"""Prepare only the dependencies for the public code snapshot (Python 3.9+)."""
import argparse
import hashlib
import sys
import tempfile
import zipfile
from contextlib import nullcontext
from pathlib import Path
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parent / "guoman"
# Public artifact URLs and SHA-512 values from the verified build.
FILES = [
    [
        "gradle/wrapper/gradle-wrapper.jar",
        "https://api.github.com/repos/gradle/gradle/contents/gradle/wrapper/gradle-wrapper.jar?ref=v8.11.1",
        "61e39dc86eee7292ed018aaf06cd1dd0ea5d3fd3a6b7896550436191424859d98898e0e9746da0dd1d2d7e7fad299373ccba641f868546f482573c53f57306a7"
    ],
    [
        "libs/AnnoyingVillagers-1.21.1-2.0.8.jar",
        "https://cdn.modrinth.com/data/DGUP0Zb4/versions/1epJv0DO/AnnoyingVillagers-1.21.1-2.0.8.jar",
        "444977720a006e2c24d04c10e298c474298373e197046fa1adf5c6f9f62dc0017138c3db5bce03f168ee212149f290a27a49766b94a9dfcaa9b110ca5920c948"
    ],
    [
        "libs/epic-fight-21.18.0-mc1.21.1-neoforge.jar",
        "https://cdn.modrinth.com/data/vu3NZ5Ma/versions/1iMaJrgO/epic-fight-21.18.0-mc1.21.1-neoforge.jar",
        "e6da10522b969c71958614869a47db5852f42b08c3bad51288ff14773cc538eadd934657a08f6ccce4a534888ed7f094438d48a1d4e8836491d758be3fea7ed5"
    ],
    [
        "libs/immersive_portals-6.0.7-all.jar",
        "https://cdn.modrinth.com/data/zf4Szzx2/versions/HbBv6YVB/immersive_portals-6.0.7-all.jar",
        "c4b5ce9f5b3f9030cf836adef613e073036b04bbe77f07978872165c142ec88fb8d726ba6e90afd8907b8f5e868b00e0a0efa7613f32c402fcb93ed082a0f828"
    ],
    [
        "libs/touhoulittlemaid-1.5.4-neoforge+mc1.21.1.jar",
        "https://cdn.modrinth.com/data/R0bDWFAW/versions/OWz8ZVwo/touhoulittlemaid-1.5.4-neoforge%2Bmc1.21.1.jar",
        "6baceb029bf8631977627b98bd9ee979414e8a8434d40a1d2b7990754a13dd07b308d2f2106524d76d07f7c9d2dd4864fea4af20db88bdd0d747c2715ae29f7d"
    ]
]


def verify(path, expected):
    digest = hashlib.sha512()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    if digest.hexdigest() != expected:
        raise ValueError(f"SHA-512 mismatch: {path.name}. Existing files are never overwritten.")


def install(rel, source, expected, archive):
    output = ROOT / rel
    if output.exists():
        verify(output, expected)
        print(f"Verified {rel}")
        return
    output.parent.mkdir(parents=True, exist_ok=True)
    print(f"Preparing {rel}", flush=True)
    if archive is not None:
        stream = archive.open("guoman/" + rel)
    else:
        req = Request(source, headers={
            "Accept": "application/vnd.github.raw+json" if "api.github.com" in source else "*/*",
            "User-Agent": "redhoshu/hongmao-lantu-qixia-mod/33.0",
        })
        stream = urlopen(req, timeout=90)
    with stream, tempfile.TemporaryDirectory(dir=output.parent) as folder:
        candidate = Path(folder) / output.name
        with candidate.open("xb") as target:
            for chunk in iter(lambda: stream.read(1024 * 1024), b""):
                target.write(chunk)
        verify(candidate, expected)
        # Exclusive creation keeps an existing local dependency intact.
        with output.open("xb") as target, candidate.open("rb") as src:
            for chunk in iter(lambda: src.read(1024 * 1024), b""):
                target.write(chunk)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source-zip", type=Path,
                        help="read the five pinned dependencies from a local stage33.0 source ZIP")
    args = parser.parse_args()
    with (zipfile.ZipFile(args.source_zip) if args.source_zip else nullcontext()) as archive:
        for path, url, digest in FILES:
            install(path, url, digest, archive)
    print("Dependencies ready. Code checks only: gradlew -PnoMoonlight compileJava routeRegression")


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, KeyError, zipfile.BadZipFile) as exc:
        sys.exit(f"Dependency check failed: {exc}")
