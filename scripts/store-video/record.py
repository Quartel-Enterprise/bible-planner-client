"""Records the scenes of the store preview video on a running Android emulator (docs/store-video.md).

    ANDROID_SERIAL=emulator-<port> python record.py <locale> [scene ...]
    python record.py <locale> --stills    # no emulator: only the stills, of the clips already recorded

Starts the debug app on the store captures' sample reading in the locale's language (files/store-video, read by
StoreVideo.kt), cleans the status bar (demo mode, the apps that post notifications suspended), then walks the locale's
"scenes": each opens the app on its screen, a tap found by its content description, a slow drag recorded per scene and re-timed into
a smooth 60 fps clip, a screen that moves by itself recorded as it plays, screenshots for screens shown still. Writes
build/store-video/<locale>/public/<scene>.mp4 and .png, plus the stills the video's freezes and pushes need. Puts the
emulator back as it was, even when a step fails.
"""
import html
import json
import math
import os
import re
import shutil
import subprocess
import sys
import tempfile
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))  # run with python -I, which leaves this folder out
import numpy as np  # noqa: E402
from retime import CLEAN_BAR_FILTER, FPS, retime  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
PACKAGE = "com.quare.bibleplanner"
NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"
SUSPENDED = ["com.google.android.gm", "com.google.android.googlequicksearchbox"]
DEMO = [
    ["enter"],
    ["clock", "-e", "hhmm", "0941"],
    ["battery", "-e", "level", "100", "-e", "plugged", "false"],
    ["network", "-e", "mobile", "hide"],
    ["network", "-e", "wifi", "show", "-e", "level", "4", "-e", "fully", "true"],
    ["notifications", "-e", "visible", "false"],
]
# The Wait button of the dialog a busy emulator shows when the app is slow to answer, found by its id so any system
# language matches.
WAIT_BUTTON = re.compile(r'resource-id="android:id/aerr_wait"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"')


def device():
    """The emulator to record, always named: a bare adb would reach whatever else is plugged in, a phone included."""
    serial = os.environ.get("ANDROID_SERIAL", "")
    if not serial.startswith("emulator-"):
        raise SystemExit("Set ANDROID_SERIAL to the task's emulator, emulator-<port> (docs/store-video.md)")
    return serial


def adb(*args, check=True, capture=False):
    result = subprocess.run(["adb", "-s", device(), *args], check=check, capture_output=True, text=True)
    return result.stdout if capture else None


def demo(*args, check=True):
    adb("shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", *args, check=check)


def nodes():
    """The labelled nodes on screen: (text, content-desc, (x, y) of the center); none while the screen can't be read
    (uiautomator answers "null root node" while an app is starting or animating)."""
    out = adb("shell", "rm -f /sdcard/store-video-ui.xml; uiautomator dump /sdcard/store-video-ui.xml", check=False,
              capture=True) or ""
    if "dumped" not in out:
        time.sleep(2)
        return []
    xml = adb("shell", "cat", "/sdcard/store-video-ui.xml", check=False, capture=True) or ""
    wait = WAIT_BUTTON.search(xml)
    if wait:
        # "Wait" keeps the app running; the screen behind the dialog can be read once it is gone.
        x0, y0, x1, y1 = map(int, wait.groups())
        adb("shell", "input", "tap", str((x0 + x1) // 2), str((y0 + y1) // 2))
        time.sleep(3)
        return []
    found = []
    for text, desc, bounds in re.findall(r'text="([^"]*)"[^>]*content-desc="([^"]*)"[^>]*bounds="([^"]*)"', xml):
        x0, y0, x1, y1 = map(int, re.findall(r"\d+", bounds))
        # The dump escapes &, < and quotes, so a label holding one only matches once unescaped.
        found.append((html.unescape(text).replace("\xa0", " "), html.unescape(desc), ((x0 + x1) // 2, (y0 + y1) // 2)))
    return found


def find(target, found):
    """The first node whose content description is the target's."""
    return next((center for _, desc, center in found if desc == target["desc"]), None)


def wait_for(text, seconds=60):
    deadline = time.time() + seconds
    while time.time() < deadline:
        found = nodes()
        if any(t == text for t, _, _ in found):
            time.sleep(1.5)  # the screen's own animations settle
            return
        time.sleep(1)
    raise SystemExit(f'"{text}" never showed on the emulator')


def tap(target):
    deadline = time.time() + 60
    while time.time() < deadline:
        found = nodes()
        center = find(target, found)
        if center:
            adb("shell", "input", "tap", str(center[0]), str(center[1]))
            return
        time.sleep(1)
    raise SystemExit(f"nothing on the emulator matches {target}")


def frame_times(path):
    return subprocess.run(["ffprobe", "-v", "error", "-select_streams", "v", "-show_entries", "frame=pts_time", "-of",
                           "csv=p=0", str(path)], capture_output=True, text=True, check=True).stdout.split()


def frame_count(path):
    return len(frame_times(path))


def first_change(path, after):
    """The time, in seconds, of the first frame after `after` that differs visibly from the one before it."""
    times = [float(t) for t in frame_times(path)]
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), "-vf", "scale=54:120,format=gray", "-fps_mode",
                          "passthrough", "-f", "rawvideo", "-"], capture_output=True, check=True).stdout
    frame_size = 54 * 120
    count = min(len(times), len(raw) // frame_size)
    if count < 2:
        raise SystemExit(f"{path} holds {count} frame(s); record it again")
    frames = np.frombuffer(raw, dtype=np.uint8, count=count * frame_size).reshape(count, frame_size).astype(np.int16)
    # diffs[i - 1] is how much frame i differs from the one before it.
    diffs = np.abs(np.diff(frames, axis=0)).mean(axis=1)
    for i in range(1, count):
        if times[i] > after and diffs[i - 1] > 1.5:
            return times[i]
    raise SystemExit(f"nothing changed on screen in {path} after {after}s")


def start_recording(path):
    # The emulator's own recorder, on the host: the device's screenrecord made a loaded Mac's emulator kill the app.
    adb("emu", "screenrecord", "start", "--time-limit", "170", "--fps", "60", "--bit-rate", "24000000", str(path))


def stop_recording():
    adb("emu", "screenrecord", "stop")
    time.sleep(2)


def record_scene(scene, out_dir, raw_dir):
    name = scene["record"]
    raw = raw_dir / f"{name}.webm"
    start_recording(raw.resolve())
    if "swipe" in scene:
        x, y0, y1, ms = scene["swipe"]
        time.sleep(3)
        adb("shell", "input", "swipe", str(x), str(y0), str(x), str(y1), str(ms))
        time.sleep(3)
        stop_recording()
        frames = Path(tempfile.mkdtemp(prefix=f"store-video-{name}-"))
        try:
            subprocess.run(["ffmpeg", "-v", "error", "-i", str(raw), "-map", "0:v", "-fps_mode", "passthrough",
                            "-frame_pts", "1", "-enc_time_base", "1/1000", "-q:v", "1", str(frames / "%08d.jpg")],
                           check=True)
            scroll, worst, mean = retime(str(frames), str(out_dir / f"{name}.mp4"), *scene["retime"])
        finally:
            shutil.rmtree(frames, ignore_errors=True)
        print(f"{name}: {frame_count(raw)} frames, scrolled {scroll:.0f}px, residual max {worst:.1f}px mean {mean:.2f}px")
    elif "watch" in scene:
        # A screen that moves by itself (an episode or the narration playing): the clip is what it shows from `watch`'s
        # first second on, for its length, once the recorder has settled.
        start, length = scene["watch"]
        time.sleep(start + length + 2)
        stop_recording()
        trim(raw, out_dir / f"{name}.mp4", start, length)
        print(f"{name}: {frame_count(raw)} frames, {length}s from {start:.2f}s")
    else:
        lead, length = scene["trim"]
        time.sleep(max(2.5, lead + 1))  # a long lead shows the screen before the tap
        tap(scene["tap"])
        time.sleep(scene.get("after", 3))
        stop_recording()
        # The tap lands whenever a busy emulator gets to it: the clip starts lead seconds before the screen changes.
        # Nothing before lead is searched, since the tap comes after it: a screen's own motion there isn't the tap's.
        start = max(0.0, first_change(raw, after=max(2.0, lead)) - lead)
        trim(raw, out_dir / f"{name}.mp4", start, length)
        print(f"{name}: {frame_count(raw)} frames, trimmed to {length}s from {start:.2f}s")


def trim(raw, out, start, length):
    # Seeking after -i: before it, the recorder's uneven frame times lose the clip's last frames.
    subprocess.run(["ffmpeg", "-y", "-v", "error", "-i", str(raw), "-ss", f"{start:.3f}", "-t", str(length), "-filter_complex",
                    f"fps={FPS},{CLEAN_BAR_FILTER},format=yuv420p", "-c:v", "libx264", "-crf", "14", "-preset", "slow", "-an",
                    str(out)], check=True)
    if frame_count(out) < round(length * FPS) - 1:
        raise SystemExit(f"{out.stem}: the recording ends before the {length}s the clip needs; record it again")


FILES = f"/data/user/0/{PACKAGE}/files"
PREFERENCES = f"/data/user/0/{PACKAGE}/shared_prefs/app_prefs.xml"  # where MainActivity reads the app's language
SETTINGS = [("global", "sysui_demo_allowed", "1"), ("system", "show_touches", "0")] + [
    ("global", key, "1") for key in ("window_animation_scale", "transition_animation_scale", "animator_duration_scale")
]


def run_as(command, **kwargs):
    return adb("shell", f"run-as {PACKAGE} sh -c '{command}'", **kwargs)


def push_pictures():
    """The episodes' pictures, scripts/store-screenshots/episodes, into files/store-video-pictures."""
    staging = "/data/local/tmp/store-video-pictures"
    adb("shell", f"rm -rf {staging}")
    adb("push", str(ROOT / "scripts/store-screenshots/episodes"), staging, capture=True)
    run_as(f"rm -rf {FILES}/store-video-pictures && cp -r {staging} {FILES}/store-video-pictures")
    adb("shell", f"rm -rf {staging}")


def launch():
    adb("shell", "am", "force-stop", PACKAGE)
    adb("shell", "monkey", "-p", PACKAGE, "-c", "android.intent.category.LAUNCHER", "1")


def wait_for_seed(seconds=240):
    """The first launch seeds the reading in the background and writes files/store-video.ready when it is done."""
    deadline = time.time() + seconds
    while time.time() < deadline:
        if (run_as(f"ls {FILES}/store-video.ready", check=False, capture=True) or "").strip():
            return
        nodes()  # answers a "not responding" dialog, if the seed's work raised one
        time.sleep(2)
    raise SystemExit("the sample reading was never seeded: is the installed build one with "
                     "-Pbibleplanner.storeScreenshots=true? If so, look for StoreVideo in adb logcat")


def open_screen(config, screen):
    """Starts the app on one screen of the sample reading, by its StoreScreenshotsScreen code."""
    run_as(f"echo {config['appLanguage']} {config['theme']} {screen} > {FILES}/store-video")
    launch()


def snapshot():
    """What the recording changes on the emulator, for teardown to put back."""
    night = (adb("shell", "cmd", "uimode", "night", capture=True) or "").strip().rsplit(" ", 1)[-1]  # "Night mode: no"
    package = adb("shell", "dumpsys", "package", PACKAGE, check=False, capture=True) or ""
    return {
        "night": night,
        "notifications": f"{NOTIFICATIONS}: granted=true" in package,
        "settings": [(table, key, (adb("shell", "settings", "get", table, key, capture=True) or "").strip())
                     for table, key, _ in SETTINGS],
        "preferences": run_as(f"cat {PREFERENCES} 2>/dev/null", check=False, capture=True) or "",
    }


def setup(config):
    """Seeds the sample reading on a first launch; each scene then starts the app again on its own screen."""
    # A freshly installed app has no files folder until it first runs.
    run_as(f"mkdir -p {FILES}")
    adb("shell", "pm", "grant", PACKAGE, NOTIFICATIONS, check=False)
    push_pictures()
    run_as(f"rm -f {FILES}/store-video.ready")
    for table, key, value in SETTINGS:
        adb("shell", "settings", "put", table, key, value)
    # The system's own theme too, for the keyboard to match the app.
    adb("shell", "cmd", "uimode", "night", "yes" if config["theme"] == "dark" else "no", capture=True)
    for command in DEMO:
        demo(*command)
    for package in SUSPENDED:
        adb("shell", "pm", "suspend", package, check=False)
    open_screen(config, "plan")
    wait_for_seed()


def teardown(saved):
    # A scene that failed while recording leaves the emulator's recorder running, which the next run's start refuses.
    adb("emu", "screenrecord", "stop", check=False)
    for package in SUSPENDED:
        adb("shell", "pm", "unsuspend", package, check=False)
    demo("exit", check=False)  # a failure here must not skip putting the rest back
    adb("shell", "am", "force-stop", PACKAGE, check=False)
    run_as(f"rm -rf {FILES}/store-video {FILES}/store-video.ready {FILES}/store-video-data "
           f"{FILES}/store-video-pictures /data/user/0/{PACKAGE}/databases/store-video.db*", check=False)
    if saved["preferences"]:
        subprocess.run(["adb", "-s", device(), "shell", f"run-as {PACKAGE} sh -c 'cat > {PREFERENCES}'"],
                       input=saved["preferences"], text=True, check=False)
    else:
        run_as(f"rm -f {PREFERENCES}", check=False)
    if not saved["notifications"]:
        adb("shell", "pm", "revoke", PACKAGE, NOTIFICATIONS, check=False)
    if saved["night"] in ("yes", "no", "auto"):
        adb("shell", "cmd", "uimode", "night", saved["night"], check=False, capture=True)
    for table, key, value in saved["settings"]:
        if value in ("", "null"):
            adb("shell", "settings", "delete", table, key, check=False)
        else:
            adb("shell", "settings", "put", table, key, value, check=False)


def stills(config, out_dir):
    """The last frame of every played stretch, which the video holds for a freeze or slides away on a push."""
    for shot in config["shots"]:
        for step in shot["steps"]:
            if step["kind"] != "play":
                continue
            # Rounds half up like StoreVideo.tsx's Math.round (Python's round goes to even), so the names match.
            index = math.floor(step["to"] * FPS + 0.5) - 1
            target = out_dir / f"{step['clip']}_{index}.png"
            target.unlink(missing_ok=True)
            subprocess.run(["ffmpeg", "-y", "-v", "error", "-i", str(out_dir / f"{step['clip']}.mp4"), "-vf",
                            f"select=eq(n\\,{index})", "-frames:v", "1", "-update", "1", str(target)], check=True)
            if not target.exists():
                raise SystemExit(f"{step['clip']}.mp4 has no frame {index} ({step['to']}s); record it again")


def main():
    locale = sys.argv[1]
    only = set(sys.argv[2:])
    config = json.loads((Path(__file__).parent / "locales" / f"{locale}.json").read_text())
    out_dir = ROOT / "build/store-video" / locale / "public"
    raw_dir = ROOT / "build/store-video" / locale / "raw"
    out_dir.mkdir(parents=True, exist_ok=True)
    raw_dir.mkdir(parents=True, exist_ok=True)
    if only == {"--stills"}:
        stills(config, out_dir)
        return
    unknown = only - {scene.get("record") or scene.get("still") for scene in config["scenes"]}
    if unknown:
        raise SystemExit(f"{locale}.json has no scene {', '.join(sorted(unknown))}")
    saved = snapshot()
    try:
        setup(config)
        for scene in config["scenes"]:
            name = scene.get("record") or scene.get("still")
            if only and name not in only:
                continue
            open_screen(config, scene["open"])
            wait_for(scene["waitFor"], seconds=120)
            if "record" in scene:
                record_scene(scene, out_dir, raw_dir)
            else:
                screen = subprocess.run(["adb", "-s", device(), "exec-out", "screencap", "-p"], capture_output=True,
                                        check=True).stdout
                subprocess.run(["ffmpeg", "-y", "-v", "error", "-f", "png_pipe", "-i", "-", "-filter_complex",
                                CLEAN_BAR_FILTER, str(out_dir / f"{name}.png")], input=screen, check=True)
    finally:
        teardown(saved)


if __name__ == "__main__":
    os.chdir(Path(__file__).parent)
    main()
