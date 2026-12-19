from api import *
for name in ['net.minecraft.client.renderer.GameRenderer','net.minecraft.client.renderer.LevelRenderer','net.minecraftforge.client.ForgeHooksClient','net.minecraftforge.network.NetworkRegistry']:
 a=subprocess.run(['javap','-p','-c','-classpath',classpath(),name],capture_output=True,encoding='utf8',errors='replace').stdout.splitlines()
 import re
 for i,line in enumerate(a):
  if 'AFTER_LEVEL' in line: print('\n'.join(s.strip().replace('net/minecraft/','') for s in a[i-200:i] if any(k in s for k in ['PoseStack','astore        7','astore        12','aload         7','aload         12','Matrix4f','aload         4','aload_3']) ));
  if 'AFTER_BLOCK_ENTITIES' in line or 'astore        9' in line and 'LevelRenderer' in name and any('Matrix4f' in s for s in a[i-4:i]): print(name,re.sub(r'(?:[a-zA-Z0-9_]+/){2,}','', '\n'.join(a[i-6:i+23])))
