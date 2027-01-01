import subprocess,sys,time,re
P='app.senda.launcher'
def r(c): x=subprocess.run(c,shell=True,capture_output=True,text=True); return (x.stdout+x.stderr).strip()
def sh(c): return r(f'adb shell "{c}"')
def ver(t):
    print('ARCHIVO',t,'| version',sh(f'dumpsys package {P} | grep -E \'versionName|firstInstall|lastUpdate\'').replace('\n',' '))
    print('ARCHIVO',t,'|',sh(f'ls -lai /data/data/{P} /data/data/{P}/shared_prefs').replace('\n',' ; '))
def ajustes(): return sh(f'cat /data/data/{P}/shared_prefs/senda_settings.xml'), sh(f'cat /data/data/{P}/shared_prefs/senda.xml')
def home(): sh('input keyevent HOME'); time.sleep(5)
r('adb root; sleep 3; adb wait-for-device')
for a,b in (('24','25'),('25','25'),('25','26')):
    c=f'{a} a {b}'
    r(f'adb uninstall {P}'); print('ARCHIVO',c,r(f'adb install /tmp/r/{a}.apk')[-60:]); sh(f'cmd package set-home-activity {P}/.MainActivity'); home()
    # marca propia escrita por fuera, con Senda parada
    sh(f'am force-stop {P}; cd /data/data/{P}/shared_prefs; sed -i \'s#</map>#<string name=\\"marca\\">x</string></map>#\' senda.xml; grep -q favorites_seeded senda.xml && echo ok'); 
    sh(f'u=\\$(stat -c %u /data/data/{P}); chown \\$u:\\$u /data/data/{P}/shared_prefs/*; restorecon -R /data/data/{P}/shared_prefs'); home()
    antes=ajustes(); ver(c+' antes'); sh('logcat -c')
    print('ARCHIVO',c,r(f'adb install -r /tmp/r/{b}.apk')[-60:]); time.sleep(3); home(); d=ajustes(); ver(c+' después')
    print('CHECK','BIEN' if 'marca' in antes[1] else 'MAL',c,'marca puesta'); print('CHECK','BIEN' if 'marca' in d[1] else 'MAL',c,'conserva los datos')
    for l in sh(f'logcat -d | grep -iE \'installd|SharedPref|{P}.*(clear|delet|destroy)|Package.*senda|avc.*senda\' | tail -25').splitlines(): print('ARCHIVO log',l[:230])
