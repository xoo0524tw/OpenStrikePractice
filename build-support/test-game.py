"""Local protocol 47 integration test. Run from the project root."""

import argparse
import importlib.util
import io
import json
import os
import re
import secrets
import shutil
import socket
import struct
import subprocess
import sys
import threading
import time
import zlib
from pathlib import Path

sys.stdout.reconfigure(encoding="utf-8")
sys.dont_write_bytecode = True
log_lock = threading.Lock()


def report(*values):
    with log_lock:
        print(*values, flush=True)


spec = importlib.util.spec_from_file_location(
    "smoke", Path(__file__).with_name("verify-spigot.py")
)
smoke = importlib.util.module_from_spec(spec)
spec.loader.exec_module(smoke)


def vi(x):
    return bytes([x]) if x < 128 else bytes([128 | (x & 127)]) + vi(x >> 7)


def string(s):
    b = s.encode()
    return vi(len(b)) + b


def number(buf):
    result = 0
    for i in range(5):
        b = buf.pop(0)
        result |= (b & 127) << (7 * i)
        if b < 128:
            return result
    raise ValueError("VarInt")


def text(buf):
    n = number(buf)
    return bytes(buf[:n]).decode()


def plain(obj):
    if isinstance(obj, list):
        return "".join(map(plain, obj))
    if isinstance(obj, dict):
        return obj.get("text", obj.get("translate", "")) + plain(obj.get("extra", []))
    return str(obj)


class Client:
    def __init__(self, name, port):
        self.name = name
        self.s = socket.create_connection(("127.0.0.1", port), timeout=30)
        self.threshold = None
        self.open = False
        self.lines = []
        self.positions = []
        self.windows = {}
        self.send(0, vi(47) + string("localhost") + struct.pack(">H", port) + vi(2))
        self.send(0, string(name))
        threading.Thread(target=self.read, daemon=True).start()

    def send(self, pid, body):
        data = vi(pid) + body
        if self.threshold is not None:
            data = (
                vi(len(data)) + zlib.compress(data)
                if len(data) >= self.threshold
                else b"\0" + data
            )
        self.s.sendall(vi(len(data)) + data)

    def read(self):
        try:
            self.receive()
        except (ConnectionError, OSError):
            if self.s.fileno() != -1 and not getattr(self, "closing", False):
                raise

    def receive(self):
        with self.s.makefile("rb") as stream:
            while True:
                header = bytearray()
                while True:
                    b = stream.read(1)
                    if not b:
                        return
                    header.extend(b)
                    if b[0] < 128:
                        break
                data = bytearray(stream.read(number(header)))
                if self.threshold is not None and number(data):
                    data = bytearray(zlib.decompress(data))
                pid = number(data)
                if not self.open:
                    if pid == 3:
                        self.threshold = number(data)
                    if pid == 2:
                        self.open = True
                    if pid == 0:
                        print("Rejected", text(data))
                        return
                elif pid == 0:
                    self.send(0, data)
                elif pid in (2, 64, 45):
                    if pid == 45:
                        self.window = data[0]
                        data = data[1:]
                        n = number(data)
                        data = data[n:]
                    line = re.sub("§.", "", plain(json.loads(text(data))))
                    self.lines.append(line)
                    report(self.name, pid, line)
                elif pid == 48 and args.editor and data[0] != 0:
                    self.windows[data[0]] = window_items(data[1:])
                elif pid == 8:
                    self.xyz = struct.unpack(">ddd", data[:24])
                    self.positions.append(self.xyz)
                    self.send(6, data[:32] + b"\1")
                    report(self.name, "POS", self.xyz)
                elif pid == 6 and struct.unpack(">f", data[:4])[0] <= 0:
                    self.send(22, b"\0")

    def cmd(self, command, delay=0.65):
        report(self.name, command)
        self.send(1, string("/" + command))
        time.sleep(delay)


def free_port():
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


def configure(folder, args):
    props = folder / "server.properties"
    props.write_text(
        props.read_text()
        .replace("online-mode=true", "online-mode=false")
        .replace("white-list=true", "white-list=false")
        .replace("max-players=1", "max-players=4")
        + "spawn-protection=0\n"
    )
    with (folder / "bukkit.yml").open("a") as f:
        f.write("  connection-throttle: -1\n")
    for extra in args.extra:
        shutil.copyfile(extra, folder / "plugins" / extra.name)
    cfg = folder / "plugins/StrikePractice/config.yml"
    cfg.parent.mkdir()
    content = Path("src/main/resources/config.yml").read_text(encoding="utf8")
    content = content.replace(
        "build-fights-in-main-arenas-world: false",
        "build-fights-in-main-arenas-world: true",
    )
    content = content.replace(
        "map-selector:\n  enabled: true", "map-selector:\n  enabled: false"
    ).replace("autostack-arenas-on-enable: 2", "autostack-arenas-on-enable: 0")
    if args.replay_errors == "file":
        content += "\nforce-replay-file-storage: true\n"
        matches = cfg.parent / "matches"
        matches.mkdir(exist_ok=True)
        (matches / "invalid.yml").write_text("match: invalid\n", encoding="utf8")
    if args.events:
        content = content.replace("  timer: 300", "  timer: 7")
    if args.bin:
        content = content.replace("mysql: false", "mysql: true").replace(
            "host: localhost", "host: 127.0.0.1"
        )
        content = content.replace("port: 3306", "port: " + str(dbport)).replace(
            "strikepracticeisbest", password
        )
        content = content.replace("save-all-fights: false", "save-all-fights: true")
    cfg.write_text(content, encoding="utf8")
    return int(re.search("server-port=(\\d+)", props.read_text())[1])


def create_arena(red, console, arena):
    red.cmd("arena create " + arena)
    for name, x, y, z in [
        ("center", 0, 64, 0),
        ("corner1", -10, 60, -10),
        ("corner2", 10, 75, 10),
        ("pos1", -4, 64, 0),
        ("pos2", 4, 64, 0),
    ]:
        console(f"tp RedTest {x} {y} {z}")
        red.cmd(f"arena {name} {arena}")
    red.cmd("arena clearkits " + arena)
    red.cmd(f"arena toggle {arena} true")
    red.cmd("arena info " + arena)


def expect(client, start, *markers):
    for marker in markers:
        if not any(marker in line for line in client.lines[start:]):
            raise AssertionError(f"{client.name} did not receive {marker}")


def disconnect(*clients):
    for client in clients:
        client.closing = True
        client.s.shutdown(socket.SHUT_RDWR)
        client.s.close()


def join_party(owner, member):
    owner.cmd("party create")
    owner.cmd("party invite " + member.name)
    member.cmd("party join " + owner.name)


def party_matches(red, blue, console, port):
    join_party(red, blue)
    for kind, result in (("ffa", "RedTest won the FFA!"), ("split", "Your team won!")):
        start = len(red.lines)
        red.cmd("party " + kind + " nodebuff", 9)
        console("kill BlueTest", 9)
        expect(red, start, "FIGHT!", result)
    red.cmd("party disband")
    green, gold = Client("GreenTest", port), Client("GoldTest", port)
    time.sleep(4)
    join_party(red, green)
    join_party(blue, gold)
    players = (red, green, blue, gold)
    starts = [len(client.lines) for client in players]
    red.cmd("party match BlueTest nodebuff", 2)
    blue.cmd("party match RedTest", 10)
    console("kill BlueTest", 2)
    console("kill GoldTest", 9)
    for index, client in enumerate(players):
        result = "Your team won!" if index < 2 else "Your team lost!"
        expect(client, starts[index], "Party vs Party", "FIGHT!", result)
    red.cmd("party disband")
    blue.cmd("party disband")
    red.cmd("arena kits lab nodebuff")
    red.cmd("arena ffa lab")
    start = len(red.lines)
    red.cmd("arena info lab")
    expect(red, start, "FFA: true", "Kits: nodebuff")
    disconnect(*players)


def ffa_restart(port, console):
    red, blue = Client("RedTest", port), Client("BlueTest", port)
    time.sleep(5)
    red.cmd("ffaarena lab nodebuff")
    blue.cmd("lab", 5)
    expect(red, 0, "FIGHT!")
    expect(blue, 0, "FIGHT!")
    start = len(blue.lines)
    console("kill BlueTest", 7)
    expect(blue, start, "FIGHT!")
    for client in (red, blue):
        if client.xyz != (0.5, 64.0, 0.5):
            raise AssertionError(f"FFA spawn: {client.xyz}")
    disconnect(red, blue)


def hosted_events(red, blue, console):
    for arena in ("sumoevent", "brackets"):
        create_arena(red, console, arena)
    for event, setup, kit, result in [
        ("sumo", "setlobby", "sumo", "Winner: RedTest"),
        ("brackets", "setlobby", "nodebuff", "RedTest won brackets!"),
        ("juggernaut", "setspawn", "RedTest nodebuff nodebuff", "The juggernaut was eliminated"),
        ("koth", None, "nodebuff", "won KOTH!"),
        ("lms", "setspawn", "nodebuff", "RedTest won LMS!"),
    ]:
        start = len(red.lines)
        if setup:
            console("tp RedTest -4 64 0")
            red.cmd(f"{event} {setup}")
        else:
            for command, x, y, z in [
                ("spawn1", -4, 64, 0), ("spawn2", 4, 64, 0),
                ("corner1", -6, 60, -3), ("corner2", -2, 68, 3),
            ]:
                console(f"tp RedTest {x} {y} {z}")
                red.cmd("koth " + command)
        red.cmd(event + " open")
        red.cmd(event + " join")
        blue.cmd(event + " join")
        red.cmd(event + " start " + kit, 20)
        if event == "lms":
            disconnect(blue)
            time.sleep(9)
        elif event == "juggernaut":
            console("kill RedTest", 11)
        elif event != "koth":
            console("kill BlueTest", 11)
        red.cmd(event + " stop", 3)
        expect(red, start, "FIGHT!", result)
    disconnect(red)


def play(port, console):
    console("op RedTest")
    red = Client("RedTest", port)
    blue = Client("BlueTest", port)
    time.sleep(4)
    console("plugins")
    console("papi parse RedTest %strikepractice_wins%")
    red.cmd("party create")
    red.cmd("party invite BlueTest")
    blue.cmd("party join RedTest")
    red.cmd("party disband")
    console("tp RedTest 0 64 0", 1.5)
    console("fill -12 63 -12 12 63 12 stone")
    console("tp RedTest 0 64 0")
    create_arena(red, console, "lab")
    if args.parties:
        party_matches(red, blue, console, port)
        return
    if args.events:
        hosted_events(red, blue, console)
        return
    if args.extended:
        extended(red, blue, console)
        return
    red.cmd("queue nodebuff")
    blue.cmd("queue nodebuff", 9)
    console("kill BlueTest", 9)
    red.cmd("duel BlueTest 1 nodebuff")
    blue.cmd("duel accept RedTest", 8)
    blue.cmd("surrender", 6)
    red.cmd("playback", 2)
    red.send(13, bytes([red.window]))
    replay = sql("SELECT replay_id FROM strikepractice.replays LIMIT 1").splitlines()[1]
    red.cmd("playback " + replay + " killcam 5", 3)
    console("npc list")
    time.sleep(10)
    red.cmd("arena build lab")
    red.cmd("queue builduhc")
    blue.cmd("queue builduhc", 8)
    x, y, z = (int(n // 1) for n in red.xyz)
    x += 2
    console("replaceitem entity RedTest slot.hotbar.0 minecraft:cobblestone 10")
    red.send(9, struct.pack(">h", 0))
    time.sleep(0.4)
    pos = ((x & 0x3FFFFFF) << 38) | ((y - 1) << 26) | (z & 0x3FFFFFF)
    red.send(8, struct.pack(">QBhbhbBBB", pos, 1, 4, 10, 0, 0, 8, 16, 8))
    time.sleep(1)
    console(f"testforblock {x} {y} {z} cobblestone")
    blue.cmd("surrender", 9)
    # Both clients return to spawn after the match. Reload the arena chunk before querying it.
    console(f"tp RedTest {x} {y+2} {z}", 1.5)
    console(f"testforblock {x} {y} {z} air")
    red.cmd("arena info lab")
    console("papi parse RedTest %strikepractice_wins%")
    for marker in [
        "Party created!",
        "BlueTest joined the party!",
        "Party disbanded.",
        "Sent Nodebuff duel request",
        "Playback matches",
        "Building is enabled!",
        "Needs rollback: false",
    ]:
        if not any(marker in line for line in red.lines):
            raise AssertionError(marker)
    if (
        sum("VICTORY" in line for line in red.lines) != 3
        or sum("DEFEAT" in line for line in blue.lines) != 3
    ):
        raise AssertionError("Unexpected match results")
    disconnect(red, blue)


def window_items(data):
    """Decode protocol 47 Window Items, retaining the item NBT for comparison."""
    stream = io.BytesIO(data)

    def read(size):
        value = stream.read(size)
        if len(value) != size:
            raise ValueError("Truncated window items")
        return value

    def length():
        return int.from_bytes(read(2), "big")

    def payload(tag):
        if tag in range(1, 7):
            return read((1, 2, 4, 8, 4, 8)[tag - 1])
        if tag in (7, 11):
            return read(int.from_bytes(read(4), "big") * (1 if tag == 7 else 4))
        if tag == 8:
            return read(length())
        if tag == 9:
            element = read(1)[0]
            return tuple(payload(element) for _ in range(int.from_bytes(read(4), "big")))
        if tag == 10:
            result = {}
            while child := read(1)[0]:
                name = read(length())
                result[name] = (child, payload(child))
            return result
        raise ValueError(f"Unexpected NBT type {tag}")

    items = []
    for _ in range(length()):
        item = int.from_bytes(read(2), "big", signed=True)
        if item == -1:
            items.append(None)
            continue
        count, damage = struct.unpack(">Bh", read(3))
        tag = read(1)[0]
        if tag:
            read(length())
        items.append((item, count, damage, payload(tag) if tag else None))
    if stream.read(1):
        raise ValueError("Unexpected trailing slot data")
    return items


def editor(port, console, saved=None):
    console("op RedTest")
    red = Client("RedTest", port)
    time.sleep(4)
    if saved is None:
        console("tp RedTest 0 64 0", 1.5)
        console("fill -3 63 -3 3 63 3 stone")
        console("tp RedTest 0 64 0", 1)
        console("setblock 2 64 0 anvil")
        red.cmd("kiteditor setediting")
        expect(red, 0, "new editing place")
        red.send(13, bytes([red.window]))
        time.sleep(0.5)
    red.cmd("kiteditor nodebuff", 2)

    def layout(action):
        before = len(red.lines)
        previous = getattr(red, "window", None)
        action()
        for _ in range(100):
            current = getattr(red, "window", None)
            if current != previous and current in red.windows:
                expect(red, before, "Managing Kit Layout")
                slots = red.windows[current]
                if len(slots) != 72:
                    raise AssertionError(len(slots))
                report("Layout", current, [item[:3] if item else None for item in slots[63:]])
                return slots
            time.sleep(0.05)
        raise AssertionError(("layout not opened", red.xyz, red.lines[before:]))

    def anvil():
        position = (2 << 38) | (64 << 26)
        red.send(8, struct.pack(">QBhBBB", position, 1, -1, 8, 16, 8))

    slots = layout(anvil)
    if saved is None:
        saved = slots[36:]
        if not saved[27] or not saved[28] or saved[27] == saved[28]:
            raise AssertionError("Expected two different hotbar items")
        saved[27], saved[28] = saved[28], saved[27]
        red.send(13, bytes([red.window]))
        time.sleep(0.5)
        # Number key 2 swaps the first hotbar slot with the second.
        red.send(14, struct.pack(">BhBhBh", 0, 36, 1, 1, 2, -1))
        time.sleep(0.5)
        if layout(anvil)[36:] != saved:
            raise AssertionError("Hotbar swap failed")
        before = len(red.lines)
        slots = layout(lambda: red.send(14, struct.pack(">BhBhBh", red.window, 0, 0, 2, 0, -1)))
        expect(red, before, "Kit saved!")
        if not slots[9] or slots[9][0] != 54:
            raise AssertionError("Missing load button after save")
    else:
        if not slots[9] or slots[9][0] != 54:
            raise AssertionError("Missing load button after restart")
        if slots[36:] == saved:
            raise AssertionError("Saved layout already present before load click")
        slots = layout(lambda: red.send(14, struct.pack(">BhBhBh", red.window, 9, 0, 1, 0, -1)))
        if slots[36:] != saved:
            raise AssertionError(("Saved layout mismatch", [i for i, item in enumerate(saved) if slots[i+36] != item]))
        report("Reloaded all 36 inventory slots including item NBT")
    red.send(13, bytes([red.window]))
    time.sleep(0.5)
    red.cmd("kiteditor leave")
    disconnect(red)
    return saved


def extended(red, blue, console):
    for command, title in (("kiteditor", "Edit Kits"), ("customkit", "Custom Kit")):
        before = len(red.lines)
        red.cmd(command, 1.5)
        if title not in red.lines[before:]:
            raise AssertionError(command)
        red.send(13, bytes([red.window]))
        time.sleep(0.5)
    red.cmd("queue nodebuffelo")
    blue.cmd("queue nodebuffelo")
    if not any("You need 10 kills" in line for line in blue.lines):
        raise AssertionError("ranked kill requirement")
    console("op BlueTest")
    blue.cmd("queue nodebuffelo", 11)
    blue.cmd("surrender", 9)
    for client, result in ((red, "VICTORY"), (blue, "DEFEAT")):
        if not any(result in line for line in client.lines):
            raise AssertionError("ranked result: " + client.name)
    before = len(red.lines)
    red.cmd("botduel 1 nodebuff", 2)
    if "Bot Difficulty" not in red.lines[before:]:
        raise AssertionError("bot difficulty menu")
    # Protocol 47. Left-click the easy difficulty icon with an empty cursor.
    red.send(14, struct.pack(">BhBhBh", red.window, 1, 0, 1, 0, -1))
    time.sleep(9)
    console("npc list")
    red.cmd("surrender", 7)
    for marker in ("1v1 vs BOT_RedTest", "FIGHT!", "Winner: BOT_RedTest", "Loser: RedTest"):
        if not any(marker in line for line in red.lines[before:]):
            raise AssertionError(marker)
    disconnect(red, blue)


def server(folder, port, restart=False, saved=None):
    path = folder / ("restart.log" if restart else "integration.log")
    with (
        path.open("wb") as log,
        subprocess.Popen(
            [
                args.java,
                "-Xmx1G",
                "-Dfile.encoding=UTF-8",
                "-Dlog4j2.formatMsgNoLookups=true",
                "-jar",
                "spigot.jar",
                "--nojline",
                "nogui",
            ],
            cwd=folder,
            stdin=subprocess.PIPE,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            creationflags=flags,
        ) as proc,
    ):
        ready = threading.Event()

        def collect():
            for line in proc.stdout:
                log.write(line)
                log.flush()
                if b"Done (" in line:
                    ready.set()

        reader = threading.Thread(target=collect, daemon=True)
        reader.start()

        def console(command, delay=0.5):
            proc.stdin.write((command + "\n").encode())
            proc.stdin.flush()
            time.sleep(delay)

        try:
            for _ in range(100):
                if ready.wait(1):
                    break
                if proc.poll() is not None:
                    raise RuntimeError("Spigot exited")
            else:
                raise TimeoutError("Spigot")
            if args.replay_errors:
                if args.replay_errors == "file" or restart:
                    for _ in range(120):
                        if replay_error_marker() in path.read_text(encoding="utf8", errors="replace"):
                            break
                        time.sleep(0.25)
                    else:
                        raise AssertionError(f"Replay cleanup did not finish in {path}")
                else:
                    time.sleep(3)
            elif args.editor:
                saved = editor(port, console, saved)
            elif restart and args.parties:
                ffa_restart(port, console)
            elif restart:
                console("op RedTest")
                red = Client("RedTest", port)
                time.sleep(5)
                red.cmd("arena info lab")
                red.cmd("playback", 2)
                if not any("Arena Info: lab" in line for line in red.lines):
                    raise AssertionError("arena after restart")
                red.send(13, bytes([red.window]))
                ids = sql(
                    "SELECT replay_id FROM strikepractice.fights ORDER BY started"
                ).splitlines()[1:]
                for replay in ids:
                    start = len(red.positions)
                    before = len(red.lines)
                    red.cmd("playback " + replay + " killcam 5")
                    deadline = time.monotonic() + 35
                    while True:
                        messages = "\n".join(red.lines[before:])
                        if re.search(
                            r"Winner\(s\):\s*RedTest.*?Loser\(s\):\s*BlueTest",
                            messages,
                            re.DOTALL,
                        ):
                            break
                        if time.monotonic() >= deadline:
                            raise AssertionError(f"Missing result for replay {replay}: {messages}")
                        time.sleep(0.2)
                    if (0.5, 64.0, 0.5) not in red.positions[start:]:
                        raise AssertionError("replay after restart")
                    # The results arrive before the delayed return to spawn.
                    while red.xyz == (0.5, 64.0, 0.5):
                        if time.monotonic() >= deadline:
                            raise AssertionError(f"Replay did not release the arena: {replay}")
                        time.sleep(0.2)
                    for winner, owner in [(1, "RedTest"), (0, "BlueTest")]:
                        query = (
                            "SELECT player_data FROM strikepractice.fight_players p JOIN strikepractice.fights f "
                            "ON p.fight=f.started WHERE f.replay_id='"
                            + replay
                            + "' AND is_winner="
                            + str(winner)
                        )
                        inventory = json.loads(sql(query).splitlines()[1])[
                            "fightInventory"
                        ]["inventoryUUID"]
                        before = len(red.lines)
                        red.cmd("fightinfo " + inventory, 1)
                        if not any(
                            owner + "'s inventory" in line
                            for line in red.lines[before:]
                        ):
                            raise AssertionError(owner + " inventory")
                        red.send(13, bytes([red.window]))
                red.closing = True
                red.s.close()
            else:
                play(port, console)
        finally:
            if proc.poll() is None:
                console("stop")
                try:
                    proc.wait(timeout=35)
                except subprocess.TimeoutExpired:
                    proc.kill()
            reader.join(5)
    log = path.read_text(encoding="utf8", errors="replace")
    if (
        proc.returncode
        or "StrikePractice was disabled in" not in log
        or re.search(r"ERROR|Exception|Caused by:|Error:", log)
    ):
        raise AssertionError(path)
    if not restart and not (args.extended or args.parties or args.events or args.editor or args.replay_errors):
        if log.count("Successfully found the block at") != 2:
            raise AssertionError("block placement or rollback")
        if (
            "Successfully registered internal expansion: strikepractice" not in log
            or not re.search(r"INFO\]: 0$", log, re.MULTILINE)
        ):
            raise AssertionError("PlaceholderAPI")

    return saved


def replay_error_marker():
    if args.replay_errors == "file":
        return "Deleted an invalid replay file in matches folder: invalid.yml"
    return "Deleted an invalid replay file in replays database: invalid"


def wait_for_backup_minute():
    # Backup directory names only have minute precision.
    stamp = time.strftime("%m-%d-%H.%M")
    if (folder / "plugins/StrikePractice/backups" / stamp / "config.yml").exists():
        time.sleep(61 - time.localtime().tm_sec)


def sql(query):
    return subprocess.check_output(
        [
            args.bin / "mariadb.exe",
            "--no-defaults",
            "-h127.0.0.1",
            f"-P{dbport}",
            "-uroot",
            "-B",
            "--raw",
            "-e",
            query,
        ],
        env=dict(os.environ, MYSQL_PWD=admin_password),
        stderr=subprocess.PIPE,
    ).decode()


parser = argparse.ArgumentParser()
parser.add_argument("--java", default="java")
parser.add_argument("--core", type=Path, default=smoke.DEFAULT_CORE)
parser.add_argument("--plugin", type=Path, required=True)
parser.add_argument("--extra", type=Path, nargs="+", required=True)
parser.add_argument("--bin", type=Path, required=True)
parser.add_argument("--accept-eula", action="store_true", required=True)
modes = parser.add_mutually_exclusive_group()
modes.add_argument("--replay-errors", choices=("file", "database"))
modes.add_argument("--editor", action="store_true")
modes.add_argument("--extended", action="store_true")
modes.add_argument("--events", action="store_true")
modes.add_argument("--parties", action="store_true")
args = parser.parse_args()
flags = getattr(subprocess, "CREATE_NO_WINDOW", 0)
folder = smoke.prepare(args)
dbport = free_port()
password = "Test" + secrets.token_hex(12)
admin_password = secrets.token_hex(24)
port = configure(folder, args)
if args.bin:
    args.bin = args.bin.resolve()
    data = folder / "db"
    subprocess.run(
        [
            args.bin / "mariadb-install-db.exe",
            f"--datadir={data}",
            f"--password={admin_password}",
        ],
        check=True,
    )
    db = subprocess.Popen(
        [
            args.bin / "mariadbd.exe",
            "--no-defaults",
            f"--datadir={data}",
            "--bind-address=127.0.0.1",
            f"--port={dbport}",
            "--console",
        ],
        stdout=(folder / "db.log").open("wb"),
        stderr=subprocess.STDOUT,
        creationflags=flags,
    )
try:
    if args.bin:
        for _ in range(30):
            try:
                sql("SELECT 1")
                break
            except subprocess.CalledProcessError:
                time.sleep(1)
        sql(
            f"CREATE DATABASE strikepractice; CREATE USER 'practice'@'127.0.0.1' IDENTIFIED BY '{password}'; GRANT ALL ON strikepractice.* TO 'practice'@'127.0.0.1'"
        )
    saved = server(folder, port)

    def verify_db():
        for table, n in {
            "stats": 2,
            "fights": 3,
            "fight_players": 6,
            "replays": 3,
        }.items():
            actual = int(
                sql(f"SELECT COUNT(*) FROM strikepractice.`{table}`").splitlines()[1]
            )
            print(table, actual)
            if actual != n:
                raise AssertionError(table)

    if args.replay_errors == "file":
        if (folder / "plugins/StrikePractice/matches/invalid.yml").exists():
            raise AssertionError("Invalid replay file still present")
        print(replay_error_marker())
    elif args.replay_errors == "database":
        sql("INSERT INTO strikepractice.replays (replay_id, name, replay_data) "
            "VALUES ('a3333333-1234-4567-8abc-000000000001', 'invalid', 'match: invalid')")
        wait_for_backup_minute()
        server(folder, port, True)
        if int(sql("SELECT COUNT(*) FROM strikepractice.replays").splitlines()[1]) != 0:
            raise AssertionError("Invalid replay row still present")
        print(replay_error_marker())
    elif args.editor:
        if saved is None:
            raise AssertionError("Editor did not save a layout")
        wait_for_backup_minute()
        server(folder, port, True, saved)
    elif args.extended:
        result = sql("SELECT username, elo_nodebuffelo FROM strikepractice.stats")
        ratings = dict(row.split() for row in result.splitlines()[1:])
        print("Saved Elo", ratings)
        if ratings != {"RedTest": "1008", "BlueTest": "992"}:
            raise AssertionError("ranked Elo after shutdown")
    elif args.parties:
        server(folder, port, True)
    elif not args.events:
        verify_db()
        server(folder, port, True)
        verify_db()
    print("PASS")
finally:
    if db.poll() is None:
        try:
            sql("SHUTDOWN")
            db.wait(timeout=15)
        finally:
            if db.poll() is None:
                db.terminate()
