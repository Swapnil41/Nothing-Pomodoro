# Demo backup import

File: **`NothingPomodoro_demo_backup.json`**

## Import steps

1. Copy the JSON to your phone (USB, Drive, email, etc.).
2. Open the app → **Settings** → **Import Data** → pick the file.
3. Tap **Restore** on the confirmation dialog (Cancel does nothing).

## What’s inside

| Item | Content |
|------|--------|
| **Tasks** | Study, Work, Design (30 / 25 / 50 min work, varied sets) |
| **Sessions** | 42 rows from **2026-07-26** through **2026-08-10** (activity + break) |
| **Settings** | e.g. Keep Screen Awake + Haptic on, Auto-start off |
| **Workspace** | Study selected, Activity mode, set 2 |

## After restore — what to verify

- **Front page:** three tasks; **Study** selected; timer at 30:00 activity.
- **Dashboard date:** today’s real date (not stored in backup).
- **Dashboard “Today” total:** only sessions whose date is **today** (sum of work + break).
- **Task rows:** all-time totals from **all** sessions in the file (per task).
- **Graph:** only the **current calendar week (Sun–Sat)** on the device; dots from sessions in that week.

## Limitations (read before testing)

1. **Weekly graph is “this week on your phone,” not “week in the file.”**  
   Sessions on 2026-07-26 … 2026-08-01 appear in **task totals** but not on the graph unless your device date falls in that Sun–Sat week.  
   Sessions dated **2026-08-02 … 2026-08-08** match the week containing **Sat 8 Aug 2026**. If your phone’s date is different, shift every `date` in `sessions` so they land in your **current** Sun–Sat range (keep `yyyy-MM-dd` at the start of each `date`).

2. **Two sessions on 2026-08-09 and 2026-08-10** are intentional: they test “history outside current week” (task totals ↑, graph unchanged for those days).

3. **`statistics.totalFocusMinutes`** is restored into settings storage; the dashboard does **not** use it for the big “Today” number (that comes from today’s sessions only).

4. **Icons:** all `iconSvg` are `null` — dashboard rows show **no** icon until you add SVGs on the front page.

5. **Custom work/break audio URIs** are **not** in backups; restore forces **background music off** even if the JSON said otherwise.

6. **`backupVersion`** must be **1** (newer backups from a future app version may be rejected).

7. Every `sessions[].taskId` must match a `tasks[].id` in the same file (this file does).

8. **`totalSecondsCompleted`** on tasks is restored but dashboard activity/break labels use **session sums**, not this field.

## Quick graph test (phone date ≈ Aug 2026)

With device date on **Sat 8 Aug 2026**, expect dots on **Sun 2 – Sat 8** from the Aug 2–8 sessions; **Fri 7** and **Sat 8** should be among the busiest columns.
