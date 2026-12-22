#!/usr/bin/env python3
"""Replace Steam header art with Steam's 616x353 main capsules."""
from __future__ import annotations
import concurrent.futures
import hashlib
import re
import sqlite3
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DB = ROOT / "database" / "games.db"
IMAGES = ROOT / "resources" / "images"
UA = "GamesLibrary/1.0 (Steam capsule cache)"

def download(row):
    game_id, title, old_url = row
    match = re.search(r"/apps/(\d+)/(?:[^/?]+/)?header\.jpg", old_url)
    if not match:
        return game_id, None, None, "not a standard Steam header URL"
    appid = match.group(1)
    # Use the canonical Steam store asset path; query/hash-specific header paths
    # are intentionally discarded because capsules use a stable filename.
    url = f"https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/{appid}/capsule_616x353.jpg"
    request = urllib.request.Request(url, headers={"User-Agent": UA, "Accept": "image/jpeg,image/*"})
    try:
        with urllib.request.urlopen(request, timeout=25) as response:
            data = response.read(12_000_001)
            ctype = response.headers.get("Content-Type", "")
        if len(data) > 12_000_000 or len(data) < 512 or not data.startswith(b"\xff\xd8\xff"):
            raise ValueError(f"invalid image response ({ctype}, {len(data)} bytes)")
        digest = hashlib.sha1(url.encode()).hexdigest()[:8]
        safe = re.sub(r"[^A-Za-z0-9._-]+", "-", title).strip("-._")[:65] or "game"
        target = IMAGES / f"{game_id:04d}-{safe}-{digest}.jpg"
        temp = target.with_suffix(".jpg.tmp")
        temp.write_bytes(data)
        temp.replace(target)
        return game_id, url, target.relative_to(ROOT).as_posix(), None
    except Exception as exc:
        return game_id, None, None, str(exc)

def main():
    IMAGES.mkdir(parents=True, exist_ok=True)
    with sqlite3.connect(DB, timeout=30) as con:
        rows = con.execute(
            "SELECT game_id,title,cover_image_url FROM games WHERE lower(cover_image_url) LIKE '%steam%/apps/%/header.jpg%'"
        ).fetchall()
        print(f"Steam headers found: {len(rows)}", flush=True)
        results = []
        with concurrent.futures.ThreadPoolExecutor(max_workers=16) as pool:
            for result in pool.map(download, rows):
                results.append(result)
        ok = [r for r in results if r[1]]
        failed = [r for r in results if not r[1]]
        con.executemany(
            "UPDATE games SET cover_image_url=?, cover_image_path=? WHERE game_id=?",
            [(url, path, gid) for gid, url, path, _ in ok]
        )
        con.commit()
        print(f"Downloaded and updated: {len(ok)}; unavailable: {len(failed)}", flush=True)
        for gid, _, _, error in failed[:30]:
            title = next((r[1] for r in rows if r[0] == gid), str(gid))
            print(f"FAILED {gid} {title}: {error}", flush=True)
        print("Updated Steam capsule dimensions should be 616x353.", flush=True)

if __name__ == "__main__":
    main()
