from env import build
import zipfile,tomllib
installed=dict(build.installed_cc())
if len(installed)!=2: raise SystemExit('Both supported CC versions are required for comparison')
classes='AbstractComputerBlockEntity ComputerBlockEntity TurtleBlockEntity CableBlock CableBlockEntity CableModemVariant WiredModemFullBlock WiredModemFullBlockEntity WiredModemLocalPeripheral WiredModemPeripheral'.split()
versions=[]
for v in ['1.120.0','1.120.2']:
 import hashlib
 path=installed[v]
 print(path.name,hashlib.sha256(path.read_bytes()).hexdigest())
 with zipfile.ZipFile(path) as z:
  assert z.testzip() is None
  data=tomllib.loads(z.read('META-INF/mods.toml').decode());m=data['mods'][0];print(m['modId'],m['version'],data['dependencies']['computercraft'][0]);assert m['version']==v
  versions.append({n:z.read(n) for n in z.namelist() if n.split('/')[-1].split('$')[0].split('.')[0] in classes and n.endswith('.class')})
for n in sorted(set.union(*(set(d) for d in versions))):
 print(n.split('/')[-1], 'identical' if versions[0].get(n)==versions[1].get(n) else 'different')
