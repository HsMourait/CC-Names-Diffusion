import sys,subprocess,zipfile,tempfile
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
import build
for v,jar in build.installed_cc():
 with zipfile.ZipFile(jar) as z,tempfile.TemporaryDirectory() as td:
  n=next(s for s in z.namelist() if s.endswith('/TurtleBrain.class'))
  file=Path(td)/'TurtleBrain.class';file.write_bytes(z.read(n))
  text=subprocess.check_output(['javap','-c','-p',str(file)],encoding='utf8',errors='replace')
  print(v,[l.strip() for m in text.split('\n\n') if 'void writeDescription' in m for l in m.splitlines() if 'String ' in l or 'Computer' in l])
text=subprocess.check_output(['javap','-c','-p','-classpath',build.cp,'net.minecraftforge.network.simple.IndexedMessageCodec'],encoding='utf8',errors='replace')
print([l.strip() for l in text.splitlines() if 'readable' in l.lower() or 'decode' in l.lower()])
