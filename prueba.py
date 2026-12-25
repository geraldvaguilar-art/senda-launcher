import subprocess, sys, re, time, io, base64, xml.etree.ElementTree as ET, traceback
from PIL import Image
API=sys.argv[1]; P='app.senda.launcher'
def sh(c,b=False):
    r=subprocess.run(['adb','shell',c],capture_output=True); return r.stdout if b else r.stdout.decode(errors='replace')
n=0
def shot(name):
    global n; n+=1; time.sleep(1.2)
    d=subprocess.run(['adb','exec-out','screencap','-p'],capture_output=True).stdout
    im=Image.open(io.BytesIO(d)).convert('RGB'); im.thumbnail((400,900)); o=io.BytesIO(); im.save(o,'JPEG',quality=75)
    print(f'IMG a{API}{sys.argv[2]}_{n:02d}_{name}.jpg '+base64.b64encode(o.getvalue()).decode(),flush=True)
def nodes():
    for _ in range(4):
        sh('uiautomator dump /sdcard/d.xml'); x=sh('cat /sdcard/d.xml')
        try:
            r=ET.fromstring(x[x.index('<?xml'):])
            def fix(e,b):
                for c in e:
                    if c.get('bounds')=='[0,0][0,0]': c.set('bounds',b)
                    fix(c,c.get('bounds'))
            fix(r,'[0,0][0,0]'); return list(r.iter('node'))
        except Exception: time.sleep(1)
    return []
def box(e): return list(map(int,re.findall(r'-?\d+',e.get('bounds'))))
def find(t,exact=True):
    for e in nodes():
        for k in ('text','content-desc'):
            v=e.get(k) or ''
            if v.lower()==t.lower() or (not exact and t.lower() in v.lower()): return e
def tap(t,exact=True,tries=6):
    for _ in range(tries):
        e=find(t,exact)
        if e is not None:
            a,b,c,d=box(e); sh(f'input tap {(a+c)//2} {(b+d)//2}'); time.sleep(1.2); return True
        time.sleep(1)
    print('NO ENCONTRADO',t,[ (e.get('text') or e.get('content-desc')) for e in nodes() if e.get('text') or e.get('content-desc')]); return False
def press(x,y): sh(f'input swipe {x} {y} {x} {y} 900'); time.sleep(1.2)
def state(m): print('ESTADO',m,sh(f'run-as {P} cat shared_prefs/senda_widgets.xml').replace('\n',' '),flush=True)
def top(): return sh('dumpsys activity activities | grep -m2 -i resumed').strip()
W,H=map(int,re.findall(r'(\d+)x(\d+)',sh('wm size'))[-1])
def customize():
    sh('input keyevent HOME'); time.sleep(1.5)
    tap('Mantén presionado', False, 1) if False else None
    press(W//2,int(H*.08))
    time.sleep(1.5)
def picker():
    customize(); tap('Widgets'); time.sleep(1); tap('Agregar un widget de una app'); time.sleep(3)
EN={'Próximo evento del calendario':'Next calendar event','Personalizar':'customize','Ahora no':'Not now','Agregar un widget de una app':'Add a widget from an app','Elegir widget':'Choose a widget','Quitar widget':'Remove widget','Ajustes del widget':'Widget settings','Listo':'Done','Bajar':'Move down'}
if int(API)<33:
    f0=find; find=lambda t,exact=True: f0(EN.get(t,t),exact)
def texts(): return [e.get('text') or e.get('content-desc') for e in nodes() if e.get('text') or e.get('content-desc')]
def allow():
    for w in ('Crear','Create','Create widget'):
        if find(w) is not None:
            cb=[x for x in nodes() if x.get('checkable')=='true']
            if cb: a,b,c,d=box(cb[0]); sh(f'input tap {(a+c)//2} {(b+d)//2}')
            tap(w); time.sleep(3); return
def first():
    s=[e for e in nodes() if re.match(r'\d+ × \d+$',e.get('text') or '')]
    if not s: print('NO ENCONTRADO tamaños',texts()); return
    a,b,c,d=box(s[0]); sh(f'input tap {(a+c)//2} {b-40}'); time.sleep(3)
def center(t):
    a,b,c,d=box(find(t)); return (a+c)//2,(b+d)//2

EN.update({'Todas las apps':'All apps','Volver al inicio':'Back to home','Ver':'See it','Modo sencillo':'Simple mode','Activar el modo sencillo':'Use the simple mode','Bloquear cambios':'Lock changes','Fondo claro':'Light background','Botón «Todas las apps»':'“All apps” button','Ajustes':'Settings','persona mayor':'older person','Guardar una copia':'Save a backup','Restaurar una copia':'Restore a backup','Elegir archivo':'Choose file','Apps en el inicio':'Apps on the home screen','GUARDAR':'SAVE','Atrás':'Back','Sigue presionando…':'Keep holding…','Más':'More'})
def ok(m,c,extra=''): print('CHECK','BIEN' if c else 'MAL',m,extra if not c else '',flush=True)
def see(t,exact=True): return find(t,exact) is not None
def pref(f): return sh(f'run-as {P} cat shared_prefs/{f}.xml')
def home(): sh('input keyevent HOME'); time.sleep(1.8)
def hold(ms):
    r=re.search(r'cutout|',''); sh(f'input swipe {int(W*.3)} {CY} {int(W*.3)} {CY} {ms}'); time.sleep(1.5)
def scrollto(t):
    for _ in range(10):
        e=find(t,False)
        if e is not None and box(e)[3]<H*.8: return True
        sh(f'input swipe {W//2} {int(H*.75)} {W//2} {int(H*.4)} 500'); time.sleep(.6)
    print('NO ENCONTRADO',t,texts()); return False
def clockbox():
    global CY
    e=[x for x in nodes() if re.match(r'\d+:\d\d$',x.get('text') or '')]
    a,b,c,d=box(e[0]); CY=(b+d)//2; return e[0]
def fresh():
    sh(f'pm clear {P}')
    if int(API)>=33: sh(f'cmd locale set-app-locales {P} --locales es')
    sh(f'cmd package set-home-activity {P}/.MainActivity'); home(); time.sleep(4)
try:
    subprocess.run('adb root; sleep 3; adb wait-for-device; adb install -r app/build/outputs/apk/debug/*.apk',shell=True,capture_output=True)
    sh('settings put global window_animation_scale 0; settings put global transition_animation_scale 0; settings put system time_12_24 24'); sh('logcat -c')
    fresh()
    if sys.argv[2]=='uso':
        ok('aviso en instalación nueva',see('persona mayor',False),texts()); shot('bienvenida')
        antes_f=pref('senda'); customize(); tap('Reloj' if int(API)>=33 else 'Clock'); time.sleep(1); shot('relojes'); sh('input keyevent BACK'); home()
        antes=pref('senda_settings')
        tap('Ver'); shot('ajustes'); t=texts(); ok('favoritas ya elegidas',see('Apps en el inicio (4',False) or see('Apps en el inicio (3',False) or see('Apps en el inicio (2',False),t)
        tap('Activar el modo sencillo'); time.sleep(1); ok('cambia de una vez',see('Todas las apps') and not see('Fondo claro'),texts()); shot('inicio')
        clockbox(); ok('sin botón de ajustes',not see('Modo sencillo'),texts())
        hold(3000); ok('3 segundos no abre',not see('Fondo claro'),texts())
        press(W//2,int(H*.5)); ok('mantener una app no abre menú ni ajustes',not see('Fondo claro')); home()
        tap('Todas las apps'); ok('lista completa',see('Volver al inicio')); shot('todas'); tap('Volver al inicio'); ok('vuelve',see('Todas las apps') and not see('Volver al inicio'))
        tap('Todas las apps'); home(); ok('botón de inicio vuelve',not see('Volver al inicio'))
        tap('Todas las apps'); sh('input keyevent BACK'); time.sleep(1); ok('atrás vuelve',not see('Volver al inicio'))
        e=[x for x in nodes() if (x.get('text') or '') not in ('','Todas las apps','All apps') and box(x)[1]>H*.3 and box(x)[3]<H*.85]; n0=e[0].get('text'); tap(n0); time.sleep(3); ok('abre '+n0,P not in top(),top()); home()
        sh(f'input swipe {W//2} {int(H*.6)} {W//2} {int(H*.2)} 300'); time.sleep(1); ok('deslizar no cambia de pantalla',see('Todas las apps') and not see('Volver al inicio')); home()
        hold(5700); ok('5 segundos abre ajustes',see('Fondo claro'),texts())
        tap('Fondo claro'); tap('Bloquear cambios'); home(); shot('claro'); ok('botón de ajustes al desbloquear',see('Modo sencillo'),texts())
        tap('Modo sencillo'); tap('Botón «Todas las apps»'); home(); ok('sin todas las apps',not see('Todas las apps'),texts())
        tap('Modo sencillo'); tap('Botón «Todas las apps»')
        for _ in range(3): sh(f'input swipe {W//2} {int(H*.8)} {W//2} {int(H*.3)} 500'); time.sleep(.6)
        for _ in range(9):
            cb=[x for x in nodes() if x.get('checkable')=='true' and x.get('checked')=='false' and box(x)[0]>W*.7 and box(x)[3]<H*.9]
            if not cb: break
            a,b,c,d=box(cb[0]); sh(f'input tap {(a+c)//2} {(b+d)//2}'); time.sleep(.8)
            if len(__import__('json').loads(__import__('html').unescape(re.search(r'name="mode">(.*?)</string>',pref('senda_simple'))[1])).get('apps',[]))>=6:
                sh(f'input tap {(a+c)//2} {(b+d)//2+150}'); time.sleep(.8)
        m=__import__('json').loads(__import__('html').unescape(re.search(r'name="mode">(.*?)</string>',pref('senda_simple'))[1])); ok('máximo seis',len(m['apps'])==6,m)
        home(); shot('seis')
        sh('settings put system time_12_24 12; settings put system font_scale 1.5'); sh('wm size 720x1280; wm density 320'); time.sleep(3); home(); time.sleep(2); shot('chico12h')
        sh('wm size reset; wm density reset; settings put system font_scale 1.0; settings put system time_12_24 24'); time.sleep(3); home()
        sh(f'am force-stop {P}'); home(); time.sleep(3); ok('sigue tras reiniciar',see('Todas las apps') and see('Modo sencillo'),texts())
        tap('Modo sencillo'); tap('Activar el modo sencillo'); time.sleep(1.5); shot('normal'); ok('inicio normal igual',pref('senda_settings')==antes and pref('senda')==antes_f,(antes,pref('senda_settings'),antes_f,pref('senda'))); ok('sin aviso tras usarlo',not see('persona mayor',False))
        customize(); tap('Más'); time.sleep(1); ok('está en Ajustes',scrollto('Modo sencillo')); tap('Modo sencillo'); ok('abre desde Ajustes',see('Fondo claro')); sh('input keyevent BACK'); time.sleep(1); ok('atrás va a Ajustes',see('Ajustes'),texts())
    else:
        # Quien actualiza ya tiene favoritas guardadas: no debe salir el aviso.
        time.sleep(1); sh(f'run-as {P} rm shared_prefs/senda_simple.xml; am force-stop {P}'); home(); time.sleep(3); ok('sin aviso al actualizar',not see('persona mayor',False),texts())
        fresh(); 
        for _ in range(2):
            if see('persona mayor',False): tap('Ahora no',tries=1)
        time.sleep(1); ok('Ahora no lo quita',not see('persona mayor',False)); sh(f'am force-stop {P}'); home(); time.sleep(3); ok('no vuelve a salir',not see('persona mayor',False))
        def menu(): customize(); tap('Más'); time.sleep(1)
        menu(); scrollto('Modo sencillo'); tap('Modo sencillo'); tap('Fondo claro'); tap('Activar el modo sencillo'); home(); clockbox(); hold(5700); tap('Activar el modo sencillo'); time.sleep(1)
        d0='/sdcard'; fav=[x for x in __import__('html').unescape(re.search(r'name="favorites">(.*?)</string>',pref('senda'),re.S)[1]).split('\n') if x]
        f=[d0+'/x.json']; j={'app':'senda','version':1,'settings':{},'favorites':fav,'apps':{},'simple':{'light':True}}
        def restore(tag):
            menu(); scrollto('Restaurar una copia'); tap('Restaurar una copia'); tap('Elegir archivo'); time.sleep(4)
            if not see(tag,False): print('SELECTOR2',texts())
            e=[x for x in nodes() if x.get('text')==tag]; shot('selector'); a,b,c,d=box(e[0]); sh(f'input tap {(a+c)//2} {(b+d)//2}'); time.sleep(4)
        import json
        j['simple']['enabled']=True; j['settings']['left_handed']=True; open('/tmp/on.json','w').write(json.dumps(j)); viejo=dict(j); del viejo['simple']; open('/tmp/v.json','w').write(json.dumps(viejo))
        d0=f[0].rsplit('/',1)[0]
        subprocess.run('adb push /tmp/v.json /data/local/tmp/v; adb push /tmp/on.json /data/local/tmp/on',shell=True,capture_output=True)
        print('ARCHIVO',sh(f'cat /data/local/tmp/v > {d0}/viejo.xml; cat /data/local/tmp/on > {d0}/activo.xml; content call --uri content://media --method scan_volume --arg external_primary; ls -l {d0}/*.xml').replace('\n',' ; '))
        time.sleep(2); s0=pref('senda_simple'); restore('viejo.xml'); ok('se restauró de verdad','name="left_handed" value="true"' in pref('senda_settings'),texts()); ok('copia vieja no lo toca',pref('senda_simple')==s0,texts())
        home(); restore('activo.xml'); home(); ok('copia lo activa',see('Todas las apps') and '"enabled":true' in __import__('html').unescape(pref('senda_simple')),texts()); shot('restaurado')
except Exception: traceback.print_exc(); shot('error'); print('NO ENCONTRADO final',texts())
log=sh('logcat -d -v brief'); i=log.find('FATAL EXCEPTION'); print('FALLOS', 'ninguno' if i<0 else log[i-100:i+3500])
