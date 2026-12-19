from api import *
for arg in sys.argv[1:]:
 name,pattern=arg.split(':');a=subprocess.run(['javap','-p','-c','-classpath',classpath(),name],capture_output=True,encoding='utf8',errors='replace');import re
 for block in a.stdout.split('\n\n'):
  if re.search(pattern,block.split('\n')[0]):print(re.sub(r'(?:[a-zA-Z0-9_]+/){2,}','',block)[:1800])
 if a.stderr:print(a.stderr)
