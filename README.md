# Totally Spies

Minecraft Forge 1.20.1 mod scaffold for a WOOHP agent adventure mod.

This project currently contains only the technical foundation:

- Gradle and ForgeGradle setup
- Java 21 toolchain configuration
- Main mod class
- DeferredRegister registry classes
- Creative mode tab
- Package organization
- Basic resource metadata

Gameplay features are intentionally not implemented yet.

## Project Structure

- `com.totallyspies` - main mod entrypoint
- `com.totallyspies.registry` - Forge DeferredRegister classes
- `com.totallyspies.item` - future item and gadget classes
- `com.totallyspies.block` - future blocks
- `com.totallyspies.blockentity` - future block entities
- `com.totallyspies.entity` - future NPCs, minions, bosses, and utility entities
- `com.totallyspies.client` - future screens, HUD, keybinds, and renderers
- `com.totallyspies.network` - future packet registration and handlers
- `com.totallyspies.world` - future dimensions, structures, and world integration
- `com.totallyspies.capability` - future player and item capability data
- `com.totallyspies.mission` - future mission definitions and runtime logic
- `com.totallyspies.villain` - future villain profile and boss systems

