# Icon contributions

## Inputs

- [png](png) holds the final image files for the app.
- [mappings](mappings) holds one JSON document per PNG.
- [special](special) holds launcher actions, calendars and original checksums.
- [releases](releases) records the IDs in each release.
- Optional editable designs go in sources using the matching stem.

Consult the [design rules](../docs/ICON_GUIDELINES.md).
Use English IDs for new icons, preferring the official English app or brand name.
Use lower_snake_case starting with a letter (e.g. Li Auto becomes li_auto).
Preserve existing IDs even when display names change.
Use 4× supersampling for new and replacement artwork. Render the source at
1024 × 1024 with transparency and shadows, then downsample once to a transparent
sRGB 256 × 256 PNG. Average alpha over each 4 × 4 block and weight RGB by alpha.
Use this downsampled PNG as the baseline for any further compression.
Check desktop size and magnified edges on light and dark backgrounds.
Do not upscale existing images to standardize the catalog.
Preserve original artwork and credit. Include before/after previews for replacements.

## Mapping contract

Use [Telegram X](mappings/telegram_x.json) as an example.
The JSON stem supplies the ID. Do not duplicate it in the JSON.
Include a display name and an array of full package/activity strings.
A component must have exactly one default owner.
Use an empty array for a picker-only icon.
Add search aliases in the languages needed by the app.
Use variantOf only to point to a visible primary, never to another variant.
Use category for a custom tab. Keep all, installed and new reserved.
Use the `coloros_` ID prefix for OPPO system icons. The OPPO tab includes
calendar days in numeric order and keeps explicit topic memberships.
Set category to `ai` or `cars` for the AI or Cars tab. These topics require
explicit membership and retain the existing prefix-based category.
Retain historical launcher aliases when another entry point appears.

## Daily tasks

To add a normal icon, submit the PNG and its JSON.
To update artwork, replace the PNG in place.
To repair an entry point, change the JSON only.
To add a calendar, provide 31 images and records plus the prefix mapping.
Calendar day suffixes are decimal numbers without zero padding.
Do not edit original-sha256.json to grant a new image a size exception.
Do not include release bookkeeping in an ordinary icon PR.

## Verification

Run from the repository root.

```sh
./gradlew validateIcons :packtools:test
./gradlew generateIcons iconReport
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

Check local search, light/dark previews and the launcher component.
The [contribution guide](../docs/CONTRIBUTING_ICONS.md) explains component discovery.
Do not patch the generated appfilter or drawable XML directly.
