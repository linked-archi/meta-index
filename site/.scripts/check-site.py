#!/usr/bin/env python3
"""
Check what meta.linked.archi serves against what it promises.

Every check is a request with an Accept header and an expectation: the kind
of answer (HTML, Turtle, anything that is not an error) and, where it is
known, the path the answer must end at after redirects.

  - every dataset of the DCAT catalogue, as Turtle and as HTML, and every
    file the catalogue offers for download;
  - every rule of the mirror's .site-root/_redirects, which nginx must answer
    the same way: the page it names, or the file;
  - every owl:versionIRI the sources declare: the current document of its
    namespace, or the release itself when it is published at its own path;
  - every language's or framework's root, which has no page of its own: its
    metamodel's page (else its ontology's, else its framework's);
  - the catalogue's content negotiation (/catalog, and / for RDF clients),
    and the site's fixed files.

Usage:
  python3 .scripts/check-site.py                 the live site
  python3 .scripts/check-site.py --local CONF    the nginx configuration CONF over this checkout's last
                                                 generated site (.onto-docs/), in Docker — before a deploy
  python3 .scripts/check-site.py --base URL      another deployment, at a domain's root
  python3 .scripts/check-site.py --report FILE   also write every check to FILE (TSV)

--local needs Docker, a generated site (.scripts/docgen/generate-docs.sh) and the
site's nginx configuration: the meta.linked.archi server block and the map it
uses. It serves them with nginx 1.24, the host's version, without the
subs_filter lines (a module the image lacks; they only touch HTML). Files only
CI creates (sitemap.xml, robots.txt, favicon.svg, llms.txt, llms-full.txt, /docs/)
are not checked there.

Exit status: 0 when every check passes, 1 otherwise, 2 when the check could not run.
"""

import argparse
import concurrent.futures as cf
import glob
import json
import os
import re
import shutil
import socket
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.parse
import urllib.request

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PUBLISHED = 'https://meta.linked.archi'
NGINX_IMAGE = 'nginx:1.24-alpine'
CI_ONLY = {'/sitemap.xml', '/robots.txt', '/favicon.svg', '/docs/', '/llms.txt', '/llms-full.txt'}
METAMODEL = 'arch:Metamodel'
ONTOLOGY = 'owl:Ontology'


class _NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


_OPENER = urllib.request.build_opener(_NoRedirect)


def fetch(base, url, accept):
    """Follow redirects by hand. Returns (status, media type, redirects, final URL)."""
    hops = []
    for _ in range(8):
        request = urllib.request.Request(url, headers={'Accept': accept, 'User-Agent': 'linked-archi-check-site/1.0'})
        try:
            with _OPENER.open(request, timeout=30) as response:
                response.read(1024)
                return response.status, response.headers.get('Content-Type', '').split(';')[0], hops, url
        except urllib.error.HTTPError as e:
            location = e.headers.get('Location')
            if e.code in (301, 302, 303, 307, 308) and location:
                url = location if location.startswith('http') else base + location
                hops.append(e.code)
                continue
            return e.code, e.headers.get('Content-Type', '').split(';')[0], hops, url
        except Exception as e:  # noqa: BLE001 — any failure to answer is a failed check
            return 0, f'{type(e).__name__}: {e}', hops, url
    return 0, 'too many redirects', hops, url


def path_of(iri):
    return urllib.parse.urlparse(iri).path


def ids(node, key):
    """The @id values of a JSON-LD property, one or many."""
    values = node.get(key, [])
    values = values if isinstance(values, list) else [values]
    return [v['@id'] for v in values if isinstance(v, dict) and '@id' in v]


def checks_for(base, local):
    """The checks, as (group, url, accept, expectation, final path or None)."""
    checks = []

    def add(group, path, accept, expect, final=None):
        checks.append((group, base + path, accept, expect, final))

    # The catalogue's datasets, their downloads, and what they say about roots
    # (read as JSON-LD: the standard library parses JSON, not Turtle)
    with urllib.request.urlopen(urllib.request.Request(base + '/catalog.jsonld'), timeout=60) as response:
        graph = json.load(response)['@graph']
    datasets = {}
    downloads = set()
    for node in graph:
        types = node.get('@type', [])
        types = types if isinstance(types, list) else [types]
        if 'dcat:Dataset' in types and node['@id'].startswith(PUBLISHED + '/'):
            datasets[path_of(node['@id'])] = ''.join(ids(node, 'dcterms:conformsTo')[:1])
        downloads.update(ids(node, 'dcat:downloadURL'))
    for path in sorted(datasets):
        add('dataset (Turtle)', path, 'text/turtle', 'turtle', path)
        add('dataset (HTML)', path, 'text/html', 'html', path.rstrip('/') + '/')
    for url in sorted(downloads):
        add('download', path_of(url), '*/*', 'ok')

    documents = {p.rstrip('/') for p in datasets}
    landing = {}
    for path, conforms in datasets.items():
        parent, leaf = path.rstrip('/').rsplit('/', 1)
        if not parent or parent in documents:
            continue
        rank = {METAMODEL: 0}.get(conforms, {'onto': 1, 'framework': 2}.get(leaf))
        if rank is not None and (parent not in landing or rank < landing[parent][0]):
            landing[parent] = (rank, path.rstrip('/') + '/')
    for root, (_, page) in sorted(landing.items()):
        add('root', root, 'text/html', 'html', page)

    # The mirror's rules
    for line in open(os.path.join(REPO, '.site-root/_redirects'), encoding='utf-8'):
        parts = line.split()
        if len(parts) < 3 or not parts[0].startswith('/') or '*' in parts[0] or ':' in parts[0]:
            continue
        source, target, code = parts[0], parts[1], parts[2]
        if local and source in CI_ONLY:
            continue
        if target.endswith(('/index.html', '/index-en.html')):
            add('mirror rule', source, 'text/html', 'html', target.rsplit('/', 1)[0] + '/')
        elif target.endswith('.ttl') and code == '200':
            add('mirror rule', source, 'text/html', 'ok')  # the mirror serves the Turtle; nginx may serve the page
        elif target.startswith('/'):
            add('mirror rule', source, '*/*', 'ok', None if target.endswith(('.txt', '.xml')) else target)

    # Version IRIs
    for ttl in glob.glob(os.path.join(REPO, '**/*.ttl'), recursive=True):
        rel = os.path.relpath(ttl, REPO)
        if rel.startswith(('.reference', '.scripts', '.onto-docs', 'public', 'site')):
            continue
        text = open(ttl, encoding='utf-8').read()
        namespace = re.search(r'preferredNamespaceUri[^"]*"(https://meta\.linked\.archi/[^"]+)"', text)
        home = path_of(namespace.group(1)).rstrip('#').rstrip('/') if namespace else None
        for version in re.findall(r'owl:versionIRI\s+<(https://meta\.linked\.archi/[^>]+)>', text):
            own = path_of(version.split('#')[0]).rstrip('/')
            target = own if home is None or own == home or own in documents else home
            add('version IRI (HTML)', own, 'text/html', 'html', target + '/')
            add('version IRI (Turtle)', own, 'text/turtle', 'turtle', target)

    # The catalogue's negotiation, and fixed paths
    add('catalogue', '/catalog', 'text/turtle', 'turtle', '/catalog')
    add('catalogue', '/catalog', 'application/ld+json', 'json', '/catalog')
    add('catalogue', '/catalog', 'text/html', 'html', '/catalog/')
    add('catalogue', '/', 'text/turtle', 'turtle', '/')
    add('catalogue', '/', 'text/html', 'html', '/')
    for path in ['/llms.txt', '/llms-full.txt', '/catalog.ttl', '/catalog.jsonld', *sorted(CI_ONLY)]:
        if not (local and path in CI_ONLY):
            add('fixed', path, '*/*', 'ok', path)
    owl_page = next((p for p, c in sorted(datasets.items()) if c == ONTOLOGY), None)
    if owl_page:
        page = owl_page.rstrip('/') + '/index-en.html'
        add('fixed', page, 'text/turtle', 'html', page)  # a page asked for as Turtle is still the page

    unique, seen = [], set()
    for check in checks:
        if (check[1], check[2]) not in seen:
            seen.add((check[1], check[2]))
            unique.append(check)
    return unique


def run(base, check):
    group, url, accept, expect, want = check
    status, media, hops, final = fetch(base, url, accept)
    ok = status == 200 and (
        expect == 'ok'
        or (expect == 'html' and media == 'text/html')
        or (expect == 'turtle' and media == 'text/turtle')
        or (expect == 'json' and media == 'application/ld+json'))
    note = media
    if ok and want is not None and path_of(final) != want:
        ok = False
        note = f'{media}, ends at {path_of(final)}, not {want}'
    return group, url[len(base):] or '/', accept, status, note, ','.join(map(str, hops)), ok


def free_port():
    with socket.socket() as s:
        s.bind(('127.0.0.1', 0))
        return s.getsockname()[1]


def local_site(work):
    """This checkout's site as the pipeline assembles it, under work/site."""
    generated = os.path.join(REPO, '.onto-docs')
    if not os.path.isfile(os.path.join(generated, 'index.html')):
        sys.exit('No generated site in .onto-docs/: run .scripts/docgen/generate-docs.sh first.')
    site = os.path.join(work, 'site')
    shutil.copytree(generated, site)
    subprocess.run(['bash', os.path.join(REPO, '.scripts/copy-ttl-sources.sh'), site],
                   cwd=REPO, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    shutil.copytree(os.path.join(REPO, '.site-root'), site, dirs_exist_ok=True)
    return site


def local_config(work, source):
    """The nginx configuration as a plain-HTTP server on 8080 over /srv, with relative redirects."""
    text = open(source, encoding='utf-8').read()
    text = re.sub(r'^(\s*)(subs_filter)', r'\1# \2', text, flags=re.M)
    text = text.replace('listen 443 ssl http2;', 'listen 8080;\n    absolute_redirect off;')
    text = re.sub(r'root /var/www/[\w.-]+;', 'root /srv;', text)
    path = os.path.join(work, 'meta.conf')
    open(path, 'w', encoding='utf-8').write(text)
    return path


def start_nginx(site, config):
    port = free_port()
    name = f'check-site-{port}'
    started = subprocess.run(
        ['docker', 'run', '-d', '--rm', '--name', name, '-p', f'127.0.0.1:{port}:8080',
         '-v', f'{config}:/etc/nginx/conf.d/default.conf:ro', '-v', f'{site}:/srv:ro', NGINX_IMAGE],
        capture_output=True, text=True)
    if started.returncode != 0:
        sys.exit(f'Could not start nginx in Docker: {started.stderr.strip()}')
    base = f'http://127.0.0.1:{port}'
    for _ in range(50):
        try:
            urllib.request.urlopen(base + '/catalog.ttl', timeout=2).read(1)
            return name, base
        except Exception:  # noqa: BLE001 — not up yet
            time.sleep(0.2)
    logs = subprocess.run(['docker', 'logs', name], capture_output=True, text=True)
    subprocess.run(['docker', 'stop', name], capture_output=True)
    sys.exit(f'nginx did not start with the configuration:\n{logs.stderr.strip()}')


def main():
    parser = argparse.ArgumentParser(description=__doc__.split('\n\n')[0].strip())
    parser.add_argument('--base', default=PUBLISHED, help='the site to check (default: the live site)')
    parser.add_argument('--local', metavar='CONF',
                        help="the nginx configuration CONF over this checkout's generated site, in Docker")
    parser.add_argument('--report', help='write every check to this TSV file')
    args = parser.parse_args()
    if args.local and not os.path.isfile(args.local):
        parser.error(f'--local: no nginx configuration at {args.local}')

    work, container = None, None
    try:
        base = args.base.rstrip('/')
        if args.local:
            if not shutil.which('docker'):
                sys.exit('--local needs Docker.')
            work = tempfile.mkdtemp(prefix='check-site-')
            container, base = start_nginx(local_site(work), local_config(work, args.local))
        try:
            checks = checks_for(base, bool(args.local))
        except Exception as e:  # noqa: BLE001
            print(f'Could not read the catalogue at {base}/catalog.jsonld: {e}', file=sys.stderr)
            return 2
        with cf.ThreadPoolExecutor(8) as pool:
            results = list(pool.map(lambda c: run(base, c), checks))
    finally:
        if container:
            subprocess.run(['docker', 'stop', container], capture_output=True)
        if work:
            shutil.rmtree(work, ignore_errors=True)

    if args.report:
        with open(args.report, 'w', encoding='utf-8') as out:
            out.write('group\tpath\taccept\tstatus\tanswer\tredirects\tresult\n')
            for r in results:
                out.write('\t'.join(str(v) for v in r[:-1]) + '\t' + ('OK' if r[-1] else 'FAIL') + '\n')

    print(f"{'local ' + os.path.basename(args.local) if args.local else base}: {len(results)} checks")
    groups = {}
    for r in results:
        groups.setdefault(r[0], [0, 0])
        groups[r[0]][0] += 1
        groups[r[0]][1] += not r[-1]
    for group, (count, failed) in groups.items():
        print(f'  {group:22} {count:5}   {"✓" if not failed else f"✗ {failed} failed"}')
    failures = [r for r in results if not r[-1]]
    for group, path, accept, status, note, hops, _ in failures:
        print(f'  FAIL {group}: {path} [{accept}] → {status} {note}' + (f' (via {hops})' if hops else ''))
    return 1 if failures else 0


if __name__ == '__main__':
    sys.exit(main())
