from pathlib import Path
import re,zipfile
mods=Path('D:/PCL2/Snapshot 2.10.2/.minecraft/versions/HBF/mods')
for prefix in ['cc-tweaked','Jade-','JadeAddons','AdvancedPeripherals']:
 for p in mods.glob(prefix+'*.jar*'):
  with zipfile.ZipFile(p) as z:
   cc=prefix=='cc-tweaked'
   print(p.name)
   print([x.split('/')[-1] for x in z.namelist() if x.endswith('.class') and re.search('jade|wthit|tooltip|probe' if cc else 'computercraft|wiredmodem|cctweaked|turtleprovider|peripheralprovider',x,re.I)][:40])
   if cc:
    for n in z.namelist():
     if n.endswith('/rom/apis/peripheral.lua'):
      print([l for l in z.read(n).decode().splitlines() if 'function ' in l and ('Name' in l or 'Type' in l)])
     if n.endswith('.class') and ('/integration/' in n or '/network/' in n) and any(k in z.read(n) for k in [b'getConnectedName',b'getNameLocal',b'WiredModemLocalPeripheral']): print(n)
