from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from importlib.machinery import SourceFileLoader
from importlib.util import module_from_spec, spec_from_loader
import io
from pathlib import Path
import shutil
import tarfile
from tempfile import TemporaryDirectory
from threading import Thread
import unittest
from unittest.mock import patch


loader = SourceFileLoader("meta_pull", str(Path(__file__).with_name("meta-pull")))
meta_pull = module_from_spec(spec_from_loader(loader.name, loader))
loader.exec_module(meta_pull)


def member(archive, name, data=b"", kind=tarfile.REGTYPE):
    item = tarfile.TarInfo(name)
    item.type = kind
    item.size = len(data)
    item.linkname = "../outside" if kind == tarfile.SYMTYPE else ""
    archive.addfile(item, io.BytesIO(data))


class PullTest(unittest.TestCase):
    tag = "meta-v1.2.3"

    def setUp(self):
        temporary = TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name).resolve()
        self.pull = meta_pull.Installer(self.root / "state", "http://example.org", "linked-archi/meta-index", None)
        self.archive = self.root / f"meta-site-{self.tag}.tar.gz"
        self.sums = self.root / "SHA256SUMS.txt"
        self.bundle = self.root / f"meta-site-{self.tag}.attestation.jsonl"
        self.bundle.write_bytes(b"mock attestation")
        self.write_archive()
        self.sums.write_text(f"{meta_pull.checksum(self.archive)}  {self.archive.name}\n")
        bootstrap = self.pull.releases / "bootstrap/public"
        bootstrap.mkdir(parents=True)
        self.pull.link.symlink_to("releases/bootstrap")

    def write_archive(self, extra=None):
        with tarfile.open(self.archive, "w:gz") as archive:
            member(archive, ".", kind=tarfile.DIRTYPE)
            for name in meta_pull.REQUIRED:
                member(archive, f"./{name}", name.encode())
            if extra:
                member(archive, *extra)

    def install(self, *, dry_run=False):
        def copy_asset(repository, tag, assets, destination, token):
            shutil.copyfile(self.root / destination.name, destination)

        with (patch.object(meta_pull, "get_release", return_value=(self.tag, [])),
              patch.object(meta_pull, "fetch_asset", side_effect=copy_asset),
              patch.object(meta_pull.subprocess, "run") as verify):
            self.pull.install(self.tag, self.pull.status(), dry_run=dry_run)
        return verify

    def test_dry_run_checks_provenance_without_promoting(self):
        verify = self.install(dry_run=True)
        args = verify.call_args.args[0]
        self.assertIn("linked-archi/meta-index/.github/workflows/publish-site.yml", args)
        self.assertIn("refs/tags/meta-v1.2.3", args)
        self.assertIn("--deny-self-hosted-runners", args)
        self.assertEqual(self.pull.current(), "bootstrap")
        self.assertFalse((self.pull.releases / self.tag).exists())

    def test_bad_checksum_stops_before_verification_or_extraction(self):
        self.sums.write_text(f"{'0' * 64}  {self.archive.name}\n")
        with patch.object(meta_pull.subprocess, "run") as verify:
            with self.assertRaisesRegex(ValueError, "SHA-256 mismatch"):
                meta_pull.verify_archive(self.pull.repository, self.tag, self.archive, self.bundle, self.sums)
            verify.assert_not_called()

    def test_unsafe_archive_members_are_refused(self):
        for extra in (("../outside", b"bad"), ("/outside", b"bad"),
                      ("public/new-link", b"", tarfile.SYMTYPE),
                      ("public/index.html", b"duplicate")):
            with self.subTest(extra=extra), TemporaryDirectory(dir=self.root) as target:
                self.write_archive(extra)
                with self.assertRaisesRegex(ValueError, "Unsafe|links"):
                    meta_pull.unpack(self.archive, Path(target))
        self.assertFalse((self.root / "outside").exists())

    def test_install_then_rollback_preserves_bootstrap(self):
        with patch.object(meta_pull, "health_check"):
            self.install()
            self.assertEqual(self.pull.current(), self.tag)
            self.assertEqual(self.pull.status()["previous"], "bootstrap")
            self.pull.promote("bootstrap", self.pull.status(), rollback=True)
        self.assertEqual(self.pull.current(), "bootstrap")
        self.assertEqual(self.pull.status()["held"], self.tag)

    def test_bad_health_restores_and_holds(self):
        with patch.object(meta_pull, "health_check", side_effect=ValueError("different RDF")):
            with self.assertRaisesRegex(ValueError, "different RDF"):
                self.install()
        self.assertEqual(self.pull.current(), "bootstrap")
        self.assertEqual(self.pull.status()["held"], self.tag)
        self.assertIsNone(self.pull.status()["pending"])

    def test_interrupted_switch_recovers_from_journal(self):
        (self.pull.releases / self.tag / "public").mkdir(parents=True)
        status = self.pull.status()
        status["pending"] = {"before": "bootstrap", "candidate": self.tag}
        self.pull.save(status)
        self.pull.swap(self.tag)
        self.pull.recover(self.pull.status())
        self.assertEqual(self.pull.current(), "bootstrap")
        self.assertEqual(self.pull.status()["held"], self.tag)

    def test_existing_release_must_match_archive_before_reinstall(self):
        with patch.object(meta_pull, "health_check"):
            self.install()
            self.pull.promote("bootstrap", self.pull.status(), rollback=True)
            (self.pull.releases / self.tag / "public/index.html").write_bytes(b"changed")
            with self.assertRaisesRegex(ValueError, "Release bytes changed"):
                self.install()
        self.assertEqual(self.pull.current(), "bootstrap")

    def test_only_managed_links_are_accepted(self):
        elsewhere = self.root / "outside/bootstrap/public"
        elsewhere.mkdir(parents=True)
        self.pull.link.unlink()
        self.pull.link.symlink_to(elsewhere.parent)
        with self.assertRaisesRegex(ValueError, "outside"):
            self.pull.current()

    def test_poll_requires_first_release_and_does_not_downgrade(self):
        with patch.object(meta_pull, "get_release") as get_release:
            with self.assertRaisesRegex(ValueError, "before enabling polling"):
                self.pull.install(None, self.pull.status(), poll=True)
            get_release.assert_not_called()
        with patch.object(meta_pull, "health_check"):
            self.install()
        with (patch.object(meta_pull, "get_release", return_value=("meta-v1.2.2", [])),
              patch.object(meta_pull, "fetch_asset") as fetch):
            self.pull.install(None, self.pull.status(), poll=True)
            fetch.assert_not_called()

    def test_health_checks_served_rdf_bytes(self):
        with patch.object(meta_pull, "health_check"):
            self.install()
        public = self.pull.link / "public"
        paths = {"/core": "core/ontology.ttl", "/catalog": "catalog.ttl", "/docs/": "docs/index.html"}

        class HealthHandler(BaseHTTPRequestHandler):
            def do_GET(handler):
                handler.send_response(200)
                handler.send_header("Content-Type", handler.headers["Accept"])
                handler.end_headers()
                handler.wfile.write((public / paths[handler.path]).read_bytes())

            def log_message(handler, *args):
                pass

        with ThreadingHTTPServer(("127.0.0.1", 0), HealthHandler) as server:
            thread = Thread(target=server.serve_forever)
            thread.start()
            url = f"http://127.0.0.1:{server.server_port}"
            try:
                meta_pull.health_check(url, self.pull.releases / self.tag / "public")
                self.pull.swap("bootstrap")
                (public / "core").mkdir()
                (public / "core/ontology.ttl").write_bytes(b"old core")
                with self.assertRaisesRegex(ValueError, "different RDF bytes"):
                    meta_pull.health_check(url, self.pull.releases / self.tag / "public")
            finally:
                server.shutdown()
                thread.join()


if __name__ == "__main__":
    unittest.main()
