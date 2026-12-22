#!/usr/bin/env python3
"""Cache all game cover images locally and write their relative paths to SQLite.

Run from any directory:
    python scripts/download_covers.py
Examples:
    python scripts/download_covers.py --workers 12
    python scripts/download_covers.py --limit 20
    python scripts/download_covers.py --retry-failed
"""
from __future__ import annotations
import argparse
import concurrent.futures
import hashlib
import mimetypes
import re
import sqlite3
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DB_PATH = ROOT / "database" / "games.db"
IMAGE_DIR = ROOT / "resources" / "images"
USER_AGENT = "GamesLibrary/1.0 (local cover cache)"
MAX_IMAGE_BYTES = 12_000_000

def slug(value: str) -> str:
    value = re.sub(r"[^A-Za-z0-9._-]+", "-", value).strip("-._")
    return value[:65] or "game"

def image_extension(content_type: str, data: bytes, url: str) -> str:
    if data.startswith(b"\xff\xd8\xff"):
        return ".jpg"
    if data.startswith(b"\x89PNG\r\n\x1a\n"):
        return ".png"
    if data[:4] == b"RIFF" and data[8:12] == b"WEBP":
        return ".webp"
    if data[:6] in (b"GIF87a", b"GIF89a"):
        return ".gif"
    raise ValueError(f"response is not a supported image ({content_type or 'unknown type'})")

def fetch(job):
    game_id, title, url = job
    request = urllib.request.Request(
        url,
        headers={"User-Agent": USER_AGENT, "Accept": "image/avif,image/webp,image/*,*/*;q=0.8"}
    )
    last_error = ""
    for attempt in range(3):
        try:
            with urllib.request.urlopen(request, timeout=25) as response:
                content_type = response.headers.get("Content-Type", "")
                data = response.read(MAX_IMAGE_BYTES + 1)
            if len(data) > MAX_IMAGE_BYTES:
                raise ValueError("image exceeded 12 MB safety limit")
            if len(data) < 512:
                raise ValueError(f"image response too small: {len(data)} bytes")
            ext = image_extension(content_type, data, url)
            digest = hashlib.sha1(url.encode("utf-8")).hexdigest()[:8]
            filename = f"{game_id:04d}-{slug(title)}-{digest}{ext}"
            target = IMAGE_DIR / filename
            temp = target.with_suffix(target.suffix + ".tmp")
            temp.write_bytes(data)
            temp.replace(target)
            relative = target.relative_to(ROOT).as_posix()
            return game_id, relative, None
        except Exception as exc:
            last_error = str(exc)
            time.sleep(0.7 * (attempt + 1))
    return game_id, None, last_error

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--workers", type=int, default=12)
    parser.add_argument("--limit", type=int, default=0, help="download only the first N pending covers")
    parser.add_argument("--retry-failed", action="store_true", help="retry all URLs, including already-cached rows")
    args = parser.parse_args()

    if not DB_PATH.is_file():
        raise SystemExit(f"Database not found: {DB_PATH}")
    IMAGE_DIR.mkdir(parents=True, exist_ok=True)

    with sqlite3.connect(DB_PATH, timeout=30) as con:
        con.execute("PRAGMA busy_timeout=30000")
        where = "cover_image_url IS NOT NULL AND trim(cover_image_url) <> ''"
        jobs = con.execute(
            f"SELECT game_id,title,cover_image_url,cover_image_path FROM games WHERE {where} ORDER BY game_id"
        ).fetchall()
        if not args.retry_failed:
            jobs = [
                (gid, title, url)
                for gid, title, url, local in jobs
                if not local or not (ROOT / local).is_file()
            ]
        else:
            jobs = [(gid,title,url) for gid,title,url,_ in jobs]
        if args.limit > 0:
            jobs = jobs[:args.limit]
        print(f"Queued {len(jobs)} cover downloads.", flush=True)

        success = failed = 0
        with concurrent.futures.ThreadPoolExecutor(max_workers=max(1,args.workers)) as pool:
            for game_id, local_path, error in pool.map(fetch, jobs):
                if local_path:
                    con.execute("UPDATE games SET cover_image_path=? WHERE game_id=?",
                                (local_path, game_id))
                    success += 1
                else:
                    failed += 1
                    print(f"FAILED {game_id}: {error}", flush=True)
                if (success + failed) % 25 == 0:
                    con.commit()
                    print(f"Progress {success+failed}/{len(jobs)} | saved {success} | failed {failed}", flush=True)
        con.commit()
        total_urls = con.execute(
            "SELECT COUNT(*) FROM games WHERE cover_image_url IS NOT NULL AND trim(cover_image_url)<>''"
        ).fetchone()[0]
        cached = sum(
            1 for (local,) in con.execute(
                "SELECT cover_image_path FROM games WHERE cover_image_url IS NOT NULL AND trim(cover_image_url)<>''"
            )
            if local and (ROOT / local).is_file()
        )
        missing = total_urls - cached
        print(f"Finished. Downloaded={success}; failed={failed}; cached={cached}/{total_urls}; missing={missing}", flush=True)
        print(f"Images: {IMAGE_DIR}", flush=True)

if __name__ == "__main__":
    main()
