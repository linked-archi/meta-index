from importlib.machinery import SourceFileLoader
from importlib.util import module_from_spec, spec_from_loader
import json
from pathlib import Path
import tarfile
from tempfile import TemporaryDirectory
import unittest
import zipfile


loader = SourceFileLoader("prepare_site_release", str(Path(__file__).with_name("prepare-site-release.py")))
packager = module_from_spec(spec_from_loader(loader.name, loader))
loader.exec_module(packager)

MODULES = {"meta-basic": "b" * 40, "meta-core": "a" * 40}
RELEASE = {"tag": "meta-v1.2.3", "commit": "c" * 40, "run_id": 123, "attempt": 2}


class PackageTest(unittest.TestCase):
    def setUp(self):
        temporary = TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.source = Path(temporary.name) / "site.zip"
        self.target = Path(temporary.name) / "site.tar.gz"

    def write_artifact(self, *extra):
        with zipfile.ZipFile(self.source, "w") as artifact:
            for name in sorted(packager.REQUIRED_SITE_FILES):
                artifact.writestr(name, name)
            artifact.writestr("module-commits.json", json.dumps({"owner": "linked-archi", "modules": MODULES}))
            artifact.writestr("site.lock.json", json.dumps({"modules": {name: {} for name in MODULES}}))
            for name in extra:
                artifact.writestr(name, "{}")

    def package(self):
        packager.package_site(self.source, self.target, set(MODULES), RELEASE)
        with tarfile.open(self.target) as archive:
            return {item.name: archive.extractfile(item).read() if item.isfile() else None for item in archive}

    def test_adds_the_release_record(self):
        self.write_artifact()
        members = self.package()
        record = json.loads(members.pop(packager.RELEASE_RECORD))
        self.assertEqual(record["release"], "meta-v1.2.3")
        self.assertEqual(record["url"], "https://github.com/linked-archi/meta-index/releases/tag/meta-v1.2.3")
        self.assertEqual(record["commit"], "c" * 40)
        self.assertEqual(record["build"], {
            "run": 123, "attempt": 2,
            "url": "https://github.com/linked-archi/meta-index/actions/runs/123/attempts/2"})
        self.assertEqual({name: item["commit"] for name, item in record["modules"].items()}, MODULES)
        self.assertEqual(record["modules"]["meta-core"]["url"],
                         "https://github.com/linked-archi/meta-core/commit/" + "a" * 40)

    def test_keeps_the_built_files(self):
        self.write_artifact()
        members = self.package()
        self.assertIsNone(members.pop("public"))
        members.pop(packager.RELEASE_RECORD)
        self.assertEqual(set(members), packager.REQUIRED_SITE_FILES | packager.RELEASE_METADATA)
        for name in packager.REQUIRED_SITE_FILES:
            self.assertEqual(members[name], name.encode())

    def test_writes_the_same_record_twice(self):
        self.write_artifact()
        first = self.package()[packager.RELEASE_RECORD]
        self.target.unlink()
        self.assertEqual(self.package()[packager.RELEASE_RECORD], first)

    def test_refuses_a_release_record_from_the_build(self):
        for name in (packager.RELEASE_RECORD, packager.RELEASE_RECORD + "/index.html"):
            with self.subTest(name=name):
                self.write_artifact(name)
                with self.assertRaisesRegex(ValueError, "must not write"):
                    packager.package_site(self.source, self.target, set(MODULES), RELEASE)
                self.assertFalse(self.target.exists())


if __name__ == "__main__":
    unittest.main()
