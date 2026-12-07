package me.fix.xmas;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Self-contained Santa (built from the bundled skin PNG out of display entities), a hologram
 * above his head, a right-click hitbox that opens the advent calendar, and a decorated
 * advent-calendar wall behind him. No Citizens or other NPC plugin needed.
 *
 * Local frame used for building: Santa stands at (0,0,0) facing +Z, +X is his left, +Y up.
 * Everything is rotated by the placing admin's yaw.
 */
final class AdventNpc implements Listener {
    private static final String TAG = "dillyxmas_advent_display";
    private static final String HITBOX_TAG = "dillyxmas_advent_hitbox";
    private static final String LEGACY_KEY = "dillyxmas_advent_santa_id";

    private final Xmas plugin;
    private Location anchor;
    private final List<Entity> spawned = new ArrayList<>();
    private final List<Chunk> ticketed = new ArrayList<>();
    private Interaction hitbox;
    private BukkitTask watchdog;
    private List<SantaModel.Box> model;

    // build context
    private World w;
    private double yawRad;
    private Quaternionf rot;

    AdventNpc(Xmas plugin) {
        this.plugin = plugin;
        loadAnchor();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (anchor != null) rebuild();
        });
        watchdog = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (anchor == null || anchor.getWorld() == null) return;
            if (hitbox == null || !hitbox.isValid() || spawned.stream().anyMatch(e -> !e.isValid())) rebuild();
        }, 200L, 100L);
    }

    boolean configured() { return anchor != null; }

    void shutdown() {
        if (watchdog != null) watchdog.cancel();
        clear();
    }

    void setAt(Player admin) {
        Location l = admin.getLocation();
        anchor = new Location(l.getWorld(), l.getBlockX() + 0.5, l.getBlockY(), l.getBlockZ() + 0.5, l.getYaw(), 0);
        var d = plugin.data();
        d.set("advent-npc.world", anchor.getWorld().getName());
        d.set("advent-npc.x", anchor.getX());
        d.set("advent-npc.y", anchor.getY());
        d.set("advent-npc.z", anchor.getZ());
        d.set("advent-npc.yaw", (double) anchor.getYaw());
        d.set(LEGACY_KEY, null);
        plugin.saveData();
        rebuild();
        plugin.msg(admin, "&aSanta and the Advent Calendar are set here. He faces the way you were looking; the calendar wall is behind him.");
    }

    void remove(Player admin) {
        clear();
        anchor = null;
        plugin.data().set("advent-npc", null);
        plugin.data().set(LEGACY_KEY, null);
        plugin.saveData();
        plugin.msg(admin, "&aSanta and the Advent Calendar were removed.");
    }

    private void loadAnchor() {
        String wn = plugin.data().getString("advent-npc.world");
        if (wn == null) return;
        World world = Bukkit.getWorld(wn);
        if (world == null) return;
        anchor = new Location(world, plugin.data().getDouble("advent-npc.x"), plugin.data().getDouble("advent-npc.y"),
                plugin.data().getDouble("advent-npc.z"), (float) plugin.data().getDouble("advent-npc.yaw"), 0);
    }

    // ------------------------------------------------------------------ lifecycle

    private void clear() {
        for (Entity e : spawned) if (e.isValid()) e.remove();
        spawned.clear();
        hitbox = null;
        if (anchor != null && anchor.getWorld() != null) {
            for (Entity e : anchor.getWorld().getNearbyEntities(anchor, 20, 20, 20))
                if (e.getScoreboardTags().contains(TAG) || e.getScoreboardTags().contains(HITBOX_TAG)) e.remove();
        }
        for (Chunk c : ticketed) c.removePluginChunkTicket(plugin);
        ticketed.clear();
    }

    private void rebuild() {
        clear();
        if (anchor == null || anchor.getWorld() == null) return;
        w = anchor.getWorld();
        // keep the area loaded so the (non-persistent) entities never vanish
        int cx0 = (anchor.getBlockX() - 9) >> 4, cx1 = (anchor.getBlockX() + 9) >> 4;
        int cz0 = (anchor.getBlockZ() - 9) >> 4, cz1 = (anchor.getBlockZ() + 9) >> 4;
        for (int cx = cx0; cx <= cx1; cx++)
            for (int cz = cz0; cz <= cz1; cz++) {
                Chunk c = w.getChunkAt(cx, cz);
                c.addPluginChunkTicket(plugin);
                ticketed.add(c);
            }
        // wipe anything left by older versions
        for (Entity e : w.getNearbyEntities(anchor, 20, 20, 20))
            if (e.getScoreboardTags().contains(TAG) || e.getScoreboardTags().contains(HITBOX_TAG)) e.remove();

        yawRad = Math.toRadians(anchor.getYaw());
        rot = new Quaternionf().rotateY((float) -yawRad);
        try {
            buildSanta();
            buildBackdrop();
            buildHologram();
            buildHitbox();
        } catch (Exception ex) {
            plugin.getLogger().warning("Failed to build advent Santa: " + ex);
        }
    }

    // ------------------------------------------------------------------ Santa

    private void buildSanta() throws Exception {
        if (model == null) {
            try (InputStream in = plugin.getResource("santa_skin.png")) {
                BufferedImage img = ImageIO.read(in);
                model = SantaModel.build(img);
            }
        }
        float px = (float) plugin.getConfig().getDouble("advent-npc.scale", 0.1);
        for (SantaModel.Box b : model)
            box(Material.valueOf(b.mat()), b.x() * px, b.y() * px, b.z() * px, b.w() * px, b.h() * px, b.d() * px, null);
    }

    // ------------------------------------------------------------------ backdrop

    private void buildBackdrop() {
        Random rnd = new Random(24);
        final float wz = -1.6f; // wall plane (behind Santa)

        // floor: snowy stage + red carpet runway
        box(Material.SNOW_BLOCK, -6.4f, 0f, -2.2f, 12.8f, 0.12f, 4.4f, null);
        box(Material.RED_WOOL, -1.3f, 0.12f, 0.6f, 2.6f, 0.04f, 4.6f, null);
        box(Material.WHITE_WOOL, -1.3f, 0.12f, 0.6f, 0.06f, 0.05f, 4.6f, null);
        box(Material.WHITE_WOOL, 1.24f, 0.12f, 0.6f, 0.06f, 0.05f, 4.6f, null);
        box(Material.SPRUCE_PLANKS, -1.2f, 0.12f, -0.9f, 2.4f, 0.1f, 1.5f, null); // Santa's podium
        // wall backing + frame
        box(Material.DARK_OAK_PLANKS, -5.8f, 0.12f, wz - 0.4f, 11.6f, 8.0f, 0.4f, null);
        box(Material.SPRUCE_LOG, -6.1f, 0.12f, wz - 0.45f, 0.3f, 8.3f, 0.6f, null);
        box(Material.SPRUCE_LOG, 5.8f, 0.12f, wz - 0.45f, 0.3f, 8.3f, 0.6f, null);
        box(Material.SPRUCE_LOG, -6.1f, 8.12f, wz - 0.45f, 12.2f, 0.3f, 0.6f, null);
        box(Material.SNOW_BLOCK, -6.2f, 8.42f, wz - 0.5f, 12.4f, 0.22f, 0.7f, null);
        // candy-cane poles
        for (int s = -1; s <= 1; s += 2) {
            float x = s * 6.55f;
            for (int i = 0; i < 21; i++)
                box(i % 2 == 0 ? Material.RED_CONCRETE : Material.WHITE_CONCRETE, x - 0.2f, 0.12f + i * 0.4f, wz - 0.4f, 0.4f, 0.4f, 0.4f, null);
            box(Material.RED_CONCRETE, x - 0.2f, 8.52f, wz - 0.4f, 0.4f, 0.2f, 0.4f, null);
        }
        // title board
        box(Material.RED_CONCRETE, -3.6f, 8.75f, wz - 0.4f, 7.2f, 1.2f, 0.3f, null);
        box(Material.GOLD_BLOCK, -3.7f, 8.65f, wz - 0.42f, 7.4f, 0.1f, 0.34f, null);
        box(Material.GOLD_BLOCK, -3.7f, 9.95f, wz - 0.42f, 7.4f, 0.1f, 0.34f, null);
        text("&6&lADVENT CALENDAR", 0f, 9.35f, wz - 0.05f, 4.2f, false);
        text("&f&l25 DAYS OF CHRISTMAS", 0f, 8.95f, wz - 0.05f, 1.5f, false);
        // star on top
        Quaternionf diamond = new Quaternionf().rotateZ((float) Math.toRadians(45));
        box(Material.GOLD_BLOCK, -0.3f, 10.5f, wz - 0.3f, 0.6f, 0.6f, 0.3f, diamond);
        box(Material.YELLOW_CONCRETE, -0.2f, 10.5f, wz - 0.35f, 0.4f, 0.4f, 0.1f, diamond);
        box(Material.GOLD_BLOCK, -0.12f, 10.5f, wz - 0.3f, 0.24f, 1.0f, 0.3f, null);
        box(Material.GOLD_BLOCK, -0.5f, 10.5f, wz - 0.3f, 1.0f, 0.24f, 0.3f, null);

        // 5x5 numbered doors
        final float dw = 1.7f, dh = 1.1f, gap = 0.3f;
        float totalW = 5 * dw + 4 * gap;
        int day = 1;
        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 5; col++, day++) {
                float x0 = -totalW / 2 + col * (dw + gap);
                float y0 = 0.5f + (4 - row) * (dh + gap);
                boolean green = (row + col) % 2 == 1;
                Material door = green ? Material.GREEN_CONCRETE : Material.RED_CONCRETE;
                box(Material.SNOW_BLOCK, x0 - 0.07f, y0 - 0.07f, wz, dw + 0.14f, dh + 0.14f, 0.05f, null);
                box(door, x0, y0, wz + 0.05f, dw, dh, 0.06f, null);
                box(Material.WHITE_CONCRETE, x0 + 0.08f, y0 + 0.08f, wz + 0.11f, dw - 0.16f, 0.05f, 0.02f, null);
                box(Material.WHITE_CONCRETE, x0 + 0.08f, y0 + dh - 0.13f, wz + 0.11f, dw - 0.16f, 0.05f, 0.02f, null);
                box(Material.GOLD_BLOCK, x0 + dw - 0.28f, y0 + dh / 2 - 0.08f, wz + 0.11f, 0.16f, 0.16f, 0.07f, null);
                text("&f&l" + day, x0 + dw / 2 - 0.12f, y0 + dh / 2 - 0.2f, wz + 0.14f, 2.6f, false);
            }
        }
        // garland along the top of the wall with lights
        box(Material.MOSS_BLOCK, -5.8f, 7.55f, wz + 0.0f, 11.6f, 0.35f, 0.3f, null);
        Material[] bulbs = {Material.RED_CONCRETE, Material.YELLOW_CONCRETE, Material.LIGHT_BLUE_CONCRETE, Material.ORANGE_CONCRETE, Material.LIME_CONCRETE};
        for (int i = 0; i < 29; i++)
            box(bulbs[i % bulbs.length], -5.7f + i * 0.4f, 7.42f + (i % 2) * 0.05f, wz + 0.28f, 0.16f, 0.16f, 0.16f, null);
        // side garland drapes
        for (int s = -1; s <= 1; s += 2)
            for (int i = 0; i < 12; i++)
                box(Material.MOSS_BLOCK, s * 5.85f - 0.15f, 7.4f - i * 0.62f, wz + 0.05f, 0.3f, 0.3f, 0.3f, null);

        // christmas trees either side
        for (int s = -1; s <= 1; s += 2) tree(s * 8.0f, -0.4f, rnd);
        // presents
        Material[] gift = {Material.RED_CONCRETE, Material.BLUE_CONCRETE, Material.GREEN_CONCRETE, Material.PURPLE_CONCRETE,
                Material.ORANGE_CONCRETE, Material.CYAN_CONCRETE, Material.YELLOW_CONCRETE, Material.PINK_CONCRETE};
        float[][] g = {{-3.4f, 0.4f, 0.8f}, {-4.3f, 0.2f, 0.6f}, {-3.7f, 1.4f, 0.55f}, {-5.0f, 0.9f, 0.9f},
                {3.2f, 0.5f, 0.7f}, {4.2f, 0.3f, 0.9f}, {3.6f, 1.3f, 0.55f}, {4.9f, 1.0f, 0.65f}};
        for (int i = 0; i < g.length; i++) present(g[i][0], g[i][1], g[i][2], gift[i % gift.length]);
    }

    private void present(float x, float z, float s, Material m) {
        float y = 0.12f;
        box(m, x, y, z, s, s * 0.8f, s, null);
        box(Material.WHITE_CONCRETE, x + s / 2 - 0.06f, y, z - 0.01f, 0.12f, s * 0.8f + 0.01f, s + 0.02f, null);
        box(Material.WHITE_CONCRETE, x - 0.01f, y, z + s / 2 - 0.06f, s + 0.02f, s * 0.8f + 0.01f, 0.12f, null);
        box(Material.WHITE_CONCRETE, x + s / 2 - 0.12f, y + s * 0.8f, z + s / 2 - 0.12f, 0.24f, 0.12f, 0.24f, null);
    }

    private void tree(float x, float z, Random rnd) {
        float y = 0.12f;
        box(Material.SPRUCE_LOG, x - 0.25f, y, z - 0.25f, 0.5f, 0.8f, 0.5f, null);
        float[] sizes = {3.0f, 2.4f, 1.8f, 1.2f, 0.7f};
        float cy = y + 0.8f;
        Material[] bulbs = {Material.RED_CONCRETE, Material.YELLOW_CONCRETE, Material.LIGHT_BLUE_CONCRETE, Material.ORANGE_CONCRETE};
        for (int i = 0; i < sizes.length; i++) {
            float s = sizes[i];
            box(Material.SPRUCE_LEAVES, x - s / 2, cy, z - s / 2, s, 0.9f, s, null);
            for (int k = 0; k < 4; k++) {
                float bx = x + (rnd.nextFloat() - 0.5f) * (s - 0.2f), bz = z + (rnd.nextFloat() > 0.5f ? s / 2 : -s / 2);
                if (rnd.nextBoolean()) { float t = bx; bx = bz - z + x; bz = t - x + z; }
                box(bulbs[rnd.nextInt(bulbs.length)], bx - 0.08f, cy + 0.2f + rnd.nextFloat() * 0.5f, bz - 0.08f, 0.16f, 0.16f, 0.16f, null);
            }
            cy += 0.8f;
        }
        Quaternionf diamond = new Quaternionf().rotateZ((float) Math.toRadians(45));
        box(Material.GOLD_BLOCK, x - 0.25f, cy + 0.1f, z - 0.15f, 0.5f, 0.5f, 0.3f, diamond);
    }

    // ------------------------------------------------------------------ hologram + hitbox

    private void buildHologram() {
        float px = (float) plugin.getConfig().getDouble("advent-npc.scale", 0.1);
        Location loc = anchor.clone().add(0, 32 * px + 0.9, 0);
        loc.setYaw(0);
        TextDisplay td = w.spawn(loc, TextDisplay.class, t -> {
            t.text(Xmas.c(plugin.getConfig().getString("advent-npc.hologram",
                    "&6&l✦ ADVENT CALENDAR ✦\n&fRight-click &cSanta &fto open!")));
            t.setBillboard(Display.Billboard.CENTER);
            t.setShadowed(true);
            t.setSeeThrough(false);
            t.setLineWidth(300);
            t.setBrightness(new Display.Brightness(15, 15));
            t.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.6f, 1.6f, 1.6f), new Quaternionf()));
            t.setPersistent(false);
            t.addScoreboardTag(TAG);
        });
        spawned.add(td);
    }

    private void buildHitbox() {
        float px = (float) plugin.getConfig().getDouble("advent-npc.scale", 0.1);
        Location loc = anchor.clone();
        loc.setYaw(0);
        hitbox = w.spawn(loc, Interaction.class, i -> {
            i.setInteractionWidth(16 * px + 0.2f);
            i.setInteractionHeight(32 * px + 0.1f);
            i.setResponsive(true);
            i.setPersistent(false);
            i.addScoreboardTag(HITBOX_TAG);
            i.addScoreboardTag(TAG);
        });
        spawned.add(hitbox);
    }

    // ------------------------------------------------------------------ entity helpers

    /** Box with local min corner (lx,ly,lz) and size (sx,sy,sz) in blocks; extra = rotation about its own centre. */
    private void box(Material mat, float lx, float ly, float lz, float sx, float sy, float sz, Quaternionf extra) {
        Quaternionf m = new Quaternionf(rot);
        if (extra != null) m.mul(extra);
        Vector3f c = new Vector3f(lx + sx / 2, ly + sy / 2, lz + sz / 2);
        rot.transform(c);
        Vector3f half = new Vector3f(sx / 2, sy / 2, sz / 2);
        m.transform(half);
        Vector3f t = c.sub(half);
        Location loc = anchor.clone();
        loc.setYaw(0);
        BlockDisplay bd = w.spawn(loc, BlockDisplay.class, e -> {
            e.setBlock(mat.createBlockData());
            e.setTransformation(new Transformation(t, m, new Vector3f(sx, sy, sz), new Quaternionf()));
            e.setBrightness(new Display.Brightness(14, 14));
            e.setPersistent(false);
            e.addScoreboardTag(TAG);
        });
        spawned.add(bd);
    }

    /** Text at a local position (centre of text), facing the same way as Santa. */
    private void text(String s, float lx, float ly, float lz, float scale, boolean shadow) {
        Vector3f c = new Vector3f(lx, ly, lz);
        rot.transform(c);
        Location loc = anchor.clone().add(c.x, c.y, c.z);
        loc.setYaw(0);
        TextDisplay td = w.spawn(loc, TextDisplay.class, t -> {
            t.text(Xmas.c(s));
            t.setBillboard(Display.Billboard.FIXED);
            t.setDefaultBackground(false);
            t.setBackgroundColor(org.bukkit.Color.fromARGB(0, 0, 0, 0));
            t.setShadowed(shadow);
            t.setLineWidth(400);
            t.setBrightness(new Display.Brightness(15, 15));
            t.setTransformation(new Transformation(new Vector3f(), new Quaternionf(rot), new Vector3f(scale, scale, scale), new Quaternionf()));
            t.setPersistent(false);
            t.addScoreboardTag(TAG);
        });
        spawned.add(td);
    }

    // ------------------------------------------------------------------ events

    @EventHandler
    public void onClick(PlayerInteractEntityEvent e) {
        if (!e.getRightClicked().getScoreboardTags().contains(HITBOX_TAG)) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        p.playSound(p.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.8f, 1.2f);
        plugin.advent().open(p);
    }

    @EventHandler
    public void onHit(EntityDamageByEntityEvent e) {
        if (e.getEntity().getScoreboardTags().contains(HITBOX_TAG)) e.setCancelled(true);
    }
}
