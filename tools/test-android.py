"""Smoke-test a release on a fresh, disposable English or Chinese emulator."""
import argparse
from pathlib import Path
import re
import subprocess
import time
from xml.etree import ElementTree

PACKAGE = "io.github.seasonyuu.sorceryiconpack"
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("serial")
parser.add_argument("api", type=int)
parser.add_argument("apk", type=Path)
args = parser.parse_args()
if not re.fullmatch(r"emulator-[0-9]+", args.serial):
    parser.error("Specify a disposable emulator by serial")


def adb(*command, timeout=40):
    return subprocess.check_output(["adb", "-s", args.serial, *command],
                                   text=True, timeout=timeout).strip()


def find(label, predicate):
    print(f"API {args.api}: {label}", flush=True)
    path = "/data/local/tmp/sorcery-smoke.xml"
    for _ in range(6):
        time.sleep(0.5)
        adb("shell", "rm", "-f", path)
        adb("shell", "uiautomator", "dump", path)
        try:
            tree = ElementTree.fromstring(adb("exec-out", "cat", path))
        except ElementTree.ParseError:
            continue
        for node in tree.iter("node"):
            if node.get("package") == PACKAGE and predicate(node):
                return node
    raise SystemExit(f"UI check failed: {label}")


def has_id(node, name):
    return node.get("resource-id") == f"{PACKAGE}:id/{name}"


def tap(node):
    x, y, right, bottom = map(int, re.findall(r"-?\d+", node.get("bounds")))
    adb("shell", "input", "tap", str((x + right) // 2), str((y + bottom) // 2))


def select(*names):
    tap(find(names[0], lambda n: n.get("clickable") == "true" and n.get("content-desc") in names))


def button(name):
    tap(find(name, lambda n: has_id(n, name)))


if (adb("shell", "getprop", "ro.build.version.sdk") != str(args.api)
        or not adb("emu", "avd", "name").endswith("OK")):
    parser.error("Unexpected device or Android API")
if "Success" not in adb("install", "-r", str(args.apk), timeout=120):
    raise SystemExit("APK installation failed")
adb("shell", "input", "keyevent", "82")
adb("shell", "am", "start", "-S", "-W", "-n", PACKAGE + "/com.sorcerer.sorcery.iconpack.MainActivity")
select("Installed", "已安装")
grid = find("installed grid", lambda n: has_id(n, "grid") and len(n) > 0)
tap(next(n for n in grid.iter("node") if n.get("clickable") == "true" and n.get("content-desc")))
find("original icon", lambda n: has_id(n, "appCaption") and n.get("text") in ("Original", "应用原图"))
button("close")
select("All", "全部")
select("A10086")
find("preview", lambda n: has_id(n, "details") and n.get("text").startswith("a10086"))
button("close")
button("title")
find("search", lambda n: has_id(n, "query") and n.get("focused") == "true")
adb("shell", "input", "text", "a10086")
results = find("search results", lambda n: has_id(n, "results") and len(n) > 0)
tap(next(n for n in results.iter("node") if n.get("content-desc") == "A10086"))
find("search preview", lambda n: has_id(n, "details") and n.get("text").startswith("a10086"))
button("close")
adb("shell", "am", "force-stop", PACKAGE)
subprocess.run(["tools/test-picker.sh", args.serial], check=True, timeout=150)
