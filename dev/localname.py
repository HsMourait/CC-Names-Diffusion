from compare_cc import versions
from pathlib import Path
import re,tempfile,subprocess
implementations=[]
with tempfile.TemporaryDirectory() as tmp:
 for v in versions:
  p=Path(tmp)/'WiredModemPeripheral.class';p.write_bytes(next(data for name,data in v.items() if name.endswith('/WiredModemPeripheral.class')))
  s=subprocess.check_output(['javap','-p','-c',str(p)],encoding='utf-8',errors='replace')
  block=next(chunk for chunk in s.split('\n\n') if 'getNameLocal();' in chunk)
  implementations.append(re.sub(r'#\d+\s+','',block))
print('getNameLocal() matches:',implementations[0]==implementations[1]);print(implementations[0]);assert implementations[0]==implementations[1]
