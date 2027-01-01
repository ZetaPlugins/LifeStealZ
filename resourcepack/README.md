# LifeStealZ resource pack

The official textures for LifeStealZ items. The build zips this folder to `plugin/target/LifeStealZ-Pack.zip`
and stores the zip's SHA-1 and download URL in the plugin jar, so **every release must include the zip from the
same build as the jar**.

To add a texture `<name>`:

1. Add `assets/lifestealz/items/<name>.json` with its model and texture (16x16; other sizes may blur blocks
   on versions before 1.21.11).
2. Add `<name>` to `PackTextures` in the plugin and to the list in `items.yml`.
