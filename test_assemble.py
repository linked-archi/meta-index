import json
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest import TestCase

from assemble import SITE, collect, digest, main, write_tree
from unittest.mock import patch


def ontology(slug, declarations=""):
    namespace = f"{SITE}/{slug}#"
    return (
        f'<{namespace}> <http://purl.org/vocab/vann/preferredNamespaceUri> '
        f'"{namespace}" .\n{declarations}'
    )


class AssemblyTest(TestCase):
    def setUp(self):
        temporary = TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)

    def module(self, name, assets, *, requires=(), files=None):
        directory = self.root / name
        directory.mkdir()
        manifest = {"id": name, "requires": list(requires), "assets": [], "staticAssets": []}
        for slug, declarations in assets.items():
            (directory / f"{slug}.ttl").write_text(ontology(slug, declarations))
            manifest["assets"].append({"file": f"{slug}.ttl", "namespace": f"{SITE}/{slug}#"})
        if files is not None:
            manifest["files"] = files
        (directory / "module.json").write_text(json.dumps(manifest))
        return directory, name

    def test_rdf12_and_offline_aliases(self):
        core = self.module("core", {"core": ""})
        model = self.module("model", {"model": f"""
            <{SITE}/model#> <http://www.w3.org/2002/07/owl#versionIRI> <{SITE}/model/1#> .
            <{SITE}/model#> <http://www.w3.org/2002/07/owl#imports> <{SITE}/core.ttl> .
            <{SITE}/model#> <http://www.w3.org/2002/07/owl#imports> <{SITE}/model/1#> .
            [] <http://www.w3.org/1999/02/22-rdf-syntax-ns#reifies>
               <<( <{SITE}/a> <{SITE}/b> <{SITE}/c> )>> .
        """}, requires=["core"])

        lock, files = collect([core, model])
        self.assertEqual(lock["importAliases"], {
            SITE + "/core.ttl": SITE + "/core#",
            SITE + "/model/1#": SITE + "/model#",
        })
        self.assertEqual(set(lock["routes"]), {"/core", "/model"})
        self.assertEqual((lock, files), collect([model, core]))

    def test_version_cannot_claim_another_canonical_namespace(self):
        core = self.module("core", {"core": ""})
        model = self.module("model", {"model": (
            f"<{SITE}/model#> <http://www.w3.org/2002/07/owl#versionIRI> <{SITE}/core#> ."
        )})
        with self.assertRaisesRegex(ValueError, "aliases overlap canonical namespaces"):
            collect([core, model])

    def test_supplementary_file_is_hashed_and_checked(self):
        module = self.module("example", {"example": ""}, files=["template.hbs"])
        template = module[0] / "template.hbs"
        template.write_bytes(b"first template")
        lock, files = collect([module])
        key = Path("tree/example/template.hbs")
        self.assertEqual(lock["files"][key.as_posix()], digest(b"first template"))
        self.assertEqual(set(lock["routes"]), {"/example"})

        output = self.root / "first"
        write_tree(output, lock, files)
        self.assertEqual((output / key).read_bytes(), b"first template")
        lockfile = self.root / "lock.json"
        lockfile.write_text(json.dumps(lock))
        template.write_bytes(b"changed template")

        output = self.root / "second"
        argv = ["assemble.py", "--module", str(module[0]), module[1], "assemble", str(lockfile), str(output)]
        with patch("sys.argv", argv), patch("sys.stderr"), self.assertRaises(SystemExit) as result:
            main()
        self.assertEqual(result.exception.code, 1)
        self.assertFalse(output.exists())

    def test_supplementary_file_must_stay_inside_module(self):
        module = self.module("example", {"example": ""}, files=["../other.txt"])
        with self.assertRaisesRegex(ValueError, "Invalid relative path"):
            collect([module])

    def test_fields_the_build_does_not_read_change_only_the_manifest_checksum(self):
        module = self.module("example", {"example": ""})
        lock, files = collect([module])

        manifest_file = module[0] / "module.json"
        manifest = json.loads(manifest_file.read_text())
        manifest["version"] = "1.0.0"
        manifest["review"] = {"questions": [f"{SITE}/example#question"], "selects": ["0" * 64]}
        manifest_file.write_text(json.dumps(manifest))
        stated_lock, stated_files = collect([module])

        checksum = lock["modules"]["example"].pop("manifestSha256")
        stated_checksum = stated_lock["modules"]["example"].pop("manifestSha256")
        self.assertNotEqual(stated_checksum, checksum)
        self.assertEqual((stated_lock, stated_files), (lock, files))

    def keep(self, module, version, content, **entry):
        """Keep a previous version of the module's first asset."""
        directory, _name = module
        file = directory / "versions" / version / "model.ttl"
        file.parent.mkdir(parents=True)
        file.write_text(content)
        manifest = json.loads((directory / "module.json").read_text())
        manifest["assets"][0]["previousVersions"] = [
            {"version": version, "file": f"versions/{version}/model.ttl", **entry},
        ]
        (directory / "module.json").write_text(json.dumps(manifest))

    def test_previous_version_is_staged_beside_the_sources(self):
        model = self.module("model", {"model": PRIOR.format(site=SITE, version="0.1.0")})
        self.keep(model, "0.1.0", ontology("model", INFO.format(site=SITE, version="0.1.0")))

        lock, files = collect([model])
        target = "tree/.versions/model/0.1.0/model.ttl"
        self.assertEqual(lock["routes"]["/model/0.1.0"], target)
        self.assertEqual(lock["previousVersions"], {SITE + "/model/0.1.0": {
            "file": target, "namespace": SITE + "/model#", "version": "0.1.0",
        }})
        listing = json.loads(files[Path("tree/.versions/versions.json")])
        self.assertEqual(listing[SITE + "/model/0.1.0"]["file"], ".versions/model/0.1.0/model.ttl")
        self.assertIn(target, lock["files"])

    def test_previous_version_under_its_own_namespace(self):
        model = self.module("model", {"model": PRIOR.format(site=SITE, version="0.1.0")})
        former = f"{SITE}/old-model#"
        self.keep(model, "0.1.0", (
            f'<{former}> <http://purl.org/vocab/vann/preferredNamespaceUri> "{former}" ;\n'
            f'  <http://www.w3.org/2002/07/owl#versionInfo> "0.1.0"@en .\n'
        ), namespace=former)
        lock, _files = collect([model])
        self.assertEqual(set(lock["previousVersions"]), {SITE + "/model/0.1.0"})

    def test_previous_version_must_be_kept(self):
        model = self.module("model", {"model": PRIOR.format(site=SITE, version="0.1.0")})
        with self.assertRaisesRegex(ValueError, "no module keeps"):
            collect([model])

    def test_previous_version_must_state_its_version(self):
        model = self.module("model", {"model": PRIOR.format(site=SITE, version="0.1.0")})
        self.keep(model, "0.1.0", ontology("model", INFO.format(site=SITE, version="0.0.9")))
        with self.assertRaisesRegex(ValueError, "does not state owl:versionInfo '0.1.0'"):
            collect([model])

    def test_previous_version_cannot_be_the_current_one(self):
        model = self.module("model", {"model": (
            f"<{SITE}/model#> <http://www.w3.org/2002/07/owl#versionIRI> <{SITE}/model/0.2.0#> ."
        )})
        self.keep(model, "0.2.0", ontology("model", INFO.format(site=SITE, version="0.2.0")))
        with self.assertRaisesRegex(ValueError, "Previous versions that are current"):
            collect([model])


PRIOR = "<{site}/model#> <http://www.w3.org/2002/07/owl#priorVersion> <{site}/model/{version}#> .\n"
INFO = '<{site}/model#> <http://www.w3.org/2002/07/owl#versionInfo> "{version}"@en .\n'
