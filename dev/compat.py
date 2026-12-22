from api import *
import zipfile,re
for path in classpath().split(os.pathsep):
 if '47.4.10' in path:
  with zipfile.ZipFile(path) as f:
   for name in f.namelist():
    if name.endswith('.class') and b'IGNORE_ALL_VERSION' in f.read(name):print(name)
