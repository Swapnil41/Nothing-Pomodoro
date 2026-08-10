# Long-hours demo backup

File: **`NothingPomodoro_long_hours_backup.json`**

Same import flow as **`IMPORT_DEMO_BACKUP.md`** (Settings → Import Data → Restore).

## Purpose

Test the dashboard **hour Y-axis** (1hr steps, tops above 5–6h) with realistic multi-hour days.

## Week layout (Sun **9 Aug** – Sat **15 Aug** 2026)

Matches the calendar week when your device date is **Mon 10 Aug 2026** (or any day in that Sun–Sat range).

| Day | Approx. activity (work) |
|-----|-------------------------|
| Sun 9 Aug | ~1.5 hr |
| **Mon 10 Aug** | **~6 hr** |
| Tue 11 Aug | **~5 hr** |
| **Wed 12 Aug** | **~7 hr** (busiest column → graph scale) |
| Thu 13 Aug | **~5 hr** |
| Fri 14 Aug | **~3 hr** |
| Sat 15 Aug | light |

After import, open **Dashboard** and use **`<` / `>`** to view **Wed 12 Aug** — expect a tall white column and Y labels like **`7hr` … `0hr`** (exact top depends on headroom logic).

If your phone date is not in Aug 2026, shift all session `date` values so they fall in your **current** Sun–Sat week.
