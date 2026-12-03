# -*- coding: utf-8 -*-
"""Back / swipe-back scenarios for ONE phone, read from the UI tree so it also works on a release build (R8 strips the `roy93~Flow` log lines).

Usage: python3 back_scenarios.py <serial>      (run `pixel_gate.py <serial> <launcher>` first, and back up the app data if the build is debuggable)

Taps only while MainActivity is on top and closes the Google test ad with its own "Continue to app" button; never touches ad content.
Prints PASS/FAIL per scenario and `RESULT passed/total`; exit 0 only when all pass.
Known: two edge swipes with no pause give ONE Back event on a Tecno (SystemUI drops the second), so rapid double swipes are not a scenario here.
"""
import html
import re
import subprocess
import sys
import time

APP = "com.mckimquyen.reader"
TOP_BAR_MAX_Y = 400
SWIPE_FROM = (2, 1500)
SWIPE_TO = (700, 1500)
SWIPE_MS = 250
SETTLE_S = 2.5
AD_WAIT_TRIES = 25


class Phone:
    def __init__(self, serial):
        self.serial = serial

    def adb(self, *args):
        return subprocess.run(["adb", "-s", self.serial, *args], capture_output=True, text=True, timeout=30).stdout

    def top(self):
        m = re.search(r"topResumedActivity=\S+ \S+ (\S+)", self.adb("shell", "dumpsys", "activity", "activities"))
        return m.group(1).split("/")[-1].split(".")[-1] if m else "?"

    def tree(self):
        self.adb("shell", "uiautomator", "dump", "/sdcard/u.xml")
        xml = self.adb("shell", "cat", "/sdcard/u.xml")
        self.adb("shell", "rm", "/sdcard/u.xml")
        return xml

    def center_of(self, label, xml=None):
        xml = xml or self.tree()
        pattern = r'<node[^>]*?(?:text|content-desc)="%s"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"' % re.escape(html.escape(label, quote=False))
        m = re.search(pattern, xml)
        if not m:
            return None
        a, b, c, d = map(int, m.groups())
        return (a + c) // 2, (b + d) // 2

    def labels(self, xml):
        return {html.unescape(t) for t in re.findall(r'(?:text|content-desc)="([^"]*)"', xml)}

    def tap_top_left(self):
        """The Feeds top bar icons have no label in the UI tree; the first one on the left is Settings."""
        if self.top() != "MainActivity":
            return False
        point = top_left_clickable(self.tree())
        if point is None:
            return False
        self.adb("shell", "input", "tap", str(point[0]), str(point[1]))
        return True

    def tap_label(self, label):
        if self.top() != "MainActivity":
            return False
        point = self.center_of(label)
        if point is None:
            return False
        self.adb("shell", "input", "tap", str(point[0]), str(point[1]))
        return True

    def key_back(self):
        self.adb("shell", "input", "keyevent", "KEYCODE_BACK")

    def edge_swipe(self):
        self.adb("shell", "input", "swipe", str(SWIPE_FROM[0]), str(SWIPE_FROM[1]), str(SWIPE_TO[0]), str(SWIPE_TO[1]), str(SWIPE_MS))

    def home(self):
        self.adb("shell", "input", "keyevent", "KEYCODE_HOME")

    def close_ad(self):
        for _ in range(AD_WAIT_TRIES):
            current = self.top()
            if current == "MainActivity":
                return True
            if current == "AdActivity":
                point = self.center_of("Continue to app")
                if point:
                    self.adb("shell", "input", "tap", str(point[0]), str(point[1]))
            time.sleep(2)
        return False

    def launch(self):
        self.adb("shell", "monkey", "-p", APP, "-c", "android.intent.category.LAUNCHER", "1")
        for _ in range(40):
            time.sleep(0.5)
            current = self.top()
            if current == "AdActivity":
                self.close_ad()
            elif current == "MainActivity":
                time.sleep(1)
                if self.top() == "MainActivity":
                    return True
        return False

    def fresh(self):
        self.adb("shell", "am", "force-stop", APP)
        time.sleep(1)
        ok = self.launch()
        time.sleep(1)
        return ok

    def resume(self):
        self.home()
        time.sleep(3)
        self.launch()


def top_left_clickable(xml):
    boxes = []
    for m in re.finditer(r'<node[^>]*?clickable="true"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
        a, b, c, d = map(int, m.groups())
        if b < TOP_BAR_MAX_Y:
            boxes.append((a, b, c, d))
    if not boxes:
        return None
    a, b, c, d = min(boxes)
    return (a + c) // 2, (b + d) // 2


def classify(top, labels):
    if top == "AdActivity":
        return "AD"
    if top not in ("MainActivity", "?"):
        return "HOME"
    if {"Privacy & Security", "Accounts", "VIP"} <= labels:
        return "settings"
    if any(t.startswith("DNS-over-HTTPS") for t in labels) and "Accounts" not in labels:
        return "privacy"
    if "Accounts" in labels and any(t.startswith("Local") for t in labels) and "Local Sync" not in labels:
        return "accounts"
    return "feeds"


def run(serial):
    phone = Phone(serial)
    results = []

    def screen():
        top = phone.top()
        return classify(top, phone.labels(phone.tree()) if top == "MainActivity" else set())

    def check(name, want):
        time.sleep(SETTLE_S)
        if phone.top() == "AdActivity":
            phone.close_ad()
        got = screen()
        results.append(got == want)
        print(("PASS " if got == want else "FAIL ") + f"{name} want={want} got={got}", flush=True)

    def to_settings():
        phone.tap_top_left()
        time.sleep(SETTLE_S)

    def to(label):
        to_settings()
        phone.tap_label(label)
        time.sleep(SETTLE_S)

    def pause():
        time.sleep(SETTLE_S)

    phone.fresh(); to("Privacy & Security"); phone.key_back(); check("S1 Privacy: back -> settings", "settings")
    phone.key_back(); check("S1b Settings: back -> feeds", "feeds")
    phone.fresh(); to("Privacy & Security"); phone.resume(); phone.key_back(); check("S2 Privacy after resume: back -> settings", "settings")
    phone.key_back(); check("S2b Settings after resume: back -> feeds", "feeds")
    phone.fresh(); to("Privacy & Security"); phone.edge_swipe(); check("S3 Privacy: swipe -> settings", "settings")
    phone.edge_swipe(); check("S3b Settings: swipe -> feeds", "feeds")
    phone.fresh(); to("Privacy & Security"); phone.resume(); phone.edge_swipe(); check("S4 Privacy after resume: swipe -> settings", "settings")
    phone.fresh(); to("Accounts"); phone.key_back(); check("S5 Accounts: back -> settings", "settings")
    phone.fresh(); to("Accounts"); phone.resume(); phone.key_back(); check("S6 Accounts after resume: back -> settings", "settings")
    phone.fresh(); to("Accounts"); phone.resume(); phone.edge_swipe(); check("S7 Accounts after resume: swipe -> settings", "settings")
    phone.fresh(); to_settings(); phone.key_back(); check("S8 Settings: one back -> feeds", "feeds")
    phone.fresh(); to_settings(); phone.resume(); phone.key_back(); check("S9 Settings after resume: one back -> feeds", "feeds")
    phone.fresh(); to_settings(); phone.tap_label("Privacy & Security"); time.sleep(0.3); phone.key_back(); check("S10 tap Privacy then back at 0.3s", "settings")
    phone.fresh(); to_settings(); phone.tap_label("Privacy & Security"); time.sleep(0.3); phone.key_back(); time.sleep(0.3); phone.key_back(); check("S11 two fast backs -> feeds", "feeds")
    phone.fresh(); phone.key_back(); check("S12 Feeds: back -> Home by design", "HOME")
    phone.fresh(); to_settings(); phone.edge_swipe(); check("S13 Settings: swipe -> feeds", "feeds")
    phone.fresh(); to("Accounts"); phone.key_back(); time.sleep(0.5); phone.key_back(); check("S14 Accounts: two backs -> feeds", "feeds")
    phone.fresh(); to("Privacy & Security"); phone.edge_swipe(); pause(); phone.edge_swipe(); check("S15 Privacy: two swipes with a pause -> feeds", "feeds")
    phone.fresh(); to_settings(); phone.tap_label("Back"); check("S16 Settings: arrow tap -> feeds", "feeds")
    phone.home()
    passed = sum(results)
    print(f"RESULT {passed}/{len(results)}")
    return passed == len(results)


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    sys.exit(0 if run(sys.argv[1]) else 1)
