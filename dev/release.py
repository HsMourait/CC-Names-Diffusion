"""Check committed release archives or package a local build. No PCL installation required."""
import argparse
import hashlib
import json
import tomllib
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DIST = ROOT / 'dist'
VERSION = tomllib.loads((ROOT / 'resources/META-INF/mods.toml').read_text('utf-8'))['mods'][0]['version']
JAR = f'CC-Names-1.20.1-Forge-{VERSION}.jar'


def check(condition, message):
    if not condition:
        raise ValueError(message)


def verify_archives():
    expected = {}
    for line in (ROOT / 'SHA256SUMS.txt').read_text('utf-8').splitlines():
        digest, name = line.split('  ', 1)
        check(name not in expected, f'Duplicate checksum for {name}')
        expected[name] = digest
    names = {p.name for pattern in ('*.jar', '*.zip') for p in ROOT.glob(pattern)}
    check(names == expected.keys(), f'Archive/manifest mismatch: {names ^ expected.keys()}')
    versions = set()
    for name in sorted(names):
        path = ROOT / name
        check(hashlib.sha256(path.read_bytes()).hexdigest() == expected[name], f'SHA-256 mismatch: {name}')
        with zipfile.ZipFile(path) as archive:
            check(archive.testzip() is None, f'CRC mismatch: {name}')
            if name.endswith('.jar'):
                mod = tomllib.loads(archive.read('META-INF/mods.toml').decode())['mods'][0]
                version = mod['version']
                check(mod['modId'] == 'ccnames' and name == f'CC-Names-1.20.1-Forge-{version}.jar', name)
                versions.add(version)
    sources = {f'CC-Names-{v}-source.zip' for v in versions}
    check(versions and sources == {n for n in names if n.endswith('.zip')}, 'Missing JAR/source pair')
    print(f'PASS: {len(versions)} release pairs, SHA-256, CRC and JAR versions')


def verify_candidate(path, compare):
    with zipfile.ZipFile(path) as jar:
        check(jar.testzip() is None, 'JAR CRC error')
        meta = tomllib.loads(jar.read('META-INF/mods.toml').decode())
        mod = meta['mods'][0]
        check(mod['modId'] == 'ccnames' and mod['version'] == VERSION, 'Wrong mod ID/version')
        deps = {d['modId']: d['versionRange'] for d in meta['dependencies']['ccnames']}
        check(deps == {'computercraft': '[1.105.0,)', 'minecraft': '[1.20.1]',
                       'forge': '[47.4.10,48)'}, 'Unexpected dependencies')
        zh, en = [json.loads(jar.read(f'assets/ccnames/lang/{lang}.json')) for lang in ('zh_cn', 'en_us')]
        keys = {'ccnames.through', 'ccnames.visible', 'ccnames.focus', 'ccnames.off', 'ccnames.history'}
        check(zh.keys() == en.keys() and keys <= zh.keys(), 'Language keys missing or inconsistent')
        for cls in ('CCNames', 'ModemState', 'ClientLabels$Setup', 'ClientLabels$Strokes', 'Outline', 'Outline$Stroke',
                    'NameMemory', 'ClientMemory'):
            check(f'ccnames/{cls}.class' in jar.namelist(), f'Missing {cls}')
        labels = jar.read('ccnames/ClientLabels.class')
        for marker in (b'ClipContext', b'ClientChatReceivedEvent$System', b'RightClickBlock'):
            check(marker in labels, f'Missing client hook {marker}')
        for name in jar.namelist():
            if name.endswith('.class'):
                data = jar.read(name)
                check(name.startswith('ccnames/') and 'Checks' not in name, f'Unexpected class {name}')
                check(int.from_bytes(data[6:8], 'big') == 61, f'Not Java 17: {name}')
                if name.startswith(('ccnames/CCNames', 'ccnames/ModemState')):
                    check(b'net/minecraft/client/' not in data, f'Client dependency in {name}')
        print('PASS: CRC, metadata, locales, client hooks, Java 17, common isolation')
        if compare:
            with zipfile.ZipFile(ROOT / JAR) as original:
                check(sorted(jar.namelist()) == sorted(original.namelist()), 'JAR entries differ')
                for name in jar.namelist():
                    check(jar.read(name) == original.read(name), f'Rebuilt entry differs: {name}')
                print(f'PASS: all {len(jar.namelist())} entries match the published JAR')
        if VERSION == '1.1.1' and (ROOT / 'CC-Names-1.20.1-Forge-1.1.0.jar').is_file():
            with zipfile.ZipFile(ROOT / 'CC-Names-1.20.1-Forge-1.1.0.jar') as prior:
                def shared(z):
                    return {n: z.read(n) for n in z.namelist() if n.startswith('ccnames/CCNames')
                            or n in ('ccnames/NameMemory.class', 'ccnames/ClientMemory.class')}
                check(shared(prior) == shared(jar), 'Server or memory classes differ from 1.1.0')
                print('PASS: 1.1.0 server and memory bytecode unchanged')


def package_sources():
    target = DIST / f'CC-Names-{VERSION}-source.zip'
    files = [ROOT / n for n in ('build.py', 'LICENSE', 'README.md', 'NOTICE.md', 'DEVELOPMENT.md', 'CHANGELOG.md')]
    for folder, pattern in [('src', '*.java'), ('tests', '*.java'), ('resources', '*'),
                            ('docs', '*.md'), ('docs/screenshots', '*.png'), ('docs/screenshots', '*.jpg'),
                            ('dev', '*.py'), ('dev', '*.sh'), ('dev', 'README.md')]:
        files.extend(p for p in (ROOT / folder).rglob(pattern) if p.is_file())
    with zipfile.ZipFile(target, 'w') as source:
        for path in sorted(files):
            info = zipfile.ZipInfo('CC-Names/' + path.relative_to(ROOT).as_posix())
            source.writestr(info, path.read_bytes(), compress_type=zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(target) as source:
        check(source.testzip() is None, 'Source ZIP CRC error')
    return target


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument('--verify-archives', action='store_true', help='Verify root JAR/ZIP files without writing')
    mode.add_argument('--compare', action='store_true', help='Also compare every JAR entry with the archived release')
    args = parser.parse_args()
    if args.verify_archives:
        verify_archives()
    else:
        candidate = DIST / JAR
        if not candidate.is_file():
            parser.error(f'Missing {candidate.name} in dist/. Run build.py first.')
        verify_candidate(candidate, args.compare)
        for path in (candidate, package_sources()):
            print(hashlib.sha256(path.read_bytes()).hexdigest(), path.relative_to(ROOT).as_posix())
