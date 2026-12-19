from probe import cc,z
from pathlib import Path
import zipfile,json
hbf=Path(cc).parents[1];lib=hbf.parents[1]/'libraries'
if __name__=='__main__':
 for path in [*hbf.glob('mods/Jade-*.jar'),*lib.glob('net/minecraftforge/forge/*47.4.10/*.jar'),hbf/'HBF.jar']:
  if path.exists():
   with zipfile.ZipFile(path) as f: print(path.name,len(f.namelist()),[n for n in f.namelist() if 'computercraft' in n.lower() or n=='net/minecraft/client/Minecraft.class'][:25])
 print(z.read('META-INF/mods.toml').decode()[:1200]); print([x for x in z.namelist() if 'jade' in x.lower()])
 print([x['name'] for x in json.loads((hbf/'HBF.json').read_text(encoding='utf-8-sig'))['libraries'] if x['name'].startswith(('net.minecraftforge','com.mojang:brigadier','org.joml'))])
