import os, subprocess, sys
from env import active_cc, build, dev

def classpath():
 return os.pathsep.join((build.cp, str(active_cc())))

if __name__=='__main__':
 names=[s.replace('f:','net.minecraftforge.').replace('m:','net.minecraft.').replace('c:','com.mojang.blaze3d.') for s in sys.argv[1:]]
 a=subprocess.run(['javap','-classpath',classpath(),'-public',*names],capture_output=True,encoding='utf8',errors='replace');print(a.stderr)
 for s in a.stdout.split('Compiled from ')[1:]:
  (dev / (s.split('"')[1].split('.')[0]+'.api')).write_text(s,encoding='utf8')
