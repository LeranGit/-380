"""Offline tests of the packaging logic. No Minecraft or Fabric runtime is simulated."""
import hashlib
from pathlib import Path
import json
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch
from zipfile import ZipFile

import build


class TestBuild(unittest.TestCase):
    def setUp(self):
        temp = TemporaryDirectory(prefix="test harmony ")
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.work = self.root / "fixture"
        self.work.mkdir()

    def write(self, path, content):
        target = self.root / path
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(content, encoding="utf-8")

    def test_cache(self):
        digest = hashlib.sha256(b"verified").hexdigest()
        with patch.object(build, "CACHE", self.work), patch.object(build, "get") as get:
            get.return_value = b"wrong"
            with self.assertRaises(ValueError):
                build.artifact("https://example.com/dummy", digest)
            get.return_value = b"verified"
            item = build.artifact("https://example.com/dummy", digest)
            item.write_bytes(b"corrupt")
            self.assertEqual(build.artifact("https://example.com/dummy", digest).read_bytes(), b"verified")
            get.reset_mock()
            build.artifact("https://example.com/dummy", digest)
            get.assert_not_called()

    def test_pa_archive(self):
        n = 403
        table = [{"zh":str(i), "en":"en"+str(i)} for i in range(n)]
        self.write("src/main/resources/assets/harmony380/pa.tsv",
                   "".join(x["zh"]+"\t"+x["en"]+"\n" for x in table))
        blob = b"OggS" + b"0"*4500
        keys = ["safety"]+[f"{p}_{i:03d}" for i in range(n) for p in ("next","near")]
        row = {"sha256": hashlib.sha256(blob).hexdigest(), "samples": 96000}
        self.write("art/pa-manifest.json", json.dumps(
            {"rate": 16000, "stations": table, "assets": dict.fromkeys(keys,row)}))
        def bank(corrupt=False):
            with ZipFile(self.root/"art/pa-next.zip","w") as nxt, ZipFile(self.root/"art/pa-near.zip","w") as near:
                for k in keys:
                    q = near if k.startswith("near_") else nxt
                    q.writestr(k+".ogg",blob + (b"!" if corrupt and k=="near_009" else b""))
        bank()
        resources = build.pa_resources(self.root, {})
        self.assertEqual(len(resources),808)
        self.assertEqual(json.loads(resources["assets/harmony380/sounds.json"])["pa.next_000"],
                         {"sounds":[{"name":"harmony380:announcement/next_000","stream":True}]})
        with self.assertRaisesRegex(ValueError, "catalogue"):
            build.pa_resources(self.root,{"pa.safety":{}})
        with ZipFile(self.root/"art/pa-next.zip","a") as q:
            q.writestr("../oops",blob)
        with self.assertRaisesRegex(ValueError, "contents"):
            build.pa_resources(self.root,{})
        bank(corrupt=True)
        with self.assertRaisesRegex(ValueError, "Unverified PA"):
            build.pa_resources(self.root,{})
        self.write("src/main/resources/assets/harmony380/pa.tsv","错\tWrong\n")
        with self.assertRaisesRegex(ValueError, "index mismatch"):
            build.pa_resources(self.root,{})

    @patch.object(build,"pa_resources",return_value={})
    def test_sources_and_package(self, _pa):
        # Only the five production roots may be visible. Bad stub/test files trip javac if included.
        for i, module in enumerate(build.MODULES):
            self.write(f"{module}/src/main/java/rail380/M{i}.java", f"package rail380; public class M{i} {{}}")
            self.write(f"{module}/stubs/net/Bad.java", "not valid Java")
            self.write(f"{module}/src/test/java/Bad.java", "not valid Java")
        self.write("art/models.json", "{}")
        self.write("art/synthetic-audio.json", json.dumps({"assets":{"tone":{"sha256":hashlib.sha256(b"new").hexdigest()}}}))
        audio = "src/main/resources/assets/harmony380/"
        self.write(audio+"sounds.json", '{"tone":{"sounds":["harmony380:tone"]}}')
        self.write(audio+"sounds/tone.ogg", "new")
        self.write("src/main/resources/fabric.mod.json", json.dumps(dict(
            id="harmony380", version="0.0-fixture",
            entrypoints={"main": ["rail380.M0"], "client": ["rail380.M1"]})))
        dep = self.work / "lib.jar"
        with ZipFile(dep, "w") as jar:
            jar.writestr("META-INF/jars/dummy.jar", b"embedded")
            jar.writestr("ignored", b"")
        modules = build.embedded(dep, self.work)
        self.assertEqual([p.read_bytes() for p in modules], [b"embedded"])
        classes = build.compile_mod(self.root, self.work, [dep])
        jar = build.package_mod(self.root, classes)
        first = jar.read_bytes()
        with ZipFile(jar) as output:
            self.assertEqual(set(output.namelist()), {
                "fabric.mod.json", "assets/harmony380/models.json",
                "assets/harmony380/sounds.json", "assets/harmony380/sounds/tone.ogg", *(f"rail380/M{i}.class" for i in range(5))})
        self.assertEqual(build.package_mod(self.root, classes).read_bytes(), first)
        self.write(audio+"sounds/tone.ogg","old")
        with self.assertRaisesRegex(ValueError, "Unverified audio"):
            build.package_mod(self.root, classes)
        self.write(audio+"sounds/tone.ogg","new")
        unlisted=self.root/(audio+"other/forgotten.ogg")
        self.write(audio+"other/forgotten.ogg","old")
        with self.assertRaisesRegex(ValueError,"Unexpected sound"):
            build.package_mod(self.root, classes)
        unlisted.unlink()
        self.write("fixture/classes/net/minecraft/stub.class", "stub")
        with self.assertRaises(ValueError):
            build.package_mod(self.root, classes)


if __name__ == "__main__":
    unittest.main()
