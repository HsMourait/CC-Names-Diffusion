import json, sys, zipfile
from pathlib import Path

dev = Path(__file__).resolve().parent
sys.path.insert(0, str(dev.parent))
import build

hbf, lib = build.profile, build.lib
mods = hbf / 'mods'

def active_cc():
    for _, path in build.installed_cc():
        if path.suffix == '.jar':
            return path
    raise SystemExit('Enable one supported CC:Tweaked JAR for javap in the selected profile')

if __name__=='__main__':
 for path in [*hbf.glob('mods/Jade-*.jar'),*lib.glob('net/minecraftforge/forge/*47.4.10/*.jar'),hbf/(hbf.name+'.jar')]:
  if path.exists():
   with zipfile.ZipFile(path) as f: print(path.name,len(f.namelist()),[n for n in f.namelist() if 'computercraft' in n.lower() or n=='net/minecraft/client/Minecraft.class'][:25])
 with zipfile.ZipFile(active_cc()) as z: print(z.read('META-INF/mods.toml').decode()[:1200]); print([x for x in z.namelist() if 'jade' in x.lower()])
 print([x['name'] for x in json.loads(build.manifest.read_text(encoding='utf-8-sig'))['libraries'] if x['name'].startswith(('net.minecraftforge','com.mojang:brigadier','org.joml'))])
