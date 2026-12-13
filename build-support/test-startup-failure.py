"""在隔離的本機伺服器驗證設定錯誤與資料庫拒絕連線。"""
import argparse
import importlib.util
from pathlib import Path
import secrets
import socket
import sys
import zipfile

sys.dont_write_bytecode = True
spec = importlib.util.spec_from_file_location("smoke", Path(__file__).with_name("verify-spigot.py"))
smoke = importlib.util.module_from_spec(spec)
spec.loader.exec_module(smoke)


def test_failure(args, scenario):
    folder = smoke.prepare(args)
    cfg = folder / "plugins/StrikePractice/config.yml"
    cfg.parent.mkdir()
    with socket.socket() as sock:
        # Keep this loopback port bound without listening until the server exits.
        sock.bind(("127.0.0.1", 0))
        if scenario == "database":
            with zipfile.ZipFile(args.plugin) as jar:
                config = jar.read("config.yml").decode("utf8")
            config = config.replace("mysql: false", "mysql: true", 1)
            config = config.replace("host: localhost", "host: 127.0.0.1")
            config = config.replace("port: 3306", f"port: {sock.getsockname()[1]}")
            config = config.replace("strikepracticeisbest", secrets.token_hex(16))
            reason = "Configured database is unavailable"
            cause = "ConnectException"
        else:
            config = "database: [\n"
            reason = "Failed to load config.yml"
            cause = "ParserException"
        cfg.write_text(config, encoding="utf8")
        smoke.run(args.java, folder, 1, failure=(reason, cause))
    print(scenario, "PASS")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--accept-eula", action="store_true", required=True)
    parser.add_argument("--plugin", type=Path, required=True)
    parser.add_argument("--core", type=Path, required=True)
    parser.add_argument("--java", required=True)
    options = parser.parse_args()
    for case in ("database", "config"):
        test_failure(options, case)
