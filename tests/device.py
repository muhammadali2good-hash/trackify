"""Only for a fresh disposable Android emulator. All fixes are synthetic."""
from pathlib import Path
import re,subprocess,time,xml.etree.ElementTree as ET,traceback
out=Path('evidence')
out.mkdir(exist_ok=True)
def log(s):
    print(s,flush=True)
    with (out/'results.txt').open('a') as f: print(s,file=f)
def adb(*args):
    return subprocess.check_output(['adb','-e',*map(str,args)],timeout=35)
def shell(*args):return adb('shell',*args).decode()
pkg='app.trackify.local'
def image(s):
    time.sleep(.6)
    b=adb('exec-out','screencap','-p')
    (out/(s+'.png')).write_bytes(b)
    return b
def tap(x,y):shell('input','tap',int(x),int(y));time.sleep(.5)
def ui():
    shell('uiautomator','dump','/sdcard/window.xml')
    return [n.attrib for n in ET.fromstring(shell('cat','/sdcard/window.xml')).iter('node')]
def find(text,click=True):
    for _ in range(3):
        nodes=ui()
        for n in nodes:
            if text.lower() in n['text'].lower():
                x,y,r,b=map(int,re.findall(r'\d+',n['bounds']))
                if click:tap((x+r)/2,(y+b)/2)
                return n['text']
        time.sleep(1)
    raise AssertionError((text,[n['text'] for n in nodes]))
def launch():
    shell('am','start','-W','-n',pkg+'/.Main');time.sleep(4)
    find('Tap map',False)
def run():
    log(adb('install','Trackify.apk').decode())
    launch()
    find('Start tracking');find('Cancel');find('Tracking off',False)
    log('Opt-in cancel OK')
    failures=[]
    for test in [tracking,mapping]:
        try:test()
        except Exception:
            log(traceback.format_exc());image(test.__name__+'Failure')
            failures.append(test.__name__)
            shell('am','force-stop',pkg)
    assert not failures,failures
def mapping():
    shell('am','force-stop',pkg);launch()
    w,h=map(int,re.findall(r'\d+',shell('wm','size'))[-2:])
    missing=[]
    for i,city in enumerate(['Rawalpindi','Islamabad','Taxila','Wah','Wah Cantt']):
        find('Explore');find(city)
        original=image(city)
        find('+');zoom=image(city+'Zoom')
        shell('input','swipe',w//2,h//2,w//3,h//2,400)
        assert zoom!=original and image(city+'Pan')!=zoom
        tap(w*.5,h*.5);find('Save pin')
        shell('input','text','Test'+str(i));find('OK')
        find('My pins');find('Test'+str(i));find('Set start')
        find('Choose destination',False)
        tap(w*.42,h*.52);find('Route here')
        time.sleep(2);banner=find('×',False)
        if 'km' not in banner:missing.append(city)
        log(city+' '+banner);image(city+'Route');find('×')
    shell('am','force-stop',pkg);launch();find('My pins');find('Test0');find('Show on map')
    log('Saved pins survive relaunch')
    assert not missing,missing
def tracking():
    for perm in ['ACCESS_COARSE_LOCATION','ACCESS_FINE_LOCATION','POST_NOTIFICATIONS','ACTIVITY_RECOGNITION']:
        shell('pm','grant',pkg,'android.permission.'+perm)
    adb('emu','geo','fix',73.047,33.598)
    launch();find('Start tracking');find('Continue');find('Stop tracking',False)
    for x in [73.047,73.048,73.049]:
        adb('emu','geo','fix',x,33.598);time.sleep(11)
    image('tracking')
    find('Stop tracking');time.sleep(3);find('Tracking off',False)
    shell('am','force-stop',pkg);launch();find('Insights')
    totals=find('fixes',False);log(totals);image('daily')
    assert int(re.search(r'(\d+) fixes',totals).group(1))>=2
    shell('input','keyevent','BACK')
    find('Start tracking');find('Continue');time.sleep(3)
    shell('cmd','statusbar','expand-notifications');time.sleep(2)
    image('notification')
    if not any(n['text'].lower()=='stop' for n in ui()):
        for n in ui():
            if 'expand' in n.get('content-desc','').lower():
                x,y,r,b=map(int,re.findall(r'\d+',n['bounds']));tap((x+r)/2,(y+b)/2);break
    find('Stop')
    shell('cmd','statusbar','collapse');time.sleep(3)
    find('Tracking off',False);log('Notification stop OK')
    shell('pm','revoke',pkg,'android.permission.ACCESS_FINE_LOCATION')
    shell('pm','set-permission-flags',pkg,'android.permission.ACCESS_FINE_LOCATION','user-fixed')
    launch();find('Start tracking');find('Continue');time.sleep(2)
    if any('deny' in n['text'].lower() or 'don’t allow' in n['text'].lower() for n in ui()):
        shell('input','keyevent','BACK')
    find('Tracking off',False);log('Precise permission denied stays off')
try:run()
except Exception:
    log(traceback.format_exc());image('failure')
    log(shell('logcat','-d','-s','AndroidRuntime:E')[-1800:])
    raise
