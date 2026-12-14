import io
import json
import tempfile
import unittest
from contextlib import redirect_stdout
from datetime import date
from pathlib import Path
from unittest.mock import patch

import fastmail_export as mail


class FastmailExportTests(unittest.TestCase):
    def setUp(self):
        root = Path(self.enterContext(tempfile.TemporaryDirectory()))
        self.enterContext(patch.object(mail, "ROOT", root))
        self.output = self.enterContext(redirect_stdout(io.StringIO()))
        self.network = self.enterContext(patch.object(mail, "HTTPSConnection"))
        self.connection = self.network.return_value
        response = self.connection.getresponse.return_value
        response.status = 200
        self.raw = b"Subject: Biglietto\r\nContent-Type: application/pdf\r\n\r\n\x00\xff\r\n"
        self.session = {
            "apiUrl": "https://ams.api.fastmail.com/jmap/api/",
            "downloadUrl": "https://ams-www.fastmailusercontent.com/jmap/download/{accountId}/{blobId}/{name}?type={type}",
            "accounts": {"user1": {"isReadOnly": True}},
            "primaryAccounts": {mail.MAIL: "user1"}, "capabilities": {mail.CORE: {"maxObjectsInGet": 2}},
        }
        self.replies = [json.dumps(self.session).encode()]
        response.read.side_effect = lambda: self.replies.pop(0)
        self.client = mail.Fastmail("fake-token")

    def reply(self, method, **payload):
        self.replies.append(json.dumps({"methodResponses": [[method, payload, "0"]]}).encode())

    def test_rejects_writable_access_before_querying_mail(self):
        self.session["accounts"]["user1"]["isReadOnly"] = False
        self.replies.append(json.dumps(self.session).encode())
        self.connection.reset_mock()
        with self.assertRaisesRegex(SystemExit, "read-only"):
            mail.Fastmail("fake-token")
        self.connection.request.assert_called_once()

    def shortlist(self):
        ticket = {"id": "a", "blobId": "rawA", "size": len(self.raw), "hasAttachment": True,
                  "from": [{"email": "private@trains.example"}], "subject": "Biglietto\n123",
                  "receivedAt": "2026-09-13T12:20:00Z"}
        other = {**ticket, "id": "b", "blobId": "rawB", "from": None, "subject": "Hotel"}
        self.reply("Mailbox/get", list=[{"id": "bin", "role": "trash"}, {"id": "in", "role": "inbox"}])
        self.reply("Email/query", ids=["a", "b"])
        self.reply("Email/get", list=[ticket, other])
        self.reply("Email/query", ids=["c"])
        self.reply("Email/get", list=[{**ticket, "id": "c"}])
        self.reply("Email/query", ids=[])
        return mail.scan(self.client, date(2025, 9, 1))

    def test_scan_requests_only_metadata_and_keeps_subjects_out_of_output(self):
        folder = self.shortlist()
        calls = [json.loads(c.args[2])["methodCalls"][0] for c in self.connection.request.call_args_list[1:]]
        self.assertEqual({name for name, _, _ in calls}, {"Mailbox/get", "Email/query", "Email/get"})
        queries = [args for name, args, _ in calls if name == "Email/query"]
        self.assertEqual([q["position"] for q in queries], [0, 2, 3])
        self.assertEqual(queries[0]["limit"], 2)
        filters = queries[0]["filter"]["conditions"]
        self.assertIn({"after": "2025-09-01T00:00:00Z"}, filters)
        self.assertIn({"operator": "NOT", "conditions": [{"inMailbox": "bin"}]}, filters)
        for name, args, _ in calls:
            if name == "Email/get":
                self.assertEqual(set(args["properties"]), {"id", "blobId", "from", "subject", "receivedAt", "hasAttachment", "size"})
        review = (folder / "review.txt").read_text()
        self.assertEqual(len(review.splitlines()), 3)
        self.assertIn("Biglietto 123", review)
        self.assertNotIn("private@", review)
        self.assertNotIn("Biglietto", self.output.getvalue())
        self.assertNotIn("fake-token", self.output.getvalue())
        self.assertEqual(folder.stat().st_mode & 0o077, 0)
        self.assertEqual(list(folder.glob("*.eml")), [])

    def test_export_preserves_original_bytes_and_only_fetches_reviewed_rows_once(self):
        folder = self.shortlist()
        self.connection.reset_mock()
        self.replies.append(self.raw)
        mail.export(self.client, folder, "2,2-2")
        mail.export(self.client, folder, "2")
        self.connection.request.assert_called_once()
        self.assertEqual(self.connection.request.call_args.args[:2],
                         ("GET", "/jmap/download/user1/rawA/message.eml?type=message%2Frfc822"))
        self.assertEqual([p.read_bytes() for p in folder.glob("*.eml")], [self.raw])

    def test_bad_range_wrong_account_and_wrong_host_stop_before_download(self):
        folder = self.shortlist()
        self.network.reset_mock()
        for invalid in ["1,3", "0", "2-1", "all", ""]:
            with self.assertRaises(SystemExit):
                mail.export(self.client, folder, invalid)
        self.client.account = "user2"
        with self.assertRaises(SystemExit):
            mail.export(self.client, folder, "1")
        self.client.account = "user1"
        for origin in ("https://elsewhere.invalid", "https://ams.api.fastmail.com.invalid",
                       "http://ams-www.fastmailusercontent.com", "https://user@api.fastmail.com"):
            self.client.download = origin + "/jmap/download/{blobId}"
            with self.assertRaises(SystemExit):
                mail.export(self.client, folder, "1")
        self.network.assert_not_called()

    def test_truncated_download_does_not_leave_an_original(self):
        folder = self.shortlist()
        self.replies.append(self.raw[:-1])
        with self.assertRaises(SystemExit):
            mail.export(self.client, folder, "2")
        self.assertEqual(list(folder.glob("*.eml")), [])
