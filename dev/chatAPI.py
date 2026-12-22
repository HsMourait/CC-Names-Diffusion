from pathlib import Path
import sys,subprocess,tempfile,zipfile
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
import build
for cl in ['client.event.ClientChatReceivedEvent','client.event.ClientChatReceivedEvent$System','client.event.ClientPlayerNetworkEvent$LoggingOut','event.entity.player.PlayerInteractEvent','event.entity.player.PlayerInteractEvent$RightClickBlock']:
 print(subprocess.check_output(['javap','-classpath',build.cp,'net.minecraftforge.'+cl],encoding='utf8',errors='replace'))
for v,jar in build.installed_cc():
 with zipfile.ZipFile(jar) as z,tempfile.TemporaryDirectory() as td:
  for cl in ['ChatHelpers','CableBlockEntity','WiredModemFullBlockEntity']:
   n=next(s for s in z.namelist() if s.endswith('/'+cl+'.class'))
   if cl=='ChatHelpers': print('HELPER',n)
   f=Path(td)/(cl+'.class');f.write_bytes(z.read(n))
   text=subprocess.check_output(['javap','-c','-p',str(f)],encoding='utf8',errors='replace')
   if cl=='ChatHelpers': print(v,[m for m in text.split('\n\n') if ' copy(java.lang.String)' in m][0][:1400])
   else:print(v,cl,[s.strip() for s in text.splitlines() if 'chat.computercraft.wired_modem.peripheral_' in s])
