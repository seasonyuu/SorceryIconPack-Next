"""Inspect the packaged app, including releases with shortened resource paths."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
from xml.etree import ElementTree
from zipfile import ZipFile

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("apk", type=Path)
parser.add_argument("--release", action="store_true", help="check release version and manifest")
parser.add_argument("--signed", action="store_true", help="also require release name, .sha256 and CERT_SHA256")
args = parser.parse_args()
apk = args.apk
tools = Path(os.environ["ANDROID_HOME"]) / "build-tools/35.0.0"
aapt = tools / "aapt2"


def require(condition, message):
    if not condition:
        raise SystemExit(f"{apk.name}: {message}")


def verify_signature():
    expected = os.environ.get("CERT_SHA256", "").lower()
    require(re.fullmatch("[0-9a-f]{64}", expected), "set CERT_SHA256 to the trusted certificate fingerprint")
    checksum = Path(str(apk) + ".sha256").read_text().splitlines()
    digest = hashlib.sha256(apk.read_bytes()).hexdigest()
    require(checksum == [f"{digest}  {apk.name}"], "incorrect SHA-256 or attachment name")
    report = subprocess.check_output([tools / "apksigner", "verify", "--verbose", "--print-certs", apk],
                                     text=True).splitlines()
    require("Number of signers: 1" in report, "expected exactly one signer")
    require(f"Signer #1 certificate SHA-256 digest: {expected}" in report, "unexpected signer")
    for scheme in ("v1", "v2"):
        require(any(line.startswith(f"Verified using {scheme} scheme ") and line.endswith(": true")
                    for line in report), f"missing {scheme} signature")
    print(f"{apk.name}: verified SHA-256, certificate and v1/v2 signatures")


def dump(what):
    return subprocess.check_output([aapt, "dump", what, apk], text=True)


info = dump("badging")
require("package: name='io.github.seasonyuu.sorceryiconpack'" in info, "wrong package")
if args.release or args.signed:
    version = dict(line.split("=", 1) for line in Path("app/version.properties").read_text().splitlines()
                   if "=" in line and not line.startswith("#"))
    name, code = version["VERSION_NAME"], version["VERSION_CODE"]
    require(f"versionCode='{code}' versionName='{name}'" in info.splitlines()[0], "wrong version")
    require("minSdkVersion:'21'" in info and "targetSdkVersion:'35'" in info, "unexpected SDK range")
    require("application-debuggable" not in info, "debuggable release")
    if args.signed:
        require(apk.name == f"Sorcery-Icons-Next-v{name}.apk", "wrong release filename")
        verify_signature()
require(not re.search(r"android[.]permission[.](INTERNET|QUERY_ALL_PACKAGES|WRITE_EXTERNAL_STORAGE)", info),
        "unexpected permission")
require("xposedmodule" not in info.lower(), "unexpected Xposed module")
resources = set(re.findall(r"resource 0x[0-9a-f]+ drawable/(\w+)", dump("resources")))
images = {p.stem for p in Path("icons/png").glob("*.png")}
require(images <= resources, f"missing images: {sorted(images - resources)}")
with ZipFile(apk) as z:
    require("assets/xposed_init" not in z.namelist(), "unexpected Xposed assets")
    icons = json.loads(z.read("assets/icons.json"))
    drawer = ElementTree.fromstring(z.read("assets/drawable.xml"))
    visible = {p.stem for p in Path("icons/mappings").glob("*.json") if not json.loads(p.read_text()).get("hidden")}
    require(visible == {i["id"] for i in icons} == {item.get("drawable") for item in drawer.iter("item")},
            "visible icon lists differ")
    mappings = ElementTree.fromstring(z.read("assets/appfilter.xml"))
    for entry in mappings:
        if entry.tag == "calendar":
            require(all(entry.get("prefix") + str(n) in resources for n in range(1, 32)),
                    f"incomplete calendar: {entry.attrib}")
        else:
            require(entry.get("drawable") in resources, f"missing mapped resource: {entry.attrib}")
    print(f"{apk.name}: {len(images)} images, {len(visible)} listed, {len(mappings)} launcher entries")
