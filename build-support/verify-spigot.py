"""Run a local StrikePractice startup and shutdown check using a real Spigot jar."""
import argparse
import hashlib
from pathlib import Path
import queue
import re
import shutil
import socket
import subprocess
import sys
import tempfile
import threading
import time
import zipfile


DEFAULT_CORE = (Path.home() / ".m2/repository/org/spigotmc/spigot/1.8.8-R0.1-SNAPSHOT"
                / "spigot-1.8.8-R0.1-SNAPSHOT.jar")


def prepare(args):
    root = Path("analysis/phase12").resolve()
    root.mkdir(parents=True, exist_ok=True)
    folder = Path(tempfile.mkdtemp(prefix="server-", dir=root))
    print(folder, flush=True)
    plugins = folder / "plugins"
    plugins.mkdir()
    for source, target in [(args.core, folder / "spigot.jar"),
                           (args.plugin, plugins / "StrikePractice.jar")]:
        shutil.copyfile(source, target)
        print(target.name, hashlib.sha256(target.read_bytes()).hexdigest())

    (folder / "eula.txt").write_text("eula=true\n")
    (folder / "bukkit.yml").write_text("settings:\n  allow-end: false\n")
    for name, value in [("bStats", "enabled: false"), ("PluginMetrics", "opt-out: true")]:
        (plugins / name).mkdir()
        (plugins / name / "config.yml").write_text(value + "\n")
    with socket.socket() as sock:
        sock.bind(("127.0.0.1", 0))
        port = sock.getsockname()[1]
    (folder / "server.properties").write_text(f"""server-ip=127.0.0.1
server-port={port}
online-mode=true
white-list=true
enable-query=false
enable-rcon=false
allow-nether=false
max-players=1
level-type=FLAT
generate-structures=false
view-distance=3
spawn-animals=false
spawn-monsters=false
spawn-npcs=false
""")
    return folder


def capture(stream, messages):
    for line in stream:
        messages.put(line)
    messages.put(None)


def run(java, folder, index, failure=None):
    log = folder / f"console-{index}.log"
    command = [java, "-Xms256M", "-Xmx1G", "-Dfile.encoding=UTF-8",
               "-Dlog4j2.formatMsgNoLookups=true", "-jar", "spigot.jar", "--nojline", "nogui"]
    messages = queue.Queue()
    with log.open("wb") as output, subprocess.Popen(
        command, cwd=folder, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT, creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0)
    ) as server:
        threading.Thread(target=capture, args=(server.stdout, messages), daemon=True).start()
        deadline = time.monotonic() + 120
        stop_at = None
        try:
            while time.monotonic() < deadline:
                if stop_at and time.monotonic() >= stop_at:
                    server.stdin.write(b"stop\n")
                    server.stdin.flush()
                    stop_at = None
                    deadline = time.monotonic() + 45
                try:
                    line = messages.get(timeout=0.25)
                except queue.Empty:
                    continue
                if line is None:
                    break
                output.write(line)
                if b"Done (" in line and b'For help' in line:
                    server.stdin.write(b"plugins\nversion StrikePractice\nstrikepractice debug\nstrikepractice debug\n")
                    server.stdin.flush()
                    stop_at = time.monotonic() + 10
            else:
                raise TimeoutError(log)
            server.wait(timeout=15)
        finally:
            if server.poll() is None:
                server.terminate()
                try:
                    server.wait(timeout=10)
                except subprocess.TimeoutExpired:
                    server.kill()
    console = log.read_text(encoding="utf-8", errors="replace")
    # Paper derivatives insert ANSI color codes between the plugin name and version.
    console = re.sub(r"\x1b\[[0-9;]*m", "", console)
    if failure:
        reason, cause = failure
        required = ("Enabling StrikePractice", reason, "Disabling StrikePractice", "Done (", "Saving worlds")
        forbidden = ("NullPointerException", "Error occurred while", "StrikePractice was enabled in")
        offset = 0
        for marker in required:
            index = console.find(marker, offset)
            if index < 0:
                raise AssertionError(f"Missing {marker} in {log}")
            offset = index + len(marker)
        if server.returncode or cause not in console or any(text in console for text in forbidden):
            raise AssertionError(log)
        return True
    markers = ["Enabling StrikePractice", "StrikePractice was enabled in", "Done (",
               "StrikePractice version", "Debug mode enabled", "Debug/trace mode disabled",
               "Disabling StrikePractice", "StrikePractice was disabled in", "Saving worlds"]
    errors = re.findall(r"^.*(?:ERROR|SEVERE|Exception|Caused by:|Error:).*$", console, re.M)
    missing = []
    offset = 0
    for marker in markers:
        pos = console.find(marker, offset)
        if pos < 0:
            missing.append(marker)
        else:
            offset = pos + len(marker)
    print(log, "exit", server.returncode, "missing", missing, "errors", len(errors))
    for line in errors[:8]:
        print(line)
    return not (server.returncode or missing or errors)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--core", type=Path, default=DEFAULT_CORE)
    parser.add_argument("--plugin", type=Path, required=True)
    parser.add_argument("--java", default="java")
    parser.add_argument("--single-world", action="store_true",
                        help="Use one normal world for spawn and arenas, without arena stacking")
    parser.add_argument("--accept-eula", required=True, action="store_true",
                        help="Confirm acceptance of https://aka.ms/MinecraftEULA for this instance")
    args = parser.parse_args()
    folder = prepare(args)
    if args.single_world:
        properties = folder / "server.properties"
        properties.write_text(properties.read_text().replace("level-type=FLAT", "level-type=DEFAULT"))
        config = folder / "plugins/StrikePractice/config.yml"
        config.parent.mkdir()
        with zipfile.ZipFile(args.plugin) as jar:
            content = jar.read("config.yml").decode("utf-8")
        content = content.replace("arenas-world: Arenas", "arenas-world: world")
        content = content.replace("autostack-arenas-on-enable: 2", "autostack-arenas-on-enable: 0")
        config.write_text(content, encoding="utf-8")
    for index in (1, 2):
        if index == 2:
            for name in ("config.yml", "arenas.yml", "kits.yml", "data.dat"):
                if not (folder / "plugins/StrikePractice" / name).is_file():
                    raise FileNotFoundError(name)
            # 4.0.0 names backups to the minute and refuses to overwrite a file.
            # A preseeded config is already backed up during the first boot.
            stamp = time.strftime("%m-%d-%H.%M")
            if (folder / "plugins/StrikePractice/backups" / stamp / "config.yml").exists():
                print("Waiting for a distinct backup minute", flush=True)
                time.sleep(61 - time.localtime().tm_sec)
        if not run(args.java, folder, index):
            return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
