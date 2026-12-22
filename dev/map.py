from pathlib import Path
lib=Path('D:/PCL2/Snapshot 2.10.2/.minecraft/libraries')
import re,sys
moj=next(lib.glob('net/minecraft/client/1.20.1-*/client-*-mappings.txt'))
mcp=next(lib.glob('de/oceanlabs/mcp/mcp_config/1.20.1-*/mcp_config-*-mappings-merged.txt'))
wanted=set(sys.argv[1:]);defs={};active=False
classes={line.split(' -> ')[0]:line.strip()[:-1].split(' -> ')[1] for line in moj.read_text(encoding='utf8').splitlines() if not line.startswith((' ','#')) and ' -> ' in line}
def desc(t):
 if t.endswith('[]'):return '['+desc(t[:-2])
 return dict(int='I',long='J',short='S',byte='B',char='C',boolean='Z',void='V',float='F',double='D').get(t,'L'+classes.get(t,t).replace('.','/')+';')
for line in mcp.read_text(encoding='utf8').splitlines():
 if not line.startswith('	'):
  left,right=line.split()[:2]; active=right.split('/')[-1] in wanted
 elif active and not line.startswith('		'):
  a=line.split();defs[left,a[0],a[1] if len(a)>2 else '']=a[-1]
for line in moj.read_text(encoding='utf8').splitlines():
 if line.startswith('#'):continue
 if not line.startswith(' '):
  name,ob=line[:-1].split(' -> ');active=name.split('.')[-1] in wanted
 elif active:
  k,short=line.strip().split(' -> ');d=''
  if '(' in k:
   args=k.split('(')[1].split(')')[0];d='('+''.join(desc(t) for t in args.split(',') if t)+')'+desc(k.split()[0].split(':')[-1])
  print(name.split('.')[-1],k.split('(')[0].split()[-1],defs.get((ob,short,d),'?'),d)
