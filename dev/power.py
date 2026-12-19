import sys,subprocess,zipfile,tempfile
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
import build
for v,jar in build.installed_cc():
 print(v)
 with zipfile.ZipFile(jar) as z,tempfile.TemporaryDirectory() as td:
  for cl in ['ComputerBlock','ComputerState','TurtleBlock','TurtleBlockEntity','TurtleBrain','ServerComputer','AbstractComputerBlockEntity']:
   n=next(s for s in z.namelist() if s.endswith('/'+cl+'.class') and 'shared/' in s)
   file=Path(td)/(cl+'.class');file.write_bytes(z.read(n))
   text=subprocess.check_output(['javap','-c','-p',str(file)],encoding='utf8',errors='replace')
   if cl=='TurtleBlockEntity':print(next(m for m in text.split('\n\n') if 'void updateBlockState' in m))
   else:print(cl,[l.strip() for l in text.splitlines() if 'public ' in l and any(s in l for s in ['STATE','ComputerState ','isOn','getServerComputer','getComputer(','POWER'])])
