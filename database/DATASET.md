# Game catalogue data

The database contains exactly **499 unique game records**. The original 110 project records were retained; 389 additional games were added from the Steam Catalog Insights dataset.

## Selection and screening

- Source dataset: https://github.com/NewbieIndieGameDev/steam-insights
- Ranking: additions were ordered by total Steam review count, highest first.
- Adult-content filter: excluded source entries tagged Sexual Content, Nudity, Hentai, NSFW, Mature, Erotic, Adult Only, or related terms; explicit sexual/adult terms in titles were also excluded.
- Added metadata: title, release date when available, developer, publisher, Steam genres, PC platform, review score, and Steam header-art URL.
- The 110 existing project records were preserved. One imported PUBG listing was consolidated into the existing PlayerUnknown's Battlegrounds record, leaving 389 distinct additions. The additions start in Backlog.

The filter is a practical dataset-level screen based on community tags and title terms. It is not a guarantee that every game is suitable for every audience.

## Local cover images

All 499 games now have a cover image cached locally. `games.cover_image_path` stores a project-relative path under `resources/images/`. The application reads these files only; it does not request cover art over the network.

After cloning the repository, download the ignored local image cache with:

```powershell
python scripts/download_covers.py
```

The script supports concurrent downloads, retries, a test limit (`--limit 20`), and a full refresh (`--retry-failed`). The image files are intentionally excluded from Git; the script recreates the cache and fills the relative paths in SQLite.
