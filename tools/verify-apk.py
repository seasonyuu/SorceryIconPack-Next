"""Inspect the packaged app, including releases with shortened resource paths."""
import json
import os
from pathlib import Path
import re
import subprocess
import sys
from xml.etree import ElementTree
from zipfile import ZipFile

apk = Path(sys.argv[1])
aapt = Path(os.environ["ANDROID_HOME"]) / "build-tools/35.0.0/aapt2"


def dump(what):
    return subprocess.check_output([aapt, "dump", what, apk], text=True)


info = dump("badging")
assert "package: name='io.github.seasonyuu.sorceryiconpack'" in info
assert not re.search(r"android.permission.(INTERNET|QUERY_ALL_PACKAGES|WRITE_EXTERNAL_STORAGE)", info)
assert "xposedmodule" not in info.lower()
resources = set(re.findall(r"resource 0x[0-9a-f]+ drawable/(\w+)", dump("resources")))
images = {p.stem for p in Path("icons/png").glob("*.png")}
assert not images - resources, sorted(images - resources)
with ZipFile(apk) as z:
    assert "assets/xposed_init" not in z.namelist()
    icons = json.loads(z.read("assets/icons.json"))
    drawer = ElementTree.fromstring(z.read("assets/drawable.xml"))
    visible = {p.stem for p in Path("icons/mappings").glob("*.json") if not json.loads(p.read_text()).get("hidden")}
    assert visible == {i["id"] for i in icons} == {item.get("drawable") for item in drawer.iter("item")}
    mappings = ElementTree.fromstring(z.read("assets/appfilter.xml"))
    for entry in mappings:
        if entry.tag == "calendar":
            assert all(entry.get("prefix") + str(n) in resources for n in range(1, 32))
        else:
            assert entry.get("drawable") in resources
    print(f"{apk.name}: {len(images)} images, {len(visible)} listed, {len(mappings)} launcher entries")
