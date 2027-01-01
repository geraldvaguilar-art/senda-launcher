import subprocess, sys, re, time, io, base64, xml.etree.ElementTree as ET, traceback
from PIL import Image
API=sys.argv[1]; P='app.senda.launcher'
def sh(c,b=False):
    r=subprocess.run(['adb','shell',c],capture_output=True); return r.stdout if b else r.stdout.decode(errors='replace')
n=0
def shot(name,big=False):
    global n; n+=1; time.sleep(1.2)
    d=subprocess.run(['adb','exec-out','screencap','-p'],capture_output=True).stdout
    im=Image.open(io.BytesIO(d)).convert('RGB'); im.thumbnail((1080,2340) if big else (400,900)); o=io.BytesIO(); im.save(o,'JPEG',quality=75)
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
def tema(t):
    e=find(t)
    if e is None: print('NO ENCONTRADO tema',t,texts()); return
    a,b,c,d=box(e); sh(f'input tap {(a+c)//2} {b-300}'); time.sleep(1.5)
def press(x,y): sh(f'input swipe {x} {y} {x} {y} 900'); time.sleep(1.2)
def state(m): print('ESTADO',m,sh(f'sh /data/local/tmp/como {P} cat shared_prefs/senda_widgets.xml').replace('\n',' '),flush=True)
def top(): return sh('dumpsys activity activities | grep -m2 -i resumed').strip()
W,H=map(int,re.findall(r'(\d+)x(\d+)',sh('wm size'))[-1])
def customize():
    sh('input keyevent HOME'); time.sleep(1.5)
    for _ in range(4):
        press(W//2,int(H*.08)); time.sleep(1)
        if see('Iconos'): break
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

EN.update({'Por el modo oscuro del teléfono':'By the dark mode of the phone','Senda al atardecer':'Senda sunset','Claro de día y oscuro de noche':'Light by day, dark by night','Senda nocturna':'Senda night','Senda costera':'Senda coast','Azul noche':'Night blue','Azul mar':'Sea blue','Verde':'Green','Originales':'Original','Dibujos de línea a color':'Colored line drawings','Todas las apps':'All apps','Volver al inicio':'Back to home','Ver':'See it','Modo sencillo':'Simple mode','Activar el modo sencillo':'Use the simple mode','Bloquear cambios':'Lock changes','Claro':'Light','Tu fondo de pantalla':'Your wallpaper','Alto contraste':'High contrast','Amarilla':'Yellow','Muy grande':'Bigger','Enorme':'Huge','Temas':'Themes','Reloj':'Clock','Iconos':'Icons','Del tema':'From the theme','Alternos':'Alternating','Temáticos invertidos':'Themed, inverted','Botón «Todas las apps»':'“All apps” button','Ajustes':'Settings','Color':'Color','persona mayor':'older person','Guardar una copia':'Save a backup','Restaurar una copia':'Restore a backup','Elegir archivo':'Choose file','Apps en el inicio':'Apps on the home screen','GUARDAR':'SAVE','Atrás':'Back','Sigue presionando…':'Keep holding…','Más':'More'})
def ok(m,c,extra=''): print('CHECK','BIEN' if c else 'MAL',m,extra if not c else '',flush=True)
def see(t,exact=True): return find(t,exact) is not None
def pref(f): return sh(f'sh /data/local/tmp/como {P} cat shared_prefs/{f}.xml')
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
EN.update({'Burbuja':'Bubble','¿Qué fondo de pantalla quieres?':'Which wallpaper do you want?','Mi imagen actual':'My current one','La de Senda':'Senda\'s','Agregar apps':'Add apps','Quitar esta fila':'Hide this row','Senda clara':'Senda light','La del tema':'The one of the theme','Continuar':'Continue','Imagen de fondo':'Wallpaper picture','Dibujos de línea a color':'Colored line drawings','Configuración':'Settings'})
def fresh(ask=False):
    fresh0(); time.sleep(2)
    if not ask and see('Mi imagen actual'): tap('Mi imagen actual')
def fresh0():
    sh(f'pm clear {P}')
    if int(API)>=33: sh(f'cmd locale set-app-locales {P} --locales es')
    sh(f'cmd package set-home-activity {P}/.MainActivity'); home(); time.sleep(4)
try:
    subprocess.run('adb root; sleep 3; adb wait-for-device; adb push como /data/local/tmp/como; adb install -r app/build/outputs/apk/release/*.apk',shell=True,capture_output=True)
    sh('settings put global window_animation_scale 0; settings put global transition_animation_scale 0; settings put system time_12_24 24'); sh('logcat -c')
    fresh()
    PARTE=sys.argv[2]
    def idioma_sistema(tag):
        print('ARCHIVO locale',sh(f'CLASSPATH=/data/local/tmp/classes.dex app_process / SetLocale {tag} 2>&1')); time.sleep(8)
    def preparar_idioma():
        import os,glob
        os.makedirs('/tmp/loc/out',exist_ok=True)
        open('/tmp/loc/SetLocale.java','w').write('import android.os.LocaleList;public class SetLocale{public static void main(String[] a)throws Exception{Class.forName("com.android.internal.app.LocalePicker").getMethod("updateLocales",LocaleList.class).invoke(null,LocaleList.forLanguageTags(a[0]));System.out.println("ok "+a[0]);}}')
        h=os.environ['ANDROID_HOME']; jar=sorted(glob.glob(h+'/platforms/*/android.jar'))[-1]; d8=sorted(glob.glob(h+'/build-tools/*/d8'))[-1]
        r=subprocess.run(f'cd /tmp/loc && javac -source 8 -target 8 -cp {jar} -d out SetLocale.java && {d8} --output . out/SetLocale.class && adb push classes.dex /data/local/tmp/classes.dex',shell=True,capture_output=True,text=True); print('ARCHIVO dex',r.returncode,r.stderr[-800:])
    def sin_idioma_propio():
        if int(API)>=33: sh(f"cmd locale set-app-locales {P} --locales ''")
    def arriba():
        sh(f'input swipe {W//2} {int(H*.75)} {W//2} {int(H*.25)} 250'); time.sleep(2)
    def ajustes_guardados(): return re.sub(r'\s+',' ',pref('senda_settings'))
    def favs(): return [x for x in __import__('html').unescape((re.search(r'name="favorites">(.*?)</string>',pref('senda'),re.S) or [0,''])[1]).split('\n') if x]
    if PARTE=='actualiza':
        A='apksigner=$(ls -d $ANDROID_HOME/build-tools/*/apksigner | sort -V | tail -1); for f in /tmp/old.apk app/build/outputs/apk/release/*.apk; do $apksigner verify --print-certs $f | grep SHA-256 | head -1; done; adb install -r app/build/outputs/apk/release/*.apk'
        def limpio(): sh('settings put global sysui_demo_allowed 1; am broadcast -a com.android.systemui.demo -e command enter; am broadcast -a com.android.systemui.demo -e command clock -e hhmm 1000; am broadcast -a com.android.systemui.demo -e command notifications -e visible false')
        for caso in ('sin tocar nada','con ajustes propios'):
            print('ARCHIVO',subprocess.run(f'adb uninstall {P}; adb install /tmp/old.apk',shell=True,capture_output=True,text=True).stdout.replace('\n',' ')); fresh(); limpio()
            for _ in range(3):
                if see('Ahora no'): tap('Ahora no')
            if caso!='sin tocar nada':
                customize(); tap('Temas'); time.sleep(1); [(sh(f'input swipe {int(W*.8)} {int(H*.55)} {int(W*.3)} {int(H*.55)} 600'),time.sleep(1.5)) for _ in range(6) if not see('Original')]; tema('Original'); time.sleep(1); sh('input keyevent BACK'); home()
            home(); a=(ajustes_guardados(),favs()); ok(caso+': preparado',('name="icon_style">Senda<' in a[0])==(caso=='sin tocar nada'),a); ta=texts(); shot('antes',True)
            r=subprocess.run(A,shell=True,capture_output=True,text=True); print('ARCHIVO',(r.stdout+r.stderr).replace('\n',' ')); sh(f'cmd package set-home-activity {P}/.MainActivity'); home(); time.sleep(4)
            tb=texts(); shot('despues',True); ok(caso+': versión nueva','1.0.27' in sh(f'dumpsys package {P} | grep versionName')); ok(caso+': sin pregunta',not see('Mi imagen actual'),tb)
            ok(caso+': mismos ajustes y favoritas',a==(ajustes_guardados(),favs()),(a,ajustes_guardados(),favs()))
            q=lambda t:[x for x in t if not re.search(r'\d',x)]; ok(caso+': misma pantalla',q(ta)==q(tb),(ta,tb)); print('ARCHIVO guardado',caso,a)
        sh(f'pm clear {P}')
    elif PARTE=='accesos':
        for _ in range(3):
            if see('Ahora no'): tap('Ahora no')
        def menu_de(t):
            x,y=center(t); press(x,y); time.sleep(1.5); return texts()
        arriba(); t=menu_de('Chrome'); shot('menu_chrome',True); print('ARCHIVO menú',t); nueva=[x for x in t if re.search(r'pestaña|tab',x,re.I)]; ok('salen accesos de Chrome',bool(nueva),t)
        if nueva:
            tap(nueva[0]); time.sleep(5); ok('el acceso abre Chrome','com.android.chrome' in top(),top())
        home(); t=menu_de('Chrome') if see('Chrome') else []; shot('menu_inicio',True); ok('el menú sigue completo',any('inicio' in x.lower() or 'home' in x.lower() for x in t) and any(x in t for x in ('Desinstalar','Uninstall')),t); sh('input keyevent BACK'); home()
        home(); t=menu_de('Ajustes' if int(API)>=33 else 'Settings'); shot('menu_ajustes',True); print('ARCHIVO ajustes',t); sh('input keyevent BACK'); home()
        # sin ser el inicio predeterminado, el menú abre igual pero sin accesos
        otros=[x for x in sh('cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME').split() if '/' in x and P not in x]; print('ARCHIVO otros inicios',otros)
        lan=[x for x in otros if 'launcher' in x.lower()]
        if lan:
            sh(f'cmd package set-home-activity {lan[0]}'); time.sleep(2); sh(f'am start -n {P}/.MainActivity'); time.sleep(3); t=menu_de('Chrome'); shot('menu_sin_permiso'); ok('menú abre sin ser el predeterminado',any(x in t for x in ('Desinstalar','Uninstall')) and not any(re.search(r'pestaña nueva|nueva pestaña|new tab',x,re.I) for x in t),t)
    elif PARTE=='auto':
        for _ in range(3):
            if see('Ahora no'): tap('Ahora no')
        v=lambda k:(re.search(rf'name="{k}"(?: value="([^"]*)"|>([^<]*)<)',pref('senda_settings')) or [0,None,None]); val=lambda k:(lambda m:m[1] or m[2])(v(k))
        sh('cmd uimode night no'); time.sleep(2)
        def abre_temas():
            customize(); tap('Temas'); time.sleep(1.5)
        def baja():
            for _ in range(3): sh(f'input swipe {W//2} {int(H*.8)} {W//2} {int(H*.5)} 300'); time.sleep(.5)
        customize(); tap('Iconos'); time.sleep(1.5); tap('Dibujos de línea a color'); time.sleep(1); home(); antes={k:val(k) for k in ('icon_style','accent_argb','text_color','dimming','clock_style','icon_tint','label_weight')}
        fondo=sh('dumpsys wallpaper | grep -m3 -i -E "mName|mCropHint|name="')
        abre_temas(); shot('temas',True); ok('está el interruptor',see('Claro de día y oscuro de noche'),texts()); tap('Claro de día y oscuro de noche'); time.sleep(2); baja()
        def hora(t):
            d=t-time.gmtime().tm_hour; d=d+24 if d<-12 else d-24 if d>12 else d
            sh(f"service call alarm 3 s16 Etc/GMT{'-' if d>=0 else '+'}{abs(d)}"); time.sleep(4); print('ARCHIVO hora',t,sh('date'),val('auto_dark'))
        zona=sh('getprop persist.sys.timezone').strip()
        sh('cmd uimode night yes'); time.sleep(2); hora(12); ok('por hora: clara a mediodía con el teléfono en oscuro',val('auto_dark')=='false'); shot('hora_dia',True)
        hora(21); ok('por hora: oscura a las 21',val('auto_dark')=='true'); sh('cmd uimode night no'); time.sleep(2); ok('por hora: no sigue al teléfono',val('auto_dark')=='true'); home(); shot('hora_noche',True)
        hora(6); ok('por hora: clara a las 6',val('auto_dark')=='false'); hora(18); ok('por hora: oscura a las 18',val('auto_dark')=='true'); sh(f'service call alarm 3 s16 {zona}'); time.sleep(3)
        abre_temas(); baja(); tap('Por el modo oscuro del teléfono'); time.sleep(2); shot('temas_auto',True); ok('sin opciones de fondo',not see('La del tema'),texts()); home(); time.sleep(1); shot('dia',True); ok('de día: clara',(val('auto_theme'),val('auto_dark'),val('text_color'))==('true','false','Green'),pref('senda_settings')); arriba(); shot('dia_lista',True); home()
        sh('cmd uimode night yes'); time.sleep(3); shot('noche',True); ok('cambia con Senda abierta',(val('auto_dark'),val('text_color'),val('icon_tint'))==('true','White','Night'),pref('senda_settings')); ok('queda como tema completo',val('label_weight')=='Normal')
        arriba(); shot('noche_lista',True); home()
        sh('am start -a android.settings.SETTINGS'); time.sleep(3); sh('cmd uimode night no'); time.sleep(3); home(); time.sleep(1); shot('dia2'); ok('cambia estando en otra app',val('text_color')=='Green',val('text_color'))
        sh('cmd uimode night yes'); sh(f'am force-stop {P}'); home(); time.sleep(4); shot('noche2'); ok('cambia tras reiniciar',val('text_color')=='White',val('text_color'))
        customize(); tap('Iconos'); time.sleep(1.5); tap('Originales'); time.sleep(1); home(); sh('cmd uimode night no'); time.sleep(3); ok('respeta los iconos que elegí',(val('icon_style'),val('text_color'))==('Default','Green'),val('icon_style')); shot('dia_originales')
        ok('no toca el fondo del teléfono',fondo==sh('dumpsys wallpaper | grep -m3 -i -E "mName|mCropHint|name="'))
        abre_temas(); baja(); tap('Claro de día y oscuro de noche'); time.sleep(2); home(); shot('apagado',True); despues={k:val(k) for k in antes}; ok('al apagar vuelve lo de antes',antes==despues and val('auto_theme')=='false',(antes,despues))
        sh('cmd uimode night yes'); time.sleep(3); ok('apagado no cambia',{k:val(k) for k in antes}==antes); sh('cmd uimode night no')
        abre_temas(); tap('Claro de día y oscuro de noche'); time.sleep(1.5); sh(f'input swipe {int(W*.8)} {int(H*.45)} {int(W*.2)} {int(H*.45)} 600'); time.sleep(1.5)
        for _ in range(4):
            if see('Senda al atardecer'): break
            sh(f'input swipe {int(W*.8)} {int(H*.45)} {int(W*.35)} {int(H*.45)} 600'); time.sleep(1.5)
        shot('temas_atardecer',True); tema('Senda al atardecer'); time.sleep(1); ok('elegir un tema lo apaga',(val('auto_theme'),val('icon_tint'))==('false','Sunset'),pref('senda_settings')); baja(); ok('vuelven las opciones de fondo',see('La del tema'),texts())
        tap('La del tema'); tap('Continuar'); time.sleep(5)
        for x in ('Set wallpaper','Fijar fondo de pantalla','Establecer fondo de pantalla','Definir fondo de pantalla','Usar como fondo de pantalla'):
            if see(x): tap(x); time.sleep(3); break
        for x in ('Home screen','Pantalla principal','Pantalla de inicio'):
            if see(x): tap(x); time.sleep(4); break
        home(); time.sleep(3); shot('atardecer',True); arriba(); shot('atardecer_lista',True); home(); customize(); tap('Iconos'); time.sleep(1.5); shot('tintes',True)
    elif PARTE=='temas':
        sh('settings put global sysui_demo_allowed 1; am broadcast -a com.android.systemui.demo -e command enter; am broadcast -a com.android.systemui.demo -e command clock -e hhmm 1000; am broadcast -a com.android.systemui.demo -e command notifications -e visible false')
        for _ in range(3):
            if see('Ahora no'): tap('Ahora no')
        for cual,t,tinte in (('noche','Senda nocturna','Night'),('costa','Senda costera','Coast')):
            customize(); tap('Temas'); time.sleep(1.5)
            for _ in range(3):
                if see(t): break
                sh(f'input swipe {int(W*.8)} {int(H*.6)} {int(W*.35)} {int(H*.6)} 600'); time.sleep(1.5)
            shot('temas_'+cual,True); tema(t); time.sleep(1)
            for _ in range(3): sh(f'input swipe {W//2} {int(H*.8)} {W//2} {int(H*.5)} 300'); time.sleep(.5)
            tap('La del tema'); tap('Continuar'); time.sleep(5); ok(cual+': abre el sistema',P+'/' not in top(),top())
            for x in ('Set wallpaper','Fijar fondo de pantalla','Establecer fondo de pantalla','Definir fondo de pantalla','Usar como fondo de pantalla'):
                if see(x): tap(x); time.sleep(3); break
            for x in ('Home screen','Pantalla principal','Pantalla de inicio'):
                if see(x): tap(x); time.sleep(4); break
            home(); time.sleep(3); shot('inicio_'+cual,True); ok(cual+': tinte guardado',f'name="icon_tint">{tinte}<' in pref('senda_settings'),pref('senda_settings'))
            arriba(); shot('lista_'+cual,True); sh(f'am force-stop {P}'); home(); time.sleep(4); ok(cual+': sigue tras reiniciar',f'name="icon_tint">{tinte}<' in pref('senda_settings'))
        customize(); tap('Iconos'); time.sleep(1.5); ok('chips de color',see('Azul noche') and see('Azul mar') and see('Verde'),texts()); shot('iconos_tinte',True); tap('Verde'); time.sleep(1); ok('verde guardado','name="icon_tint">Forest<' in pref('senda_settings')); home()
    elif PARTE=='recorrer':
        for _ in range(3):
            if see('Ahora no'): tap('Ahora no')
        def vivo(paso):
            f=sh('logcat -d -b crash | grep -A12 "FATAL EXCEPTION"'); sh('logcat -c -b crash')
            if P in f: ok('sin cierre en: '+paso,False,' | '.join(f.split('\n')[:14])[:1500])
        vistos=set()
        for hoja in ('Temas','Widgets','Reloj','Fuente','Color','Iconos'):
            customize(); tap(hoja if int(API)>=33 else {'Temas':'Themes','Widgets':'Widgets','Reloj':'Clock','Fuente':'Font','Color':'Color','Iconos':'Icons'}[hoja]); time.sleep(1.5); vivo('abrir '+hoja)
            for vuelta in range(3):
                for e in [x for x in nodes() if x.get('clickable')=='true' or x.get('checkable')=='true']:
                    a,b,c,d=box(e)
                    if b<H*.2 or d>H*.95 or (hoja,a,b,vuelta) in vistos: continue
                    vistos.add((hoja,a,b,vuelta)); sh(f'input tap {(a+c)//2} {(b+d)//2}'); time.sleep(.9); vivo(f'{hoja} {a},{b} vuelta {vuelta}')
                    if P+'/' not in top(): sh('input keyevent BACK'); time.sleep(1); 
                sh(f'input swipe {W//2} {int(H*.8)} {W//2} {int(H*.4)} 400'); time.sleep(1)
            shot('hoja_'+hoja); home()
        arriba(); hechas=set()
        for _ in range(8):
            for x in nodes():
                t=x.get('text') or ''
                if len(t)<2 or t in hechas: continue
                hechas.add(t); a,b,c,d=box(x)
                if b<H*.1 or d>H*.9: hechas.discard(t); continue
                press((a+c)//2,(b+d)//2); time.sleep(.8); m=texts(); vivo('menú de '+t); print('ARCHIVO menú',t,m[:5]); sh('input keyevent BACK'); time.sleep(.6)
                if not see(t): arriba()
            sh(f'input swipe {W//3} {int(H*.8)} {W//3} {int(H*.35)} 900'); time.sleep(1)
        ok('recorrido',True)
    elif PARTE in ('gesto','gesto25'):
        print('ARCHIVO versión',sh(f'dumpsys package {P} | grep versionName').strip())
        for _ in range(3):
            if see('Ahora no'): tap('Ahora no')
        print('ARCHIVO gestos',sh('cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.gestural; settings get secure navigation_mode')); time.sleep(4); home(); time.sleep(2)
        def caida():
            f=sh('logcat -d -b crash'); sh('logcat -c -b crash'); i=f.find('FATAL EXCEPTION'); return f[i:i+3000] if i>=0 else ''
        for caso,gesto in (('boton','input keyevent BACK'),('gesto corto',f'input swipe 2 {int(H*.45)} {int(W*.4)} {int(H*.45)} 120'),('gesto lento',f'input swipe 2 {int(H*.45)} {int(W*.55)} {int(H*.45)} 900'),('gesto derecho',f'input swipe {W-2} {int(H*.45)} {int(W*.5)} {int(H*.45)} 500'),('gesto sobre el menu',f'input swipe 2 {int(H*.3)} {int(W*.5)} {int(H*.3)} 300')):
            for lugar in ('inicio','lista'):
                home()
                if lugar=='lista': arriba()
                if not see('Chrome'): print('ARCHIVO sin Chrome',texts()); continue
                x,y=center('Chrome'); press(x,y); time.sleep(1); m=texts(); ab=any(re.search('nicio|home',t,re.I) for t in m); 
                if caso=='gesto lento' and lugar=='inicio': shot('menu',True)
                sh(gesto); time.sleep(2); f=caida(); ok(f'{caso} en {lugar} (menú {ab})',not f,f)
                cerr=not see('Información de la app') and not see('App info'); ok(f'{caso} en {lugar}: menú cerrado',cerr)
                if f: print('ARCHIVO PILA',f.replace('\n',' ~ ')[:3000]); time.sleep(3)
                if see('Siempre') or see('Always'): tap('Senda'); tap('Siempre' if see('Siempre') else 'Always'); time.sleep(3)
        for hoja in ('Temas','Widgets','Iconos','Reloj'):
            for caso,gesto in (('corto',f'input swipe 2 {int(H*.45)} {int(W*.4)} {int(H*.45)} 120'),('sobre la hoja',f'input swipe 2 {int(H*.75)} {int(W*.5)} {int(H*.75)} 400')):
                customize(); tap(hoja); time.sleep(1.5); sh(gesto); time.sleep(2); f=caida(); ok(f'hoja {hoja}, gesto {caso}',not f,f); ok(f'hoja {hoja}, gesto {caso}: se cierra',find('Drag handle') is None and find('Controlador de arrastre') is None,texts())
                if f: print('ARCHIVO PILA',f.replace('\n',' ~ ')[:1500]); time.sleep(3)
        for lugar,gesto in (('lista',f'input swipe 2 {int(H*.45)} {int(W*.4)} {int(H*.45)} 200'),):
            home(); arriba(); sh(gesto); time.sleep(2); ok('atrás desde la lista vuelve al inicio',see('Todas las apps') or see('All apps'),texts()); ok('sin cierre',not caida())
        home(); press(*center('Chrome')); time.sleep(1); tap('Información de la app' if see('Información de la app') else 'App info'); time.sleep(3); sh(f'input swipe 2 {int(H*.45)} {int(W*.5)} {int(H*.45)} 250'); time.sleep(3); ok('atrás desde otra app vuelve a Senda',P in top(),top()); shot('final')
    elif PARTE=='musica':
        import os
        D='/tmp/mus'; sdk=os.environ['ANDROID_HOME']
        r=subprocess.run(f"""set -e; mkdir -p {D}/src {D}/out; cd {D}; bt=$(ls -d {sdk}/build-tools/* | sort -V | tail -1); jar=$(ls -d {sdk}/platforms/android-3*/android.jar | sort -V | tail -1)
[ -f k.jks ] || keytool -genkeypair -keystore k.jks -storepass android -keypass android -alias a -keyalg RSA -validity 999 -dname CN=p
cat > src/Inicio.java <<'X'
package app.prueba.musica;
import android.app.*;import android.content.*;import android.media.*;import android.media.session.*;import android.os.*;
public class Inicio extends Activity{{static MediaSession s;
protected void onCreate(Bundle b){{super.onCreate(b);android.widget.TextView t=new android.widget.TextView(this);t.setText(getClass().getSimpleName());t.setTextSize(40);t.setPadding(60,300,0,0);setContentView(t);String m=getIntent().getStringExtra("modo");if(m==null)return;
if(s!=null)s.release();s=new MediaSession(this,"p");s.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,"Cancion "+m).putString(MediaMetadata.METADATA_KEY_ARTIST,"Prueba").build());
s.setPlaybackState(new PlaybackState.Builder().setState(PlaybackState.STATE_PLAYING,0,1).setActions(PlaybackState.ACTION_PLAY_PAUSE).build());
if(m.equals("pantalla"))s.setSessionActivity(PendingIntent.getActivity(this,1,new Intent(this,Reproductor.class),PendingIntent.FLAG_IMMUTABLE));
if(m.equals("aviso"))s.setSessionActivity(PendingIntent.getBroadcast(this,2,new Intent("app.prueba.NADA").setPackage(getPackageName()),PendingIntent.FLAG_IMMUTABLE));
s.setActive(true);}}}}
X
echo 'package app.prueba.musica; public class Reproductor extends Inicio{{}}' > src/Reproductor.java
cat > AndroidManifest.xml <<'X'
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="app.prueba.musica" android:versionCode="1"><uses-sdk android:minSdkVersion="26" android:targetSdkVersion="35"/><application android:label="Musica prueba"><activity android:name=".Inicio" android:exported="true"><intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter></activity><activity android:name=".Reproductor"/></application></manifest>
X
javac -source 8 -target 8 -cp $jar -d out src/*.java; $bt/d8 --min-api 26 --output . $(find out -name '*.class'); $bt/aapt2 link -o m.apk --manifest AndroidManifest.xml -I $jar; zip -q m.apk classes.dex; $bt/zipalign -f 4 m.apk m2.apk; $bt/apksigner sign --ks k.jks --ks-pass pass:android m2.apk; adb install -r m2.apk""",shell=True,capture_output=True,text=True,executable='/bin/bash'); print('ARCHIVO app',r.returncode,(r.stdout+r.stderr)[-700:])
        Q='app.prueba.musica'; APK=subprocess.run('ls /tmp/r/25.apk app/build/outputs/apk/release/*.apk',shell=True,capture_output=True,text=True).stdout.split()
        for v,apk in zip(('25','26'),APK):
            subprocess.run(f'adb uninstall {P}; adb install {apk}',shell=True,capture_output=True); fresh(); sh(f'cmd notification allow_listener {P}/{P}.notifications.SendaNotificationListener'); time.sleep(2)
            for m,destino in (('pantalla','Reproductor'),('ninguna','Inicio'),('aviso','Inicio')):
                sh(f'am force-stop {Q}'); sh(f'am start -n {Q}/.Inicio --es modo {m}'); time.sleep(3); home(); time.sleep(12); veo=see('Cancion '+m)
                if not veo: ok(f'{v} {m}: sale la tarjeta',False,texts()); continue
                shot(f'musica_{v}_{m}'); tap('Cancion '+m); time.sleep(3); t=top(); print('ARCHIVO',v,m,t)
                if v=='26': ok(f'{m} abre {destino}',Q in t and '.'+destino in t,t)
                home()
            if v=='26':
                cds=[x.get('content-desc') for x in nodes()]; ok('botones con nombre',any(x in cds for x in ('Pausar','Pause')) and any(x in cds for x in ('Siguiente','Next')),cds)
        sh(f'am force-stop {Q}')
    elif PARTE=='iconos6':
        APK=['/tmp/r/25.apk','/tmp/r/26.apk']
        modo=lambda: __import__('json').loads(__import__('html').unescape(re.search(r'name="mode">(.*?)</string>',pref('senda_simple'))[1]))
        # Quien ya usaba el modo sencillo conserva sus iconos; quien lo activa ahora recibe los dibujos.
        subprocess.run(f'adb uninstall {P}; adb install /tmp/r/25.apk',shell=True,capture_output=True); fresh(); tap('Ver'); tap('Activar el modo sencillo'); time.sleep(1); home(); time.sleep(2); shot('sencillo_25',True)
        subprocess.run(f'adb install -r {APK[1]}',shell=True,capture_output=True); sh(f'cmd package set-home-activity {P}/.MainActivity'); home(); time.sleep(5); shot('sencillo_actualizado',True); ok('actualizado sigue en sencillo',see('Todas las apps'),texts())
        fresh(); tap('Ver'); shot('sencillo_ajustes'); tap('Activar el modo sencillo'); time.sleep(1); home(); time.sleep(2); shot('sencillo_nuevo',True); ok('nuevo con dibujos',modo()['icons']=='Drawings',modo()); tap('Todas las apps'); time.sleep(2); shot('sencillo_todas'); home()
        clockbox(); hold(5700); tap('Originales'); ok('guarda originales',modo()['icons']=='Original',modo()); tap('Claro'); home(); time.sleep(2); shot('sencillo_originales'); clockbox(); hold(5700); tap('Dibujos de línea a color'); home(); time.sleep(2); shot('sencillo_claro'); clockbox(); hold(5700); tap('Alto contraste'); home(); time.sleep(2); shot('sencillo_contraste')
    elif PARTE=='ocho':
        for a,b,limpia in (('25','26',False),('25','26',True),('25','25',True),('25','26',False)):
            c=f'{a} a {b} '+('con borrado' if limpia else 'normal')
            subprocess.run(f'adb uninstall {P}; adb install /tmp/r/{a}.apk',shell=True,capture_output=True)
            if limpia: sh(f'pm clear {P}')
            sh(f'cmd package set-home-activity {P}/.MainActivity'); home(); time.sleep(6)
            print('ARCHIVO',c,'primera',texts()[:6])
            if see('Mi imagen actual'): tap('Mi imagen actual')
            time.sleep(1)
            for _ in range(3):
                if see('Ahora no'): tap('Ahora no')
            customize(); tap('Temas'); time.sleep(1); [(sh(f'input swipe {int(W*.8)} {int(H*.55)} {int(W*.3)} {int(H*.55)} 600'),time.sleep(1.5)) for _ in range(6) if not see('Original')]; tema('Original'); time.sleep(1); sh('input keyevent BACK'); home(); time.sleep(2)
            x=(ajustes_guardados(),pref('senda')); ok(c+': tema cambiado','icon_style">Default<' in x[0]); sh('logcat -c; logcat -b events -c')
            r=subprocess.run(f'adb install -r /tmp/r/{b}.apk',shell=True,capture_output=True,text=True); print('ARCHIVO',c,(r.stdout+r.stderr).replace('\n',' ')); time.sleep(3); home(); time.sleep(4)
            y=(ajustes_guardados(),pref('senda')); ok(c+': conserva',x==y); print('ARCHIVO',c,'después',texts()[:6])
            if x!=y:
                print('ARCHIVO senda antes',re.sub(r'\s+',' ',x[1])[:380]); print('ARCHIVO senda luego',re.sub(r'\s+',' ',y[1])[:380])
                for l in (sh(f'logcat -b events -d | grep {P} | tail -30')+'\n'+sh('logcat -d | grep -iE "SharedPreferencesImpl|backup|restore|Force stop|clearApp" | tail -25')).splitlines(): print('ARCHIVO log',l[:200])
    elif PARTE=='senda':
        print('ARCHIVO gris',subprocess.run('adb install /tmp/gris.apk',shell=True,capture_output=True,text=True).stdout.replace('\n',' '))
        fresh(True); ok('pregunta el fondo',see('¿Qué fondo de pantalla quieres?'),texts()); shot('pregunta',True)
        tap('Mi imagen actual'); time.sleep(2); ok('no vuelve a preguntar',not see('Mi imagen actual')); shot('inicio',True); f=favs(); print('ARCHIVO favoritas',f,texts()); ok('trae favoritas',4<=len(f)<=6 and len(set(f))==len(f),f)
        ok('tema Senda guardado','name="clock_style">Senda' in pref('senda_settings') and 'name="icon_style">Senda' in pref('senda_settings'),pref('senda_settings'))
        for _ in range(3):
            if see('Ahora no'): tap('Ahora no')
        shot('inicio_sin_avisos',True); ok('fila Agregar apps',see('Agregar apps'),texts()); sh(f'am force-stop {P}'); home(); time.sleep(3); ok('sigue tras reiniciar',see('Agregar apps') and not see('Mi imagen actual'),texts())
        tap('Agregar apps'); time.sleep(1.5); shot('editor'); e=[x for x in nodes() if x.get('checkable')=='true' and x.get('checked')=='false' and box(x)[3]<H*.9]; print('ARCHIVO casillas',len(e))
        sh(f'input tap {W//2} {int(H*.8)}'); time.sleep(1); home(); ok('se va al editar',(favs()!=f)==(not see('Agregar apps')),(favs(),f)); print('ARCHIVO cambio',favs()!=f)
        arriba(); shot('todas',True); home()
        customize(); tap('Iconos'); time.sleep(1.5); shot('iconos',True); tap('Dibujos de línea a color'); time.sleep(1); shot('linea',True); home(); arriba(); shot('linea_todas',True); home()
        customize(); tap('Reloj'); time.sleep(1.5); shot('relojes',True); home()
        customize(); tap('Temas'); time.sleep(1.5); shot('temas',True); tema('Senda clara'); time.sleep(1); ok('sección de fondo',see('Imagen de fondo'),texts())
        for _ in range(3): sh(f'input swipe {W//2} {int(H*.8)} {W//2} {int(H*.5)} 300'); time.sleep(.5)
        tap('La del tema'); time.sleep(1); shot('temas_claro',True); w0=sh('dumpsys wallpaper | grep -m3 -i -E "mName|mCropHint|name="'); tap('Continuar'); time.sleep(5); shot('recorte',True); print('ARCHIVO arriba',top(),texts())
        ok('abre algo del sistema',P+'/' not in top(),top())
        for t in ('Set wallpaper','Fijar fondo de pantalla','Establecer fondo de pantalla','Definir fondo de pantalla','Usar como fondo de pantalla'):
            if see(t): tap(t); time.sleep(3); break
        shot('recorte2'); print('ARCHIVO',texts()); 
        for t in ('Home screen','Pantalla principal','Pantalla de inicio','Home and lock screens','Pantalla principal y de bloqueo'):
            if see(t): tap(t); time.sleep(4); break
        home(); time.sleep(3); shot('claro',True); print('ARCHIVO fondo',w0,sh('dumpsys wallpaper | grep -m3 -i -E "mName|mCropHint|name="')); arriba(); shot('claro_todas',True); home(); customize(); shot('claro_personalizar'); tap('Más'); time.sleep(1); shot('claro_ajustes'); home()
        fresh(True); tap('La de Senda'); time.sleep(5); shot('recorte_oscuro'); ok('abre el del sistema',P+'/' not in top(),top())
        for t in ('Set wallpaper','Fijar fondo de pantalla','Establecer fondo de pantalla','Definir fondo de pantalla','Usar como fondo de pantalla'):
            if see(t): tap(t); time.sleep(3); break
        for t in ('Home screen','Pantalla principal','Pantalla de inicio','Home and lock screens','Pantalla principal y de bloqueo'):
            if see(t): tap(t); time.sleep(4); break
        home(); time.sleep(2); shot('oscuro_avisos',True)
        for _ in range(3):
            if see('Ahora no'): tap('Ahora no')
        shot('oscuro',True); arriba(); shot('oscuro_todas',True); home()
        sh('settings put system time_12_24 12; settings put system font_scale 1.3; wm size 720x1280; wm density 320'); time.sleep(3); home(); time.sleep(2); shot('chico',True)
        fresh(True); shot('chico_pregunta',True); sh('input keyevent BACK'); time.sleep(1); ok('atrás deja la suya',not see('Mi imagen actual')); shot('chico_nuevo',True)
        sh('wm size reset; wm density reset; settings put system font_scale 1.0'); time.sleep(3); home(); tap('Ver'); tap('Activar el modo sencillo'); time.sleep(1); home(); shot('sencillo',True)
    elif PARTE=='tres':
        for a in ('ebay','shizuku'): print('ARCHIVO app',a,subprocess.run(['adb','install',f'/tmp/{a}.apk'],capture_output=True,text=True).stdout.replace('\n',' '))
        fresh(True); tap('Mi imagen actual'); time.sleep(2)
        for _ in range(3):
            if see('Ahora no'): tap('Ahora no')
        arriba(); t=texts(); shot('es',True); pid=sh(f'pidof {P}').strip(); ok('nombres en español','Contactos' in t and 'Contacts' not in t,t)
        for i in range(4): sh(f'input swipe {W//3} {int(H*.8)} {W//3} {int(H*.3)} 900'); time.sleep(1.5); shot(f'lista{i}',True)
        home(); sh(f'cmd locale set-app-locales {P} --locales en'); time.sleep(3); arriba(); t=texts(); shot('en',True)
        ok('no se reinició',pid==sh(f'pidof {P}').strip()); ok('nombres en inglés','Contacts' in t and 'Contactos' not in t,t); home()
        sh('am start -a android.settings.SETTINGS'); time.sleep(3); sh(f'cmd locale set-app-locales {P} --locales es'); time.sleep(3); home(); arriba(); t=texts(); ok('de vuelta en español desde otra app','Contactos' in t and 'Contacts' not in t,t); ok('sigue sin reiniciarse',pid==sh(f'pidof {P}').strip()); home()
    elif PARTE=='propios':
        import glob
        for a in sorted(glob.glob('/tmp/apps/*.apk')): r=subprocess.run(['adb','install',a],capture_output=True,text=True); print('ARCHIVO app',a.split('/')[-1],(r.stdout+r.stderr).strip().replace('\n',' ')[-90:])
        fresh(True); tap('Mi imagen actual'); time.sleep(2)
        for _ in range(3):
            if see('Ahora no'): tap('Ahora no')
        def lista(n):
            arriba()
            for i in range(7): shot(f'{n}{i}',True); sh(f'input swipe {W//3} {int(H*.8)} {W//3} {int(H*.25)} 900'); time.sleep(1.5)
            home()
        t0=time.time(); lista('oscuro'); print('ARCHIVO t',time.time()-t0)
        customize(); tap('Temas'); time.sleep(1.5); tema('Senda clara'); time.sleep(1); home(); lista('claro')
        customize(); tap('Iconos'); time.sleep(1.5); shot('iconos'); home(); ok('lista abre',True)
    elif PARTE in ('pagina','pagnoche','pagcosta','pagocaso'):
        import glob
        for a in sorted(glob.glob('/tmp/apps/*.apk')): print('ARCHIVO app',a.split('/')[-1],subprocess.run(['adb','install',a],capture_output=True,text=True).stdout.strip()[-20:])
        preparar_idioma(); sh('settings put global auto_time 0; settings put global sysui_demo_allowed 1')
        def foto(n):
            t=(int(time.time())//86400)*86400+10*3600+24*60+5
            sh(f'date -u @{t}; am broadcast -a android.intent.action.TIME_SET; am broadcast -a com.android.systemui.demo -e command enter; am broadcast -a com.android.systemui.demo -e command clock -e hhmm 1024; am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false; am broadcast -a com.android.systemui.demo -e command notifications -e visible false; am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 -e mobile hide'); time.sleep(3); shot(n,True)
        def confirmar():
            print('ARCHIVO confirma',top(),texts())
            for t in ('Set wallpaper','Fijar fondo de pantalla','Establecer fondo de pantalla','Definir fondo de pantalla','Usar como fondo de pantalla'):
                if see(t): tap(t); time.sleep(3); break
            for t in ('Home screen','Pantalla principal','Pantalla de inicio'):
                if see(t): tap(t); time.sleep(4); break
        def idi(x):
            idioma_sistema('es-ES' if x=='es' else 'en-US'); sh(f'cmd locale set-app-locales {P} --locales {x}'); time.sleep(2); sh(f'am force-stop {P}'); home(); time.sleep(5)
        idioma_sistema('en-US'); fresh(True); tap('La de Senda'); time.sleep(5); confirmar(); home(); time.sleep(2)
        for _ in range(3):
            if see('Ahora no'): tap('Ahora no')
        tap('Quitar esta fila')
        if PARTE!='pagina':
            T={'pagnoche':'Senda nocturna','pagcosta':'Senda costera','pagocaso':'Senda al atardecer'}[PARTE]
            idioma_sistema('en-US'); sh(f'cmd locale set-app-locales {P} --locales es'); time.sleep(2); customize(); tap('Temas'); time.sleep(1.5)
            def a_la_vista():
                e=find(T); return e is not None and box(e)[0]>20 and box(e)[2]<W-20
            for _ in range(8):
                if a_la_vista(): break
                sh(f'input swipe {int(W*.75)} {int(H*.55)} {int(W*.4)} {int(H*.55)} 600'); time.sleep(1.5)
            tema(T); time.sleep(1)
            for _ in range(3): sh(f'input swipe {W//2} {int(H*.8)} {W//2} {int(H*.5)} 300'); time.sleep(.5)
            tap('La del tema'); tap('Continuar'); time.sleep(5); confirmar(); home(); time.sleep(3)
            for x in ('es','en'):
                idi(x); foto('inicio_'+x); arriba(); foto('lista_'+x); home()
            ok('fin',True); raise SystemExit
        for x in ('es','en'):
            idi(x); foto('oscuro_'+x); arriba(); foto('lista0_'+x); sh(f'input swipe {W//3} {int(H*.8)} {W//3} {int(H*.45)} 900'); time.sleep(1.5); foto('lista1_'+x); home()
        idioma_sistema('en-US'); sh(f'cmd locale set-app-locales {P} --locales es'); time.sleep(2); customize(); tap('Temas'); time.sleep(1.5); tema('Senda clara'); time.sleep(1)
        for _ in range(3): sh(f'input swipe {W//2} {int(H*.8)} {W//2} {int(H*.5)} 300'); time.sleep(.5)
        tap('La del tema'); tap('Continuar'); time.sleep(5); confirmar(); home(); time.sleep(3)
        for x in ('es','en'): idi(x); foto('claro_'+x)
        ok('fin',True)
    elif PARTE=='cambios':
        sh(f'pm grant {P} android.permission.READ_CALENDAR')
        C="content://com.android.calendar"
        print('ARCHIVO',sh(f"content insert --uri '{C}/calendars?caller_is_syncadapter=true&account_name=p&account_type=LOCAL' --bind account_name:s:p --bind account_type:s:LOCAL --bind name:s:p --bind calendar_displayName:s:p --bind visible:i:1 --bind sync_events:i:1 --bind ownerAccount:s:p --bind calendar_access_level:i:700 2>&1"))
        cid=re.search(r'_id=(\d+)',sh(f"content query --uri {C}/calendars --projection _id:name --where \"name='p'\""))[1]
        sh('settings put system time_12_24 12')
        now=int(sh('date +%s').strip())*1000
        print('ARCHIVO',sh(f"content insert --uri {C}/events --bind calendar_id:i:{cid} --bind title:s:Cita --bind dtstart:l:{now+7200000} --bind dtend:l:{now+10800000} --bind eventTimezone:s:UTC 2>&1"))
        customize(); tap('Widgets'); tap('Próximo evento del calendario'); time.sleep(2); sh('input keyevent BACK'); home()
        def cita(): return [t for t in texts() if t.startswith('Cita')]
        def volver(): sh('am start -a android.settings.SETTINGS'); time.sleep(3); home(); time.sleep(3)
        volver(); c=cita(); shot('evento12'); print('ARCHIVO cita12',c); ok('evento en 12 h',bool(c) and re.search(r'· .*\d{1,2}:\d\d\s*[ap]',c[0].lower().replace('\u202f',' ')) is not None,c)
        sh('settings put system time_12_24 24'); volver(); c=cita(); shot('evento24'); print('ARCHIVO cita24',c); ok('evento en 24 h',bool(c) and re.search(r'\d\d:\d\d$',c[0]) is not None,c)
        preparar_idioma(); sin_idioma_propio()
        idioma_sistema('en-US'); home(); customize(); tap('Font'); time.sleep(2); t=texts(); shot('fuente_en'); ok('fuente en inglés dice System','System' in t and 'Sistema' not in t,t); sh('input keyevent BACK'); home()
        idioma_sistema('es-ES'); home(); customize(); tap('Fuente',tries=3) if int(API)>=33 else f0('Fuente')
        if int(API)<33:
            e=f0('Fuente'); a,b,c,d=box(e); sh(f'input tap {(a+c)//2} {(b+d)//2}')
        time.sleep(2); t=texts(); shot('fuente_es'); ok('fuente en español dice Sistema','Sistema' in t,t)
    elif PARTE.startswith('idioma'):
        preparar_idioma(); sin_idioma_propio()
        idioma_sistema('es-ES'); home(); time.sleep(3); arriba(); t=texts(); shot('apps_es'); print('ARCHIVO es',t); pid=sh(f'pidof {P}').strip()
        ok('nombres en español antes','Contactos' in t and 'Contacts' not in t,t)
        idioma_sistema('en-US'); home(); time.sleep(3); arriba(); t=texts(); shot('apps_en'); print('ARCHIVO en',t); p2=sh(f'pidof {P}').strip()
        ok('Senda no se reinició',pid==p2,(pid,p2)); ok('nombres en inglés sin reiniciar','Contacts' in t and 'Contactos' not in t,t)
    elif PARTE=='icono':
        sh(f'am start -a android.settings.APPLICATION_DETAILS_SETTINGS -d package:{P}'); time.sleep(4); shot('info_app',True)
        print('ARCHIVO launchers',sh('cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME'))
        L='com.google.android.apps.nexuslauncher'
        print('ARCHIVO',sh(f'cmd package set-home-activity {L}/.NexusLauncherActivity 2>&1')); home(); time.sleep(5); shot('pixel_inicio')
        sh(f'input swipe {W//2} {int(H*.8)} {W//2} {int(H*.15)} 300'); time.sleep(3); shot('cajon',True)
        e=None
        for _ in range(6):
            e=find('Senda',False)
            if e is not None: break
            sh(f'input swipe {W//2} {int(H*.75)} {W//2} {int(H*.4)} 500'); time.sleep(1)
        print('ARCHIVO senda',None if e is None else (e.get('text'),e.get('bounds')),texts())
        if e is not None:
            a,b,c,d=box(e); sh(f'input draganddrop {(a+c)//2} {(b+d)//2} {W//2} {int(H*.4)} 3000'); time.sleep(3)
        home(); time.sleep(2); shot('en_inicio',True)
        if int(API)>=33:
            print('ARCHIVO temas',sh(f'content update --uri content://{L}.grid_control/set_icon_themed --bind boolean_value:b:true 2>&1')); time.sleep(5); home(); time.sleep(3); shot('tematico',True)
            sh('cmd uimode night yes'); time.sleep(5); home(); time.sleep(3); shot('tematico_oscuro',True)
    elif sys.argv[2]=='nuevo':
        def modo(): return __import__('json').loads(__import__('html').unescape(re.search(r'name="mode">(.*?)</string>',pref('senda_simple'))[1]))
        customize(); tap('Reloj'); time.sleep(1); shot('relojes'); tap('Del tema'); tap('Alternos'); time.sleep(1); shot('relojes_tema'); sh('input keyevent BACK'); home()
        customize(); tap('Temas'); time.sleep(1); shot('temas')
        for i in range(7): sh(f'input swipe {int(W*.9)} {int(H*.6)} {int(W*.1)} {int(H*.6)} 250'); time.sleep(.5)
        shot('temas_fin'); sh('input keyevent BACK'); home()
        # Color celeste escrito a mano, para ver los iconos temáticos y los botones con un color elegido.
        sh(f'am force-stop {P}'); x=pref('senda_settings'); print('ARCHIVO',re.findall(r'name="(\w+)"',x))
        customize(); tap('Color'); time.sleep(1); shot('colores'); e=[v for v in nodes() if v.get('clickable')=='true' and box(v)[1]>H*.5 and box(v)[2]-box(v)[0]<W*.2]; print('ARCHIVO colores',len(e))
        if e: a,b,c,d=box(e[-3]); sh(f'input tap {(a+c)//2} {(b+d)//2}'); time.sleep(1.5)
        shot('colores2'); sh('input keyevent BACK'); home()
        customize(); tap('Iconos'); time.sleep(1); tap('Temáticos con tu color' if int(API)>=33 else 'Themed with your color'); time.sleep(2); shot('tematicos'); tap('Temáticos invertidos'); time.sleep(2); shot('invertidos'); home()
        customize(); tap('Reloj'); time.sleep(1); shot('relojes_color'); home()
        # Lo que deja la 1.0.22 guardado
        sh(f'am force-stop {P}'); sh(f"sh /data/local/tmp/como {P} sh -c 'echo PD94bWwgdmVyc2lvbj0nMS4wJyBlbmNvZGluZz0ndXRmLTgnIHN0YW5kYWxvbmU9J3llcycgPz48bWFwPjxib29sZWFuIG5hbWU9Im9mZmVyIiB2YWx1ZT0iZmFsc2UiIC8+PHN0cmluZyBuYW1lPSJtb2RlIj57JnF1b3Q7ZW5hYmxlZCZxdW90Ozp0cnVlLCZxdW90O2xvY2tlZCZxdW90OzpmYWxzZSwmcXVvdDthbGxfYXBwcyZxdW90Ozp0cnVlLCZxdW90O2xpZ2h0JnF1b3Q7OnRydWV9PC9zdHJpbmc+PC9tYXA+ | base64 -d > shared_prefs/senda_simple.xml'"); home(); time.sleep(3)
        shot('actualizado_claro'); ok('actualizar conserva el modo',see('Todas las apps') and see('Modo sencillo'),texts())
        tap('Modo sencillo'); shot('ajustes'); tap('Tu fondo de pantalla'); time.sleep(1); shot('ajustes_foto'); ok('se guarda la foto',modo()['background']=='Wallpaper',modo()); ok('sale la barra de oscurecer',see('Cambiar fondo de pantalla' if int(API)>=33 else 'Change wallpaper'),texts())
        home(); shot('foto'); tap('Todas las apps'); shot('foto_todas'); home()
        tap('Modo sencillo'); tap('Muy grande'); home(); shot('foto_muygrande'); tap('Modo sencillo'); tap('Enorme'); home(); shot('foto_enorme'); tap('Todas las apps'); shot('todas_enorme'); home()
        tap('Modo sencillo'); tap('Alto contraste'); time.sleep(1); home(); shot('contraste'); tap('Modo sencillo'); tap('Amarilla'); time.sleep(1); shot('ajustes_contraste'); home(); shot('amarilla'); ok('guarda contraste',modo()['yellow'] and modo()['background']=='Contrast' and modo()['text_size']=='Huge',modo())
        sh(f'am force-stop {P}'); home(); time.sleep(3); shot('tras_reiniciar')
        sh('settings put system font_scale 1.3; settings put system time_12_24 12; wm size 720x1280; wm density 320'); time.sleep(3); home(); time.sleep(2); shot('chico_enorme')
    elif sys.argv[2]=='talk':
        print('ARCHIVO',sh('pm list packages | grep -i -E "marvin|accessib|talk"').replace('\n',' '))
        tap('Ver'); tap('Activar el modo sencillo'); time.sleep(1); home()
        for e in nodes():
            if e.get('clickable')=='true' or e.get('long-clickable')=='true' or e.get('text'): print('ARCHIVO nodo',e.get('class'),repr(e.get('text')),repr(e.get('content-desc')),'clic',e.get('clickable'),'largo',e.get('long-clickable'),e.get('bounds'))
        S='com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService'
        sh(f'settings put secure enabled_accessibility_services {S}; settings put secure accessibility_enabled 1; settings put secure touch_exploration_enabled 1'); time.sleep(8); shot('tb0')
        sh('input keyevent BACK'); time.sleep(1); home(); time.sleep(1); shot('tb1')
        for i in range(8): sh(f'input swipe {int(W*.2)} {int(H*.6)} {int(W*.8)} {int(H*.6)} 120'); time.sleep(1); shot(f'tb_sig{i}')
        print('ARCHIVO',sh('logcat -d | grep -i -E "talkback.*(speak|text=|utter)" | tail -25'))
        sh(f'input tap {W//2} {int(H*.5)}; input tap {W//2} {int(H*.5)}'); time.sleep(3); shot('tb_doble'); print('ARCHIVO arriba',top())
    elif sys.argv[2]=='uso':
        [time.sleep(1) for _ in range(20) if not see('persona mayor',False)]; ok('aviso en instalación nueva',see('persona mayor',False),texts()); shot('bienvenida')
        antes_f=pref('senda'); customize(); tap('Reloj' if int(API)>=33 else 'Clock'); time.sleep(1); shot('relojes'); sh('input keyevent BACK'); home()
        antes=pref('senda_settings')
        tap('Ver'); shot('ajustes'); t=texts(); ok('favoritas ya elegidas',any(re.search(r'\([234] (de|of) 6\)',x,re.I) for x in t) or see('Apps en el inicio (3',False) or see('Apps en el inicio (2',False),t)
        tap('Activar el modo sencillo'); time.sleep(1); ok('cambia de una vez',see('Todas las apps') and not see('Bloquear cambios'),texts()); shot('inicio')
        clockbox(); ok('sin botón de ajustes',not see('Modo sencillo'),texts())
        hold(3000); ok('3 segundos no abre',not see('Bloquear cambios'),texts())
        press(W//2,int(H*.5)); ok('mantener una app no abre menú ni ajustes',not see('Bloquear cambios')); home()
        tap('Todas las apps'); ok('lista completa',see('Volver al inicio')); shot('todas'); tap('Volver al inicio'); ok('vuelve',see('Todas las apps') and not see('Volver al inicio'))
        tap('Todas las apps'); home(); ok('botón de inicio vuelve',not see('Volver al inicio'))
        tap('Todas las apps'); sh('input keyevent BACK'); time.sleep(1); ok('atrás vuelve',not see('Volver al inicio'))
        e=[x for x in nodes() if (x.get('text') or '') not in ('','Todas las apps','All apps') and box(x)[1]>H*.3 and box(x)[3]<H*.85]; n0=e[0].get('text'); tap(n0); time.sleep(3); ok('abre '+n0,P not in top(),top()); home()
        sh(f'input swipe {W//2} {int(H*.6)} {W//2} {int(H*.2)} 300'); time.sleep(1); ok('deslizar no cambia de pantalla',see('Todas las apps') and not see('Volver al inicio')); home()
        hold(5700); ok('5 segundos abre ajustes',see('Bloquear cambios'),texts())
        tap('Claro'); tap('Bloquear cambios'); home(); shot('claro'); ok('botón de ajustes al desbloquear',see('Modo sencillo'),texts())
        tap('Modo sencillo'); tap('Botón «Todas las apps»'); home(); ok('sin todas las apps',not see('Todas las apps'),texts())
        tap('Modo sencillo'); tap('Botón «Todas las apps»')
        def napps(): return len(__import__('json').loads(__import__('html').unescape(re.search(r'name="mode">(.*?)</string>',pref('senda_simple'))[1])).get('apps',[]))
        for _ in range(5): sh(f'input swipe {W//2} {int(H*.8)} {W//2} {int(H*.35)} 500'); time.sleep(.6)
        for _ in range(12):
            cb=[x for x in nodes() if x.get('checkable')=='true' and x.get('checked')=='false' and box(x)[3]<H*.9 and box(x)[1]>H*.1]
            print('ARCHIVO casillas',[(x.get('class'),x.get('bounds')) for x in cb][:3],napps())
            if cb:
                full=napps()>=6
                a,b,c,d=box(cb[0]); sh(f'input tap {(a+c)//2} {(b+d)//2}'); time.sleep(.8)
                if full: break
            else: sh(f'input swipe {W//2} {int(H*.4)} {W//2} {int(H*.7)} 500'); time.sleep(.8)
        m=__import__('json').loads(__import__('html').unescape(re.search(r'name="mode">(.*?)</string>',pref('senda_simple'))[1])); ok('máximo seis',len(m['apps'])==6,m)
        home(); shot('seis')
        sh('settings put system time_12_24 12; settings put system font_scale 1.5'); sh('wm size 720x1280; wm density 320'); time.sleep(3); home(); time.sleep(2); shot('chico12h')
        sh('wm size reset; wm density reset; settings put system font_scale 1.0; settings put system time_12_24 24'); time.sleep(3); home()
        sh(f'am force-stop {P}'); home(); time.sleep(3); ok('sigue tras reiniciar',see('Todas las apps') and see('Modo sencillo'),texts())
        tap('Modo sencillo'); tap('Activar el modo sencillo'); time.sleep(1.5); shot('normal'); ok('inicio normal igual',pref('senda_settings')==antes and pref('senda')==antes_f,(antes,pref('senda_settings'),antes_f,pref('senda'))); ok('sin aviso tras usarlo',not see('persona mayor',False))
        customize(); tap('Más'); time.sleep(1); ok('está en Ajustes',scrollto('Modo sencillo')); tap('Modo sencillo'); ok('abre desde Ajustes',see('Bloquear cambios')); sh('input keyevent BACK'); time.sleep(1); ok('atrás va a Ajustes',see('Ajustes'),texts())
    else:
        # Quien actualiza ya tiene favoritas guardadas: no debe salir el aviso.
        for _ in range(30):
            if 'favorites_seeded' in pref('senda'): break
            time.sleep(1)
        print('ARCHIVO previo',re.findall(r'name="(\w+)"',pref('senda')),pref('senda_simple')); time.sleep(1); sh(f'sh /data/local/tmp/como {P} rm shared_prefs/senda_simple.xml; am force-stop {P}'); home(); time.sleep(3); ok('sin aviso al actualizar',not see('persona mayor',False),texts())
        fresh(); 
        for _ in range(2):
            if see('persona mayor',False): tap('Ahora no',tries=1)
        time.sleep(1); ok('Ahora no lo quita',not see('persona mayor',False)); sh(f'am force-stop {P}'); home(); time.sleep(3); ok('no vuelve a salir',not see('persona mayor',False))
        def menu(): customize(); tap('Más'); time.sleep(1)
        menu(); scrollto('Modo sencillo'); tap('Modo sencillo'); tap('Claro'); tap('Activar el modo sencillo'); home(); clockbox(); hold(5700); tap('Activar el modo sencillo'); time.sleep(1)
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
        time.sleep(2); s0=pref('senda_simple'); restore('viejo.xml'); ok('se restauró de verdad','name="left_handed" value="true"' in pref('senda_settings'),texts()); ok('fondo claro de la 1.0.22 o guardado','Light' in pref('senda_simple'),pref('senda_simple')); ok('copia vieja no lo toca',pref('senda_simple')==s0,texts())
        home(); restore('activo.xml'); home(); ok('copia lo activa',see('Todas las apps') and '"enabled":true' in __import__('html').unescape(pref('senda_simple')),texts()); shot('restaurado')
except Exception: traceback.print_exc(); shot('error'); print('NO ENCONTRADO final',texts())
log=sh('logcat -d -v brief'); i=log.find('FATAL EXCEPTION'); print('FALLOS', 'ninguno' if i<0 else log[i-100:i+3500])
