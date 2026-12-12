# Design — SkyFramework Shops

This file only contains what is recorded in the code and in my project notes. Sections marked TODO are for me to write.

## Why this mod exists (the problem it solves on my server)

TODO(Javi): explain what was missing on your server and why you wanted it.

## Key design decisions

- Admin shops and player shops. Breaking a player shop keeps its contents inside the item (like a shulker box).
- Barter with up to 3 items per offer; stock of 27 (later 54 slots).
- Several money mods through an `EconomyProvider` interface with automatic detection: CobbleDollars (no public API, called through its Kotlin extension functions), Saro's Money, and a scoreboard objective.
- Purchases are simulated on copies first and then applied, on the server thread, so a purchase either fully happens or not at all.
- Own `Platform` interface instead of Architectury API for registration, menus and payloads.
- Admin edit: Shift + right-click with an EMPTY hand (vanilla ignores the block when sneaking with an item).

## Permissions

- `/sf_shops`: TODO(Javi): permission level / who can use it.

## Naming and versioning

- Naming: every SkyFramework mod starts with `sf_` (project folder, mod id and jar name). Rule set on 2026-10-28.
- Versioning: `mod_version` in `gradle.properties`.
- Jar names follow `sf_<id>-<loader>-<minecraft>-<version>.jar` in the newer mods.

## More detailed notes

- [README.md](README.md)
