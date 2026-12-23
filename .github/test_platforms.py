"""Offline tests for the platform workflow. Never contact an upload endpoint."""
import hashlib
import json
import os
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch

import platforms as p


class Distribution(unittest.TestCase):
    def setUp(self):
        tmp = TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.addCleanup(os.chdir, Path.cwd())
        os.chdir(tmp.name)
        self.enterContext(patch.dict(os.environ, VERSION="1.1.1", TARGET="1.18.2-forge",
                                     MODE="check", PLATFORM="both", GITHUB_EVENT_NAME="workflow_dispatch",
                                     MODRINTH_TOKEN="test", CURSEFORGE_TOKEN="test"))
        self.enterContext(patch.object(p, "summary"))
        self.api = self.enterContext(patch.object(p, "api"))
        self.jar = Path("test.jar")
        self.jar.write_bytes(b"test")
        self.digest = hashlib.sha256(b"test").hexdigest()
        self.target = os.environ["TARGET"]
        self.data = p.metadata("1.1.1", self.target, "1.101.3")
        p.MANIFESTS.mkdir()
        (p.MANIFESTS / (self.target + ".json")).write_text(json.dumps(dict(
            tag="v1.1.1-mc1.18.2-forge-cct1.101.3", cc="1.101.3", jar=str(self.jar),
            sha256=self.digest, platforms=self.data)), encoding="utf-8")
        self.responses = [
            dict(id=p.MR, slug="cc-names-diffusion"), [],
            [dict(id="match", version_number="1.18.2-1.101.3", game_versions=["1.18.2"], loaders=["forge"])],
            [dict(id=1, name="1.18.2"), dict(id=2, name="Forge"), dict(id=3, name="1.18.2")],
        ]

    def test_initial_batch(self):
        os.environ.update(TARGET="remaining-six", PLATFORM="modrinth", MODE="publish")
        self.assertEqual(p.selection()[1], [t for t in p.ccnd.TARGETS if t != "1.18.2-forge"])
        os.environ["PLATFORM"] = "both"
        with self.assertRaises(ValueError):
            p.selection()
        mr = self.data["modrinth"]
        self.assertEqual(mr["version_number"], "1.1.1+1.18.2-1.101.3")
        self.assertEqual(mr["name"], "CC Names: Diffusion 1.1.1+1.18.2-1.101.3 [Forge]")
        self.assertTrue(mr["changelog"].startswith("Initial release on Modrinth."))
        update = p.metadata("1.1.2", "1.21.1-fabric", "1.122.0")["modrinth"]
        self.assertEqual(update["name"], "CC Names: Diffusion 1.1.2+1.21.1-fabric-1.122.0 [Fabric]")
        self.assertTrue(update["changelog"].startswith("Updated to version 1.1.2."))

    def test_all_targets(self):
        for target in p.ccnd.TARGETS:
            mc, loader = target.split("-")
            data = p.metadata("1.1.1", target, "1.2.3")
            mr, cf = data["modrinth"], data["curseforge"]
            self.assertEqual(cf["displayName"], mr["name"])
            self.assertEqual(cf["changelog"], mr["changelog"].replace("Modrinth", "CurseForge"))
            self.assertTrue(cf["changelog"].endswith("/Description/CHANGELOG_en.md)."))
            updated = p.metadata("1.1.2", target, "1.2.3")
            self.assertEqual(updated["curseforge"]["changelog"], updated["modrinth"]["changelog"])
            self.assertEqual(mr["game_versions"], [mc])
            self.assertEqual(mr["loaders"], [loader])
            self.assertEqual(cf["gameVersionNames"], [mc, p.ccnd.LOADERS[loader]])
            self.assertEqual(mr["environment"], "client_only_server_optional")
            self.assertEqual(len(mr["dependencies"]), 2 if loader == "fabric" else 1)
            self.assertEqual(len(cf["relations"]["projects"]), len(mr["dependencies"]))

    def test_multipart(self):
        for field in ("data", "metadata"):
            boundary, body = p.multipart(field, self.data, self.jar)
            self.assertEqual(body.count(boundary.encode()), 3)
            self.assertIn(f'name="{field}"'.encode(), body)
            self.assertIn(b'name="file"; filename="test.jar"', body)
            self.assertIn("Initial release on CurseForge.".encode(), body)

    def test_preview_and_push_cannot_upload(self):
        for mode, event in [("preview", "workflow_dispatch"), ("publish", "push")]:
            os.environ.update(MODE=mode, GITHUB_EVENT_NAME=event)
            with self.assertRaises(ValueError):
                p.distribute()
        self.api.assert_not_called()

    def test_check_only_reads(self):
        self.api.side_effect = self.responses
        p.distribute()
        self.assertEqual(self.api.call_count, 4)
        self.assertTrue(all(len(c.args) == 2 for c in self.api.call_args_list))

    def test_check_both_before_upload(self):
        os.environ["MODE"] = "publish"
        self.api.side_effect = self.responses[:-1] + [[]]
        with self.assertRaises(ValueError):
            p.distribute()
        self.assertTrue(all(len(c.args) == 2 for c in self.api.call_args_list))

    def test_publish(self):
        os.environ["MODE"] = "publish"
        self.api.side_effect = self.responses + [dict(id="version"), dict(id=123)]
        p.distribute()
        mr, cf = [c.args for c in self.api.call_args_list[4:]]
        self.assertEqual(mr[1], "/v2/version")
        self.assertEqual(mr[2]["dependencies"][0]["version_id"], "match")
        self.assertEqual(cf[1], "/api/projects/1897085/upload-file")
        self.assertEqual(cf[2]["gameVersionNames"], ["1.18.2", "Forge"])
        self.assertNotIn("gameVersions", cf[2])
        self.assertEqual(mr[3], cf[3])

    def test_existing_modrinth_version(self):
        os.environ.update(MODE="publish", PLATFORM="modrinth", CURSEFORGE_TOKEN="")
        file = dict(hashes=dict(sha512=hashlib.sha512(b"test").hexdigest()))
        existing = dict(version_number=self.data["modrinth"]["version_number"], files=[file])
        self.api.side_effect = [self.responses[0], [existing]] * 2
        p.distribute()
        self.assertEqual(self.api.call_count, 2)
        existing["files"] = []
        with self.assertRaisesRegex(ValueError, "different Modrinth file"):
            p.distribute()

    def test_bad_github_digest(self):
        tag = "v1.1.1-mc1.18.2-forge-cct1.101.3"
        release = dict(tag_name=tag, draft=False, prerelease=False,
                       assets=[dict(name=self.jar.name, digest="sha256:bad")])
        def download(*args, **kwargs):
            (Path("downloads") / tag / self.jar).write_bytes(b"test")
        with patch.object(p.subprocess, "check_output", return_value=json.dumps(release)), \
                patch.object(p.subprocess, "run", side_effect=download):
            with self.assertRaisesRegex(ValueError, "SHA-256"):
                p.download(tag)


if __name__ == "__main__":
    unittest.main()
