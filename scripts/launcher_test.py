"""End-to-end smoke test on a fresh English-language AOSP/Google APIs AVD."""
import re
import subprocess
import time
from pathlib import Path
from xml.etree import ElementTree

import os
APP = os.environ.get("JELLY_PACKAGE","studio.jellico.widgets.preview")
OUT = Path("reports")
OUT.mkdir(exist_ok=True)


def adb(*args, check=True):
    return subprocess.run(["adb", *args], check=check, capture_output=True, timeout=45).stdout


def shell(*args, check=True):
    return adb("shell", *args, check=check).decode().strip()


def screenshot(name):
    (OUT / (name+".png")).write_bytes(adb("exec-out", "screencap", "-p"))


def tree():
    for _ in range(4):
        shell("rm", "-f", "/sdcard/jelly.xml")
        shell("uiautomator", "dump", "/sdcard/jelly.xml", check=False)
        data = shell("cat", "/sdcard/jelly.xml", check=False)
        if "<hierarchy" in data:
            (OUT / "last.xml").write_text(data)
            root=ElementTree.fromstring(data)
            nodes=[(a.get('text'),a.get('content-desc'),a.get('resource-id'),a.get('bounds')) for a in (n.attrib for n in root.iter('node')) if a.get('text') or a.get('content-desc') or APP in a.get('resource-id','')]
            if str(nodes)!=getattr(tree,'prev',''):
                print('VISIBLE',nodes,flush=True)
                tree.prev=str(nodes)
            return root
        time.sleep(1)
    raise AssertionError("No UI hierarchy")


def locate(pattern, tries=4):
    for _ in range(tries):
        for node in tree().iter("node"):
            attrs = node.attrib
            if pattern.startswith("Add(") and attrs.get("clickable")!="true":
                continue
            if any(re.fullmatch(pattern, attrs.get(k,""), re.I) for k in ("text", "content-desc", "resource-id")):
                return [int(x) for x in re.findall(r"\d+", attrs["bounds"])]
        time.sleep(.7)
    raise AssertionError("Missing UI: "+pattern)


def click(pattern):
    x,y,r,b = locate(pattern)
    shell("input", "tap", str((x+r)//2), str((y+b)//2))
    time.sleep(.8)


def app():
    shell("am", "start", "-W", "-n", APP+"/studio.jellico.pocket.Main")
    time.sleep(.9)
    if not (OUT/"app.png").exists():
        screenshot("app")
    width, height = map(int,re.findall(r"(\d+)x(\d+)",shell("wm","size"))[-1])
    shell("input","swipe",str(width//2),str(int(height*.93)),str(width//2),str(height//4),"400")
    time.sleep(.7)


def home():
    shell("input", "keyevent", "HOME")
    time.sleep(1)


def pref(key):
    data=shell("run-as",APP,"cat","shared_prefs/jelly.xml")
    return ElementTree.fromstring(data).find(f"./*[@name='{key}']").get("value")


def seek(name):
    # Some launchers leave the app open after pinning, and place widgets on page 2.
    for i in range(5):
        ui=tree()
        if any(n.get("content-desc")=="Jelly "+name or (name=="Clock" and n.get("resource-id","").endswith(":id/d0")) or (name=="Water" and n.get("content-desc","").startswith("Add glass")) or (name=="Focus" and n.get("content-desc")=="Start focus") for n in ui.iter("node")):
            return
        if i:
            shell("input","swipe","920","1500","170","1500","400")
        time.sleep(1.1)
    raise AssertionError("Pinned widget not found on home pages: "+name)


def pin(name):
    app()
    click(name)
    click(r"Add( automatically| to home screen)?|Place automatically|Create")
    time.sleep(1.2)
    home()
    seek(name)
    screenshot("pin-"+name)
    time.sleep(1)
    print("PINNED",name,flush=True)
    providers = shell("dumpsys","appwidget")
    (OUT/"widgets.txt").write_text(providers)
    assert "Widgets$"+name in providers, providers[-800:]
    print("WIDGETS", [x for x in providers.splitlines() if APP in x][:10])


def run():
    adb("install", "-r", str(next(Path("apk").glob("*.apk"))))
    shell("input","keyevent","KEYCODE_WAKEUP")
    shell("wm","dismiss-keyguard",check=False)
    shell("settings","put","system","screen_off_timeout","900000")
    if int(shell("getprop","ro.build.version.sdk")) >= 31:
        shell("cmd","appops","set","--uid",APP,"SCHEDULE_EXACT_ALARM","allow")
        shell("am","force-stop",APP)
        print(shell("cmd","appops","get","--uid",APP,"SCHEDULE_EXACT_ALARM"))
    home()
    app()
    if any(a.get("text")=="Enable live jelly digits" for a in tree().iter("node")):
        click("Enable live jelly digits")
        for a in tree().iter("node"):
            if "Switch" in a.get("class","") and a.get("checked")=="false":
                l,t,r,b=[int(x) for x in re.findall(r"\d+",a.get("bounds"))]
                shell("input","tap",str((l+r)//2),str((t+b)//2))
                time.sleep(1)
                break
        shell("input","keyevent","BACK")
        app()
    screenshot("settings")
    pin("Clock")
    click(r".*switch hours.*|.*:id/d0")
    if APP.endswith(".preview"):
        assert pref("military")=="false"
    click(r".*show date.*|.*:id/d3")
    if APP.endswith(".preview"):
        assert int(pref("dateUntil"))>0
    screenshot("date")
    time.sleep(4)
    click(r".*Stretch clock.*|.*:id/d4")
    assert "studio.jellico.pocket.Pop" in shell("dumpsys","activity","activities")
    screenshot("floating")
    shell("input","keyevent","BACK")
    pin("Water")
    click("Add glass 0")
    locate("Add glass 1")
    click("Undo glass")
    locate("Add glass 0")
    pin("Focus")
    click("Start focus")
    locate("Pause focus")
    click("Pause focus")
    locate("Start focus")
    screenshot("solid")
    app()
    click("Jelly only")
    locate("Restore backgrounds")
    if APP.endswith(".preview"):
        assert pref("clear")=="true"
    home()
    seek("Water")
    locate("Undo glass")
    click("Add glass 0")
    locate("Add glass 1")
    locate(r".*:id/badge")
    screenshot("transparent")
    launcher=shell("cmd","package","resolve-activity","--brief","-a","android.intent.action.MAIN","-c","android.intent.category.HOME").splitlines()[-1].split("/")[0]
    assert "launcher" in launcher, launcher
    shell("am","force-stop",launcher)
    home()
    time.sleep(2)
    seek("Water")
    locate("Add glass 1")
    click("Undo glass")
    locate("Add glass 0")
    locate(r".*:id/badge")
    screenshot("launcher-restarted")
    app()
    click("Restore backgrounds")
    locate("Jelly only")
    if APP.endswith(".preview"):
        assert pref("clear")=="false"
    home()
    seek("Water")
    locate(r"0 / 8.*")
    locate(r".*:id/value")
    screenshot("restored")
    assert "problem loading widget" not in (ElementTree.tostring(tree()).decode().lower())


try:
    run()
finally:
    screenshot("last")
    logs=adb("logcat","-d","-t","5000",check=False)
    (OUT/"logcat.txt").write_bytes(logs)
    print("\n".join(x for x in logs.decode(errors="replace").splitlines() if re.search(r'AppWidgetHostView|RemoteViews|Error inflating|AndroidRuntime:|FATAL EXCEPTION',x))[-4200:])
