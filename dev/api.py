from env import hbf,lib,cc
import json,sys,subprocess,pathlib
v='1.20.1-47.4.10'
def classpath():
 paths=[lib/f'net/minecraftforge/{m}/{v}/{m}-{v}{s}.jar' for m,s in [('forge','-client'),('forge','-universal'),('javafmllanguage',''),('fmlcore',''),('mclanguage','')]]+[lib/'net/minecraft/client/1.20.1-20230612.114412/client-1.20.1-20230612.114412-srg.jar',pathlib.Path(cc)]
 for x in json.loads((hbf/'HBF.json').read_text(encoding='utf-8-sig'))['libraries']:
  if 'artifact' in x.get('downloads',{}):paths.append(lib/x['downloads']['artifact']['path'])
 return ';'.join(str(p) for p in paths if p.exists())
if __name__=='__main__':
 names=[s.replace('f:','net.minecraftforge.').replace('m:','net.minecraft.').replace('c:','com.mojang.blaze3d.') for s in sys.argv[1:]]
 a=subprocess.run(['javap','-classpath',classpath(),'-public',*names],capture_output=True,encoding='utf8',errors='replace');print(a.stderr)
 for s in a.stdout.split('Compiled from ')[1:]:
  pathlib.Path('CC-Names/dev/'+s.split('"')[1].split('.')[0]+'.api').write_text(s,encoding='utf8')
