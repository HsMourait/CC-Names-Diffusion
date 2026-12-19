"""Build a Forge production (SRG) mod from an installed PCL 1.20.1 profile. No network."""
import pathlib, subprocess, sys, os, json, zipfile, tempfile
from pathlib import Path
root=Path(__file__).resolve().parent
profile=Path(sys.argv[1]) if len(sys.argv)>1 else Path(r'D:\PCL2\Snapshot 2.10.2\.minecraft\versions\HBF')
lib=profile.parents[1]/'libraries'
ver='1.20.1-47.4.10'
mc='1.20.1-20230612.114412'
paths=[lib/f'net/minecraftforge/{m}/{ver}/{m}-{ver}{suffix}.jar' for m,suffix in [('forge','-client'),('forge','-universal'),('javafmllanguage',''),('fmlcore',''),('mclanguage','')]]
paths += [lib/f'net/minecraft/client/{mc}/client-{mc}-srg.jar',profile/'mods/cc-tweaked-1.20.1-forge-1.120.2.jar']
for p in paths:
    if not p.is_file(): raise FileNotFoundError(p)
for x in json.loads((profile/(profile.name+'.json')).read_text(encoding='utf-8-sig'))['libraries']:
    if 'artifact' in x.get('downloads',{}):
        p=lib/x['downloads']['artifact']['path']
        if p.is_file(): paths.append(p)
cp=os.pathsep.join(map(str,dict.fromkeys(paths)))
out=root/'CC-Names-1.20.1-Forge-1.0.0.jar'
def compile_to(src,dest,classpath):
    subprocess.run(['javac','--release','17','-encoding','UTF-8','-proc:none','-classpath',classpath,'-d',str(dest),*map(str,src.rglob('*.java'))],check=True)
if __name__=='__main__':
    with tempfile.TemporaryDirectory() as folder:
        folder=Path(folder)
        classes=folder/'classes'
        compile_to(root/'src',classes,cp)
        if (root/'tests').exists():
            tests=folder/'tests'; testcp=os.pathsep.join([str(tests),str(classes),cp])
            compile_to(root/'tests',tests,testcp)
            subprocess.run(['java','-ea','-cp',testcp,'ccnames.Checks'],cwd=folder,check=True)
        with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as jar:
            for base in (classes,root/'resources'):
                for f in sorted(base.rglob('*')):
                    if f.is_file(): jar.write(f,f.relative_to(base).as_posix())
        print('Built',out.name,out.stat().st_size)
