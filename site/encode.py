"""Build the review gallery's MP4s from the FilmTest additional output folder."""

from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
import shutil
import subprocess
import sys
import zipfile


def encode(first):
    name = first.name.removesuffix('-100.jpg')
    target = Path(__file__).parent / 'public' / 'films'
    target.mkdir(exist_ok=True)
    output = target / f'{name}.mp4'
    # Keep every frame of motion. Give the viewer a second at each stop.
    subprocess.run([
        'ffmpeg', '-v', 'error', '-y', '-framerate', '125/4', '-start_number', '100',
        '-i', str(first.with_name(f'{name}-%d.jpg')),
        '-vf', 'loop=30:size=1:start=31,tpad=start=29:start_mode=clone:stop=15:stop_mode=clone,scale=trunc(iw/2)*2:trunc(ih/2)*2,setsar=1',
        '-pix_fmt', 'yuv420p', '-c:v', 'libx264', '-threads', '4', '-preset', 'fast',
        '-crf', '16', '-movflags', '+faststart', '-an', str(output.with_suffix('.tmp.mp4')),
    ], check=True)
    output.with_suffix('.tmp.mp4').replace(output)
    shutil.copyfile(first, output.with_suffix('.jpg'))
    return output


if __name__ == '__main__':
    sources = sorted(Path(sys.argv[1]).rglob('*-100.jpg'))
    if len(sources) != 36 or any(not p.with_name(p.name.replace('100.jpg', '155.jpg')).exists() for p in sources):
        raise SystemExit('Expected 36 complete sequences from FilmTest')
    with ThreadPoolExecutor(4) as pool:
        files = list(pool.map(encode, sources))
    archive = Path(__file__).resolve().parents[1] / '.amp/in/review-assets/Films.zip'
    archive.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(archive.with_suffix('.tmp'), 'w') as package:
        for output in files:
            package.write(output, output.name)
    archive.with_suffix('.tmp').replace(archive)
