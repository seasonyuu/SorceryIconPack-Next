from io import BytesIO
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest import TestCase
from unittest.mock import patch

from PIL import Image

from icon_review import changes, report


class ReviewTest(TestCase):
    def test_classifies_artwork_and_tracks_component_moves(self):
        before = {"one": {"png": "1", "json": "a"}, "two": {"png": "2"},
                  "three": {"png": "3", "json": "b"}, "same": {"png": "4"}}
        after = {"two": {"png": "5"}, "three": {"png": "3", "json": "c"},
                 "four": {"png": "6", "json": "d"}, "same": {"png": "4"}}
        data = {"a": '{"components":["a/Main","b/Main"]}', "b": '{"components":[]}',
                "c": '{"components":["c/Main"]}', "d": '{"components":["b/Main"]}'}
        with patch("icon_review.blob", side_effect=data.__getitem__):
            icons, entries = changes(before, after)
        self.assertEqual(icons, {"added": ["four"], "removed": ["one"],
                                 "updated": ["two"], "metadata": ["three"]})
        self.assertEqual(entries, [("a/Main", "one", None), ("b/Main", "one", "four"),
                                   ("c/Main", None, "three")])

    def test_review_embeds_images_and_escapes_text(self):
        image = BytesIO()
        Image.new("RGBA", (256, 256), "red").save(image, "PNG")
        with TemporaryDirectory() as folder, patch("icon_review.tree", side_effect=[
            {"old": {"png": "1", "json": "a"}}, {}
        ]), patch("icon_review.blob", side_effect=[b'{"components":["<script>"]}', image.getvalue()]):
            out = Path(folder)
            report("base", "head", out)
            html = (out / "index.html").read_text()
            self.assertIn("data:image/png;base64,", html)
            self.assertIn("&lt;script&gt;", html)
            self.assertNotIn("<script>", html)
            self.assertIn('class="warning"', html)
            for theme in ("light", "dark"):
                with Image.open(out / f"{theme}-01.png") as sheet:
                    self.assertEqual(sheet.getpixel((150, 60)), (255, 0, 0))
