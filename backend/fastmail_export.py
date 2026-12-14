"""Shortlist travel mail locally, then download only explicitly selected messages."""

import argparse
import json
import os
import re
import sys
import tempfile
from datetime import UTC, date, datetime, timedelta
from http.client import HTTPSConnection, HTTPException
from pathlib import Path
from urllib.parse import quote, urlsplit

CORE = "urn:ietf:params:jmap:core"
MAIL = "urn:ietf:params:jmap:mail"
ROOT = Path.home() / "Viaggio-private"
SUBJECTS = (
    "boarding pass", "carta d’imbarco", "check-in", "flight", "volo", "itinerary", "itinerario",
    "booking confirmation", "reservation confirmed", "conferma prenotazione", "prenotazione",
    "e-ticket", "biglietto", "train ticket", "treno", "hotel", "parking", "parcheggio",
    "schedule change", "cambio orario", "cancellazione", "cancellation",
)
SENDERS = (
    "trenitalia.com", "italotreno.it", "thetrainline.com", "eurostar.com", "booking.com",
    "airbnb.com", "expedia.com", "easyjet.com", "ryanair.com", "ita-airways.com",
    "britishairways.com", "lufthansa.com", "klm.com", "airfrance.com", "parkvia.com",
)


class Fastmail:
    def __init__(self, token):
        self.token = token
        session = json.loads(self.request("https://api.fastmail.com/jmap/session"))
        self.account = session["primaryAccounts"].get(MAIL)
        if not self.account or session["accounts"][self.account].get("isReadOnly") is not True:
            raise SystemExit("The JMAP token needs read-only access to email.")
        self.api = session["apiUrl"]
        self.download = session["downloadUrl"]
        self.page = min(100, session["capabilities"][CORE]["maxObjectsInGet"])

    def request(self, url, body=None):
        target = urlsplit(url)
        # The session can route requests to a regional API and a separate download host.
        api = re.fullmatch(r"(?:[a-z]{3}\.)?api\.fastmail\.com", target.netloc)
        allowed = api and target.path in {"/jmap/session", "/jmap/api", "/jmap/api/"}
        if target.path.startswith("/jmap/download/"):
            allowed = api or re.fullmatch(r"(?:[a-z]{3}-www\.)?fastmailusercontent\.com", target.netloc)
        if target.scheme != "https" or not allowed:
            raise SystemExit("Unexpected Fastmail endpoint. Stopped before sending credentials.")
        headers = {"Authorization": f"Bearer {self.token}"}
        if body is not None:
            headers["Content-Type"] = "application/json"
        connection = HTTPSConnection(target.netloc, timeout=60)
        try:
            path = target.path + ("?" + target.query if target.query else "")
            connection.request("POST" if body else "GET", path, body, headers)
            response = connection.getresponse()
            if response.status != 200:
                raise SystemExit(f"Fastmail returned HTTP {response.status}. No redirects followed.")
            return response.read()
        finally:
            connection.close()

    def call(self, method, **params):
        payload = {"using": [CORE, MAIL], "methodCalls": [[method, {"accountId": self.account, **params}, "0"]]}
        response = json.loads(self.request(self.api, json.dumps(payload).encode()))
        name, result, _ = response["methodResponses"][0]
        if name != method:
            raise SystemExit(f"Fastmail rejected {method}. No server content shown.")
        return result

    def candidates(self, since):
        boxes = self.call("Mailbox/get", properties=["id", "role"])["list"]
        excluded = [{"inMailbox": b["id"]} for b in boxes if b["role"] in {"junk", "trash", "drafts", "sent"}]
        terms = [{"subject": term} for term in SUBJECTS] + [{"from": domain} for domain in SENDERS]
        conditions = [{"after": f"{since}T00:00:00Z"}, {"operator": "OR", "conditions": terms}]
        if excluded:
            conditions.append({"operator": "NOT", "conditions": excluded})
        position = 0
        seen = set()
        while True:
            page = self.call("Email/query", filter={"operator": "AND", "conditions": conditions},
                             position=position, limit=self.page, sort=[{"property": "receivedAt", "isAscending": False}])
            ids = page["ids"]
            if not ids:
                break
            result = self.call("Email/get", ids=ids, properties=[
                "id", "blobId", "from", "subject", "receivedAt", "hasAttachment", "size",
            ])
            for mail in result["list"]:
                if mail["blobId"] not in seen:
                    seen.add(mail["blobId"])
                    yield mail
            position += len(ids)


def scan(client, since):
    rows = []
    for mail in client.candidates(since):
        sender = (mail["from"] or [{}])[0].get("email") or ""
        domain = sender.rpartition("@")[2].lower() if "@" in sender else ""
        attachment = "+" if mail["hasAttachment"] else "-"
        label = f'{domain:32} {mail["receivedAt"][:10]} {attachment} {mail["subject"] or ""}'
        rows.append(("".join(c if c.isprintable() else " " for c in label), mail["blobId"], mail["size"]))
    rows.sort()
    ROOT.mkdir(mode=0o700, exist_ok=True)
    folder = Path(tempfile.mkdtemp(prefix="fastmail-", dir=ROOT))
    with (folder / "review.txt").open("x", encoding="utf-8") as review:
        print("Row    Sender domain                    UTC date   + attachment / - no attachment    Subject", file=review)
        for i, (label, _, _) in enumerate(rows, 1):
            print(f"{i:5}  {label}", file=review)
    manifest = {"account": client.account, "messages": [[blob, size] for _, blob, size in rows]}
    (folder / "index.json").write_text(json.dumps(manifest), encoding="utf-8")
    print(f"{len(rows)} candidates. No bodies or attachments downloaded. Review {folder / 'review.txt'}")
    return folder


def export(client, folder, selection):
    index = json.loads((folder / "index.json").read_text(encoding="utf-8"))
    if index["account"] != client.account:
        raise SystemExit("This shortlist belongs to another Fastmail account.")
    chosen = set()
    for part in selection.split(","):
        match = re.fullmatch(r"(\d+)(?:-(\d+))?", part)
        if not match:
            raise SystemExit("Choose row numbers or ranges, e.g. 1,4-7.")
        start, end = int(match[1]), int(match[2] or match[1])
        if not 1 <= start <= end <= len(index["messages"]):
            raise SystemExit("Selection is outside the shortlist or reversed.")
        chosen.update(range(start, end + 1))
    for row in sorted(chosen):
        blob, size = index["messages"][row - 1]
        path = folder / f"{row:05}.eml"
        if path.exists():
            if path.stat().st_size != size:
                raise SystemExit(f"Check the existing file for row {row} before retrying.")
            continue
        url = client.download.format(accountId=quote(client.account, safe=""), blobId=quote(blob, safe=""),
                                     name="message.eml", type="message%2Frfc822")
        raw = client.request(url)
        if len(raw) != size:
            raise SystemExit(f"Size mismatch at row {row}. No file written for this message.")
        with path.open("xb") as output:
            output.write(raw)
    print(f"{len(chosen)} selected originals available in {folder}.")


def main():
    parser = argparse.ArgumentParser(description=__doc__ + " Pipe a read-only JMAP token to stdin.")
    commands = parser.add_subparsers(dest="command", required=True)
    search = commands.add_parser("scan", help="Search sender and subject, saving only a private local index.")
    search.add_argument("--since", type=date.fromisoformat, default=datetime.now(UTC).date() - timedelta(days=365))
    fetch = commands.add_parser("export", help="Fetch selected review rows, including attachments.")
    fetch.add_argument("scan", help="Name of the fastmail-… folder under ~/Viaggio-private")
    fetch.add_argument("rows", help="Comma-separated rows or ranges, e.g. 1,4-7")
    args = parser.parse_args()
    os.umask(0o077)
    if sys.stdin.isatty():
        parser.error("Pipe the JMAP token from your password manager.")
    token = sys.stdin.read().strip()
    if not token or not token.isascii() or not token.isprintable() or " " in token:
        parser.error("Missing or invalid token input.")
    client = Fastmail(token)
    if args.command == "scan":
        scan(client, args.since)
    else:
        if not re.fullmatch(r"fastmail-[a-z0-9_]+", args.scan):
            parser.error("Supply the folder name only.")
        export(client, ROOT / args.scan, args.rows)


if __name__ == "__main__":
    try:
        main()
    except (OSError, HTTPException, ValueError, KeyError, TypeError, IndexError):
        sys.exit("Fastmail export stopped. Check connectivity and local files. No private details printed.")
