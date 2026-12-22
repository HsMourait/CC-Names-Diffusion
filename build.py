"""Build a Forge production (SRG) mod from an installed PCL 1.20.1 profile. No network."""
import shutil, tomllib, subprocess, sys, os, json, zipfile, tempfile
from pathlib import Path
root=Path(__file__).resolve().parent
profile=Path(sys.argv[1]) if len(sys.argv)>1 else Path(r'D:\PCL2\Snapshot 2.10.2\.minecraft\versions\HBF')
lib=profile.parents[1]/'libraries'
ver='1.20.1-47.4.10'
mc='1.20.1-20230612.114412'
paths=[lib/f'net/minecraftforge/{m}/{ver}/{m}-{ver}{suffix}.jar' for m,suffix in [('forge','-client'),('forge','-universal'),('javafmllanguage',''),('fmlcore',''),('mclanguage','')]]
paths += [lib/f'net/minecraft/client/{mc}/client-{mc}-srg.jar']
for p in paths:
    if not p.is_file(): raise FileNotFoundError(p)
for x in json.loads((profile/(profile.name+'.json')).read_text(encoding='utf-8-sig'))['libraries']:
    if 'artifact' in x.get('downloads',{}):
        p=lib/x['downloads']['artifact']['path']
        if p.is_file(): paths.append(p)
cp=os.pathsep.join(map(str,dict.fromkeys(paths)))
out=root/'CC-Names-1.20.1-Forge-1.1.1.jar'
def compile_to(src,dest,classpath):
    subprocess.run(['javac','--release','17','-encoding','UTF-8','-proc:none','-classpath',classpath,'-d',str(dest),*map(str,src.rglob('*.java'))],check=True)
def installed_cc():
    for version in ('1.120.0','1.120.2'):
        for ext in ('.jar','.jar.disabled'):
            p=profile/'mods'/f'cc-tweaked-1.20.1-forge-{version}{ext}'
            if p.is_file():
                with zipfile.ZipFile(p) as z:
                    mods=tomllib.loads(z.read('META-INF/mods.toml').decode())['mods']
                    if not any(m['modId']=='computercraft' and m['version']==version for m in mods):
                        raise ValueError(f'Incorrect CC metadata: {p}')
                yield version,p
                break

if __name__=='__main__':
    meta=tomllib.loads((root/'resources/META-INF/mods.toml').read_text(encoding='utf-8'))
    spec=next(d['versionRange'] for d in meta['dependencies']['ccnames'] if d['modId']=='computercraft')
    with tempfile.TemporaryDirectory() as folder:
        folder=Path(folder)
        binary=None
        for version,archive in installed_cc():
            work=folder/version
            work.mkdir()
            cc=work/f'cc-{version}.jar'
            shutil.copyfile(archive,cc)  # Never re-enable a disabled mod in the game directory.
            classpath=os.pathsep.join([str(cc),cp])
            classes=work/'classes'
            compile_to(root/'src',classes,classpath)
            result={f.relative_to(classes): f.read_bytes() for f in classes.rglob('*.class')}
            if binary is None:
                binary=result
                candidate=folder/out.name
                with zipfile.ZipFile(candidate,'w',zipfile.ZIP_DEFLATED) as jar:
                    for base in (classes,root/'resources'):
                        for f in sorted(base.rglob('*')):
                            if f.is_file(): jar.write(f,f.relative_to(base).as_posix())
            elif result!=binary:
                raise RuntimeError('CC builds produced different bytecode')
            tests=work/'tests'
            testcp=os.pathsep.join([str(tests),str(candidate),classpath])
            compile_to(root/'tests',tests,testcp)
            subprocess.run(['java','-ea','-cp',testcp,'ccnames.Checks',spec,str(cc)],cwd=work,check=True)
        if not binary: raise FileNotFoundError('Need CC:Tweaked Forge 1.120.0 or 1.120.2 in profile/mods')
        shutil.copyfile(candidate,out)
        print('Built',out.name,out.stat().st_size)
