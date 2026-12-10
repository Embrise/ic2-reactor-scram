"""Build with a GTNH server directory and a RetroFuturaGradle 1.7.10 SRG Minecraft JAR."""

import argparse
import os
from pathlib import Path
import subprocess
import tempfile
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("server", type=Path)
    parser.add_argument("srg_minecraft", type=Path)
    args = parser.parse_args()
    root = Path(__file__).resolve().parent
    server = args.server.resolve()
    unimixins, = server.glob("mods/+unimixins-all-*.jar")
    forge, = server.glob("forge-1.7.10-*-universal.jar")
    deps = [args.srg_minecraft.resolve(), args.srg_minecraft.resolve().with_name("recompiled_minecraft-1.7.10.jar"),
            server / "mods/gregtech-5.09.54.265.jar", server / "mods/ServerUtilities-2.4.22.jar",
            server / "mods/industrialcraft-2-2.2.828-experimental.jar",
            unimixins, forge, server / "minecraft_server.1.7.10.jar"]
    for jar in deps:
        if not jar.is_file():
            parser.error(f"Missing dependency: {jar}")

    out = root / "build/ic2-reactor-scram-1.0.0.jar"
    out.parent.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=out.parent) as temp:
        classes = Path(temp) / "classes"
        classes.mkdir()
        subprocess.run(["javac", "--release", "8", "-proc:none", "-encoding", "UTF-8",
                        "-classpath", os.pathsep.join(map(str, deps)), "-d", str(classes),
                        *map(str, sorted((root / "src").rglob("*.java")))], check=True)
        packed = Path(temp) / out.name
        with ZipFile(packed, "w") as archive:
            archive.writestr(ZipInfo("META-INF/LICENSE"), (root / "LICENSE").read_bytes(),
                             compress_type=ZIP_DEFLATED)
            for directory in (classes, root / "resources"):
                for path in sorted(directory.rglob("*")):
                    if path.is_file():
                        entry = ZipInfo(path.relative_to(directory).as_posix())
                        archive.writestr(entry, path.read_bytes(), compress_type=ZIP_DEFLATED)
        packed.replace(out)
    print(out)


if __name__ == "__main__":
    main()
