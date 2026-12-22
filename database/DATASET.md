# Game catalogue data

The database contains exactly **499 unique game records**. The original 110 project records were retained; 389 additional games were added from the Steam Catalog Insights dataset.

## Selection and screening

- Source dataset: https://github.com/NewbieIndieGameDev/steam-insights
- Ranking: additions were ordered by total Steam review count, highest first.
- Adult-content filter: excluded source entries tagged Sexual Content, Nudity, Hentai, NSFW, Mature, Erotic, Adult Only, or related terms; explicit sexual/adult terms in titles were also excluded.
- Added metadata: title, release date when available, developer, publisher, Steam genres, PC platform, review score, and Steam header-art URL.
- The 110 existing project records were preserved. One imported PUBG listing was consolidated into the existing PlayerUnknown's Battlegrounds record, leaving 389 distinct additions. The additions start in Backlog.

The filter is a practical dataset-level screen based on community tags and title terms. It is not a guarantee that every game is suitable for every audience.


## Classroom-safe GTA covers

The four GTA records use logo-only 616?353 covers for classroom projection: GTA IV, GTA V Enhanced, GTA VI, and San Andreas. These replace scene artwork with the game wordmarks on neutral backgrounds. Source files and attribution notes are in `resources/GTA_CLASSROOM_COVERS.md`; regenerate them with `python scripts/create_gta_classroom_covers.py`.

Schedule I also uses a neutral title-only cover for classroom projection; its original drug-themed artwork is not shown.

## Local cover images

All 499 games have local cover images. For 470 Steam titles, the repository includes Steam main capsules (616?353); eight Steam listings do not provide that capsule asset and retain their previous artwork. Other non-Steam artwork is also retained. `games.cover_image_path` stores a project-relative path under `resources/images/`. The application reads these files only; it does not request cover art over the network. The UI keeps a fixed 16:9 card viewport and fits artwork proportionally, so no image is cropped and card heights remain uniform.

After cloning the repository, download the ignored local image cache with:

```powershell
python scripts/download_covers.py
```

The script supports concurrent downloads, retries, a test limit (`--limit 20`), and a full refresh (`--retry-failed`). The original cover cache remains ignored by Git. The 470 Steam main capsules used by the project are committed under `resources/images/`; `scripts/update_steam_capsules.py` can regenerate them from Steam asset URLs.
