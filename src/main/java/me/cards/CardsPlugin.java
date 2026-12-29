package me.cards;

import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.*;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import java.util.*;

public class CardsPlugin extends JavaPlugin implements Listener {

    enum Card {
        ALCHEMIST("Alchemist", '\uE001', 0), VINDICATOR("Vindicator", '\uE002', 30),
        REVIVE("Revive", '\uE003', 60), NETHERITE("Netherite", '\uE004', 45), BARRIER("Barrier", '\uE005', 30);
        final String title; final char icon; final int cooldown;
        Card(String t, char i, int c) { title = t; icon = i; cooldown = c; }
    }

    private NamespacedKey cardKey, upKey, upgraderKey, helmetKey, minionKey;
    private final Map<String, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Integer> hits = new HashMap<>();
    private final Set<Entity> minions = new HashSet<>();
    private final Set<Block> cages = new HashSet<>();
    private final Map<UUID, Long> stripped = new HashMap<>();

    @Override public void onEnable() {
        cardKey = new NamespacedKey(this, "card");
        upKey = new NamespacedKey(this, "upgraded");
        upgraderKey = new NamespacedKey(this, "upgrader");
        helmetKey = new NamespacedKey(this, "helmet");
        minionKey = new NamespacedKey(this, "owner");
        getServer().getPluginManager().registerEvents(this, this);

        ShapedRecipe r = new ShapedRecipe(new NamespacedKey(this, "card_upgrader"), upgrader());
        r.shape("GDG", "DED", "GDG");
        r.setIngredient('G', Material.GOLD_INGOT);
        r.setIngredient('D', Material.DIAMOND);
        r.setIngredient('E', Material.EMERALD_BLOCK);
        getServer().addRecipe(r);

        // HUD above the XP bar
        getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player p : getServer().getOnlinePlayers()) {
                Card c = equipped(p);
                if (c == null) continue;
                long left = left(p, c);
                p.sendActionBar(Component.text(String.valueOf(c.icon), NamedTextColor.WHITE)
                    .append(Component.text(" " + c.title + (upgraded(p) ? " ★" : "") + (left > 0 ? "  " + left + "s" : "  READY"),
                        upgraded(p) ? NamedTextColor.GOLD : NamedTextColor.AQUA)));
            }
        }, 10, 10);

        // Netherite card: keep armor off while the effect lasts
        getServer().getScheduler().runTaskTimer(this, () -> {
            stripped.values().removeIf(end -> end < System.currentTimeMillis());
            for (UUID id : stripped.keySet()) {
                Player p = getServer().getPlayer(id);
                if (p != null) strip(p);
            }
        }, 5, 5);
    }

    @Override public void onDisable() {
        minions.forEach(Entity::remove);
        cages.forEach(b -> { if (b.getType() == Material.BARRIER) b.setType(Material.AIR); });
        getServer().getOnlinePlayers().forEach(this::giveHelmetBack);
    }

    /* ---------- items ---------- */
    private ItemStack item(String name, String model, NamespacedKey key, String value, String... lore) {
        ItemStack it = new ItemStack(Material.PAPER);
        ItemMeta m = it.getItemMeta();
        m.displayName(Component.text(name, NamedTextColor.GOLD));
        m.lore(Arrays.stream(lore).map(s -> (Component) Component.text(s, NamedTextColor.GRAY)).toList());
        m.setItemModel(new NamespacedKey("cards", model));
        m.getPersistentDataContainer().set(key, PersistentDataType.STRING, value);
        m.setMaxStackSize(1);
        it.setItemMeta(m);
        return it;
    }

    private ItemStack card(Card c, boolean up) {
        String id = c.name().toLowerCase();
        ItemStack it = item(c.title + " Card" + (up ? " ★" : ""), id + (up ? "_up" : ""), cardKey, id,
            "Right-click to equip", "Sneak + F to use");
        if (up) {
            ItemMeta m = it.getItemMeta();
            m.getPersistentDataContainer().set(upKey, PersistentDataType.BYTE, (byte) 1);
            it.setItemMeta(m);
        }
        return it;
    }

    private ItemStack upgrader() {
        return item("Card Upgrader", "upgrader", upgraderKey, "yes", "Hold and right-click to upgrade your equipped card");
    }

    private Card equipped(Player p) {
        String s = p.getPersistentDataContainer().get(cardKey, PersistentDataType.STRING);
        return s == null ? null : Card.valueOf(s.toUpperCase());
    }

    private boolean upgraded(Player p) {
        return p.getPersistentDataContainer().has(upKey, PersistentDataType.BYTE);
    }

    private void give(Player p, ItemStack it) {
        p.getInventory().addItem(it).values().forEach(x -> p.getWorld().dropItem(p.getLocation(), x));
    }

    private long left(Player p, Card c) {
        return Math.max(0, (cooldowns.getOrDefault(p.getUniqueId() + c.name(), 0L) - System.currentTimeMillis() + 999) / 1000);
    }

    private void cool(Player p, Card c, int seconds) {
        cooldowns.put(p.getUniqueId() + c.name(), System.currentTimeMillis() + seconds * 1000L);
    }

    private void later(int seconds, Runnable r) {
        getServer().getScheduler().runTaskLater(this, r, seconds * 20L);
    }

    private List<Player> nearby(Player p, double range) {
        return p.getWorld().getPlayers().stream()
            .filter(o -> !o.equals(p) && o.getGameMode() != GameMode.SPECTATOR && o.getGameMode() != GameMode.CREATIVE)
            .filter(o -> o.getLocation().distanceSquared(p.getLocation()) <= range * range).toList();
    }

    /* ---------- command ---------- */
    @Override public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (a.length == 1 && a[0].equalsIgnoreCase("unequip") && s instanceof Player p) {
            Card c = equipped(p);
            if (c != null) {
                give(p, card(c, upgraded(p)));
                p.getPersistentDataContainer().remove(cardKey);
                p.getPersistentDataContainer().remove(upKey);
            }
            return true;
        }
        if (a.length < 2 || !a[0].equalsIgnoreCase("give") || !s.isOp()) return false;
        Player t = a.length > 2 ? getServer().getPlayer(a[2]) : (s instanceof Player p ? p : null);
        if (t == null) return false;
        if (a[1].equalsIgnoreCase("upgrader")) { give(t, upgrader()); return true; }
        try { give(t, card(Card.valueOf(a[1].toUpperCase()), false)); }
        catch (IllegalArgumentException e) { return false; }
        return true;
    }

    /* ---------- equip, upgrade, use ---------- */
    @EventHandler public void onClick(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK)) return;
        ItemStack it = e.getItem();
        if (it == null || !it.hasItemMeta()) return;
        var data = it.getItemMeta().getPersistentDataContainer();
        Player p = e.getPlayer();
        var mine = p.getPersistentDataContainer();
        if (data.has(upgraderKey, PersistentDataType.STRING)) {
            e.setCancelled(true);
            if (equipped(p) == null || upgraded(p)) { p.sendMessage("Equip a card that isn't upgraded first."); return; }
            mine.set(upKey, PersistentDataType.BYTE, (byte) 1);
            it.setAmount(it.getAmount() - 1);
            p.playSound(p, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
        } else if (data.has(cardKey, PersistentDataType.STRING)) {
            e.setCancelled(true);
            Card old = equipped(p);
            boolean oldUp = upgraded(p);
            mine.set(cardKey, PersistentDataType.STRING, data.get(cardKey, PersistentDataType.STRING));
            if (data.has(upKey, PersistentDataType.BYTE)) mine.set(upKey, PersistentDataType.BYTE, (byte) 1);
            else mine.remove(upKey);
            it.setAmount(0);
            if (old != null) give(p, card(old, oldUp));
        }
    }

    @EventHandler public void onSwap(PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        Card c = equipped(p);
        if (c == null || !p.isSneaking()) return;
        e.setCancelled(true);
        if (left(p, c) > 0) return;
        boolean up = upgraded(p);
        switch (c) {
            case ALCHEMIST -> p.sendMessage("Alchemist is passive: land 5 hits.");
            case VINDICATOR -> { if (up) ravager(p); else vexes(p); cool(p, c, c.cooldown); }
            case REVIVE -> {
                if (!up) { p.sendMessage("Revive is passive: it saves you from death."); return; }
                if (helmets(p)) cool(p, c, c.cooldown);
            }
            case NETHERITE -> { if (netherite(p, up)) cool(p, c, c.cooldown); }
            case BARRIER -> {
                Block look = p.getTargetBlockExact(30);
                if (up && look != null) { emptyChunk(look.getChunk()); cool(p, c, 120); }
                else if (trap(p)) cool(p, c, c.cooldown);
            }
        }
    }

    /* ---------- Alchemist ---------- */
    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onHit(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player p) || !(e.getEntity() instanceof LivingEntity)) return;
        if (equipped(p) != Card.ALCHEMIST || e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        if (hits.merge(p.getUniqueId(), 1, Integer::sum) < 5) return;
        hits.remove(p.getUniqueId());
        PotionEffectType[] good = { PotionEffectType.SPEED, PotionEffectType.STRENGTH, PotionEffectType.REGENERATION,
            PotionEffectType.RESISTANCE, PotionEffectType.FIRE_RESISTANCE, PotionEffectType.JUMP_BOOST, PotionEffectType.HASTE };
        p.addPotionEffect(new PotionEffect(good[new Random().nextInt(good.length)], 8 * 20, upgraded(p) ? 1 : 0));
        p.playSound(p, Sound.BLOCK_BREWING_STAND_BREW, 1, 1.4f);
    }

    /* ---------- Vindicator ---------- */
    private <T extends Mob> T minion(Player p, Class<T> type, Location at) {
        T m = p.getWorld().spawn(at, type, x -> {
            x.setPersistent(false);
            x.getPersistentDataContainer().set(minionKey, PersistentDataType.STRING, p.getUniqueId().toString());
        });
        minions.add(m);
        return m;
    }

    private void vexes(Player p) {
        for (int i = 0; i < 2; i++) {
            Vex v = minion(p, Vex.class, p.getLocation().add(i == 0 ? 1 : -1, 1.5, 0));
            new BukkitRunnable() {
                int time = 0;
                public void run() {
                    if (++time > 8 || !v.isValid()) { v.remove(); minions.remove(v); cancel(); return; }
                    nearby(p, 20).stream().findFirst().ifPresent(v::setTarget);
                }
            }.runTaskTimer(this, 0, 20);
        }
    }

    private void ravager(Player p) {
        Ravager r = minion(p, Ravager.class, p.getLocation());
        r.setAware(false);
        r.addPassenger(p);
        new BukkitRunnable() {
            int ticks = 0;
            public void run() {
                if (++ticks > 200 || !r.isValid()) { r.remove(); minions.remove(r); cancel(); return; }
                if (!r.getPassengers().contains(p)) return;
                Vector d = p.getLocation().getDirection().setY(0);
                if (d.lengthSquared() < 0.01) return;
                d.normalize();
                boolean wall = r.getLocation().add(d.clone().multiply(1.5)).getBlock().getType().isSolid();
                r.setRotation(p.getLocation().getYaw(), 0);
                r.setVelocity(d.clone().multiply(0.45).setY(wall ? 0.45 : r.getVelocity().getY()));
                if (ticks % 10 == 0) for (Entity x : r.getNearbyEntities(1.5, 1, 1.5))
                    if (x instanceof LivingEntity le && !x.equals(p)) le.damage(6, p);
            }
        }.runTaskTimer(this, 0, 1);
    }

    @EventHandler public void onTarget(EntityTargetEvent e) {
        String owner = e.getEntity().getPersistentDataContainer().get(minionKey, PersistentDataType.STRING);
        if (owner != null && e.getTarget() != null && owner.equals(e.getTarget().getUniqueId().toString())) e.setCancelled(true);
    }

    /* ---------- Revive ---------- */
    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onDeath(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p) || equipped(p) != Card.REVIVE || e.getFinalDamage() < p.getHealth()) return;
        if (e.getCause() == EntityDamageEvent.DamageCause.VOID || e.getCause() == EntityDamageEvent.DamageCause.KILL) return;
        var inv = p.getInventory();
        if (inv.getItemInMainHand().getType() == Material.TOTEM_OF_UNDYING || inv.getItemInOffHand().getType() == Material.TOTEM_OF_UNDYING) return;
        String key = p.getUniqueId() + "totem";
        if (cooldowns.getOrDefault(key, 0L) > System.currentTimeMillis()) return;
        cooldowns.put(key, System.currentTimeMillis() + 120_000);
        e.setCancelled(true);
        p.setHealth(Math.min(8, p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue()));
        p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 200, 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 200, 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 200, 0));
        p.playEffect(EntityEffect.TOTEM_RESURRECT);
    }

    private boolean helmets(Player p) {
        List<Player> targets = nearby(p, 10);
        for (Player t : targets) {
            ItemStack h = t.getInventory().getHelmet();
            if (h != null && !h.isEmpty() && !t.getPersistentDataContainer().has(helmetKey, PersistentDataType.BYTE_ARRAY)) {
                t.getPersistentDataContainer().set(helmetKey, PersistentDataType.BYTE_ARRAY, h.serializeAsBytes());
                t.getInventory().setHelmet(null);
            }
            new BukkitRunnable() {
                int time = 0;
                public void run() {
                    if (++time > 15 || !t.isOnline() || t.isDead()) { giveHelmetBack(t); cancel(); return; }
                    t.damage(1, p);
                }
            }.runTaskTimer(this, 20, 20);
        }
        return !targets.isEmpty();
    }

    private void giveHelmetBack(Player t) {
        byte[] b = t.getPersistentDataContainer().get(helmetKey, PersistentDataType.BYTE_ARRAY);
        if (b == null || t.isDead()) return;
        t.getPersistentDataContainer().remove(helmetKey);
        ItemStack h = ItemStack.deserializeBytes(b);
        ItemStack now = t.getInventory().getHelmet();
        if (now == null || now.isEmpty()) t.getInventory().setHelmet(h);
        else give(t, h);
    }

    @EventHandler public void onJoin(PlayerJoinEvent e) { giveHelmetBack(e.getPlayer()); }
    @EventHandler public void onRespawn(PlayerRespawnEvent e) {
        getServer().getScheduler().runTask(this, () -> giveHelmetBack(e.getPlayer()));
    }

    /* ---------- Netherite ---------- */
    private void strip(Player t) {
        ItemStack[] armor = t.getInventory().getArmorContents();
        t.getInventory().setArmorContents(new ItemStack[4]);
        for (ItemStack a : armor) if (a != null && !a.isEmpty()) give(t, a);
    }

    private boolean netherite(Player p, boolean up) {
        List<Player> targets;
        if (up) targets = nearby(p, 8);
        else {
            Entity x = p.getTargetEntity(10);
            targets = x instanceof Player t && nearby(p, 12).contains(t) ? List.of(t) : List.of();
        }
        for (Player t : targets) {
            t.closeInventory();
            strip(t);
            List<ItemStack> items = new ArrayList<>(Arrays.asList(t.getInventory().getStorageContents()));
            Collections.shuffle(items);
            t.getInventory().setStorageContents(items.toArray(new ItemStack[0]));
            stripped.put(t.getUniqueId(), System.currentTimeMillis() + 8000);
            t.playSound(t, Sound.ITEM_SHIELD_BREAK, 1, 0.6f);
        }
        return !targets.isEmpty();
    }

    /* ---------- Barrier ---------- */
    private boolean trap(Player p) {
        List<Player> targets = nearby(p, 8);
        for (Player t : targets) {
            List<Block> mine = new ArrayList<>();
            Block c = t.getLocation().getBlock();
            for (int x = -1; x <= 1; x++) for (int y = -1; y <= 2; y++) for (int z = -1; z <= 1; z++) {
                if (x == 0 && z == 0 && (y == 0 || y == 1)) continue;
                Block b = c.getRelative(x, y, z);
                if (b.getType().isAir()) { b.setType(Material.BARRIER, false); mine.add(b); cages.add(b); }
            }
            later(8, () -> mine.forEach(b -> {
                if (b.getType() == Material.BARRIER) b.setType(Material.AIR, false);
                cages.remove(b);
            }));
        }
        return !targets.isEmpty();
    }

    @EventHandler public void onTeleport(PlayerTeleportEvent e) {
        var cause = e.getCause();
        if (cause != PlayerTeleportEvent.TeleportCause.ENDER_PEARL && cause != PlayerTeleportEvent.TeleportCause.CONSUMABLE_EFFECT) return;
        if (cages.contains(e.getFrom().getBlock().getRelative(0, -1, 0))) e.setCancelled(true);
    }

    // Removes everything above bedrock, 8 layers per tick. Chests and other containers are left alone.
    private void emptyChunk(Chunk chunk) {
        World w = chunk.getWorld();
        chunk.addPluginChunkTicket(this);
        new BukkitRunnable() {
            int y = w.getMaxHeight() - 1;
            public void run() {
                for (int n = 0; n < 8 && y >= w.getMinHeight(); n++, y--)
                    for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                        Block b = chunk.getBlock(x, y, z);
                        if (b.getType().isAir() || b.getType() == Material.BEDROCK
                            || b.getType() == Material.END_PORTAL_FRAME || b.getState() instanceof TileState) continue;
                        b.setType(Material.AIR, false);
                    }
                if (y < w.getMinHeight()) { chunk.removePluginChunkTicket(CardsPlugin.this); cancel(); }
            }
        }.runTaskTimer(this, 0, 1);
    }
}
