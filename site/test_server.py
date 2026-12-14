"""Run with python3 -B -m unittest discover -s site."""

import json
import tempfile
import threading
import unittest
from concurrent.futures import ThreadPoolExecutor
from contextlib import closing
from datetime import datetime
from http.client import HTTPConnection
from pathlib import Path

from server import ReviewServer


INVITE = 'a1' * 16
PREFIX = f'/{INVITE}/'
NOTE = dict(name='Blue', design='Orbit', scene='Trip', device='Phone',
            seconds=2.75, text='Easy to read.')
PLAN = dict(kind='Train', title='River Local', detail='上野 → 浅草', day=17, time='08:30')


class ReviewTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        root = Path(temp.name)
        self.public = root / 'public'
        self.public.mkdir()
        (self.public / 'index.html').write_bytes(b'hello')
        self.data = root / 'data'
        self.archive = self.data / 'review-assets'
        self.archive.mkdir(parents=True)
        (self.archive / 'demo.mp4').write_bytes(b'0123456789')
        self.start_server()

    def start_server(self):
        self.server = ReviewServer(0, INVITE, self.public, self.data)
        self.thread = threading.Thread(target=self.server.serve_forever, args=(0.01,))
        self.thread.start()

    def stop_server(self):
        self.server.shutdown()
        self.thread.join()
        self.server.server_close()

    def tearDown(self):
        self.stop_server()

    def request(self, path, status=200, method='GET', body=None, **headers):
        with closing(HTTPConnection(*self.server.server_address, timeout=5)) as client:
            client.request(method, path, body, headers)
            response = client.getresponse()
            data = response.read()
            self.assertEqual(response.status, status, (path, data[:100]))
            return response.headers, data

    def get(self, route):
        return json.loads(self.request(PREFIX + 'api/' + route)[1])

    def post(self, route, body, status=201, **headers):
        headers.setdefault('Content-Type', 'application/json')
        _, data = self.request(PREFIX + 'api/' + route, status, 'POST', json.dumps(body), **headers)
        return json.loads(data)

    def test_invite_required_even_on_loopback(self):
        self.assertEqual(self.server.server_address[0], '127.0.0.1')
        for invite in ('', 'x' * 32, INVITE[:-1]):
            with self.assertRaises(ValueError):
                ReviewServer(0, invite, self.public, self.data)
        self.request('/healthz')
        self.assertEqual(self.request(PREFIX)[1], b'hello')
        for path in ('/', '/index.html', '/archive/demo.mp4', '/api/feedback',
                     '/api/trip', '/' + '0' * 32 + '/api/trip'):
            self.request(path, 404)
        self.request('/api/feedback', 404, 'POST')

    def test_only_regular_files_under_the_mounts(self):
        (self.public / 'link').symlink_to(self.data)
        (self.archive / 'alias').symlink_to(self.archive / 'demo.mp4')
        (self.public / 'folder').mkdir()
        for path in ('archive', 'archive/', 'folder', 'folder/', 'archive/alias',
                     'link/review.sqlite3', 'archive/../review.sqlite3',
                     'archive/%2e%2e%2freview.sqlite3', '../data/review.sqlite3',
                     '%2fetc/passwd', '%00', '%ff', 'index.html/../index.html'):
            with self.subTest(path=path):
                self.request(PREFIX + path, 404)
        self.request(PREFIX + 'archive/demo.mp4', 404, 'POST')
        self.assertEqual(self.request(PREFIX + 'archive/demo.mp4')[1], b'0123456789')

    def test_ranges_head_and_download(self):
        path = PREFIX + 'archive/demo.mp4'
        headers, data = self.request(path, method='HEAD')
        self.assertEqual(data, b'')
        self.assertEqual(headers['Content-Type'], 'video/mp4')
        self.assertEqual(headers['Content-Length'], '10')
        self.assertEqual(headers['Accept-Ranges'], 'bytes')
        for spec, result, bounds in [('2-4', b'234', '2-4'), ('7-', b'789', '7-9'),
                                     ('-2', b'89', '8-9'), ('9-99', b'9', '9-9')]:
            headers, data = self.request(path, 206, Range='bytes=' + spec)
            self.assertEqual(data, result)
            self.assertEqual(headers['Content-Range'], f'bytes {bounds}/10')
        for spec in ('10-', '-0', '5-4', '0-2,4-6', '-'):
            headers, _ = self.request(path, 416, Range='bytes=' + spec)
            self.assertEqual(headers['Content-Range'], 'bytes */10')
        (self.public / 'preview.apk').write_bytes(b'apk')
        for url in (path + '?download', PREFIX + 'preview.apk'):
            self.assertEqual(self.request(url)[0]['Content-Disposition'], 'attachment')

    def test_feedback_shared_between_two_users_and_persisted(self):
        self.assertEqual(self.get('feedback'), [])
        origin = 'http://%s:%d' % self.server.server_address
        first = self.post('feedback', NOTE, Origin=origin)
        self.assertEqual(set(first), set(NOTE) | {'id', 'created'})
        self.assertIsNotNone(datetime.fromisoformat(first['created']).tzinfo)
        self.assertEqual(self.get('feedback'), [first])
        second = self.post('feedback', dict(NOTE, name='Green', seconds=None, text='もっと大きく'))
        self.assertGreater(second['id'], first['id'])
        self.assertIsNone(second['seconds'])
        self.stop_server()
        self.start_server()
        self.assertEqual(self.get('feedback'), [second, first])
        with closing(self.server.connect()) as db:
            self.assertEqual(db.execute('PRAGMA journal_mode').fetchone()[0], 'wal')

    def test_feedback_validation_and_origin(self):
        for patch in ({'name': ' '}, {'text': 'a' * 3001}, {'device': 1}, {'seconds': -1},
                      {'seconds': True}, {'seconds': float('nan')}, {'seconds': 1e6}, {'id': 5}):
            self.post('feedback', dict(NOTE, **patch), 400)
        self.post('feedback', [], 400)
        self.post('feedback', dict(NOTE, text='x' * 17000), 413)
        self.post('feedback', NOTE, 403, Origin='https://elsewhere.invalid')
        self.post('feedback', NOTE, 403, **{'Sec-Fetch-Site': 'cross-site'})
        self.post('feedback', NOTE, 415, **{'Content-Type': 'text/plain'})
        self.assertEqual(self.get('feedback'), [])
        self.post('feedback', NOTE, Origin='https://reviews.example', **{
            'X-Forwarded-Host': 'reviews.example', 'X-Forwarded-Proto': 'https'})

    def test_trip_shape_order_and_concurrent_deduplication(self):
        trip = self.get('trip')
        self.assertEqual(trip['format'], 'viaggio/1')
        self.assertEqual([p['day'] for p in trip['plans']], [16, 18, 20])
        for p in trip['plans']:
            self.assertEqual(set(p), set(PLAN))
            self.post('plans', p, 200)

        def add_plan(_):
            with closing(HTTPConnection(*self.server.server_address, timeout=5)) as client:
                client.request('POST', PREFIX + 'api/plans', json.dumps(PLAN),
                               {'Content-Type': 'application/json'})
                response = client.getresponse()
                self.assertEqual(json.loads(response.read()), PLAN)
                return response.status

        with ThreadPoolExecutor(max_workers=4) as pool:
            self.assertCountEqual(pool.map(add_plan, range(4)), [201, 200, 200, 200])
        self.assertEqual(self.post('plans', PLAN, 200), PLAN)
        self.stop_server()
        self.start_server()
        trip['plans'].insert(1, PLAN)
        self.assertEqual(self.get('trip'), trip)

    def test_trip_stays_within_android_import_limit(self):
        with closing(self.server.connect()) as db, db:
            db.executemany("INSERT INTO plans VALUES ('Hotel', ?, '', 16, '14:30')",
                           [(f'Hotel {n}',) for n in range(96)])
        self.post('plans', PLAN, 201)
        self.post('plans', PLAN, 200)
        self.post('plans', dict(PLAN, day=20), 409)
        self.assertEqual(len(self.get('trip')['plans']), 100)

    def test_plan_validation(self):
        for patch in ({'kind': 'Bus'}, {'reference': 'not shared'}, {'title': ' '},
                      {'title': '🚆' * 41}, {'detail': 'a' * 121}, {'day': 17.0},
                      {'day': 22}, {'time': '24:00'}, {'time': '9:00'}, {'time': '09:60'}):
            self.post('plans', dict(PLAN, **patch), 400)
        self.assertEqual(len(self.get('trip')['plans']), 3)

    def test_rate_limit(self):
        seed = self.get('trip')['plans'][0]
        for _ in range(30):
            self.post('plans', seed, 200)
        self.post('feedback', NOTE, 429)
        self.assertEqual(self.get('feedback'), [])


if __name__ == '__main__':
    unittest.main()
