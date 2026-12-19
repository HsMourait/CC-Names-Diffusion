import sys,subprocess,zipfile,tempfile
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
import build
for cl in ['net.minecraft.world.level.block.state.StateHolder','net.minecraft.client.gui.GuiGraphics']:
 text=subprocess.check_output(['javap','-classpath',build.cp,cl],encoding='utf8',errors='replace')
 print([l for l in text.splitlines() if 'Property<' in l or 'm_280509_' in l or 'm_280637_' in l])
for v,jar in build.installed_cc():
 with zipfile.ZipFile(jar) as z,tempfile.TemporaryDirectory() as td:
  n=next(s for s in z.namelist() if s.endswith('/ComputerBlock.class'))
  file=Path(td)/'ComputerBlock.class';file.write_bytes(z.read(n))
  print(subprocess.check_output(['javap',str(file)],encoding='utf8',errors='replace').splitlines()[1])
