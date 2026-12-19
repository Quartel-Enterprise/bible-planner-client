"""The store preview video's narration and music, from ElevenLabs (docs/store-video.md).

    python elevenlabs.py narration <locale>   # every take of the script, into build/store-video/<locale>/voice/
    python elevenlabs.py music                # the background track, into build/store-video/music-<hash>.mp3
    python elevenlabs.py prepare <locale>     # the chosen take, cut into its lines, and the music into public/; the render's props

Spends credits of the ElevenLabs account the key belongs to, so it never asks twice for the same audio: each file is
named after a hash of its request (voice, model, settings, text), and a changed request makes a new one. The key comes from ELEVENLABS_API_KEY or ~/.elevenlabs_key and is never printed.
Audio is licensed for commercial use only while generated under a paid plan.
"""
import base64
import hashlib
import json
import os
import re
import subprocess
import sys
import urllib.error
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
API = "https://api.elevenlabs.io/v1"
HERE = Path(__file__).parent
TIMING = json.loads((HERE / "remotion/src/timing.json").read_text())  # when StoreVideo.tsx starts each line


def key():
    value = os.environ.get("ELEVENLABS_API_KEY")
    if not value:
        path = Path.home() / ".elevenlabs_key"
        if not path.exists():
            raise SystemExit("Set ELEVENLABS_API_KEY or write the key to ~/.elevenlabs_key (chmod 600).")
        value = path.read_text().strip()
    return value


def post(path, body):
    request = urllib.request.Request(f"{API}/{path}", data=json.dumps(body).encode(),
                                     headers={"xi-api-key": key(), "Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(request, timeout=300) as response:
            return response.read()
    except urllib.error.HTTPError as error:
        raise SystemExit(f"ElevenLabs refused {path}: {error.code} {error.read()[:300].decode(errors='replace')}")


def locale_paths(locale):
    config = json.loads((HERE / "locales" / f"{locale}.json").read_text())
    base = ROOT / "build/store-video" / locale
    return config, base


def script_request(voice, lines):
    """The whole script in one request: lines asked for one by one each start and close like a slogan, and the
    narration sounds chopped."""
    return {
        "text": " ".join(lines),
        "model_id": voice["model"],
        "language_code": voice["languageCode"],
        "voice_settings": {"stability": voice["stability"], "similarity_boost": voice["similarity"]},
    }


def digest(*parts):
    return hashlib.sha1(json.dumps(parts, sort_keys=True).encode()).hexdigest()[:10]


def take_file(base, voice, lines, take):
    return base / "voice" / f"take{take}-{digest(voice['id'], script_request(voice, lines))}.mp3"


def narration(locale):
    """Each take's audio, and beside it when each character is spoken, which is where prepare cuts the lines."""
    config, base = locale_paths(locale)
    voice, lines = config["voice"], config["lines"]
    for take in range(1, voice["takes"] + 1):
        out = take_file(base, voice, lines, take)
        if out.exists():
            continue
        out.parent.mkdir(parents=True, exist_ok=True)
        path = f"text-to-speech/{voice['id']}/with-timestamps?output_format=mp3_44100_192"
        answer = json.loads(post(path, script_request(voice, lines)))
        out.with_suffix(".json").write_text(json.dumps(answer["alignment"]))
        out.write_bytes(base64.b64decode(answer["audio_base64"]))
        print(f"take {take}")


def line_starts(lines, alignment):
    """When each line after the first starts in the reading of the whole script, in seconds."""
    if "".join(alignment["characters"]) != " ".join(lines):
        raise SystemExit("The reading's timestamps are of another text than the script's")
    starts, at = [], 0
    for line in lines[:-1]:
        at += len(line) + 1
        starts.append(alignment["character_start_times_seconds"][at])
    return starts


def silences(path):
    """The reading's pauses, as (start, end) in seconds."""
    log = subprocess.run(["ffmpeg", "-hide_banner", "-i", str(path), "-af", "silencedetect=n=-38dB:d=0.15", "-f", "null",
                          "-"], capture_output=True, text=True, check=True).stderr
    return list(zip(map(float, re.findall(r"silence_start: (-?[\d.]+)", log)),
                    map(float, re.findall(r"silence_end: ([\d.]+)", log))))


def cuts(starts, pauses, length, margin=0.1):
    """What to cut for each line, (start, end) in seconds: from pause to pause, with a little of each. A character's
    timestamps count the pause after it, so where a line ends is heard, not read from them."""
    result, begin = [], 0
    for number, start in enumerate(starts, 1):
        pause = min(pauses, key=lambda it: abs(it[1] - start), default=None)
        if pause is None or abs(pause[1] - start) > 0.3:
            raise SystemExit(f"No pause between lines {number} and {number + 1} (at {start:.2f}s); pick another take")
        room = min(margin, (pause[1] - pause[0]) / 2)
        result.append((begin, pause[0] + room))
        begin = pause[1] - room
    return [*result, (begin, length)]


def music_request(track):
    return {
        "prompt": track["prompt"],
        "music_length_ms": round(track["seconds"] * 1000),
        "model_id": "music_v2",
        "force_instrumental": True,
    }


def music_track():
    """One track for every locale's video."""
    return json.loads((HERE / "music.json").read_text())


def music_file(track):
    return ROOT / "build/store-video" / f"music-{digest(music_request(track))}.mp3"


def music():
    track = music_track()
    out = music_file(track)
    if out.exists():
        print(f"{out.name} is already there")
        return
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_bytes(post("music?output_format=mp3_44100_192", music_request(track)))
    print(out)


def seconds(path):
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(path)],
                         capture_output=True, text=True, check=True).stdout
    return round(float(out), 3)


def check_lines_fit(locale, config, durations):
    """The shots' lengths come from their steps, not from the lines, and StoreVideo.tsx starts each line a moment into
    its shot (timing.json): a longer line would still be playing when the next one starts."""
    lengths = [sum(step["to"] - step["from"] if step["kind"] == "play" else step["seconds"] for step in shot["steps"])
               for shot in config["shots"]]
    room = [length - TIMING["voiceAtSeconds"] for length in lengths]
    room.append(config["endSeconds"] - TIMING["endVoiceAtSeconds"])
    late = [f"line {i + 1}: {spoken:.2f}s in {fits:.2f}s" for i, (spoken, fits) in enumerate(zip(durations, room))
            if spoken > fits]
    if late:
        raise SystemExit(f"{locale}.json: lines longer than their shots ({'; '.join(late)}); shorten them, lengthen "
                         "the shots' steps, or pick another take")


def prepare(locale):
    """The chosen take at -16 LUFS, cut into its lines as public/voice<n>.wav; the music as public/music.wav; and the props
    the render reads (the locale, how long each line and the music last)."""
    config, base = locale_paths(locale)
    voice, lines = config["voice"], config["lines"]
    if len(lines) != len(config["shots"]) + 1:
        raise SystemExit(f"{locale}.json needs one line per shot plus the end card's: "
                         f"{len(config['shots'])} shots, {len(lines)} lines")
    public = base / "public"
    public.mkdir(parents=True, exist_ok=True)
    source = take_file(base, voice, lines, voice["take"])
    if not source.exists():
        raise SystemExit(f"{source.relative_to(ROOT)} is missing: voice.take is {voice['take']} but narration made "
                         f"{voice['takes']} take(s) of this script; raise voice.takes, run narration, pick again")
    reading = base / "voice" / "reading.wav"
    # The whole reading at once, so a line keeps its loudness next to the others.
    subprocess.run(["ffmpeg", "-y", "-v", "error", "-i", str(source), "-af",
                    "loudnorm=I=-16:TP=-1.5:LRA=7,aresample=48000", "-ac", "1", str(reading)], check=True)
    starts = line_starts(lines, json.loads(source.with_suffix(".json").read_text()))
    durations = []
    for i, (start, end) in enumerate(cuts(starts, silences(reading), seconds(reading)), 1):
        out = public / f"voice{i}.wav"
        fades = f"afade=t=in:d=0.02,afade=t=out:st={end - start - 0.04:.3f}:d=0.04"
        subprocess.run(["ffmpeg", "-y", "-v", "error", "-i", str(reading), "-af",
                        f"atrim={start:.3f}:{end:.3f},asetpts=PTS-STARTPTS,{fades}", str(out)], check=True)
        durations.append(seconds(out))
    check_lines_fit(locale, config, durations)
    subprocess.run(["ffmpeg", "-y", "-v", "error", "-i", str(music_file(music_track())), "-ar", "48000",
                    str(public / "music.wav")],
                   check=True)
    video = {key: config[key] for key in ("shots", "endCard", "endSeconds")}
    props = {"video": video, "voiceSeconds": durations, "musicSeconds": seconds(public / "music.wav")}
    (base / "props.json").write_text(json.dumps(props))
    print(json.dumps({"voiceSeconds": durations, "musicSeconds": props["musicSeconds"]}))


if __name__ == "__main__":
    if sys.argv[1:] == ["music"]:
        music()
    elif len(sys.argv) == 3 and sys.argv[1] in ("narration", "prepare"):
        {"narration": narration, "prepare": prepare}[sys.argv[1]](sys.argv[2])
    else:
        raise SystemExit(__doc__)
