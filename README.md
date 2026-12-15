# Totally Spies

Minecraft Forge 1.20.1 mod scaffold for a WOOHP agent adventure mod.

This project includes the technical foundation and several implemented gadgets:

- Gradle and ForgeGradle setup
- Java 21 toolchain configuration
- Main mod class
- DeferredRegister registry classes
- Creative mode tab
- Package organization
- Basic resource metadata

## Suction Boots

Get green, red, or yellow boots from the Totally Spies creative tab. Their item IDs
are `totallyspies:suction_boots` (green), `totallyspies:red_suction_boots`, and
`totallyspies:yellow_suction_boots`. For example, run
`/give @s totallyspies:suction_boots`. Right-click to equip them in the feet slot.
They have iron boots' armor, durability, repair materials, and enchantments.

- Walk into a solid wall to attach. Forward/back climbs up/down; left/right moves sideways.
- Climb into a ceiling or jump up against one to attach underneath it. Turn toward the direction you want to travel and use normal movement keys across the ceiling.
- Stop moving to stay attached. Hold sprint to move faster.
- Sneak to release, or press jump to push away. Release a held jump before pressing it again to push off.
- Removing the boots, losing surface contact, entering a liquid, riding, sleeping, or starting flight releases suction and restores gravity. Falling after release causes normal fall damage.

Craft one pair with **two matching colored wool blocks and two spider eyes**, in
any arrangement in the inventory's 2x2 grid or a crafting table:

| Wool color (2 blocks) | Other ingredient | Result |
| --- | --- | --- |
| Green | 2 spider eyes | Green Suction Boots |
| Red | 2 spider eyes | Red Suction Boots |
| Yellow | 2 spider eyes | Yellow Suction Boots |

Each variant uses the corresponding supplied transparent sprite for its item icon,
with its original proportions preserved. Equipped boots use a matching colored
model with heels and purple suction cups. Existing `suction_boots` items become the
green variant and retain their wall and ceiling movement.

This first implementation predicts movement on the client and checks equipment and
block contact on the server. Other players see the wearer's wall or upside-down
ceiling pose. The camera and collision box retain Minecraft's standard orientation;
the wall pose can extend beyond that box. Full gravity rotation is future work.

Build with Java 21 using `./gradlew build`. Run the isolated movement GameTests with
`./gradlew runGameTestServer`; their world is stored in `run-gametest/`.

## Trampoline Boots

Equip Trampoline Boots in the feet slot and use the normal jump key to leap about
**10 blocks** under normal gravity, with sufficient headroom. They prevent fall
damage from any height while worn. Holding them in a hand does not activate them;
removing or breaking them before landing removes fall protection immediately.
They preserve sprint momentum and stronger jump abilities, without granting flight
or extra jumps in midair. Armor, durability, enchanting and repair use iron boot stats.

Craft one pair from **two magenta wool blocks and two slime balls**, in any
arrangement in a 2x2 inventory grid or crafting table. They are also available in the
Totally Spies creative tab or with `/give @s totallyspies:trampoline_boots`.

The supplied Magenta Heart Pixel Shoes artwork is imported as
`assets/totallyspies/textures/item/trampoline_boots.png`. Its original proportions
are preserved for the item icon; the worn model has magenta shoes and red heart
buckles. Jump prediction runs through Forge's normal jump event on both logical
sides, and fall protection is checked at landing without a lingering potion effect.

## Hoverboard

Right-click a block with the Hoverboard item to place the board, then right-click
the placed board to stand on it. Shift dismounts. Steer with the movement keys;
the board turns toward where you look. Hold jump for continuous
upward thrust; release it to stop climbing. The board has momentum and
gravity, so it descends when thrust stops; it does not enable creative flight.
Hold the sprint key (Ctrl by default) while riding to boost movement and climbing
speed by up to 60%. Release it to return to normal speed. Boost needs fuel and
follows your sprint key binding.

Sneak-right-click an unoccupied board, or press the inventory key (E by default)
while riding, to open its fuel interface. Insert coal or charcoal in the single
fuel slot. One item provides 80 seconds of powered operation. Fuel is consumed
while driving or thrusting; idle fuel is retained. Without fuel, the board coasts
and descends. Flames and smoke appear below the two engine ports while powered.

Punch an unoccupied board to pick it up. Its remaining coal, stored burn time and
custom name are preserved in the dropped item and restored when placed again.
Fuel also persists across world saves. Controls, fuel use, collisions and thrust
are checked on the server. The rider stands on the board; movement also
checks clearance for the rider's head and body.

The supplied Blockbench source is stored in `art/hoverboard.bbmodel`. Run
`python tools/import_hoverboard.py` after editing it to regenerate the entity mesh
and extract its embedded texture. The importer levels the Board group's display
tilt for riding and preserves the individual part rotations and face UVs.
The inventory, held and dropped item render the same imported 3D model. The old
2D hoverboard item texture has been removed; all displays use the model's texture.

Get the board from the creative tab or `/give @s totallyspies:hoverboard`.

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

## Credits

Community outfit base (OB / FTU) skin textures featured in the Compowder Wardrobe are credited to their original Planet Minecraft creators (**lynsomnia**, **SearchSolace**, **UwuIsOnFire**, **FFTeller**, and **NovaWillowlighter**). See [`CREDITS.md`](CREDITS.md) for the full outfit-by-outfit attribution table and source links.


