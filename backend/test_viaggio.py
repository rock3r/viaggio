import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from mcp import Client, StdioServerParameters
from pydantic import ValidationError
from starlette.testclient import TestClient

import viaggio

PARKING = {"kind": "Parking", "title": "MXP P2", "detail": "", "day": 14, "time": "09:45"}
RETURN = {"kind": "Flight", "title": "NH 207", "detail": "HND to MXP", "day": 21, "time": "12:00"}
LISBON = json.loads(Path(__file__).with_name("lisbon.json").read_text(encoding="utf-8"))


class BridgeTests(unittest.IsolatedAsyncioTestCase):
    def setUp(self):
        directory = self.enterContext(tempfile.TemporaryDirectory())
        db = Path(directory) / "test.sqlite3"
        self.enterContext(patch.object(viaggio, "DB", db))
        self.env = {"VIAGGIO_DB": str(db)}
        self.http = self.enterContext(TestClient(viaggio.app, base_url="http://127.0.0.1"))

    def cli(self, command, payload=None):
        return subprocess.run(
            [sys.executable, viaggio.__file__, command],
            env=self.env,
            encoding="utf-8",
            check=False,
            capture_output=True,
            input=json.dumps(payload),
            timeout=10,
        )

    async def test_stdio_handshake_and_shared_http_storage(self):
        server = StdioServerParameters(
            command=sys.executable, args=[viaggio.__file__, "mcp"], env=self.env
        )
        # Explicitly exercise initialize + initialized, not just modern server/discover.
        async with Client(server, mode="legacy", read_timeout_seconds=10) as client:
            self.assertEqual(client.session.initialize_result.server_info.name, "Viaggio")
            tools = await client.list_tools()
            self.assertEqual({t.name for t in tools.tools}, {"read_trip", "add_plan"})
            self.assertEqual(self.http.post("/plans", json=PARKING).json(), PARKING)
            response = await client.call_tool("read_trip")
            self.assertFalse(response.is_error)
            self.assertEqual(response.structured_content, self.http.get("/trip").json())
            self.assertEqual(response.structured_content["plans"][0], PARKING)

            invalid = {**RETURN, "reference": "TEST-ONLY"}
            error = await client.call_tool("add_plan", {"plan": invalid})
            self.assertTrue(error.is_error)
            self.assertNotIn("TEST-ONLY", str(error.content))
            self.assertEqual(self.http.get("/trip").json(), response.structured_content)
            saved = await client.call_tool("add_plan", {"plan": RETURN})
            self.assertEqual(saved.structured_content, RETURN)
        self.assertEqual(self.http.get("/trip").json()["plans"][-1], RETURN)

    def test_invalid_http_input_does_not_change_trip(self):
        original = self.http.get("/trip").json()
        for change in (
            {"kind": "Bus"},
            {"title": "  "},
            {"title": "𠮷" * 41},
            {"detail": "x" * 121},
            {"day": 13},
            {"day": 22},
            {"day": "14"},
            {"time": "1:30"},
            {"time": "24:00"},
            {"time": "10:60"},
            {"reference": "TEST-ONLY"},
        ):
            with self.subTest(change=change):
                response = self.http.post("/plans", json={**PARKING, **change})
                self.assertEqual(response.status_code, 400)
        headers = {"content-type": "application/json"}
        self.assertEqual(self.http.post("/plans", headers=headers, content="{").status_code, 400)
        self.assertEqual(self.http.post("/plans", json="x" * 8192).status_code, 413)
        self.assertEqual(self.http.post("/plans", content=json.dumps(PARKING)).status_code, 415)
        self.assertEqual(self.http.get("/trip", headers={"host": "other.invalid"}).status_code, 400)
        origin = {"origin": "https://other.invalid"}
        self.assertEqual(self.http.post("/plans", headers=origin, json=PARKING).status_code, 403)
        self.assertEqual(self.http.get("/trip").json(), original)

    def test_android_snapshot_round_trip_and_atomic_import(self):
        seed = self.http.get("/trip").json()
        self.assertEqual(seed["featuredFlight"]["gate"], "B24")
        self.assertEqual([p["kind"] for p in seed["plans"]], ["Train", "Hotel", "Train"])
        self.http.post("/plans", json=PARKING)
        self.http.post("/plans", json=PARKING)
        result = self.cli("export")
        self.assertEqual(result.returncode, 0, result.stderr)
        exported = json.loads(result.stdout)
        self.assertEqual(exported, {"format": "viaggio/1", "plans": [PARKING, *seed["plans"]]})
        self.assertNotIn("reference", json.dumps(exported))

        self.http.post("/plans", json=RETURN)
        self.assertEqual(self.cli("import", exported).returncode, 0)
        self.assertEqual(self.http.get("/trip").json()["plans"], exported["plans"])
        for change in (
            {"format": "viaggio/2"},
            {"plans": []},
            {"plans": [PARKING] * 101},
            {"plans": [RETURN, {**PARKING, "reference": "TEST-ONLY"}]},
        ):
            self.assertEqual(self.cli("import", {**exported, **change}).returncode, 2)
            self.assertEqual(self.http.get("/trip").json()["plans"], exported["plans"])

    def test_personal_file_replaces_demo_and_round_trips(self):
        demo = self.http.get("/trip").json()
        flight, hotel, train = LISBON["plans"]
        self.assertEqual(self.http.post("/plans", json=train).status_code, 400)
        incoming = {**LISBON, "plans": [train, flight, hotel, train]}
        result = self.cli("import", incoming)
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(self.http.get("/trip").json(), LISBON)
        self.assertEqual(json.loads(self.cli("export").stdout), LISBON)

        invalid = {**LISBON, "plans": [{**flight, "reference": "TEST-ONLY"}]}
        rejected = self.cli("import", invalid)
        self.assertEqual(rejected.returncode, 2)
        self.assertNotIn("TEST-ONLY", rejected.stderr)
        self.assertEqual(self.http.get("/trip").json(), LISBON)

        empty = {**LISBON, "destination": "Porto", "end": LISBON["start"], "plans": []}
        self.assertEqual(self.cli("import", empty).returncode, 0)
        self.assertEqual(self.http.get("/trip").json(), empty)
        original = {"format": "viaggio/1", "plans": demo["plans"]}
        self.assertEqual(self.cli("import", original).returncode, 0)
        self.assertEqual(self.http.get("/trip").json(), demo)

    async def test_personal_http_and_stdio_sort_by_instant(self):
        viaggio.snapshot(replace=viaggio.PersonalSnapshot.model_validate(LISBON))
        flight, hotel, train = LISBON["plans"]
        # 09:30 in Rome is earlier than 09:00 in Lisbon on this date.
        local = {**train, "date": LISBON["start"], "time": "09:00"}
        returning = {**train, "date": LISBON["end"], "time": "08:00", "detail": ""}
        self.assertEqual(self.http.post("/plans", json=local).json(), local)
        for invalid in (PARKING, {**train, "date": "2028-03-02"}, {**train, "zone": "+01:00"}):
            self.assertEqual(self.http.post("/plans", json=invalid).status_code, 400)

        server = StdioServerParameters(
            command=sys.executable, args=[viaggio.__file__, "mcp"], env=self.env
        )
        async with Client(server, mode="legacy", read_timeout_seconds=10) as client:
            error = await client.call_tool("add_plan", {"plan": {**train, "reference": "TEST-ONLY"}})
            self.assertTrue(error.is_error)
            self.assertNotIn("TEST-ONLY", str(error.content))
            saved = await client.call_tool("add_plan", {"plan": returning})
            self.assertEqual(saved.structured_content, returning)
            read = await client.call_tool("read_trip")
            expected = {**LISBON, "plans": [flight, local, hotel, train, returning]}
            self.assertEqual(read.structured_content, expected)
            self.assertEqual(self.http.get("/trip").json(), expected)

    def test_personal_schema_is_strict(self):
        train = LISBON["plans"][-1]
        for change in (
            {"destination": " \t"}, {"destination": "𠮷" * 41}, {"destination": 1},
            {"start": "1899-12-31"}, {"end": "2101-01-01"}, {"start": "2027-02-29"},
            {"start": "20280228"}, {"end": "2028-3-01"}, {"start": "2028-03-02", "plans": []},
            {"zone": "GMT"}, {"zone": "Europe/Unknown"}, {"zone": "Etc/GMT+1"},
            {"reference": "TEST-ONLY"}, {"extra": True}, {"plans": [train] * 101},
            {"plans": [PARKING]},
        ):
            with self.subTest(change=change), self.assertRaises(ValidationError):
                viaggio.TRIPS.validate_json(json.dumps({**LISBON, **change}))
        for change in (
            {"date": "2028-02-27"}, {"date": "2028-02-30"}, {"date": "2028-03-02"},
            {"zone": ""}, {"zone": "Europe/Unknown"}, {"time": "24:00"}, {"day": 14},
            {"title": " "}, {"detail": "𠮷" * 61}, {"kind": "Bus"},
        ):
            with self.subTest(change=change), self.assertRaises(ValidationError):
                viaggio.TRIPS.validate_json(json.dumps({**LISBON, "plans": [{**train, **change}]}))

    def test_rejects_a_time_skipped_by_daylight_saving(self):
        plan = {**LISBON["plans"][0], "date": "2028-03-26", "time": "02:30"}
        with self.assertRaises(ValidationError):
            viaggio.PersonalPlan.model_validate(plan)
        self.assertEqual(viaggio.PersonalPlan.model_validate({**plan, "time": "03:00"}).time, "03:00")

    def test_personal_limits_and_retry_at_capacity(self):
        plans = [{**LISBON["plans"][-1], "title": str(i), "zone": "UTC"} for i in range(100)]
        full = {
            "format": "viaggio/2", "destination": "𠮷" * 40, "zone": "UTC",
            "start": "1900-01-01", "end": "2100-12-31", "plans": plans,
        }
        self.assertEqual(self.cli("import", full).returncode, 0)
        self.assertEqual(self.http.post("/plans", json=plans[0]).json(), plans[0])
        self.assertEqual(self.http.post("/plans", json={**plans[0], "title": "new"}).status_code, 400)
        self.assertEqual(self.http.get("/trip").json(), full)
