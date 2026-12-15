> [!IMPORTANT]
> **This is an unofficial Minecraft 26.3 (Fabric / Create Fly) port, made with AI.**
> The porting work was done by **AI**, directed by the owner of this repository. Treat the code as AI-written: it has not
> had a line-by-line human review.
>
> It is not made or endorsed by the original author. Please report problems with this port here, not to them.
>
> - **Started from:** [PssbleTrngle/SliceAndDice](https://github.com/PssbleTrngle/SliceAndDice) 4.3.4 (NeoForge 1.21.1)
> - **Changes:** rewritten in Java for Fabric 26.3 and Create Fly; some mod support and Ponder left out
> - **Testing:** automated server and client tests; not yet played by a person
> - **Art:** the original mod's, read from a clone of it at build time (All Rights Reserved).
> - **License:** MIT for code, as before. The original art is All Rights Reserved and is not in this repository: do not share a
>   built jar without the author's permission
> - **Modified:** December 2026

# Create Slice & Dice, unofficial port to Create Fly (Minecraft 26.3, Fabric)

A port of [PssbleTrngle's Create Slice & Dice](https://github.com/PssbleTrngle/SliceAndDice)
(NeoForge 1.21.1, version 4.3.4). **The porting was done with AI.** It is not supported by the
original author; do not report its bugs to them.

## Needs
Minecraft 26.3, Fabric Loader, Fabric API, Create Fly 26.3-6.0.9. Farmer's Delight Refabricated is
optional.

## Building
The build copies the original's textures and models from a clone of the original, kept next to
this folder:

    git clone -b main/neoforge/1.21.x https://github.com/PssbleTrngle/SliceAndDice.git ../SliceAndDice-upstream
    git -C ../SliceAndDice-upstream checkout ec0e681a9121
    ./gradlew build

Without that clone the jar builds but has no textures. Those files are All Rights Reserved, so they
are not part of this source, and a built jar must not be shared without the author's permission.
`./gradlew runGametest` and `./gradlew runClientGametest` run the in-game checks.

## Differences from the original
- Written again in Java; no Kotlin needed.
- Custom `sliceanddice:cutting` recipes use Create Fly's recipe format (`ingredient`, `tool`, `results`).
- Config is `config/sliceanddice.properties`.
- Water sprinklers put out fires and water farmland. They do not fake rain for other blocks, because
  the Atmosphere library the original uses is not on 26.3.
- Not included: compatibility with Overweight Farming, Neapolitan, Oreganized, Enchantable Machinery,
  Sable and Bits 'n' Bobs, and the Ponder scenes.
- JEI shows a still picture of the slicer instead of an animation.

## License
Code: MIT, see LICENSE.md. Original assets: All Rights Reserved by their author.
