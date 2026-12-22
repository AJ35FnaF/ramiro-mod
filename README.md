# Ramiro (Fabric, Minecraft 26.4.1)

**Status: written against 26.4.1 documentation and ports, NOT compiled or run.** Expect to fix a few compile or mixin errors.

## 1. Build (no local setup)
1. Create a GitHub repository and upload the *contents* of this folder, including `.github`.
2. Open Actions > build > Run workflow.
3. Download the `ramiro` artifact: use `ramiro-1.0.0.jar` (not `-sources`).
Local alternative: JDK 25 + Gradle 9.8.0, then `gradle build`.

## 2. Aternos
1. Software: Fabric, version 26.4.1.
2. Upload `ramiro-1.0.0.jar` and Fabric API `0.170.0+26.4.1` to `mods/`.
3. Options > Resource pack: a direct download link to `ramiro-resourcepack.zip`
   (a Dropbox link must end in `dl=1`), or upload the zip there if the page offers it.
4. Turn on "Resource pack required" (optional).
5. In `server.properties` add `resource-pack-sha1=<hash>`. Get the hash with
   `certutil -hashfile ramiro-resourcepack.zip SHA1` (Windows) or `sha1sum` (Linux/macOS).
6. If the whitelist is on, add your players. Restart.

Every player needs Fabric Loader 0.20.1+, Fabric API and the same jar.

## 3. Play
- `/ramiro <player>` and `/ramiro <player> clear` (operator level 2).
- Menu: `+` (numpad, US `=` key, or the Spanish `+` key). Rebind in Controls if needed.
- Right click with an empty main hand. When aiming at a block, hold sneak.
- Sonic Punch also works as a melee hit.
- Creative and spectator players cannot be targeted.
- Cooldowns: disintegration 2 s, whistle 2 s, math 5 s, punch 1 s (`Ability.java`).

## 4. Change the skin without recompiling
Replace `assets/ramiro/textures/entity/ramiro_skin.png` (64x64) in the pack, zip the pack's contents
(`pack.mcmeta` at the zip root), re-upload, update the SHA-1 and restart. Slim or classic is detected
automatically. There is no URL-based skin loader.

## 5. Where it is most likely to break
- Client mixins (`Model.setupAnim`, `extractRenderState`, `startUseItem`, `getSkin`): a startup crash names the mixin.
- `RamiroCommand`, `AbilityScreen`, `Overlay`: APIs that changed in 26.x.

## Design notes
- The white flash respects the "Hide Lightning Flashes" accessibility option (softer). F1 hides it.
- Disassembly separates a model's main parts; custom renderers that are not Model-based are unaffected.
- A totem does not save a target from disintegration or mathematical elimination.
