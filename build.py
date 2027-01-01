import os, subprocess, zipfile, shutil, glob
HOME=os.path.expanduser('~'); PROJ=f'{HOME}/workspace/arabic-path'
SDK=f'{HOME}/workspace/tools/android-sdk'; BT=f'{SDK}/build-tools/35.0.0'
JAVA_HOME=f'{HOME}/workspace/tools/jdk-17.0.21.1+2'
env=dict(os.environ, JAVA_HOME=JAVA_HOME, PATH=JAVA_HOME+'/bin:'+os.environ['PATH'])
def run(cmd):
    print('+',' '.join(cmd[:5]))
    r=subprocess.run(cmd,env=env,capture_output=True,text=True)
    if r.returncode!=0: print(r.stdout[-3000:]); print(r.stderr[-3000:]); raise SystemExit('FAILED '+cmd[0])
    return r
import base64 as _b64
for _f in glob.glob(PROJ+'/icons-src/*.png.b64'):
    _out=PROJ+'/app/src/main/res/drawable-nodpi/'+os.path.basename(_f)[:-4]
    os.makedirs(os.path.dirname(_out),exist_ok=True)
    open(_out,'wb').write(_b64.b64decode(open(_f).read()))
for _f in glob.glob(PROJ+'/icon-src/*__*.png.b64'):
    _rel=os.path.basename(_f)[:-4].replace('__','/')
    _out=PROJ+'/app/src/main/res/'+_rel
    os.makedirs(os.path.dirname(_out),exist_ok=True)
    open(_out,'wb').write(_b64.b64decode(open(_f).read()))
B=f'{PROJ}/build/app'
if os.path.exists(B): shutil.rmtree(B)
os.makedirs(B+'/classes'); os.makedirs(B+'/gen')
run([BT+'/aapt2','compile','--dir',PROJ+'/app/src/main/res','-o',B+'/res.zip'])
run([BT+'/aapt2','link','-o',B+'/linked.apk','-I',SDK+'/platforms/android-35/android.jar',
     '--manifest',PROJ+'/app/src/main/AndroidManifest.xml','--java',B+'/gen',
     '-A',PROJ+'/app/src/main/assets','--min-sdk-version','28','--target-sdk-version','35','--version-code','37','--version-name','0.7.0',B+'/res.zip'])
kt=glob.glob(PROJ+'/app/src/main/kotlin/**/*.kt',recursive=True)
run([HOME+'/workspace/tools/kotlinc/bin/kotlinc','-classpath',SDK+'/platforms/android-35/android.jar:'+HOME+'/workspace/tools/kotlinc/lib/kotlin-stdlib.jar',
     '-d',B+'/classes','-jvm-target','17']+kt)
run([JAVA_HOME+'/bin/javac','-classpath',SDK+'/platforms/android-35/android.jar','-d',B+'/classes',
     B+'/gen/com/bishalaryal/arabicpath/R.java'])
classes=glob.glob(B+'/classes/**/*.class',recursive=True)
run([BT+'/d8','--release','--min-api','28','--lib',SDK+'/platforms/android-35/android.jar','--output',B]+classes+[HOME+'/workspace/tools/kotlinc/lib/kotlin-stdlib.jar'])
# merge linked.apk + classes.dex, stored resources.arsc
with zipfile.ZipFile(B+'/linked.apk') as zin, zipfile.ZipFile(B+'/unsigned.apk','w') as zout:
    for item in zin.infolist():
        data=zin.read(item.filename)
        ct=zipfile.ZIP_STORED if item.filename=='resources.arsc' else zipfile.ZIP_DEFLATED
        zout.writestr(zipfile.ZipInfo(item.filename),data,compress_type=ct)
    zout.write(B+'/classes.dex','classes.dex',compress_type=zipfile.ZIP_DEFLATED)
print('STORED resources.arsc OK')
run([BT+'/zipalign','-f','-p','4',B+'/unsigned.apk',B+'/aligned.apk'])
props={}
for line in open(PROJ+'/keys/key.properties'):
    if '=' in line: k,v=line.strip().split('=',1); props[k]=v
out=HOME+'/workspace/ArabicPath-v0.7.0.apk'
run([BT+'/apksigner','sign','--ks',PROJ+'/keys/arabic-path-release.jks','--ks-key-alias',props['keyAlias'],
     '--ks-pass','pass:'+props['storePassword'],'--key-pass','pass:'+props['keyPassword'],
     '--v1-signing-enabled','true','--v2-signing-enabled','true','--out',out,B+'/aligned.apk'])
print(run([BT+'/apksigner','verify','--verbose',out]).stdout)
run([BT+'/zipalign','-c','-p','4',out])
print(run([BT+'/aapt','dump','badging',out]).stdout)
print(run([BT+'/aapt','dump','permissions',out]).stdout)
print('APK:',out,os.path.getsize(out)//1024,'KB')
