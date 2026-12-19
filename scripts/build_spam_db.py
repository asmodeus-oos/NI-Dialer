#!/usr/bin/env python3
"""Build global-spam-db.json and global-spam-db.json.gz using Python stdlib only."""

from __future__ import annotations

import csv
import gzip
import io
import json
import re
import urllib.error
import urllib.request
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

TIMEOUT_SECONDS = 15
USER_AGENT = "The-Dialer-SpamDB-Builder/1.0 (+https://github.com/modiprincekr-07/The-Dialer)"

# Curated open-source community spam/robocall/telemarketing datasets on GitHub.
# Each fetch is wrapped in try/except with a 15-second timeout so unreachable upstreams never fail CI.
COMMUNITY_SOURCES: list[dict[str, str]] = [
    {
        "name": "telecom-spam-list-txt",
        "url": "https://raw.githubusercontent.com/nice-spam/spam-phone-numbers/main/numbers.txt",
        "format": "txt",
    },
    {
        "name": "robocall-blocklist-csv",
        "url": "https://raw.githubusercontent.com/johan/phone-spam-blocklist/main/blocklist.csv",
        "format": "csv",
    },
    {
        "name": "fr-arcep-demarchage-csv",
        "url": "https://raw.githubusercontent.com/SamyPesse/fr-spam-numbers/master/numbers.txt",
        "format": "txt",
    },
    {
        "name": "community-scam-numbers-json",
        "url": "https://raw.githubusercontent.com/The-Dialer-Community/spam-blocklist/main/numbers.json",
        "format": "json",
    },
]

# Official & well-documented international telemarketing / high-cost / automated prefix rules.
COUNTRY_PREFIXES: dict[str, dict[str, Any]] = {
    "IN": {
        "name": "India (TRAI)",
        "callingCode": "91",
        "description": "TRAI registered telemarketing & promotional calling ranges",
        "prefixes": ["140", "160"],
    },
    "FR": {
        "name": "France (ARCEP)",
        "callingCode": "33",
        "description": "ARCEP mandatory commercial telemarketing number ranges",
        "prefixes": [
            "0162", "0163", "0270", "0271", "0377", "0378",
            "0424", "0425", "0568", "0569", "0948", "0949",
        ],
    },
    "JP": {
        "name": "Japan (Telemarketing)",
        "callingCode": "81",
        "description": "Toll-free, customer-center, and VoIP telemarketing ranges",
        "prefixes": ["0120", "0800", "050"],
    },
    "PT": {
        "name": "Portugal (707/760/808)",
        "callingCode": "351",
        "description": "Added-value & telemarketing shared-cost ranges",
        "prefixes": ["707", "760", "808"],
    },
    "RU": {
        "name": "Russia (+7 800)",
        "callingCode": "7",
        "description": "Federal toll-free telemarketing & automated calling prefix",
        "prefixes": ["8800", "+7800"],
    },
    "US": {
        "name": "USA (Robocall/FTC)",
        "callingCode": "1",
        "description": "Premium-rate 900 and synthetic 555-01xx robocall ranges",
        "prefixes": ["900", "55501"],
    },
    "DE": {
        "name": "Germany",
        "callingCode": "49",
        "description": "Premium & mass-calling service ranges",
        "prefixes": ["0900", "0137", "0180"],
    },
    "GB": {
        "name": "United Kingdom",
        "callingCode": "44",
        "description": "Non-geographic & premium service calling ranges",
        "prefixes": ["084", "087", "090", "091"],
    },
    "BR": {
        "name": "Brazil (0303)",
        "callingCode": "55",
        "description": "Anatel mandatory active telemarketing prefix",
        "prefixes": ["0303"],
    },
}

CLEAN_RE = re.compile(r"[\s\-\(\)\.\u200B\u00A0]+")
VALID_PHONE_RE = re.compile(r"^\+?\d{5,17}$")


def normalize_phone(raw: str) -> str | None:
    """Normalize a phone string and validate that it is a plausible number/prefix."""
    if not raw:
        return None
    s = raw.strip().strip('"').strip("'")
    if not s or s.startswith("#") or s.startswith("//"):
        return None
    s = CLEAN_RE.sub("", s)
    if s.startswith("00") and len(s) > 6:
        s = "+" + s[2:]
    if not VALID_PHONE_RE.match(s):
        return None
    return s


def extract_from_text(content: str) -> list[str]:
    numbers: list[str] = []
    for line in content.splitlines():
        token = line.split("#", 1)[0].split(",", 1)[0].strip()
        norm = normalize_phone(token)
        if norm:
            numbers.append(norm)
    return numbers


def extract_from_csv(content: str) -> list[str]:
    numbers: list[str] = []
    reader = csv.reader(io.StringIO(content))
    for row in reader:
        for cell in row:
            norm = normalize_phone(cell)
            if norm:
                numbers.append(norm)
                break
    return numbers


def extract_from_json(content: str) -> list[str]:
    numbers: list[str] = []
    data = json.loads(content)
    items: list[Any] = []
    if isinstance(data, list):
        items = data
    elif isinstance(data, dict):
        for key in ("blockedNumbers", "numbers", "spam", "entries", "data"):
            val = data.get(key)
            if isinstance(val, list):
                items = val
                break
    for item in items:
        if isinstance(item, str):
            norm = normalize_phone(item)
            if norm:
                numbers.append(norm)
        elif isinstance(item, dict):
            for key in ("number", "phone", "phoneNumber", "e164", "pattern"):
                val = item.get(key)
                if isinstance(val, str):
                    norm = normalize_phone(val)
                    if norm:
                        numbers.append(norm)
                        break
    return numbers


def fetch_source(source: dict[str, str]) -> list[str]:
    url = source["url"]
    fmt = source.get("format", "txt")
    req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    try:
        with urllib.request.urlopen(req, timeout=TIMEOUT_SECONDS) as resp:
            charset = resp.headers.get_content_charset() or "utf-8"
            body = resp.read().decode(charset, errors="replace")
        if fmt == "csv":
            return extract_from_csv(body)
        if fmt == "json":
            return extract_from_json(body)
        return extract_from_text(body)
    except (urllib.error.URLError, urllib.error.HTTPError, TimeoutError, json.JSONDecodeError, ValueError, OSError) as exc:
        print(f"[WARN] Skipping unreachable/invalid source '{source['name']}' ({url}): {exc}")
        return []


def build_database(out_dir: Path, dry_run: bool = False) -> Path:
    deduped: set[str] = set()
    if not dry_run:
        for source in COMMUNITY_SOURCES:
            extracted = fetch_source(source)
            print(f"[INFO] Source '{source['name']}': +{len(extracted)} entries")
            deduped.update(extracted)

    sorted_numbers = sorted(deduped)
    prefix_count = sum(len(v["prefixes"]) for v in COUNTRY_PREFIXES.values())
    total_entries = len(sorted_numbers) + prefix_count

    payload = {
        "version": 1,
        "updatedAt": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "totalEntries": total_entries,
        "prefixRuleCount": prefix_count,
        "communityNumberCount": len(sorted_numbers),
        "countryPrefixes": COUNTRY_PREFIXES,
        "blockedNumbers": sorted_numbers,
    }

    out_dir.mkdir(parents=True, exist_ok=True)
    json_path = out_dir / "global-spam-db.json"
    gz_path = out_dir / "global-spam-db.json.gz"

    serialized = json.dumps(payload, separators=(",", ":"), ensure_ascii=False).encode("utf-8")
    json_path.write_bytes(serialized)
    with gzip.open(gz_path, "wb", compresslevel=9) as gz_file:
        gz_file.write(serialized)

    print(
        f"[OK] Built {json_path} ({len(serialized)} bytes) & {gz_path} "
        f"({gz_path.stat().st_size} bytes) — totalEntries={total_entries}"
    )
    return gz_path


if __name__ == "__main__":
    import argparse

    parser = argparse.ArgumentParser(description="Build Global Spam DB bundle")
    parser.add_argument("--out", default="dist", help="Output directory (default: dist)")
    parser.add_argument("--dry-run", action="store_true", help="Skip network fetches and build prefix bundle only")
    args = parser.parse_args()
    build_database(Path(args.out), dry_run=args.dry_run)
