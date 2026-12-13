#!/usr/bin/env python3
"""Turn sparse MotionCapture PNGs into web movies, posters and labelled comparisons.

Run after scripts/record-motion.sh, or pass --watch to encode each completed take
as it arrives. For gestures, run the recorder with LAYOUTS=portrait SCENE=touch
DESIGNS="1 7 10", then pass --gestures. Pass --verify to audit existing movies
against their input PNGs instead.
Requires ffmpeg with libx264, ffprobe, cwebp and ImageMagick 7 (magick).
"""
import argparse
import json
from fractions import Fraction
from pathlib import Path
import subprocess
import tempfile
import time

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "docs" / "motion"
FPS = 60
# UI Automation can return a previous design before Android has finished the
# first draw. Both scenes hold for one second before any interaction.
# Use the final real image in that hold for the poster and ticks 0 through 59.
OPENING = 59
SIZES = {"portrait": (720, 1616), "landscape": (1616, 720),
         "foldable": (1260, 1052), "tablet": (1680, 1120)}
NAMES = {1: "Hanami", 3: "Grove", 2: "Firefly", 6: "Dispatch", 7: "Interval",
         4: "Aperture", 9: "Interchange", 10: "Airpost", 8: "Afterglow"}
TOUR = (1, 6, 9)
TOUCH = (1, 7, 10)
FFMPEG = ["ffmpeg", "-y", "-hide_banner", "-nostdin", "-loglevel", "error",
          "-filter_threads", "1", "-filter_complex_threads", "1"]
ENCODE = ["-an", "-c:v", "libx264", "-threads", "3", "-preset", "veryfast",
          "-tune", "animation", "-crf", "18", "-pix_fmt", "yuv420p",
          "-color_primaries", "bt709", "-colorspace", "bt709", "-color_trc", "bt709",
          "-movflags", "+faststart", "-fps_mode", "cfr", "-r", str(FPS)]


def run(cmd):
    subprocess.run(cmd, check=True)


def check(movie, count, size):
    """Check all display timestamps, including held frames and reorderings."""
    result = json.loads(subprocess.check_output([
        "ffprobe", "-v", "error", "-select_streams", "v:0", "-show_entries",
        "stream=codec_name,pix_fmt,width,height,avg_frame_rate,nb_frames,duration_ts,time_base:packet=pts",
        "-of", "json", movie]))
    stream = result["streams"][0]
    unit = Fraction(stream["time_base"]) * FPS
    ticks = sorted(int(p["pts"]) for p in result["packets"])
    if not (stream["codec_name"] == "h264" and stream["pix_fmt"] == "yuv420p"
            and (stream["width"], stream["height"]) == size
            and Fraction(stream["avg_frame_rate"]) == FPS
            and int(stream["nb_frames"]) == len(ticks) == count
            and int(stream["duration_ts"]) * unit == count
            and all(t * unit == n for n, t in enumerate(ticks))):
        raise ValueError(f"{movie}: unexpected dimensions, encoding or cadence: {stream}")
    with movie.open("rb") as file:
        header = file.read(64)
        if b"moov" not in header:
            raise ValueError(f"{movie}: MP4 missing faststart metadata")


def luma_frames(inputs, crop=""):
    """Small normalized thumbnails keep the independent audit affordable."""
    data = subprocess.check_output(FFMPEG + ["-threads", "1"] + inputs + [
        "-vf", crop + "scale=48:48:out_color_matrix=bt709:flags=area,format=yuv420p,extractplanes=y",
        "-fps_mode", "passthrough", "-f", "rawvideo", "-"])
    pixels = 48 * 48
    return [data[n:n+pixels] for n in range(0, len(data), pixels)]


def poster_bytes(folder):
    return subprocess.check_output(["cwebp", "-quiet", "-q", "88", "-sharp_yuv",
                                    folder / f"{OPENING:04d}.png", "-o", "-"])


def verify(folder, movie, count, size):
    """Compare every decoded tick to its assigned PNG, independent of ffconcat."""
    check(movie, count, size)
    if poster_bytes(folder) != movie.with_suffix(".webp").read_bytes():
        raise ValueError(f"{movie}: poster differs from the opening frame, check cwebp version")
    ids = sorted(int(p.stem) for p in folder.glob("[0-9][0-9][0-9][0-9].png"))
    originals = luma_frames(["-pattern_type", "glob", "-i", str(folder / "????.png")])
    encoded = luma_frames(["-i", movie])
    if len(originals) != len(ids) or not ids or ids[0] != 0 or ids[-1] != count - 1 or len(encoded) != count:
        raise ValueError(f"{movie}: incomplete decode or input sequence")
    originals[0] = originals[ids.index(OPENING)]
    worst = (0, 0)
    for pos, (first, end) in enumerate(zip(ids, ids[1:] + [count])):
        source = originals[pos]
        for n in range(first, end):
            error = sum(abs(a - b) for a, b in zip(source, encoded[n])) / len(source)
            worst = max(worst, (error, n))
    print(f"{movie.relative_to(ROOT)}  {count} ticks  worst luma MAE {worst[0]:.3f}/255 "
          f"at tick {worst[1]}", flush=True)
    if worst[0] > 2:
        raise ValueError(f"{movie}: check visual timing at tick {worst[1]}")


def encode(folder, target, count, size):
    """A frame occupies its numbered tick through the one before the next PNG."""
    ids = sorted(int(f.stem) for f in folder.glob("[0-9][0-9][0-9][0-9].png"))
    if ids[:2] != [0, OPENING] or ids[-1] != count - 1:
        raise ValueError(f"{folder}: incomplete {count}-frame take")
    target.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=ROOT / ".scratch") as scratch:
        tmp = Path(scratch)
        # Decode the sparse sequence, not a 720-image copy. The fps filter holds
        # each picture up to the exact tick of the following capture.
        (tmp / "take").symlink_to(folder.resolve(), target_is_directory=True)
        listing = tmp / "frames.ffconcat"
        with listing.open("w") as file:
            print("ffconcat version 1.0", file=file)
            for a, b in zip(ids, ids[1:] + [count]):
                print(f"file take/{a or OPENING:04d}.png\noption framerate {FPS}\nduration {(b-a)/FPS:.9f}", file=file)
        movie = tmp / "clip.mp4"
        run(FFMPEG + ["-threads", "2", "-f", "concat", "-safe", "0", "-i", listing,
                      "-vf", f"scale=out_color_matrix=bt709,format=yuv420p,fps={FPS}",
                      "-frames:v", str(count)] + ENCODE + [movie])
        check(movie, count, size)
        poster = tmp / "poster.webp"
        poster.write_bytes(poster_bytes(folder))
        poster.replace(target.with_suffix(".webp"))
        movie.replace(target)
    print(f"{target.relative_to(ROOT)}  {len(ids)} captures → {count} ticks  "
          f"{target.stat().st_size/1e6:.2f} MB", flush=True)


def verify_comparison(layout, ids, name, count):
    """Make sure each phone in the horizontal composite stays in sync."""
    movie = ROOT / "docs" / name
    check(movie, count, (1548, 1182))
    for pos, n in enumerate(ids):
        clip = luma_frames(["-i", OUT / layout / f"{n}.mp4"])
        panel = luma_frames(["-i", movie], f"crop=480:1078:{18+516*pos}:78,")
        if len(clip) != count or len(panel) != count:
            raise ValueError(f"{name}: truncated comparison or original")
        errors = [sum(abs(a-b) for a, b in zip(c, p)) / len(c) for c, p in zip(clip, panel)]
        print(f"{name}  {NAMES[n]}  worst luma MAE {max(errors):.3f}/255", flush=True)
        if max(errors) > 2:
            raise ValueError(f"{name}: compare {NAMES[n]} at tick {errors.index(max(errors))}")


def comparison(layout, ids, name, count):
    target = ROOT / "docs" / name
    clips = [OUT / layout / f"{n}.mp4" for n in ids]
    if not all(p.is_file() for p in clips):
        return
    if target.exists() and all(target.stat().st_mtime >= p.stat().st_mtime for p in clips):
        return
    with tempfile.TemporaryDirectory(dir=ROOT / ".scratch") as scratch:
        title = Path(scratch) / "title.png"
        movie = Path(scratch) / "comparison.mp4"
        labels = ["magick", "-size", "1548x78", "xc:#141412", "-gravity", "center",
                  "-fill", "#fff5de", "-font", ROOT / "docs/fonts/plex_bold.ttf", "-pointsize", "24"]
        inputs, filters = [], []
        for pos, (n, clip) in enumerate(zip(ids, clips)):
            labels += ["-annotate", f"{(pos-1)*516:+d}+0", f"0{pos+1}   /   {NAMES[n].upper()}"]
            inputs += ["-threads", "1", "-i", clip]
            filters.append(f"[{pos}:v]scale=480:1078:flags=lanczos,setsar=1,"
                           f"pad=516:1104:18:0:color=0x141412[p{pos}]")
        run(labels + [f"PNG24:{title}"])
        filters += ["[p0][p1][p2]hstack=inputs=3:shortest=1[phones]",
                    "[3:v]scale=out_color_matrix=bt709,format=yuv420p,setsar=1[top]",
                    "[top][phones]vstack=inputs=2:shortest=0[film]"]
        run(FFMPEG + inputs + ["-framerate", str(FPS), "-i", title,
                               "-filter_complex", ";".join(filters), "-map", "[film]",
                               "-frames:v", str(count)] + ENCODE + [movie])
        check(movie, count, (1548, 1182))
        movie.replace(target)
    print(f"{target.relative_to(ROOT)}  {count} ticks  {target.stat().st_size/1e6:.2f} MB", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--frames", type=Path, default=ROOT / ".scratch/frames")
    parser.add_argument("--encore", action="store_true", help="encode the nine signature interactions")
    parser.add_argument("--gestures", action="store_true", help="encode the three completed touch takes only")
    parser.add_argument("--touch-dir", type=Path, help="directory containing touch-* (defaults to frames/portrait)")
    parser.add_argument("--touch-10", type=Path, help="override the Airpost touch take with a separate capture")
    parser.add_argument("--watch", action="store_true", help="wait for all 36 done markers")
    parser.add_argument("--force", action="store_true", help="ignore existing output files")
    parser.add_argument("--verify", action="store_true", help="audit all existing frames and display timestamps")
    args = parser.parse_args()
    (ROOT / ".scratch").mkdir(exist_ok=True)
    if args.encore:
        for n in NAMES:
            action = verify if args.verify else encode
            action(args.frames / "portrait" / f"encore-{n}", OUT / "encore" / f"{n}.mp4", 510, SIZES["portrait"])
        return
    if args.gestures:
        touch_dir = args.touch_dir or args.frames / "portrait"
        for n in TOUCH:
            action = verify if args.verify else encode
            folder = args.touch_10 if n == 10 and args.touch_10 else touch_dir / f"touch-{n}"
            action(folder, OUT / "gestures" / f"{n}.mp4", 510, SIZES["portrait"])
        if args.verify:
            verify_comparison("gestures", TOUCH, "gestures.mp4", 510)
        else:
            comparison("gestures", TOUCH, "gestures.mp4", 510)
        return
    if args.verify:
        for layout, size in SIZES.items():
            for n in NAMES:
                verify(args.frames / layout / f"tour-{n}", OUT / layout / f"{n}.mp4", 720, size)
        verify_comparison("portrait", TOUR, "gate-change.mp4", 720)
        return
    force = args.force
    while True:
        complete = 0
        for layout, size in SIZES.items():
            for n in NAMES:
                folder = args.frames / layout / f"tour-{n}"
                marker = folder / "done"
                if not marker.is_file():
                    continue
                target = OUT / layout / f"{n}.mp4"
                poster = target.with_suffix(".webp")
                if force or not target.exists() or not poster.exists() or target.stat().st_mtime < marker.stat().st_mtime:
                    encode(folder, target, 720, size)
                complete += 1
            if layout == "portrait":
                comparison(layout, TOUR, "gate-change.mp4", 720)
        force = False
        if not args.watch or complete == len(NAMES) * len(SIZES):
            print(f"{complete} completed tours", flush=True)
            return
        time.sleep(2)


if __name__ == "__main__":
    main()
