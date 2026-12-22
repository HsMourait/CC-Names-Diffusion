from pathlib import Path
import sys,subprocess
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
import build
for cl in ['net.minecraft.client.multiplayer.ServerData','net.minecraftforge.client.ForgeHooksClient','net.minecraft.client.Minecraft','net.minecraft.client.multiplayer.ClientPacketListener','net.minecraft.client.multiplayer.chat.ChatListener']:
 text=subprocess.check_output(['javap','-c','-p','-classpath',build.cp,cl],encoding='utf8',errors='replace')
 print(cl)
 for m in text.split('\n\n'):
  if 'm_91089_();' in m or 'ClientChatReceivedEvent$System' in m:print(m[:950])
  else:printable=[l for l in m.splitlines() if 'public java.lang.String f_105363_' in l or 'ForgeHooksClient.onClient' in l and 'Chat' in l];print(*printable) if printable else None
