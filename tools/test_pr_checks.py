import unittest

from pr_checks import failures, plan


class PullRequestTest(unittest.TestCase):
    def test_routing(self):
        self.assertEqual(([], False), plan(["docs/RELEASE.md"]))
        self.assertEqual(([], True), plan(["icons/png/one.png", "icons/mappings/two.json"]))
        self.assertEqual(([35], False), plan(["app/src/main/java/MainActivity.kt"]))
        self.assertEqual(([21, 35], True), plan(["app/build.gradle", "app/src/main/res/a", "icons/png/a.png"]))
        self.assertEqual(([21, 35], False), plan(["app/src/main/AndroidManifest.xml"]))
        self.assertEqual(([21, 35], False), plan(["app/src/main/res/values-v31/styles.xml"]))
        self.assertEqual(([], True), plan(["tools/icon_review.html"]))
        self.assertEqual(([21, 35], False), plan([".github/workflows/android-matrix.yml"]))

    def test_gate_requires_the_planned_jobs(self):
        jobs = {"checks": {"outputs": {"apis": "[]", "catalog": "true"}, "result": "success"},
                "build": {"result": "success"}, "matrix": {"result": "skipped"},
                "catalog": {"result": "success"}}
        self.assertFalse(failures(jobs))
        jobs["checks"]["outputs"]["catalog"] = "false"
        jobs["catalog"]["result"] = "skipped"
        self.assertFalse(failures(jobs))
        jobs["checks"]["outputs"]["catalog"] = "true"
        self.assertTrue(failures(jobs))
        jobs["catalog"]["result"] = "success"
        jobs["checks"]["outputs"]["apis"] = "[35]"
        self.assertTrue(failures(jobs))
        jobs["matrix"]["result"] = "success"
        self.assertFalse(failures(jobs))
        for job in jobs.values():
            for result in ("skipped", "cancelled", "failure"):
                job["result"] = result
                self.assertTrue(failures(jobs))
            job["result"] = "success"
