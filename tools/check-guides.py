"""Check relative documentation links, modules and Gradle commands from the root."""
from pathlib import Path
import re
import subprocess

root = Path.cwd()
modules = set(re.findall(r"':([^']+)'", Path("settings.gradle").read_text()))
assert modules == {"app", "packtools"}, "Update the module list and associated agent guides"
guides = [Path("AGENTS.md")] + [Path(name, "AGENTS.md") for name in sorted(modules | {"icons"})]
docs = guides + [Path("README.md"), Path("CONTRIBUTING.md")] + list(Path("docs").glob("*.md"))
tasks = set()
for doc in docs:
    text = doc.read_text(encoding="utf-8")
    for link in re.findall(r"\]\(([^)]+)\)", text):
        if "://" not in link:
            target = (doc.parent / link.split("#")[0]).resolve()
            assert root in target.parents and target.exists(), f"{doc}: missing {link}"
    for line in re.findall(r"\./gradlew ([^\n`]+)", text):
        tasks.update(word for word in line.split() if not word.startswith("-"))

listing = subprocess.check_output(["./gradlew", "-q", "tasks", "--all"], text=True)
available = {line.split()[0] for line in listing.splitlines() if line.strip()}
available.update(key.split(":")[-1] for key in available.copy())
missing = {key for key in tasks if key.lstrip(":") not in available}
assert not missing, f"Unknown Gradle tasks: {missing}"
print(f"Verified {len(guides)} agent guides, {len(docs)} documents and {len(tasks)} Gradle commands")
