package me.fix.xmas;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;

import java.util.LinkedHashMap;
import java.util.Map;

/** OP-only placeable, full-volume Christmas tree with a broad tapered silhouette and gift display. */
public final class ChristmasTree implements Listener {
    private final Xmas plugin;
    ChristmasTree(Xmas plugin) { this.plugin = plugin; }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        ItemStack held = event.getItem();
        if (!"christmas_tree".equals(Items.idOf(held))) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (!player.hasPermission("xmas.admin")) {
            player.sendMessage(Xmas.c("&cOnly server operators can use the Christmas Tree item."));
            return;
        }
        Block clicked = event.getClickedBlock();
        if (clicked.isLiquid() || !clicked.getType().isSolid()) {
            player.sendMessage(Xmas.c("&cPlace the tree on solid ground."));
            return;
        }
        Location base = clicked.getRelative(event.getBlockFace()).getLocation();
        Map<Block, Material> build = createTree(base);
        for (Block block : build.keySet()) {
            if (!block.isEmpty() && !block.isPassable()) {
                player.sendMessage(Xmas.c("&cThere isn't enough clear space. The tree needs a 11 x 15 clear area."));
                return;
            }
            if (!block.getWorld().getWorldBorder().isInside(block.getLocation())) {
                player.sendMessage(Xmas.c("&cThe full tree must fit inside the world border."));
                return;
            }
        }
        build.forEach((block, material) -> {
            block.setType(material, false);
            if (material == Material.SPRUCE_LEAVES && block.getBlockData() instanceof Leaves leaves) {
                leaves.setPersistent(true);
                leaves.setDistance(1);
                block.setBlockData(leaves, false);
            }
        });
        base.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, base.clone().add(0.5, 6, 0.5), 110, 3.2, 5.5, 3.2, 0.12);
        base.getWorld().spawnParticle(Particle.FIREWORK, base.clone().add(0.5, 13, 0.5), 55, 1.0, 1.0, 1.0, 0.05);
        base.getWorld().playSound(base, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2f, 1.35f);
        base.getWorld().playSound(base, Sound.BLOCK_NOTE_BLOCK_BELL, 1.5f, 1.7f);
        if (held != null && held.getType() != Material.AIR && player.getGameMode() != org.bukkit.GameMode.CREATIVE) {
            if (held.getAmount() <= 1) player.getInventory().setItemInMainHand(null);
            else held.setAmount(held.getAmount() - 1);
        }
        player.sendMessage(Xmas.c("&a&lA Christmas miracle! &fA proper decorated tree has grown."));
    }

    private Map<Block, Material> createTree(Location base) {
        Map<Block, Material> out = new LinkedHashMap<>();
        int x = base.getBlockX(), y = base.getBlockY(), z = base.getBlockZ();
        // A broad, continuous cone of foliage: each vertical slice tapers toward a pointed crown.
        for (int h = 1; h <= 11; h++) {
            int radius = h <= 2 ? 5 : h <= 4 ? 4 : h <= 6 ? 3 : h <= 8 ? 2 : 1;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double distance = Math.sqrt(dx * dx + dz * dz);
                    if (distance > radius + 0.35) continue;
                    // Keep the foliage dense but leave a little irregularity so it looks like spruce boughs.
                    if (h % 2 == 0 && distance > radius - 0.15 && Math.abs(dx) == Math.abs(dz)) continue;
                    put(out, base, x + dx, y + h, z + dz, Material.SPRUCE_LEAVES);
                }
            }
        }
        // Thick visible trunk through the center.
        for (int h = 0; h <= 12; h++) {
            for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++)
                put(out, base, x + dx, y + h, z + dz, Material.SPRUCE_LOG);
        }
        // Four tiers of branch tips with colorful baubles and warm lanterns.
        decorateRing(out, base, x, y + 2, z, 5);
        decorateRing(out, base, x, y + 4, z, 4);
        decorateRing(out, base, x, y + 6, z, 3);
        decorateRing(out, base, x, y + 8, z, 2);
        decorateRing(out, base, x, y + 10, z, 1);
        // Warm light, red/gold/blue ornaments and a visible spiral of glow berries.
        for (int h : new int[]{2, 4, 6, 8, 10}) {
            int r = h == 2 ? 5 : h == 4 ? 4 : h == 6 ? 3 : h == 8 ? 2 : 1;
            put(out, base, x + r, y + h, z, Material.LANTERN);
            put(out, base, x - r, y + h, z, Material.LANTERN);
            put(out, base, x, y + h, z + r, Material.RED_CONCRETE);
            put(out, base, x, y + h, z - r, Material.YELLOW_CONCRETE);
            put(out, base, x + r - 1, y + h + 1, z + 1, Material.BLUE_CONCRETE);
            put(out, base, x - r + 1, y + h + 1, z - 1, Material.PINK_CONCRETE);
        }
        // Gold star: three-dimensional cross with a glowing center and short spire.
        int sy = y + 13;
        put(out, base, x, sy, z, Material.GOLD_BLOCK);
        put(out, base, x + 1, sy, z, Material.GOLD_BLOCK);
        put(out, base, x - 1, sy, z, Material.GOLD_BLOCK);
        put(out, base, x, sy, z + 1, Material.GOLD_BLOCK);
        put(out, base, x, sy, z - 1, Material.GOLD_BLOCK);
        put(out, base, x, sy + 1, z, Material.GLOWSTONE);
        put(out, base, x, sy - 1, z, Material.GOLD_BLOCK);
        // Presents arranged around the trunk and a festive carpet display at the foot.
        put(out, base, x + 2, y, z + 1, Material.RED_SHULKER_BOX);
        put(out, base, x - 2, y, z + 1, Material.GREEN_SHULKER_BOX);
        put(out, base, x + 1, y, z - 2, Material.YELLOW_SHULKER_BOX);
        put(out, base, x - 2, y, z - 1, Material.BLUE_SHULKER_BOX);
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) == 3 && (dx + dz) % 2 == 0)
                put(out, base, x + dx, y, z + dz, Material.RED_CARPET);
        }
        return out;
    }

    private void decorateRing(Map<Block, Material> out, Location base, int x, int y, int z, int r) {
        for (int i = -r; i <= r; i++) {
            put(out, base, x + i, y, z + r, Material.SPRUCE_LEAVES);
            put(out, base, x + i, y, z - r, Material.SPRUCE_LEAVES);
            put(out, base, x + r, y, z + i, Material.SPRUCE_LEAVES);
            put(out, base, x - r, y, z + i, Material.SPRUCE_LEAVES);
        }
    }

    private void put(Map<Block, Material> map, Location base, int x, int y, int z, Material material) {
        map.put(base.getWorld().getBlockAt(x, y, z), material);
    }
}
