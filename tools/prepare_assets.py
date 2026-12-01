"""Copy the standalone web app into the Android assets, made fully offline.
Usage: python3 tools/prepare_assets.py <path to standalone/index.html>"""
import sys,re,os
root=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
src=open(sys.argv[1],encoding='utf-8').read()
shim=open(os.path.join(root,'tools','speech-shim.js'),encoding='utf-8').read()
n0=len(src)
src=re.sub(r'<link rel="preconnect" href="https://fonts\.googleapis\.com">\s*','',src)
src,k=re.subn(r'<link rel="stylesheet" href="https://fonts\.googleapis\.com/[^"]*">','<link rel="stylesheet" href="fonts.css">',src)
assert k==1,'font link not found'
src=src.replace('<head>','<head>\n<script>'+shim+'</script>',1)
css=open(os.path.join(root,'tools','tablet.css'),encoding='utf-8').read()
assert src.count('</head>')==1
js=open(os.path.join(root,'tools','tablet.js'),encoding='utf-8').read()
src=src.replace('</head>','<style>\n'+css+'</style>\n<script>'+js+'</script>\n</head>',1)
out=os.path.join(root,'app','src','main','assets','index.html')
open(out,'w',encoding='utf-8').write(src)
print('wrote',out,len(src),'bytes')
