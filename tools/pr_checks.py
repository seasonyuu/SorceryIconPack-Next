"""Plan PR jobs from the merged diff and enforce the same plan at the merge gate."""
import json
import os
import re
import subprocess
import sys

FULL = [21, 27, 33, 35, 36]


def plan(paths):
    catalog = False
    apis = []
    for path in paths:
        if path.startswith(("icons/", "packtools/")) or path in (
            "app/version.properties", ".github/workflows/validate-icons.yml",
            "tools/icon_review.py", "tools/icon_review.html", "tools/test_icon_review.py",
        ):
            catalog = True
        if (path.endswith((".gradle", ".gradle.kts", "/AndroidManifest.xml", ".pro"))
                or re.search(r"/res/[^/]+-v[0-9]+/", path)
                or path.startswith(("gradle/", "gradlew", "tools/probe/", ".github/workflows/android-"))
                or path in ("gradle.properties", "tools/test-android.py", "tools/test-picker.sh",
                            "tools/pr_checks.py", "app/version.properties")):
            apis = [21, 35]
        elif not apis and path.startswith("app/src/"):
            apis = [35]
    return apis, catalog


def failures(jobs):
    outputs = jobs["checks"]["outputs"]
    expected = {"checks": "success", "build": "success",
                "matrix": "skipped" if outputs.get("apis") == "[]" else "success",
                "catalog": "skipped" if outputs.get("catalog") == "false" else "success"}
    return [f"{name}: {jobs[name]['result']} (expected {status})"
            for name, status in expected.items() if jobs[name]["result"] != status]


if __name__ == "__main__":
    if sys.argv[1] == "gate":
        errors = failures(json.loads(os.environ["JOBS"]))
        if errors:
            sys.exit("\n".join(errors))
        print("All required checks passed")
    else:
        apis, catalog = [], False
        event = os.environ["GITHUB_EVENT_NAME"]
        if event == "pull_request":
            # PR checkout is the merge commit. Depth 2 includes its base parent.
            diff = ["git", "diff", "--no-renames", "--name-only", "-z"]
            refs = [os.environ["BASE_SHA"], "HEAD", "--"]
            paths = subprocess.check_output(diff + refs)
            apis, catalog = plan(os.fsdecode(paths).split("\0"))
            if apis == [35] and subprocess.check_output(
                diff + ["-GSDK_INT|VERSION_CODES|RequiresApi|TargetApi"] + refs + ["app/src/main"]
            ):
                apis = [21, 35]
        elif event == "workflow_dispatch":
            apis = FULL
        print(f"apis={json.dumps(apis)}")
        print(f"catalog={json.dumps(catalog)}")
