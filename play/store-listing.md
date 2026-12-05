# Kit Return Log on Google Play

## English listing

**App name** · 30-character limit

Kit Return Log

**Short description** · 80-character limit

Log equipment handovers, check returns, and export records offline

**Full description** · 4,000-character limit

Keep a record of the kit you hand out and what comes back. Kit Return Log is an offline tool for rental desks, workshops, and teams that lend out equipment.

- Create a dated handover record and list the equipment that goes out.
- Mark each item as pending, returned, damaged, or missing.
- Add notes, then return to the record when you need to check or update it.
- Export a record to CSV and choose where to save it using Android's file picker.

Your records are saved on your device. You can use Kit Return Log without signing in or connecting to the internet.

**Suggested category** · App → Productivity. Review the category and tags against the release.

**Support email** · Use the active publisher support mailbox configured for the app and privacy page.

**Release notes for the first build**

Create and edit handover records, track return status item by item, and export individual records to CSV.

[Play listing fields and limits](https://support.google.com/googleplay/android-developer/answer/9859152)

## Store assets

Upload [the app icon](assets/app-icon.png) (512 × 512, 32-bit PNG with alpha), [the feature graphic](assets/feature-graphic.png) (1024 × 500, 24-bit PNG without alpha), and at least two real phone screenshots (JPEG or 24-bit PNG without alpha). Aim for four portrait captures at 1080 × 1920 using the release candidate. Use fictional gear and handover references. Crop out emulator chrome and use a consistent orientation.

To capture an open demo screen from a connected Android device or emulator, run this from the project root on Windows. Supply the application ID of the installed candidate. The script verifies the app is in the foreground and saves a Play-compatible PNG under `dist/play-screenshots`.

```powershell
.\scripts\capture-play-screenshot.ps1 -Name handovers.png -ApplicationId '<installed application ID>'
```

**Feature graphic alt text** · Kit Return Log branding beside a stylized equipment checklist with return marks.

1. **Handover list** — Several fictional jobs with different returns in progress.
2. **Handover form** — A dated kit checkout with several equipment items and a short note.
3. **Return status** — A record showing returned, damaged, and missing equipment.
4. **Record export** — A record with its CSV export action visible.

Keep any future listing assets free of awards, rankings, prices, download prompts, and unrelated logos.

[Google Play preview asset requirements](https://support.google.com/googleplay/android-developer/answer/9866151)
