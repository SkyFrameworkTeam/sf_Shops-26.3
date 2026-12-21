# Design — SkyFramework Shops

This file only contains what is recorded in the code and in my project notes. Sections marked TODO are for me to write.

## Why this mod exists (the problem it solves on my server)

Same design as [sf_Shops](https://github.com/SkyFrameworkTeam/sf_Shops).

I made this mod to cover admin and player block shops that sell for money or barter items.

## Key design decisions

I decided everything. Claude only wrote and reviewed the code following my instructions to carry out the whole process. Everything has been reviewed and supervised by me, in every mod I create.

Technical details recorded in the project notes:

- Admin shops and player shops. Breaking a player shop keeps its contents inside the item (like a shulker box).
- Barter with up to 3 items per offer; stock of 27 (later 54 slots).
- Several money mods through an `EconomyProvider` interface with automatic detection: CobbleDollars (no public API, called through its Kotlin extension functions), Saro's Money, and a scoreboard objective.
- Purchases are simulated on copies first and then applied, on the server thread, so a purchase either fully happens or not at all.
- Own `Platform` interface instead of Architectury API for registration, menus and payloads.
- Admin edit: Shift + right-click with an EMPTY hand (vanilla ignores the block when sneaking with an item).

## Problems found while using it

The player's inventory did not update while a shop was open, and stock had to be checked before price; both were fixed.

## Permissions

- `/sf_shops`

## Naming and versioning

- Naming: every SkyFramework mod starts with `sf_` (project folder, mod id and jar name). Rule set on 2026-10-28.
- Versioning: `mod_version` in `gradle.properties`.
- Jar names follow `sf_<id>-<loader>-<minecraft>-<version>.jar` in the newer mods.

## More detailed notes

- [README.md](README.md)
