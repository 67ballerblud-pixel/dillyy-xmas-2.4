# DillyyXmas 1.9 — Dillyy SMP Season 2 Christmas Update

This update is tuned for the new season's reset economy. Money rewards are intentionally small; no reward grants millions.

## Custom items

| ID | Item | Ability |
|---|---|---|
| `santa_hat` | Santa Hat | Regeneration while worn; monsters can drop small gifts when killed. |
| `reindeer_boots` | Reindeer Boots | Speed, Jump Boost, fall protection, and a sprint/sneak dash. |
| `candy_cane_sword` | Candy Cane Blade | Slows targets and can trigger a healing Sugar Rush. |
| `candy_cane_pickaxe` | Candy Cane Pickaxe | Haste while held; sneak-mining can break an ore vein. |
| `frost_wand` | Frost Wand | Fires a slowing ice bolt. |
| `grinch_heart` | Grinch's Heart | Pulls nearby enemies inward, damages and weakens them, and heals the user. |
| `gingerbread_chestplate` | Gingerbread Plate | Can reflect some incoming damage. |
| `snow_globe` | Snow Globe | Creates a blizzard that damages, freezes, and slows nearby enemies. |
| `jingle_bells` | Jingle Bells | Grants a temporary Speed, Jump Boost, and Haste burst. |
| `holly_bow` | Holly Bow | Arrows make targets glow and slow them. |
| `north_star` | North Star | Calls starfall onto nearby enemies. |
| `eggnog_flask` | Eggnog Flask | Grants Strength, Regeneration, and Absorption. |
| `yule_log_axe` | Yule Log Axe | Hits can erupt in a burst of fire. |
| `mistletoe_kiss` | Mistletoe Kiss | Right-click another player to heal both players. |
| `ice_skates` | Ice Skates | Grants speed on ice and freezes water as you walk. |
| `snowball_cannon` | Snowball Cannon | Fires a rapid burst of snowballs. |
| `frosty_coal` | Frosty's Magic Coal | Summons a small group of temporary snow golem allies. |
| `present_mimic` | Present Mimic | Releases a festive blast that knocks back and slows nearby enemies. |
| `winter_wings` | Winter Wings | Grants temporary Speed, Jump Boost, and Slow Falling. |
| `everfrost_scythe` | Everfrost Scythe | Slows targets; hits can freeze and weaken them. |
| `frost_guardian` | Frost Guardian | Summons one stronger, longer-lasting snow golem ally. |
| `christmas_tree` | Christmas Tree | OP-only catalog item. Right-click solid ground to build a decorated spruce Christmas tree with baubles, lanterns, lights, and a glowing topper. Requires a clear 7×7-ish footprint and enough vertical room. |

The Santa Set bonus remains: wear the Santa Hat, Gingerbread Plate, and Reindeer Boots together for the set effects.

## Custom enchantments

Custom enchants are stored on the item and displayed in lore. Use `/xmas enchants` to list them.

| ID | Goes on | Max | Effect |
|---|---|---:|---|
| `lifesteal` | Swords, axes, mace, trident, spears | III | Heals a share of damage dealt. |
| `frostbite` | Weapons | III | Hits can freeze and slow targets. |
| `executioner` | Weapons | III | Bonus damage against targets below 30% health. |
| `auto_smelt` | Pickaxes | I | Smelts supported ore drops. |
| `vein_miner` | Pickaxes | III | Sneak-mines connected ore blocks. |
| `swiftness` | Boots | III | Grants Speed while worn. |
| `night_owl` | Helmets | I | Grants Night Vision while worn. |
| `snowstorm` | Weapons | III | Hits can create a small slowing blizzard. |
| `grinch_curse` | Weapons | III | Hits can apply Weakness and Nausea. |
| `jingle_stun` | Weapons | III | Hits can briefly stun targets. |
| `holiday_bounty` | Weapons | III | Mobs can drop double loot. |
| `frostguard` | Chestplates, leggings | III | Attackers can be frozen and slowed. |
| `hearth` | Chestplates, leggings | I | Prevents freezing and grants a small low-health regeneration effect. |
| `candy_leap` | Boots | III | Grants Jump Boost while worn. |
| `gift_of_wisdom` | Helmets | III | Grants extra experience. |
| `timber` | Axes | I | Sneak-chops a connected tree. |
| `snowbound` | Boots | III | Grants extra Speed while standing on snow or ice. |
| `glacier` | Weapons | III | Hits can freeze and weaken targets. |
| `winter_ward` | Chestplates, leggings | III | Chance to reduce incoming damage with a frosty shield. |

### Giving custom items and enchant books

- `/xmas catalog` opens the item catalog. Operators can click items to take them.
- `/xmas give <player> <item-id> [amount]` gives a custom item (admin permission).
- `/xmas book <player> <enchant-id> [level]` gives a custom enchant book (admin permission).
- `/xmas enchant <player> <enchant-id> [level]` applies an enchant directly to the held item (admin permission).

The Christmas Tree is shown only to operators in the catalog, and only operators can activate it.

## Economy and presents

- Present rewards range from $500 to $5,000, with a very rare custom-item reward.
- Advent and login streak rewards are reduced for the season reset; the final advent reward is $10,000 plus 500 shards.
- Boss participation and placement rewards remain modest compared with the old season's economy.
- Present spawn coordinates are independently randomized between X=-10,000 and X=10,000 and Z=-10,000 and Z=10,000, and must also be inside the world's configured border.

## Removed in 1.8

The music-disc and join-jingle features, Santa's Sleigh event, Sleigh Launcher, and all Christmas crate/key rewards have been removed. The build no longer includes crate configuration files.

## Build and install

Push the project to GitHub. The existing `.github/workflows/build.yml` workflow builds the plugin with Java 21 and uploads the JAR as a workflow artifact. Replace the previous plugin JAR and restart the server. Back up your existing `plugins/DillyyXmas/config.yml` and merge the new `presents`, `items`, and `enchants` settings, or regenerate the config if you want all new defaults.


## Physical Advent Calendar at Spawn

- Stand where Santa should appear and face the direction you want him to face.
- Run `/xmas adventnpc set` as an operator. The plugin creates a Santa figure, a floating `/advent` hologram, and a decorated 5x5 physical calendar display.
- Right-click Santa to open the existing Advent Calendar inventory. Rewards, claim tracking, and timezone behavior are unchanged.
- Run `/xmas adventnpc remove` to remove the NPC and display. The setup is saved in `plugins/DillyyXmas/data.yml` and is recreated after a restart.
- Santa is represented by a red-suited armor-stand NPC. Each player receives a private copy of the NPC, hidden from other players, so its body and head turn toward that player independently. This uses Bukkit's per-viewer entity visibility and does not require ProtocolLib or Citizens.
