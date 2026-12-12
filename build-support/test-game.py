"""Local protocol 47 integration test. Run from the project root."""

import argparse
import importlib.util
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
    red.cmd("arena create lab")
    for name, x, y, z in [
        ("center", 0, 64, 0),
        ("corner1", -10, 60, -10),
        ("corner2", 10, 75, 10),
        ("pos1", -4, 64, 0),
        ("pos2", 4, 64, 0),
    ]:
        console(f"tp RedTest {x} {y} {z}")
        red.cmd("arena " + name + " lab")
    red.cmd("arena clearkits lab")
    red.cmd("arena toggle lab true")
    red.cmd("arena info lab")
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
    for client in (red, blue):
        client.closing = True
        client.s.shutdown(socket.SHUT_RDWR)
        client.s.close()


def server(folder, port, restart=False):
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
            if restart:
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
                    red.cmd("playback " + replay + " killcam 5", 12)
                    if (0.5, 64.0, 0.5) not in red.positions[start:]:
                        raise AssertionError("replay after restart")
                    messages = "\n".join(red.lines[before:])
                    if not re.search(
                        r"Winner\(s\):\s*RedTest.*?Loser\(s\):\s*BlueTest",
                        messages,
                        re.DOTALL,
                    ):
                        raise AssertionError(messages)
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
    if not restart:
        if log.count("Successfully found the block at") != 2:
            raise AssertionError("block placement or rollback")
        if (
            "Successfully registered internal expansion: strikepractice" not in log
            or not re.search(r"INFO\]: 0$", log, re.MULTILINE)
        ):
            raise AssertionError("PlaceholderAPI")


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
    server(folder, port)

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
