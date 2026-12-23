"""Build a Forge production (SRG) mod from an installed PCL 1.20.1 profile. No network."""
import argparse, shutil, tomllib, subprocess, os, json, zipfile, tempfile
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
import re
root=Path(__file__).resolve().parent
if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('profile', nargs='?', default=os.environ.get('CCNAMES_PROFILE'),
                        help='Minecraft version directory (default: CCNAMES_PROFILE)')
    parser.add_argument('--cc-dir', type=Path, help='Test official CC JARs here instead of profile/mods')
    parser.add_argument('--jobs', type=int, choices=range(1, 9), default=1, help='Parallel CC builds')
    args = parser.parse_args()
    selected = args.profile
else:
    # A dev script may have its own positional arguments (class names, etc.).
    selected = os.environ.get('CCNAMES_PROFILE')
if not selected:
    raise SystemExit('Provide the version directory: python build.py PATH or set CCNAMES_PROFILE')
profile = Path(selected).expanduser().resolve()
manifest = profile / (profile.name + '.json')
if not manifest.is_file():
    raise SystemExit(f'Missing version JSON: {manifest}')
lib=profile.parent.parent/'libraries'
ver='1.20.1-47.4.10'
mc='1.20.1-20230612.114412'
paths=[lib/f'net/minecraftforge/{m}/{ver}/{m}-{ver}{suffix}.jar' for m,suffix in [('forge','-client'),('forge','-universal'),('javafmllanguage',''),('fmlcore',''),('mclanguage','')]]
paths += [lib/f'net/minecraft/client/{mc}/client-{mc}-srg.jar']
for p in paths:
    if not p.is_file(): raise FileNotFoundError(p)
for x in json.loads(manifest.read_text(encoding='utf-8-sig'))['libraries']:
    if 'artifact' in x.get('downloads',{}):
        p=lib/x['downloads']['artifact']['path']
        if p.is_file(): paths.append(p)
cp=os.pathsep.join(map(str,dict.fromkeys(paths)))
meta=tomllib.loads((root/'resources/META-INF/mods.toml').read_text(encoding='utf-8'))
version=meta['mods'][0]['version']
out=root/'dist'/f'CC-Names-1.20.1-Forge-{version}.jar'
def compile_to(src,dest,classpath):
    subprocess.run(['javac','--release','17','-encoding','UTF-8','-proc:none','-classpath',classpath,'-d',str(dest),*map(str,sorted(src.rglob('*.java')))],check=True)
def installed_cc(directory=None):
    directory = profile / 'mods' if directory is None else directory
    found = {}
    for path in sorted(directory.glob('cc-tweaked-1.20.1-forge-*.jar*')):
        match = re.fullmatch(r'cc-tweaked-1[.]20[.]1-forge-([0-9]+(?:[.][0-9]+)+(?:-SNAPSHOT)?)[.]jar(?:[.]disabled)?', path.name)
        if not match or match[1] in found:
            continue
        with zipfile.ZipFile(path) as z:
            mods = tomllib.loads(z.read('META-INF/mods.toml').decode())['mods']
            if not any(m['modId']=='computercraft' and m['version']==match[1] for m in mods):
                raise ValueError(f'Incorrect CC metadata: {path}')
        found[match[1]] = path
    for v in sorted(found, key=lambda v: (tuple(map(int, v.split('-')[0].split('.'))), '-' not in v)):
        yield v, found[v]


def check_version(item, folder, candidate, spec, baseline=None):
    version, archive = item
    work = folder / version
    work.mkdir()
    cc = work / f'cc-{version}.jar'
    shutil.copyfile(archive, cc)  # Never enable a disabled mod in the game directory.
    classpath = os.pathsep.join([str(cc), cp])
    classes = work / 'classes'
    compile_to(root/'src', classes, classpath)
    result = {f.relative_to(classes): f.read_bytes() for f in classes.rglob('*.class')}
    if baseline is None:
        with zipfile.ZipFile(candidate, 'w') as jar:
            for base in (classes, root/'resources'):
                for f in sorted(base.rglob('*')):
                    if f.is_file():
                        info = zipfile.ZipInfo(f.relative_to(base).as_posix())
                        jar.writestr(info, f.read_bytes(), compress_type=zipfile.ZIP_DEFLATED)
    elif result != baseline:
        raise RuntimeError(f'CC {version} produced different bytecode')
    # Always exercise the original candidate, not the per-version class directory.
    tests = work / 'tests'
    testcp = os.pathsep.join([str(tests), str(candidate), classpath])
    compile_to(root/'tests', tests, testcp)
    subprocess.run(['java','-ea','-cp',testcp,'ccnames.Checks',spec,str(cc),version],cwd=work,check=True)
    print(f'PASS CC {version}', flush=True)
    return result


if __name__=='__main__':
    spec = next(d['versionRange'] for d in meta['dependencies']['ccnames'] if d['modId']=='computercraft')
    versions = list(installed_cc(args.cc_dir))
    if not versions:
        raise SystemExit('Need official CC:Tweaked Forge 1.20.1 JARs in profile/mods or --cc-dir')
    with tempfile.TemporaryDirectory() as folder:
        folder = Path(folder)
        candidate = folder / out.name
        baseline = check_version(versions[0], folder, candidate, spec)
        with ThreadPoolExecutor(max_workers=args.jobs) as pool:
            for _ in pool.map(lambda item: check_version(item, folder, candidate, spec, baseline), versions[1:]):
                pass
        out.parent.mkdir(exist_ok=True)
        shutil.copyfile(candidate,out)
        print('Built',out.relative_to(root).as_posix(),out.stat().st_size,'bytes;',len(versions),'CC versions')
