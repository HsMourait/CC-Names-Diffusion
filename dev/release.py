from pathlib import Path
import tomllib,zipfile,json,hashlib
root=Path(__file__).resolve().parents[1]
jar=root/'CC-Names-1.20.1-Forge-1.0.2.jar'
with zipfile.ZipFile(jar) as z:
 assert z.testzip() is None
 meta=tomllib.loads(z.read('META-INF/mods.toml').decode())
 assert meta['mods'][0]['modId']=='ccnames' and meta['mods'][0]['version']=='1.0.2'
 assert next(d for d in meta['dependencies']['ccnames'] if d['modId']=='computercraft')['versionRange']=='[1.120.0],[1.120.2]'
 assert {dep['modId'] for dep in meta['dependencies']['ccnames']}=={'minecraft','forge','computercraft'}
 langs=[json.loads(z.read('assets/ccnames/lang/'+s+'.json')) for s in ['zh_cn','en_us']]
 assert langs[0].keys()==langs[1].keys()
 assert 'ccnames/ClientLabels$Setup.class' in z.namelist()
 for n in z.namelist():
  if n.endswith('.class'):
   assert n.startswith('ccnames/') and int.from_bytes(z.read(n)[6:8],'big')==61
   if n.startswith('ccnames/CCNames'):assert b'net/minecraft/client/' not in z.read(n)
 print('PASS: CRC, metadata, locales, client setup, Java 17, common isolation;',len(z.namelist()),'files')
source=root/'CC-Names-1.0.2-source.zip'
with zipfile.ZipFile(source,'w',zipfile.ZIP_DEFLATED) as z:
 for n in ['src','resources','tests','build.py','README.md','LICENSE']:
  p=root/n
  for f in sorted(p.rglob('*')) if p.is_dir() else [p]:
   if f.is_file():z.write(f,'CC-Names/'+f.relative_to(root).as_posix())
with zipfile.ZipFile(source) as z:assert z.testzip() is None
print(jar.name,hashlib.sha256(jar.read_bytes()).hexdigest())
