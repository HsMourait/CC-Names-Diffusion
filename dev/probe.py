import zipfile, subprocess, sys,re, pathlib
cc=r'D:/PCL2/Snapshot 2.10.2/.minecraft/versions/HBF/mods/cc-tweaked-1.20.1-forge-1.120.2.jar'
z=zipfile.ZipFile(cc)
if __name__!='__main__': pass
elif not sys.argv[1:]:
 print('\n'.join(x for x in z.namelist() if re.search('Wired|CableBlock|ComputerBlockEntity|TurtleBlockEntity|Jade|PeripheralName',x) and x.endswith('class')))
else:
 for arg in sys.argv[1:]:
  name=next(x[:-6].replace('/','.') for x in z.namelist() if x.endswith('/'+arg+'.class'))
  s=subprocess.check_output(['javap','-p','-c','-classpath',cc,name],encoding='utf8',errors='replace');pathlib.Path('CC-Names/dev/'+arg+'.txt').write_text(re.sub(r'(?:[a-zA-Z0-9_]+/){2,}','',s),encoding='utf8')
