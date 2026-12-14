"""Local, invite-only Viaggio review server. Requires VIAGGIO_INVITE and PORT."""

import json
import mimetypes
import os
import re
import sqlite3
import stat
import threading
import time
from collections import deque
from contextlib import closing
from datetime import datetime, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import unquote


SITE = Path(__file__).resolve().parent
DATA = SITE.parent / '.amp' / 'in'
SEEDS = [
    ('Hotel', 'Lantern House', 'Kuramae · 4 nights', 16, '15:30'),
    ('Train', 'Seaside Express', 'Tokyo to Kamakura', 18, '09:10'),
    ('Train', 'Skyline Local', 'Asakusa to Haneda', 20, '11:45'),
]
INSERT_PLAN = 'INSERT OR IGNORE INTO plans VALUES (?, ?, ?, ?, ?)'


def field(value, limit, required=False):
    if not isinstance(value, str) or '\0' in value:
        raise ValueError
    value = value.strip()
    # Kotlin String.length counts UTF-16 code units, not Unicode code points.
    if len(value.encode('utf-16-le')) > 2 * limit or (required and not value):
        raise ValueError
    return value


def feedback(body):
    if set(body) != {'name', 'design', 'scene', 'device', 'seconds', 'text'}:
        raise ValueError
    seconds = body['seconds']
    if seconds is not None and (type(seconds) not in (int, float) or not 0 <= seconds <= 86400):
        raise ValueError
    return (field(body['name'], 80, True), field(body['design'], 120),
            field(body['scene'], 120), field(body['device'], 200), seconds,
            field(body['text'], 3000, True), datetime.now(timezone.utc).isoformat())


def plan(body):
    if set(body) != {'kind', 'title', 'detail', 'day', 'time'}:
        raise ValueError
    if body['kind'] not in ('Flight', 'Train', 'Hotel', 'Parking'):
        raise ValueError
    if type(body['day']) is not int or not 14 <= body['day'] <= 21:
        raise ValueError
    if not isinstance(body['time'], str) or not re.fullmatch(r'(?:[01][0-9]|2[0-3]):[0-5][0-9]', body['time']):
        raise ValueError
    return (body['kind'], field(body['title'], 80, True), field(body['detail'], 120),
            body['day'], body['time'])


class ReviewServer(ThreadingHTTPServer):
    def __init__(self, port, invite, public=SITE / 'public', data=DATA):
        if not re.fullmatch('[0-9a-fA-F]{32}', invite):
            raise ValueError('VIAGGIO_INVITE must contain exactly 32 hex characters')
        self.prefix = f'/{invite}/'
        self.public = public
        # Only publish the curated review bundle, never future workspace screenshots.
        self.archive = data / 'review-assets'
        self.database = data / 'review.sqlite3'
        self.recent = deque()
        self.lock = threading.Lock()
        data.mkdir(parents=True, exist_ok=True)
        with closing(self.connect()) as db, db:
            db.execute('PRAGMA journal_mode=WAL')
            db.execute('''CREATE TABLE IF NOT EXISTS feedback (
                id INTEGER PRIMARY KEY, name TEXT, design TEXT, scene TEXT,
                device TEXT, seconds REAL, text TEXT, created TEXT)''')
            db.execute('''CREATE TABLE IF NOT EXISTS plans (
                kind TEXT, title TEXT, detail TEXT, day INTEGER, time TEXT,
                UNIQUE(kind, title, detail, day, time))''')
            db.executemany(INSERT_PLAN, SEEDS)
        super().__init__(('127.0.0.1', port), Handler)

    def connect(self):
        db = sqlite3.connect(self.database)
        db.row_factory = sqlite3.Row
        return db

    def allow_post(self, peer):
        # Bounded in-memory window only; never store addresses in the shared DB.
        with self.lock:
            now = time.monotonic()
            while self.recent and self.recent[0][0] <= now - 60:
                self.recent.popleft()
            if len(self.recent) >= 120 or sum(p == peer for _, p in self.recent) >= 30:
                return False
            self.recent.append((now, peer))
            return True


def open_asset(root, parts):
    # Open each component relative to the previous directory, never following a
    # symlink even if an artifact is replaced while the request is in flight.
    flags = os.O_RDONLY | os.O_NOFOLLOW
    directory = os.open(root, flags | os.O_DIRECTORY)
    try:
        for part in parts[:-1]:
            child = os.open(part, flags | os.O_DIRECTORY, dir_fd=directory)
            os.close(directory)
            directory = child
        fd = os.open(parts[-1], flags | os.O_NONBLOCK, dir_fd=directory)
    finally:
        os.close(directory)
    # fdopen rejects directories without closing the descriptor.
    try:
        info = os.fstat(fd)
        if not stat.S_ISREG(info.st_mode):
            raise ValueError
        return os.fdopen(fd, 'rb'), info.st_size
    except (ValueError, OSError):
        os.close(fd)
        raise


def byte_range(header, size):
    match = re.fullmatch(r'bytes=([0-9]*)-([0-9]*)', header)
    if not match or not size:
        raise ValueError
    start, end = match.groups()
    if not start:
        return max(0, size - int(end)), size - 1
    return int(start), min(int(end), size - 1) if end else size - 1


class Handler(BaseHTTPRequestHandler):
    def setup(self):
        super().setup()
        self.connection.settimeout(15)

    def log_message(self, *args):
        # Standard request logging would disclose the invite.
        pass

    def end_headers(self):
        self.send_header('Referrer-Policy', 'same-origin')
        self.send_header('X-Content-Type-Options', 'nosniff')
        self.send_header('Cache-Control', 'no-store')
        super().end_headers()

    def reply(self, status, value, **headers):
        body = json.dumps(value, ensure_ascii=False).encode()
        self.send_response(status)
        self.send_header('Content-Type', 'application/json; charset=utf-8')
        self.send_header('Content-Length', str(len(body)))
        for key, val in headers.items():
            self.send_header(key, val)
        self.end_headers()
        if self.command != 'HEAD':
            self.wfile.write(body)

    def route(self):
        path = self.path.partition('?')[0]
        if path.startswith(self.server.prefix):
            return path[len(self.server.prefix):]
        return None

    def do_HEAD(self):
        self.do_GET()

    def do_GET(self):
        if self.path == '/healthz':
            return self.reply(200, {'ok': True})
        route = self.route()
        if route is None:
            return self.reply(404, {'error': 'Not found'})
        if route in ('api/feedback', 'api/trip'):
            with closing(self.server.connect()) as db:
                if route == 'api/feedback':
                    rows = db.execute('SELECT * FROM feedback ORDER BY id DESC')
                    result = [dict(row) for row in rows]
                else:
                    rows = db.execute('SELECT * FROM plans ORDER BY day, time, rowid')
                    result = {'format': 'viaggio/1', 'plans': [dict(row) for row in rows]}
            return self.reply(200, result)
        try:
            parts = unquote(route, errors='strict').split('/')
            root = self.server.public
            if parts[0] == 'archive':
                root = self.server.archive
                parts.pop(0)
            elif not parts[-1]:
                parts[-1] = 'index.html'
            if not parts or any(not p or p.startswith('.') or '\\' in p for p in parts):
                raise ValueError
            asset, size = open_asset(root, parts)
        except (OSError, ValueError):
            return self.reply(404, {'error': 'Not found'})
        with asset:
            self.send_asset(asset, parts[-1], size)

    def send_asset(self, asset, name, size):
        start, end = 0, size - 1
        partial = 'Range' in self.headers
        if partial:
            try:
                start, end = byte_range(self.headers['Range'], size)
                if start > end:
                    raise ValueError
            except ValueError:
                return self.reply(416, {'error': 'Invalid range'}, **{'Content-Range': f'bytes */{size}'})
        self.send_response(206 if partial else 200)
        if partial:
            self.send_header('Content-Range', f'bytes {start}-{end}/{size}')
        self.send_header('Accept-Ranges', 'bytes')
        mime = mimetypes.guess_type(name)[0] or 'application/octet-stream'
        if name.lower().endswith('.apk'):
            mime = 'application/vnd.android.package-archive'
        self.send_header('Content-Type', mime)
        download = self.path.partition('?')[2] in ('download', 'download=1')
        if download or name.lower().endswith(('.apk', '.zip', '.aab')):
            self.send_header('Content-Disposition', 'attachment')
        remaining = end - start + 1
        self.send_header('Content-Length', str(remaining))
        self.end_headers()
        if self.command != 'HEAD':
            asset.seek(start)
            try:
                while remaining:
                    chunk = asset.read(min(remaining, 128 * 1024))
                    if not chunk:
                        break
                    self.wfile.write(chunk)
                    remaining -= len(chunk)
            except (BrokenPipeError, ConnectionResetError, TimeoutError):
                pass  # Browsers cancel in-flight video requests when seeking.

    def same_origin(self):
        if self.headers.get('Sec-Fetch-Site', 'same-origin') != 'same-origin':
            return False
        origin = self.headers.get('Origin')
        if origin is None:
            return True  # Native clients. Browser requests must also be JSON (no CORS).
        host = self.headers.get('X-Forwarded-Host') or self.headers.get('Host')
        proto = self.headers.get('X-Forwarded-Proto', 'http')
        return proto in ('http', 'https') and origin == f'{proto}://{host}'

    def do_POST(self):
        route = self.route()
        if route not in ('api/feedback', 'api/plans'):
            return self.reply(404, {'error': 'Not found'})
        if not self.same_origin():
            return self.reply(403, {'error': 'Same origin required'})
        if self.headers.get_content_type() != 'application/json':
            return self.reply(415, {'error': 'Expected application/json'})
        peer = self.headers.get('X-Forwarded-For', self.client_address[0]).split(',')[-1].strip()
        if not self.server.allow_post(peer):
            return self.reply(429, {'error': 'Too many posts. Try again in a minute.'})
        try:
            lengths = self.headers.get_all('Content-Length', [])
            if 'Transfer-Encoding' in self.headers or len(lengths) != 1 or not re.fullmatch('[0-9]+', lengths[0]):
                raise ValueError
            length = int(lengths[0])
            if length > 16384:
                return self.reply(413, {'error': 'Body too large'})
            raw = self.rfile.read(length)
            if len(raw) != length:
                raise ValueError
            body = json.loads(raw.decode())
            if not isinstance(body, dict):
                raise ValueError
            values = feedback(body) if route == 'api/feedback' else plan(body)
        except (ValueError, RecursionError):
            return self.reply(400, {'error': 'Invalid fields or JSON'})

        with closing(self.server.connect()) as db, db:
            if route == 'api/feedback':
                cursor = db.execute('INSERT INTO feedback VALUES (NULL, ?, ?, ?, ?, ?, ?, ?)', values)
                record = db.execute('SELECT * FROM feedback WHERE id=?', (cursor.lastrowid,)).fetchone()
                status = 201
            else:
                # Serialize inserts and the Android 100-plan limit in one transaction.
                cursor = db.execute(INSERT_PLAN, values)
                status = 201 if cursor.rowcount else 200
                if db.execute('SELECT count(*) FROM plans').fetchone()[0] > 100:
                    db.rollback()
                    return self.reply(409, {'error': 'Trip is full'})
                record = dict(zip(('kind', 'title', 'detail', 'day', 'time'), values))
        self.reply(status, dict(record))


if __name__ == '__main__':
    with ReviewServer(int(os.environ['PORT']), os.environ['VIAGGIO_INVITE']) as server:
        server.serve_forever()
