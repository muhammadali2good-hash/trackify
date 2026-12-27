"""Only for a fresh disposable Android emulator. All fixes are synthetic."""
from pathlib import Path
import uiautomator2 as u2
from PIL import Image, ImageChops
import io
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
    return [n.attrib for n in ET.fromstring(device.dump_hierarchy()).iter('node')]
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
    global device
    log(adb('install','Trackify.apk').decode())
    device=u2.connect(adb('get-serialno').decode().strip())
    assert 'android.permission.INTERNET' not in shell('dumpsys','package',pkg)
    log('App has no network permission')
    launch()
    find('Start tracking');find('Cancel');find('Tracking off',False)
    log('Opt-in cancel OK')
    failures=[]
    for test in [tracking,mapping,search,warnings]:
        try:
            shell('cmd','statusbar','collapse')
            test()
        except Exception:
            log(traceback.format_exc());image(test.__name__+'Failure')
            failures.append(test.__name__)
            shell('input','keyevent','WAKEUP');shell('wm','dismiss-keyguard');shell('am','force-stop',pkg)
    assert not failures,failures
def mapping():
    shell('am','force-stop',pkg);launch()
    w,h=map(int,re.findall(r'\d+',shell('wm','size'))[-2:])
    missing=[];edited=False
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
        time.sleep(2)
        if any('No connected walking route' in n['text'] for n in ui()):
            image(city+'Disconnected');find('No connected walking route')
            find('Change destination');find('Choose destination',False)
            log(city+' disconnected walking warning and endpoint recovery OK')
            tap(w*.54,h*.49);find('Route here');time.sleep(2)
        banner=find('• Steps',False)
        assert 'Walk preview' in banner
        log(city+' '+banner);image(city+'Walking');find('• Steps')
        find('Start gap',False);image(city+'Sections')
        if not edited:
            find('from start');image('sectionFocus')
            find('• Steps');find('Recenter');image('recenter')
            find('• Steps');find('Edit');find('Swap endpoints');time.sleep(2)
            find('• Steps');find('Edit');find('Change destination');find('Choose destination',False)
            tap(w*.45,h*.51);find('Measure road distance');time.sleep(2)
            find('• Steps');find('Edit');find('Change start');find('Tap map • Set start',False)
            tap(w*.55,h*.53);find('Set start');time.sleep(2);find('• Steps')
            log('Section focus, recenter, swap, destination and start edits OK')
            edited=True
        find('Clear')
        find('My pins');find('Test'+str(i));find('Set start')
        find('Choose destination',False)
        tap(w*.42,h*.52);find('Measure road distance')
        time.sleep(2);banner=find('• Steps',False)
        if 'Road distance' not in banner:missing.append(city)
        log(city+' '+banner);image(city+'Route');find('• Steps');find('Clear')
    shell('am','force-stop',pkg);launch();find('My pins');find('Test0');find('Show on map')
    log('Saved pins survive relaunch')
    find('My pins');find('Test0');find('Delete pin')
    shell('am','force-stop',pkg);launch();find('My pins');find('Test1',False)
    assert not any(n['text']=='Test0' for n in ui())
    log('Deletion survives relaunch')
    assert not missing,missing
def warnings():
    shell('am','force-stop',pkg);launch()
    w,h=device.window_size()
    find('Explore');find('Rawalpindi')
    tap(w*.46,h*.5);find('Route here');find('Use a recorded start?',False);image('confirmFix')
    find('Cancel');find('Tap map',False)
    tap(w*.46,h*.5);find('Set start')
    for _ in range(5):find('−')
    for _ in range(2):shell('input','swipe',w//2,h//3,w//2,int(h*.68),500)
    tap(w*.4,h*.5);find('Route here')
    find('No eligible segment',False);image('outside')
    find('No eligible segment');find('Clear route')
    log('Timestamped saved fix consent and outside-map warning OK')
def search():
    shell('am','force-stop',pkg);launch()
    find('Explore');find('Search offline places');shell('input','text','Taxila');find('OK')
    find('Matches',False);image('matches');find('Taxila');find('Set start');find('Choose destination',False)
    log('Offline text search selected Taxila result')
    before=image('beforePinch')
    w,h=device.window_size()
    device().gesture((.43,.5),(.57,.5),(.22,.5),(.78,.5),steps=55)
    after=image('afterPinch')
    def crop(data):
        return Image.open(io.BytesIO(data)).convert('RGB').crop((w//5,h//3,3*w//4,2*h//3))
    assert ImageChops.difference(crop(before),crop(after)).getbbox()
    log('Two-finger spread changed map pixels')
def tracking():
    for perm in ['ACCESS_COARSE_LOCATION','ACCESS_FINE_LOCATION','POST_NOTIFICATIONS','ACTIVITY_RECOGNITION']:
        shell('pm','grant',pkg,'android.permission.'+perm)
    adb('emu','geo','fix',73.047,33.598)
    launch();find('Start tracking');find('Continue');find('Stop tracking',False)
    shell('input','keyevent','SLEEP');time.sleep(2)
    assert 'mWakefulness=Asleep' in shell('dumpsys','power')
    for x in [73.047,73.048,73.049,73.050]:
        adb('emu','geo','fix',x,33.598);time.sleep(11)
    assert 'mWakefulness=Asleep' in shell('dumpsys','power')
    shell('input','keyevent','WAKEUP');shell('wm','dismiss-keyguard');time.sleep(2)
    image('tracking')
    find('Stop tracking');time.sleep(3);find('Tracking off',False)
    shell('am','force-stop',pkg);launch();find('Insights')
    totals=find('fixes',False);log(totals);image('daily')
    assert int(re.search(r'(\d+) fixes',totals).group(1))>=2
    log('Screen-off fixes persisted')
    shell('input','keyevent','BACK');time.sleep(1)
    find('Start tracking');find('Continue');time.sleep(3)
    shell('cmd','statusbar','expand-notifications');time.sleep(2)
    image('notification')
    if not any(n['text'].lower()=='stop' for n in ui()):
        title=next(n for n in ui() if 'Trackify • Tracking on' in n['text'])
        _,y,_,b=map(int,re.findall(r'\d+',title['bounds']))
        tap(device.window_size()[0]*.887,(y+b)/2)
        image('expanded')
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
