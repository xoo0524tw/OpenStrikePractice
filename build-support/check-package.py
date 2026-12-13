"""檢查部署檔的 Java 8 相容性、版本實作與資源。"""
from argparse import ArgumentParser
from pathlib import Path
from xml.etree import ElementTree
from zipfile import ZipFile


def check_dependencies(pom):
    root = ElementTree.parse(pom).getroot()
    for dependency in root.iterfind(".//{*}dependency"):
        if dependency.find("{*}systemPath") is not None or dependency.findtext("{*}scope", "").strip() == "system":
            raise ValueError(f"{pom}: system dependency {dependency.findtext('{*}artifactId')}")
    for repository in root.iterfind(".//{*}repository/{*}url"):
        if (repository.text or "").strip().lower().startswith("file:"):
            raise ValueError(f"{pom}: local Maven repository")
    for module in root.iterfind("./{*}modules/{*}module"):
        check_dependencies(pom.parent / module.text.strip() / "pom.xml")


def check(path):
    check_dependencies(Path("pom.xml"))
    if Path("deps/provided-api-stubs.jar").exists():
        raise ValueError("Unexpected local API stubs")
    required = {"ga/strikepractice/StrikePractice.class", "ga/strikepractice/nms/CompatibilityModeNMS.class"}
    for version in ("1_8_R3", "1_9_R2", "1_12_R1", "1_13_R2", "1_14_R1", "1_15_R1", "1_16_R3"):
        required.add(f"ga/strikepractice/nms/NMS_{version}.class")
    with ZipFile(path) as jar:
        names = set(jar.namelist())
        if len(names) != len(jar.namelist()):
            raise ValueError("Duplicate ZIP entries")
        if required - names:
            raise ValueError(sorted(required - names))
        root = Path("src/main/resources")
        for resource in root.rglob("*"):
            if resource.is_file():
                name = resource.relative_to(root).as_posix()
                if jar.read(name) != resource.read_bytes():
                    raise ValueError(name)
        total = 0
        for name in names:
            if not name.endswith(".class") or name.startswith("META-INF/versions/"):
                continue
            if name.startswith(("org/bukkit/", "net/minecraft/", "net/citizensnpcs/", "me/clip/")):
                raise ValueError(f"Unexpected provided class: {name}")
            header = jar.read(name)[:8]
            if header[:4] != bytes.fromhex("cafebabe") or int.from_bytes(header[6:], "big") > 52:
                raise ValueError(f"Incompatible class: {name}")
            total += 1
        print(f"Verified {total} classes and bundled resources")


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("jar", type=Path)
    check(parser.parse_args().jar)
