package me.cards;

import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.command.*;
import org.bukkit.enchantments.Enchantment;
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
        REVIVE("Revive", '\uE003', 60), NETHERITE("Netherite", '\uE004', 90), BARRIER("Barrier", '\uE005', 30), HASTE("Haste", '\uE006', 30), LIGHTNING("Lightning", '\uE007', 45), COLLECTOR("Collector", '\uE008', 30),
        FROST("Frost", '\uE009', 30), INFERNO("Inferno", '\uE00A', 30), ENDER("Ender", '\uE00B', 30), WIND("Wind", '\uE00C', 30), GOLEM("Golem", '\uE00D', 30), VAMPIRE("Vampire", '\uE00E', 30), NINJA("Ninja", '\uE00F', 30), GRAVITY("Gravity", '\uE010', 30), MEDIC("Medic", '\uE011', 30), ARCHER("Archer", '\uE012', 30),
        WARDEN("Warden", '\uE013', 30), AQUA("Aqua", '\uE014', 30), VENOM("Venom", '\uE015', 30), NATURE("Nature", '\uE016', 30), TIME("Time", '\uE017', 30),
        THORN("Thorn", '\uE018', 30), MAGNET("Magnet", '\uE019', 30), COMET("Comet", '\uE01A', 30), ANGEL("Angel", '\uE01B', 30), SHADOW("Shadow", '\uE01C', 30),
        QUAKE("Quake", '\uE01D', 30), TITAN("Titan", '\uE01E', 30), PHOENIX("Phoenix", '\uE01F', 30), KRAKEN("Kraken", '\uE020', 30), SAMURAI("Samurai", '\uE021', 30),
        WOLF("Wolf", '\uE022', 30), BEE("Bee", '\uE023', 30);
        final String title; final char icon; final int cooldown;
        Card(String t, char i, int c) { title = t; icon = i; cooldown = c; }
    }

    private NamespacedKey dualKey, slotKey, fuseKey, benchKey, awakeKey, cardKey, upKey, upgraderKey, helmetKey, minionKey;
    private final Map<String, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Integer> hits = new HashMap<>();
    private final Map<UUID, Integer> zaps = new HashMap<>();
    private final Set<UUID> trapped = new HashSet<>();
    private final Map<UUID, Set<Block>> walls = new HashMap<>();
    private final Set<Entity> minions = new HashSet<>();
    private final Set<Block> cages = new HashSet<>();
    private final Map<UUID, Long> stripped = new HashMap<>();

    @Override public void onEnable() {
        cardKey = new NamespacedKey(this, "card");
        awakeKey = new NamespacedKey(this, "awakened");
        fuseKey = new NamespacedKey(this, "second");
        dualKey = new NamespacedKey(this, "dual");
        slotKey = new NamespacedKey(this, "slot2");
        benchKey = new NamespacedKey(this, "workbench");
        upKey = new NamespacedKey(this, "upgraded");
        upgraderKey = new NamespacedKey(this, "upgrader");
        helmetKey = new NamespacedKey(this, "helmet");
        minionKey = new NamespacedKey(this, "owner");
        getServer().getPluginManager().registerEvents(this, this);

        ItemStack shard = shard(), core = core();
        recipe("card_shard", shard, new String[]{" A ", "APA", " A "},
            Map.of('A', new RecipeChoice.MaterialChoice(Material.AMETHYST_SHARD), 'P', new RecipeChoice.MaterialChoice(Material.PAPER)));
        recipe("card_core", core, new String[]{"GRG", "RDR", "GRG"},
            Map.of('G', new RecipeChoice.MaterialChoice(Material.GOLD_INGOT), 'R', new RecipeChoice.MaterialChoice(Material.REDSTONE_BLOCK),
                   'D', new RecipeChoice.MaterialChoice(Material.DIAMOND_BLOCK)));
        recipe("card_upgrader", upgrader(), new String[]{" S ", "SCS", " S "},
            Map.of('S', new RecipeChoice.ExactChoice(shard), 'C', new RecipeChoice.ExactChoice(core)));
        recipe("awaken_card", awaken(), new String[]{" S ", "CNC", " S "},
            Map.of('S', new RecipeChoice.ExactChoice(shard), 'C', new RecipeChoice.ExactChoice(core),
                   'N', new RecipeChoice.MaterialChoice(Material.NETHER_STAR)));
        recipe("dual_card", dual(), new String[]{"DCD", "S S", "DCD"},
            Map.of('D', new RecipeChoice.MaterialChoice(Material.DIAMOND), 'C', new RecipeChoice.ExactChoice(core),
                   'S', new RecipeChoice.ExactChoice(shard)));
        recipe("soulbinder", soulbinder(), new String[]{"DSD", "NCN", "DSD"},
            Map.of('D', new RecipeChoice.MaterialChoice(Material.DIAMOND_BLOCK), 'N', new RecipeChoice.MaterialChoice(Material.NETHERITE_INGOT),
                   'S', new RecipeChoice.ExactChoice(shard), 'C', new RecipeChoice.ExactChoice(core)));
        CHARMS.forEach((id, c) -> {
            recipe(id, charm(id), new String[]{"A A", " S ", "A A"},
                Map.of('A', new RecipeChoice.MaterialChoice(c.ingredient()), 'S', new RecipeChoice.ExactChoice(shard)));
        });
        recipe("recipe_book", recipeBook(), new String[]{"S", "B"},
            Map.of('S', new RecipeChoice.ExactChoice(shard), 'B', new RecipeChoice.MaterialChoice(Material.BOOK)));
        ItemStack ingot = cardIngot(), hilt = hilt();
        recipe("card_ingot", ingot, new String[]{" S ", "SNS", " S "},
            Map.of('S', new RecipeChoice.ExactChoice(shard), 'N', new RecipeChoice.MaterialChoice(Material.NETHERITE_INGOT)));
        recipe("card_hilt", hilt, new String[]{" B ", "GCG", " B "},
            Map.of('B', new RecipeChoice.MaterialChoice(Material.BLAZE_ROD), 'G', new RecipeChoice.MaterialChoice(Material.GOLD_BLOCK),
                   'C', new RecipeChoice.ExactChoice(core)));
        for (Material piece : ROYAL)
            recipe("royal_" + piece.name().toLowerCase(), royal(piece), new String[]{" S ", "SXS", " S "},
                Map.of('S', new RecipeChoice.ExactChoice(shard), 'X', new RecipeChoice.MaterialChoice(piece)));
        recipe("charm_pouch", pouch(), new String[]{"LLL", "SCS", "LLL"},
            Map.of('L', new RecipeChoice.MaterialChoice(Material.LEATHER), 'S', new RecipeChoice.ExactChoice(shard),
                   'C', new RecipeChoice.ExactChoice(core)));
        legend("mace", new String[]{" C ", "SMS", " C "}, Map.of('C', new RecipeChoice.ExactChoice(core),
            'S', new RecipeChoice.ExactChoice(shard), 'M', new RecipeChoice.MaterialChoice(Material.MACE)));
        legend("blade", new String[]{" I ", "IWI", " H "}, Map.of('I', new RecipeChoice.ExactChoice(ingot),
            'W', new RecipeChoice.MaterialChoice(Material.NETHERITE_SWORD), 'H', new RecipeChoice.ExactChoice(hilt)));
        legend("biomeaxe", new String[]{"IAI", " H "}, Map.of('I', new RecipeChoice.ExactChoice(ingot),
            'A', new RecipeChoice.MaterialChoice(Material.NETHERITE_AXE), 'H', new RecipeChoice.ExactChoice(hilt)));
        legend("scythe", new String[]{"IIR", " H "}, Map.of('I', new RecipeChoice.ExactChoice(ingot),
            'R', new RecipeChoice.MaterialChoice(Material.NETHERITE_HOE), 'H', new RecipeChoice.ExactChoice(hilt)));
        legend("dagger", new String[]{"I", "W", "H"}, Map.of('I', new RecipeChoice.ExactChoice(ingot),
            'W', new RecipeChoice.MaterialChoice(Material.IRON_SWORD), 'H', new RecipeChoice.ExactChoice(hilt)));
        legend("hammer", new String[]{"III", " A ", " H "}, Map.of('I', new RecipeChoice.ExactChoice(ingot),
            'A', new RecipeChoice.MaterialChoice(Material.ANVIL), 'H', new RecipeChoice.ExactChoice(hilt)));
        legend("dragonfall", new String[]{"E", "L"}, Map.of('E', new RecipeChoice.MaterialChoice(Material.DRAGON_EGG),
            'L', new RecipeChoice.MaterialChoice(Material.MACE, Material.NETHERITE_SWORD, Material.NETHERITE_AXE,
                Material.NETHERITE_HOE, Material.NETHERITE_PICKAXE)));
        loadAdvancements();
        getServer().getScheduler().runTaskTimer(this, () -> getServer().getWorlds().forEach(w -> w.getEntitiesByClass(WitherSkeleton.class).stream()
            .filter(x -> x.getScoreboardTags().contains("void_dealer") && !rigs.containsKey(x.getUniqueId())).forEach(this::attach)), 60, 40);
        getServer().getScheduler().runTaskTimer(this, this::endTick, 40, 20);
        if (getConfig().contains("ritual.weapon")) runRitual();
        getServer().getScheduler().runTaskTimer(this, () -> getServer().getOnlinePlayers().forEach(this::checkAdvancements), 40, 40);

        // HUD above the XP bar
        getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player p : getServer().getOnlinePlayers()) {
                charmTick(p);
                weaponTick(p);
                refreshMaterials(p);
                royalTick(p);
                Card c = equipped(p);
                if (c == null) continue;
                if (awakened(p)) p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 4, 0.4, 0.6, 0.4, 0.01);
                if (has(p, Card.HASTE)) p.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 40, 1));
                long left = left(p, c.name());
                long ult = left(p, c.name() + "_UP");
                p.sendActionBar(Component.text(String.valueOf(c.icon), NamedTextColor.WHITE)
                    .append(Component.text(" " + c.title + (other(p) != null ? " [" + cardOf(other(p)).title + "]" : "") + (upgraded(p) ? " ★" : "") + (left > 0 ? "  " + left + "s" : "  READY")
                        + (upgraded(p) ? "  |  ★ " + (ult > 0 ? ult + "s" : "READY") : "")
                        + (awakened(p) ? "  |  ✦ " + (left(p, c.name() + "_3") > 0 ? left(p, c.name() + "_3") + "s" : "READY") : ""),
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
        new ArrayList<>(loot.keySet()).forEach(i -> new ArrayList<>(i.getViewers()).forEach(HumanEntity::closeInventory));
        new ArrayList<>(menus).forEach(i -> new ArrayList<>(i.getViewers()).forEach(HumanEntity::closeInventory));
        new ArrayList<>(charmMenus).forEach(i -> new ArrayList<>(i.getViewers()).forEach(HumanEntity::closeInventory));
        new ArrayList<>(books).forEach(i -> new ArrayList<>(i.getViewers()).forEach(HumanEntity::closeInventory));
        if (ritualBar != null) { saveConfig(); ritualBar.removeAll(); }
        new ArrayList<>(rigs.keySet()).forEach(this::detach);
        minions.forEach(Entity::remove);
        pits.forEach(l -> l.forEach(st -> st.update(true, false)));
        cages.forEach(b -> { if (b.getType() == Material.BARRIER) b.setType(Material.AIR); });
        getServer().getOnlinePlayers().forEach(this::giveHelmetBack);
    }

    /* ---------- items ---------- */
    private ItemStack item(String name, String model, NamespacedKey key, String value, String... lore) {
        ItemStack it = new ItemStack(Material.PAPER);
        ItemMeta m = it.getItemMeta();
        m.displayName(title(name, NamedTextColor.GOLD));
        m.lore(Arrays.stream(lore).map(line -> line(line, line.startsWith("▸") ? NamedTextColor.AQUA : NamedTextColor.GRAY)).toList());
        m.setItemModel(new NamespacedKey("cards", model));
        m.getPersistentDataContainer().set(key, PersistentDataType.STRING, value);
        m.setMaxStackSize(1);
        it.setItemMeta(m);
        return it;
    }

    private ItemStack card(Card c, boolean up) {
        String id = c.name().toLowerCase();
        ItemStack it = item(c.title + " Card" + (up ? " ★" : ""), id + (up ? "_up" : ""), cardKey, id,
            abilities(c));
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

    private long left(Player p, String key) {
        return Math.max(0, (cooldowns.getOrDefault(p.getUniqueId() + key, 0L) - System.currentTimeMillis() + 999) / 1000);
    }

    private void cool(Player p, String key, int seconds) {
        cooldowns.put(p.getUniqueId() + key, System.currentTimeMillis() + seconds * (royalSet(p) ? 750L : 1000L));
        if (equipped(p) != null) progress(p, equipped(p), Kind.USE);
    }

    private void later(int seconds, Runnable r) {
        getServer().getScheduler().runTaskLater(this, r, seconds * 20L);
    }

    private List<LivingEntity> nearby(Player p, double range) {
        return p.getNearbyEntities(range, range, range).stream()
            .filter(x -> x instanceof Mob || (x instanceof Player o && o.getGameMode() != GameMode.SPECTATOR))
            .filter(x -> !p.getUniqueId().toString().equals(x.getPersistentDataContainer().get(minionKey, PersistentDataType.STRING)))
            .map(x -> (LivingEntity) x)
            .sorted(Comparator.comparingDouble((LivingEntity x) -> x.getLocation().distanceSquared(p.getLocation())))
            .toList();
    }

    /* ---------- command ---------- */
    @Override public boolean onCommand(CommandSender s, Command cmd, String label, String[] raw) {
        String[] args = raw;
        if (!cmd.getName().equals("card")) {
            args = new String[raw.length + 1];
            args[0] = cmd.getName().substring(4);
            System.arraycopy(raw, 0, args, 1, raw.length);
        }
        final String[] a = args;
        if (a.length == 1 && a[0].equalsIgnoreCase("unequip") && s instanceof Player p) {
            Card c = equipped(p);
            if (c != null) {
                give(p, equippedItem(p));
                if (other(p) != null) { give(p, other(p)); p.getPersistentDataContainer().remove(slotKey); }
                p.getPersistentDataContainer().remove(cardKey);
                p.getPersistentDataContainer().remove(upKey);
                p.getPersistentDataContainer().remove(awakeKey);
            }
            return true;
        }
        if (a.length == 1 && a[0].equalsIgnoreCase("use") && s instanceof Player p) { use(p, false); return true; }
        if (a.length == 1 && a[0].equalsIgnoreCase("ult") && s instanceof Player p) { use(p, true); return true; }
        if (a.length == 1 && a[0].equalsIgnoreCase("list")) {
            say(s, "Cards: " + String.join(", ", Arrays.stream(Card.values()).map(c -> c.title).toList()));
            return true;
        }
        if (a.length == 2 && a[0].equalsIgnoreCase("build") && s instanceof Player p && p.isOp()) {
            if (a[1].equalsIgnoreCase("shrine")) shrine(p);
            else if (a[1].equalsIgnoreCase("undo")) undoBuild(p);
            else return false;
            return true;
        }
        if (a.length == 1 && a[0].equalsIgnoreCase("charm") && s instanceof Player p) { openCharmSlot(p); return true; }
        if (a.length >= 1 && a[0].equalsIgnoreCase("abilities")) {
            for (Card c : Card.values()) {
                if (a.length > 1 && !c.name().equalsIgnoreCase(a[1])) continue;
                s.sendMessage(title("✦ " + c.title, NamedTextColor.GOLD));
                for (String text : abilities(c)) s.sendMessage(line("  " + text, NamedTextColor.AQUA));
            }
            return true;
        }
        if (a.length == 1 && a[0].equalsIgnoreCase("recipes") && s instanceof Player p) { openBook(p); return true; }
        if (a.length >= 1 && a[0].equalsIgnoreCase("void") && s instanceof Player p) {
            if (!p.isOp()) { say(p, "Only operators can summon him."); return true; }
            if (a.length > 1 && a[1].equalsIgnoreCase("remove")) {
                p.getWorld().getEntitiesByClass(WitherSkeleton.class).stream().filter(x -> x.getScoreboardTags().contains("void_summoned"))
                    .forEach(x -> { detach(x.getUniqueId()); x.remove(); });
            } else {
                WitherSkeleton made = spawnVoidBoss(p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(8)));
                made.addScoreboardTag("void_summoned");
            }
            return true;
        }
        if (a.length == 1 && a[0].equalsIgnoreCase("legends")) { legends(s); return true; }
        if (a.length == 1 && a[0].equalsIgnoreCase("owners")) {
            for (Card c : Card.values()) say(s, c.title + ": " + getConfig().getString("claimed." + c.name(), "unclaimed"));
            return true;
        }
        if (a.length == 2 && a[0].equalsIgnoreCase("reset") && s.isOp()) {
            for (Card c : Card.values()) if (a[1].equalsIgnoreCase("all") || a[1].equalsIgnoreCase(c.name())) getConfig().set("claimed." + c.name(), null);
            for (String w : WEAPONS) if (a[1].equalsIgnoreCase("all") || a[1].equalsIgnoreCase(w)) {
                getConfig().set("forged." + w, null);
                getConfig().set("holder." + w, null);
            }
            saveConfig();
            say(s, "Claim reset.");
            return true;
        }
        if (a.length == 1 && a[0].equalsIgnoreCase("menu") && s instanceof Player p) { openMenu(p); return true; }
        if (a.length == 1 && a[0].equalsIgnoreCase("tasks") && s instanceof Player p) {
            Card c = equipped(p);
            if (c == null) say(p, "Equip a card first.");
            else say(p, TASKS.get(c).text() + ": " + p.getPersistentDataContainer().getOrDefault(taskKey(c), PersistentDataType.INTEGER, 0) + "/" + TASKS.get(c).goal());
            return true;
        }
        if (a.length == 1 && a[0].equalsIgnoreCase("swap") && s instanceof Player p) { swapSlots(p); return true; }
        if (a.length >= 1 && a[0].equalsIgnoreCase("awaken") && s.isOp()) {
            Player t = a.length > 1 ? getServer().getPlayer(a[1]) : (s instanceof Player p ? p : null);
            if (t == null) return false;
            for (Card c : Card.values()) if (claim(c, t)) give(t, awakenedItem(c));
            give(t, dual());
            return true;
        }
        if (a.length >= 1 && a[0].equalsIgnoreCase("giveall") && s.isOp()) {
            Player t = a.length > 1 ? getServer().getPlayer(a[1]) : (s instanceof Player p ? p : null);
            if (t == null) return false;
            for (Card c : Card.values()) if (claim(c, t)) give(t, card(c, false));
            give(t, upgrader());
            give(t, awaken());
            give(t, dual());
            return true;
        }
        if (a.length == 1 && a[0].equalsIgnoreCase("third") && s instanceof Player p) { third(p); return true; }
        if (a.length >= 1 && a[0].equalsIgnoreCase("dummy") && s instanceof Player p) {
            if (!p.isOp()) { say(p, "Only operators can spawn dummies."); return true; }
            if (a.length > 1 && a[1].equalsIgnoreCase("remove")) {
                p.getNearbyEntities(20, 20, 20).stream().filter(x -> x.getScoreboardTags().contains("card_dummy")).forEach(Entity::remove);
            } else dummy(p);
            return true;
        }
        if (a.length < 2 || !a[0].equalsIgnoreCase("give") || !s.isOp()) return false;
        Player t = a.length > 2 ? getServer().getPlayer(a[2]) : (s instanceof Player p ? p : null);
        if (t == null) return false;
        if (a[1].equalsIgnoreCase("upgrader")) { give(t, upgrader()); return true; }
        if (a[1].equalsIgnoreCase("soulbinder")) { give(t, soulbinder()); return true; }
        if (a[1].equalsIgnoreCase("book")) { give(t, recipeBook()); return true; }
        if (weaponFor(a[1].toLowerCase()) != null) {
            String id = a[1].toLowerCase();
            if (getConfig().contains("forged." + id) || id.equals(getConfig().getString("ritual.weapon"))) say(s, "That weapon already exists. There is only one.");
            else { getConfig().set("forged." + id, t.getName()); saveConfig(); give(t, weaponFor(id)); }
            return true;
        }
        if (a[1].equalsIgnoreCase("royal")) { for (Material m : ROYAL) give(t, royal(m)); return true; }
        if (a[1].equalsIgnoreCase("cardingot")) { give(t, cardIngot()); return true; }
        if (a[1].equalsIgnoreCase("hilt")) { give(t, hilt()); return true; }
        if (a[1].equalsIgnoreCase("pouch")) { give(t, pouch()); return true; }
        if (CHARMS.containsKey(a[1].toLowerCase())) { give(t, charm(a[1].toLowerCase())); return true; }
        if (a[1].equalsIgnoreCase("dual")) { give(t, dual()); return true; }
        if (a[1].equalsIgnoreCase("awaken")) { give(t, awaken()); return true; }
        if (a[1].equalsIgnoreCase("shard")) { give(t, shard()); return true; }
        if (a[1].equalsIgnoreCase("core")) { give(t, core()); return true; }
        try {
            Card c = Card.valueOf(a[1].toUpperCase());
            if (claim(c, t)) give(t, card(c, false));
            else say(s, c.title + " already belongs to " + getConfig().getString("claimed." + c.name()) + ".");
        }
        catch (IllegalArgumentException e) { return false; }
        return true;
    }

    /* ---------- awakening and third abilities ---------- */
    private ItemStack awaken() {
        return item("Awaken Card", "awaken", new NamespacedKey(this, "part"), "awaken", "Right-click to awaken your upgraded card");
    }

    private boolean awakened(Player p) {
        return p.getPersistentDataContainer().has(awakeKey, PersistentDataType.BYTE);
    }

    private ItemStack equippedItem(Player p) {
        ItemStack it = card(equipped(p), upgraded(p));
        if (awakened(p)) {
            ItemMeta m = it.getItemMeta();
            m.getPersistentDataContainer().set(awakeKey, PersistentDataType.BYTE, (byte) 1);
            m.displayName(title(equipped(p).title + " Card ★✦", NamedTextColor.LIGHT_PURPLE));
            it.setItemMeta(m);
        }
        return it;
    }

    private void buff(Player p, int seconds, int level, PotionEffectType... types) {
        for (PotionEffectType t : types) p.addPotionEffect(new PotionEffect(t, seconds * 20, level - 1));
    }

    private void repeat(Player p, int times, long ticks, Runnable r) {
        new BukkitRunnable() {
            int n = 0;
            public void run() {
                if (++n > times || !p.isOnline() || p.isDead()) { cancel(); return; }
                r.run();
            }
        }.runTaskTimer(this, 0, ticks);
    }

    private void third(Player p) {
        Card c = equipped(p);
        if (c == null || !awakened(p)) { say(p, "Awaken your card first."); return; }
        String key = c.name() + "_3";
        if (left(p, key) > 0) { say(p, "Ready in " + left(p, key) + "s."); return; }
        cool(p, key, 120);
        p.playSound(p, Sound.BLOCK_BEACON_ACTIVATE, 1, 1);
        switch (c) {
            case ALCHEMIST -> buff(p, 10, 2, PotionEffectType.STRENGTH, PotionEffectType.SPEED, PotionEffectType.REGENERATION);
            case VINDICATOR -> {
                for (int i = 0; i < 3; i++) {
                    Vindicator v = minion(p, Vindicator.class, p.getLocation().add(i - 1, 0, 1));
                    repeat(p, 10, 20, () -> nearby(p, 16).stream().findFirst().ifPresent(v::setTarget));
                    later(10, () -> { v.remove(); minions.remove(v); });
                }
            }
            case REVIVE -> { buff(p, 6, 5, PotionEffectType.RESISTANCE); buff(p, 8, 3, PotionEffectType.REGENERATION); }
            case NETHERITE -> buff(p, 8, 1, PotionEffectType.STRENGTH, PotionEffectType.RESISTANCE, PotionEffectType.FIRE_RESISTANCE);
            case BARRIER -> repeat(p, 32, 5, () -> {
                for (LivingEntity t : nearby(p, 5)) {
                    Vector away = t.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0);
                    if (away.lengthSquared() > 0.01) t.setVelocity(away.normalize().multiply(0.8).setY(0.3));
                }
            });
            case HASTE -> { buff(p, 10, 4, PotionEffectType.HASTE); buff(p, 10, 3, PotionEffectType.SPEED); }
            case LIGHTNING -> repeat(p, 4, 40, () -> nearby(p, 10).forEach(t -> {
                t.getWorld().strikeLightningEffect(t.getLocation());
                t.damage(4);
            }));
            default -> extra(p, c, 3);
            case COLLECTOR -> repeat(p, 32, 5, () -> {
                for (Entity x : p.getNearbyEntities(15, 15, 15))
                    if (x instanceof Item || x instanceof ExperienceOrb) x.teleport(p.getLocation());
            });
        }
    }

    /* ---------- ten more cards ---------- */
    private static final Map<Card, String> EXTRA = Map.of(
        Card.FROST, "Kill 10 strays", Card.INFERNO, "Kill 15 blazes", Card.ENDER, "Kill 30 endermen",
        Card.WIND, "Kill 5 breezes", Card.GOLEM, "Place 10 iron blocks", Card.VAMPIRE, "Kill 50 zombies",
        Card.NINJA, "Sneak 1000 blocks", Card.GRAVITY, "Kill 5 shulkers", Card.MEDIC, "Eat 3 golden apples",
        Card.ARCHER, "Shoot a bow 100 times");

    private boolean earned(Player p, Card c) {
        return switch (c) {
            case FROST -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.STRAY) >= 10;
            case INFERNO -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.BLAZE) >= 15;
            case ENDER -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.ENDERMAN) >= 30;
            case WIND -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.BREEZE) >= 5;
            case GOLEM -> p.getStatistic(Statistic.USE_ITEM, Material.IRON_BLOCK) >= 10;
            case VAMPIRE -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.ZOMBIE) >= 50;
            case NINJA -> p.getStatistic(Statistic.CROUCH_ONE_CM) >= 100000;
            case GRAVITY -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.SHULKER) >= 5;
            case MEDIC -> p.getStatistic(Statistic.USE_ITEM, Material.GOLDEN_APPLE) >= 3;
            case ARCHER -> p.getStatistic(Statistic.USE_ITEM, Material.BOW) >= 100;
            default -> fifthSet(p, c);
        };
    }

    private boolean hasFirst(Card c) {
        return c != null && c != Card.ALCHEMIST && c != Card.REVIVE && c != Card.HASTE && c != Card.LIGHTNING;
    }

    private void heal(Player p, double amount) {
        p.setHealth(Math.min(p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue(), p.getHealth() + amount));
    }

    private boolean each(List<LivingEntity> targets, java.util.function.Consumer<LivingEntity> action) {
        targets.forEach(action);
        return !targets.isEmpty();
    }

    private void effect(LivingEntity t, PotionEffectType type, int seconds, int level) {
        t.addPotionEffect(new PotionEffect(type, seconds * 20, level - 1));
    }

    private void arrow(Player p, Vector velocity) {
        Arrow a = p.launchProjectile(Arrow.class, velocity);
        a.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
    }

    private void volley(Player p, int count, double spread) {
        Vector look = p.getLocation().getDirection();
        Random r = new Random();
        for (int i = 0; i < count; i++)
            arrow(p, look.clone().add(new Vector(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).multiply(spread)).normalize().multiply(2.5));
    }

    // tier: 1 = right-click, 2 = upgraded (F), 3 = awakened (sneak + F)
    private boolean extra(Player p, Card c, int tier) {
        Vector look = p.getLocation().getDirection();
        LivingEntity aim = p.getTargetEntity(12) instanceof LivingEntity l ? l : null;
        switch (c) {
            case FROST -> {
                if (tier == 1) { if (aim == null) return false; effect(aim, PotionEffectType.SLOWNESS, 7, 4); aim.setFreezeTicks(240); aim.damage(5, p); }
                else if (tier == 2) return each(nearby(p, 8), t -> { effect(t, PotionEffectType.SLOWNESS, 8, 3); t.setFreezeTicks(240); t.damage(4, p); });
                else repeat(p, 8, 20, () -> each(nearby(p, 10), t -> { effect(t, PotionEffectType.SLOWNESS, 2, 6); t.setFreezeTicks(200); t.damage(2); }));
            }
            case INFERNO -> {
                if (tier == 1) { if (aim == null) return false; aim.setFireTicks(160); aim.damage(5, p); }
                else if (tier == 2) return each(nearby(p, 8), t -> { t.setFireTicks(160); t.damage(5, p); });
                else { effect(p, PotionEffectType.FIRE_RESISTANCE, 10, 1); repeat(p, 10, 20, () -> each(nearby(p, 7), t -> { t.setFireTicks(60); t.damage(2); })); }
            }
            case ENDER -> {
                if (tier < 3) {
                    Block b = p.getTargetBlockExact(tier == 1 ? 16 : 40);
                    if (b == null) return false;
                    Location to = b.getLocation().add(0.5, 1, 0.5);
                    to.setDirection(look);
                    p.teleport(to);
                    if (tier == 2) effect(p, PotionEffectType.RESISTANCE, 6, 2);
                } else return each(nearby(p, 10), t -> {
                    Location to = t.getLocation().add(0, 8, 0);
                    if (to.getBlock().isPassable() && to.clone().add(0, 1, 0).getBlock().isPassable()) t.teleport(to);
                });
            }
            case WIND -> {
                if (tier == 1) p.setVelocity(look.clone().multiply(1.6).setY(0.4));
                else if (tier == 2) return each(nearby(p, 7), t -> t.setVelocity(new Vector(0, 1.2, 0)));
                else { effect(p, PotionEffectType.SPEED, 10, 3); effect(p, PotionEffectType.JUMP_BOOST, 10, 3); effect(p, PotionEffectType.SLOW_FALLING, 12, 1); }
            }
            case GOLEM -> {
                if (tier == 1) { effect(p, PotionEffectType.RESISTANCE, 10, 2); effect(p, PotionEffectType.ABSORPTION, 15, 2); }
                else {
                    for (int i = 0; i < (tier == 2 ? 1 : 3); i++) {
                        IronGolem g = minion(p, IronGolem.class, p.getLocation().add(i, 0, 1));
                        repeat(p, 12, 20, () -> { if (g.isValid()) nearby(p, 16).stream().findFirst().ifPresent(g::setTarget); });
                        later(12, () -> { g.remove(); minions.remove(g); });
                    }
                }
            }
            case VAMPIRE -> {
                if (tier == 1) { if (aim == null) return false; aim.damage(5, p); heal(p, 5); }
                else if (tier == 2) return each(nearby(p, 7), t -> { t.damage(5, p); heal(p, 3); });
                else repeat(p, 8, 20, () -> each(nearby(p, 8), t -> { t.damage(2); heal(p, 1); }));
            }
            case NINJA -> {
                if (tier == 1) { effect(p, PotionEffectType.INVISIBILITY, 10, 1); effect(p, PotionEffectType.SPEED, 10, 2); }
                else if (tier == 2) {
                    if (aim == null) return false;
                    Location behind = aim.getLocation().subtract(aim.getLocation().getDirection().setY(0).normalize());
                    if (behind.getBlock().isPassable()) p.teleport(behind);
                    aim.damage(8, p);
                } else { effect(p, PotionEffectType.INVISIBILITY, 12, 1); effect(p, PotionEffectType.SPEED, 12, 3); effect(p, PotionEffectType.STRENGTH, 12, 2); }
            }
            case GRAVITY -> {
                if (tier == 1) { if (aim == null) return false; effect(aim, PotionEffectType.LEVITATION, 6, 3); aim.damage(4, p); }
                else if (tier == 2) return each(nearby(p, 10), t -> effect(t, PotionEffectType.LEVITATION, 6, 3));
                else repeat(p, 32, 5, () -> each(nearby(p, 12), t ->
                    t.setVelocity(p.getLocation().add(look.clone().multiply(4)).toVector().subtract(t.getLocation().toVector()).multiply(0.15))));
            }
            case MEDIC -> {
                if (tier == 1) effect(p, PotionEffectType.REGENERATION, 8, 2);
                else if (tier == 2) { heal(p, 20); effect(p, PotionEffectType.ABSORPTION, 20, 3); }
                else repeat(p, 10, 20, () -> {
                    heal(p, 2);
                    for (Entity x : p.getNearbyEntities(8, 8, 8)) if (x instanceof Player o) effect(o, PotionEffectType.REGENERATION, 3, 3);
                });
            }
            case ARCHER -> {
                if (tier == 1) volley(p, 6, 0.05);
                else if (tier == 2) volley(p, 15, 0.12);
                else repeat(p, 16, 10, () -> volley(p, 4, 0.08));
            }
            default -> { return more(p, c, tier, aim); }
        }
        return true;
    }

    /* ---------- five more cards ---------- */
    private static final Map<Card, String> MORE = Map.of(
        Card.WARDEN, "Defeat a Warden", Card.AQUA, "Kill 20 drowned", Card.VENOM, "Kill 15 cave spiders",
        Card.NATURE, "Breed 25 animals", Card.TIME, "Play for 10 hours");

    private boolean fifthSet(Player p, Card c) {
        return switch (c) {
            case WARDEN -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.WARDEN) >= 1;
            case AQUA -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.DROWNED) >= 20;
            case VENOM -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.CAVE_SPIDER) >= 15;
            case NATURE -> p.getStatistic(Statistic.ANIMALS_BRED) >= 25;
            case TIME -> p.getStatistic(Statistic.PLAY_ONE_MINUTE) >= 720000; // counted in ticks
            default -> sixthSet(p, c);
        };
    }

    private boolean more(Player p, Card c, int tier, LivingEntity aim) {
        switch (c) {
            case WARDEN -> {
                if (tier == 1) {
                    if (aim == null) return false;
                    p.getWorld().playSound(p.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 1, 1);
                    aim.damage(10, p);
                } else if (tier == 2) return each(nearby(p, 10), t -> effect(t, PotionEffectType.DARKNESS, 8, 1));
                else repeat(p, 4, 40, () -> {
                    p.getWorld().playSound(p.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 1, 1);
                    each(nearby(p, 9), t -> t.damage(6, p));
                });
            }
            case AQUA -> {
                if (tier == 1) return each(nearby(p, 7), t -> { t.damage(5, p); t.setVelocity(t.getLocation().toVector()
                        .subtract(p.getLocation().toVector()).setY(0).add(new Vector(0.001, 0, 0)).normalize().multiply(1.6).setY(0.5)); });
                else if (tier == 2) { effect(p, PotionEffectType.WATER_BREATHING, 30, 1); effect(p, PotionEffectType.DOLPHINS_GRACE, 30, 2); effect(p, PotionEffectType.CONDUIT_POWER, 30, 1); }
                else repeat(p, 8, 20, () -> each(nearby(p, 9), t -> { effect(t, PotionEffectType.SLOWNESS, 2, 3); t.damage(2); }));
            }
            case VENOM -> {
                if (tier == 1) { if (aim == null) return false; effect(aim, PotionEffectType.POISON, 8, 2); }
                else if (tier == 2) return each(nearby(p, 8), t -> effect(t, PotionEffectType.POISON, 10, 2));
                else repeat(p, 10, 20, () -> each(nearby(p, 8), t -> effect(t, PotionEffectType.WITHER, 3, 2)));
            }
            case NATURE -> {
                if (tier == 1) {
                    Block mid = p.getLocation().getBlock();
                    for (int x = -5; x <= 5; x++) for (int y = -1; y <= 1; y++) for (int z = -5; z <= 5; z++) {
                        Block b = mid.getRelative(x, y, z);
                        if (b.getBlockData() instanceof org.bukkit.block.data.Ageable) b.applyBoneMeal(org.bukkit.block.BlockFace.UP);
                    }
                } else if (tier == 2) { heal(p, 12); effect(p, PotionEffectType.SATURATION, 6, 1); }
                else repeat(p, 8, 20, () -> each(nearby(p, 9), t -> effect(t, PotionEffectType.SLOWNESS, 2, 7)));
            }
            case TIME -> {
                if (tier == 1) { effect(p, PotionEffectType.SPEED, 8, 3); effect(p, PotionEffectType.HASTE, 8, 2); }
                else if (tier == 2) return each(nearby(p, 10), t -> { effect(t, PotionEffectType.SLOWNESS, 8, 3); effect(t, PotionEffectType.MINING_FATIGUE, 8, 2); });
                else repeat(p, 120, 1, () -> each(nearby(p, 10), t -> t.setVelocity(new Vector(0, 0, 0))));
            }
            default -> { return last(p, c, tier, aim); }
        }
        return true;
    }

    /* ---------- card menu ---------- */
    private final Set<Inventory> menus = new HashSet<>();

    private void openMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("Card Collection"));
        for (Card c : Card.values()) {
            var a = Bukkit.getAdvancement(new NamespacedKey(this, c.name().toLowerCase()));
            boolean done = a != null && p.getAdvancementProgress(a).isDone();
            ItemStack it = card(c, false);
            ItemMeta m = it.getItemMeta();
            String goal = Bukkit.getAdvancement(new NamespacedKey(this, "task_" + c.name().toLowerCase())) == null ? "" : TASKS.get(c).text();
            List<Component> lines = new ArrayList<>();
            lines.add(line(done ? "✔ UNLOCKED" : "✖ LOCKED", done ? NamedTextColor.GREEN : NamedTextColor.RED));
            for (String text : abilities(c)) lines.add(line(text, NamedTextColor.AQUA));
            lines.add(line("Mastery: " + goal, NamedTextColor.GOLD));
            m.lore(lines);
            it.setItemMeta(m);
            inv.addItem(it);
        }
        menus.add(inv);
        p.openInventory(inv);
    }

    @EventHandler public void onMenuClick(org.bukkit.event.inventory.InventoryClickEvent e) {
        if (menus.contains(e.getView().getTopInventory())) e.setCancelled(true);
    }
    @EventHandler public void onMenuDrag(org.bukkit.event.inventory.InventoryDragEvent e) {
        if (menus.contains(e.getView().getTopInventory())) e.setCancelled(true);
    }
    @EventHandler public void onMenuClose(org.bukkit.event.inventory.InventoryCloseEvent e) { menus.remove(e.getInventory()); }

    /* ---------- one of each card ---------- */
    private boolean claim(Card c, Player p) {
        String path = "claimed." + c.name();
        if (getConfig().contains(path)) return false;
        getConfig().set(path, p.getName());
        saveConfig();
        Bukkit.broadcast(Component.text(p.getName() + " has claimed the only " + c.title + " Card!", NamedTextColor.GOLD));
        return true;
    }

    // Dropped cards never despawn or burn, since they can't be replaced
    @EventHandler public void onCardDrop(ItemSpawnEvent e) {
        ItemStack it = e.getEntity().getItemStack();
        if (it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().has(cardKey, PersistentDataType.STRING)) {
            e.getEntity().setUnlimitedLifetime(true);
            e.getEntity().setInvulnerable(true);
        }
    }
    private ItemStack soulbinder() { return part("Soulbinder", "soulbinder", "Keeps your equipped cards for your next 2 deaths"); }

    /* ---------- Card Blade ---------- */
    private ItemStack gear(Material type, String name, String id, String lore) {
        ItemStack it = new ItemStack(type);
        ItemMeta m = it.getItemMeta();
        m.displayName(title(name, NamedTextColor.LIGHT_PURPLE));
        m.lore(List.of(line(lore, NamedTextColor.GRAY)));
        m.getPersistentDataContainer().set(new NamespacedKey(this, "gear"), PersistentDataType.STRING, id);
        if (Arrays.asList(WEAPONS).contains(id)) m.setUnbreakable(true);
        it.setItemMeta(m);
        return it;
    }

    private boolean isGear(ItemStack it, String id) {
        return it != null && it.hasItemMeta()
            && id.equals(it.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(this, "gear"), PersistentDataType.STRING));
    }

    /* ---------- text ---------- */
    private Component line(String text, NamedTextColor color) {
        return Component.text(text, color).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false);
    }

    private Component title(String text, NamedTextColor color) {
        return line(text, color).decoration(net.kyori.adventure.text.format.TextDecoration.BOLD, true);
    }

    private void say(CommandSender to, String text) {
        to.sendMessage(title("✦ Cards ", NamedTextColor.LIGHT_PURPLE)
            .append(Component.text("» " + text, NamedTextColor.WHITE).decoration(net.kyori.adventure.text.format.TextDecoration.BOLD, false)));
    }

    private static final Map<Card, String[]> ABILITIES = new EnumMap<>(Card.class);
    static {
        ABILITIES.put(Card.ALCHEMIST, new String[]{"Passive: effect every 5 hits", "Passive: effects become level II", "Strength, Speed, Regen II"});
        ABILITIES.put(Card.VINDICATOR, new String[]{"2 vexes", "Rideable ravager", "3 vindicators"});
        ABILITIES.put(Card.REVIVE, new String[]{"Passive: saves you from death", "Removes helmets and damages", "Near immunity and regen"});
        ABILITIES.put(Card.NETHERITE, new String[]{"Strip one target", "Strip up to 3 nearby", "Strength, resistance, fireproof"});
        ABILITIES.put(Card.BARRIER, new String[]{"Seal your chunk", "Temporary 7x7 pit", "Push enemies away"});
        ABILITIES.put(Card.HASTE, new String[]{"Passive: Haste II", "3x3 drill", "Haste IV and Speed III"});
        ABILITIES.put(Card.LIGHTNING, new String[]{"Passive: strike every 3 hits", "Big bolt breaks stone and wood", "Repeated strikes nearby"});
        ABILITIES.put(Card.COLLECTOR, new String[]{"Take a held item", "Open an inventory", "Pull items and XP"});
        ABILITIES.put(Card.FROST, new String[]{"Freeze and hurt one", "Freeze and hurt nearby", "Blizzard"});
        ABILITIES.put(Card.INFERNO, new String[]{"Ignite one", "Fire burst", "Fire aura"});
        ABILITIES.put(Card.ENDER, new String[]{"Short teleport", "Long teleport", "Fling enemies upward"});
        ABILITIES.put(Card.WIND, new String[]{"Dash", "Launch enemies", "Speed, jump, slow fall"});
        ABILITIES.put(Card.GOLEM, new String[]{"Resistance and absorption", "Summon an iron golem", "Summon 3 iron golems"});
        ABILITIES.put(Card.VAMPIRE, new String[]{"Drain one", "Drain nearby", "Blood aura"});
        ABILITIES.put(Card.NINJA, new String[]{"Invisibility and speed", "Backstab", "Shadow mode"});
        ABILITIES.put(Card.GRAVITY, new String[]{"Levitate one", "Levitate nearby", "Pull enemies in front of you"});
        ABILITIES.put(Card.MEDIC, new String[]{"Regeneration", "Full heal", "Healing aura"});
        ABILITIES.put(Card.ARCHER, new String[]{"6 arrows", "15 arrows", "Arrow storm"});
        ABILITIES.put(Card.WARDEN, new String[]{"Sonic blast", "Darkness", "Sonic shockwaves"});
        ABILITIES.put(Card.AQUA, new String[]{"Push wave", "Water powers", "Tidal aura"});
        ABILITIES.put(Card.VENOM, new String[]{"Poison one", "Poison nearby", "Wither cloud"});
        ABILITIES.put(Card.NATURE, new String[]{"Grow crops", "Heal and feed", "Root enemies"});
        ABILITIES.put(Card.TIME, new String[]{"Speed and haste", "Slow enemies", "Freeze enemies in place"});
        ABILITIES.put(Card.THORN, new String[]{"Stab one", "Stab nearby", "Thorn field"});
        ABILITIES.put(Card.MAGNET, new String[]{"Pull one", "Pull all", "Magnetic field"});
        ABILITIES.put(Card.COMET, new String[]{"Small fireball", "Exploding fireball", "Fire rain"});
        ABILITIES.put(Card.ANGEL, new String[]{"Leap", "Heal", "Ascend"});
        ABILITIES.put(Card.SHADOW, new String[]{"Blind, slow and hurt one", "Blind and weaken nearby", "Darkness aura"});
        ABILITIES.put(Card.QUAKE, new String[]{"Toss enemies", "Quake strike", "Long earthquake"});
        ABILITIES.put(Card.TITAN, new String[]{"Strength and resistance", "Stronger boost", "Titan form with extra hearts"});
        ABILITIES.put(Card.PHOENIX, new String[]{"Fire leap", "Heal and burn", "Full rebirth"});
        ABILITIES.put(Card.KRAKEN, new String[]{"Grab one", "Ink cloud", "Whirlpool"});
        ABILITIES.put(Card.SAMURAI, new String[]{"Dash", "Heavy slash", "Blade storm"});
        ABILITIES.put(Card.WOLF, new String[]{"2 wolves", "4 wolves", "7 wolves"});
        ABILITIES.put(Card.BEE, new String[]{"2 angry bees", "4 angry bees", "7 angry bees"});
    }

    private String[] abilities(Card c) {
        String[] a = ABILITIES.get(c);
        return new String[]{"▸ Right-click: " + a[0], "▸ F (upgraded): " + a[1], "▸ Sneak+F (awakened): " + a[2]};
    }

    /* ---------- Card Mace: sneak + right-click to leap, smash to send a shockwave ---------- */
    private final Set<UUID> leaping = new HashSet<>();
    private boolean smashing;

    private ItemStack mace() {
        ItemStack it = gear(Material.MACE, "Card Mace", "mace", "Sneak + right-click to leap. Smash from a leap to send a shockwave");
        ItemMeta m = it.getItemMeta();
        m.setItemModel(new NamespacedKey("cards", "mace"));
        List<Component> lore = new ArrayList<>(m.lore());
        lore.addAll(altLore("mace"));
        m.lore(lore);
        it.setItemMeta(m);
        return it;
    }

    @EventHandler public void onMaceLeap(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (e.getHand() != EquipmentSlot.HAND || (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK)
                || !p.isSneaking() || !isGear(e.getItem(), "mace")) return;
        if (altPower(p, "mace")) return;
        String key = p.getUniqueId() + "mace";
        if (cooldowns.getOrDefault(key, 0L) > System.currentTimeMillis()) return;
        cooldowns.put(key, System.currentTimeMillis() + 10_000);
        p.setVelocity(p.getLocation().getDirection().setY(0).multiply(0.8).setY(1.4));
        leaping.add(p.getUniqueId());
    }

    @EventHandler(ignoreCancelled = true) public void onSmash(EntityDamageByEntityEvent e) {
        if (smashing || !(e.getDamager() instanceof Player p) || e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK
                || !isGear(p.getInventory().getItemInMainHand(), "mace") || p.getFallDistance() < 1.5f) return;
        smashing = true;
        for (LivingEntity t : nearby(p, 5)) {
            if (t.equals(e.getEntity())) continue;
            t.damage(6, p);
            t.setVelocity(new Vector(0, 0.8, 0));
        }
        smashing = false;
        p.getWorld().spawnParticle(Particle.END_ROD, e.getEntity().getLocation(), 60, 2, 0.2, 2, 0.05);
    }

    @EventHandler public void onLeapLand(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && e.getCause() == EntityDamageEvent.DamageCause.FALL && leaping.remove(p.getUniqueId()))
            e.setCancelled(true);
    }

    /* ---------- recipe book ---------- */
    private final Set<Inventory> books = new HashSet<>();

    private ItemStack recipeBook() { return gear(Material.BOOK, "Card Recipe Book", "book", "Right-click to see every recipe"); }

    @EventHandler public void onBookOpen(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK)
                || !isGear(e.getItem(), "book")) return;
        e.setCancelled(true);
        openBook(e.getPlayer());
    }

    private List<ShapedRecipe> modRecipes() {
        List<ShapedRecipe> list = new ArrayList<>();
        getServer().recipeIterator().forEachRemaining(r -> {
            if (r instanceof ShapedRecipe shaped && shaped.getKey().getNamespace().equals("cardmod")) list.add(shaped);
        });
        list.sort(Comparator.comparing((ShapedRecipe r) -> r.getKey().getKey()));
        return list;
    }

    private final Map<Inventory, Integer> pages = new HashMap<>();

    private void openBook(Player p) { openBook(p, 0); }

    private void openBook(Player p, int page) {
        List<ShapedRecipe> all = modRecipes();
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("Card Recipes: page " + (page + 1)));
        for (int i = 0; i < 45 && page * 45 + i < all.size(); i++) inv.setItem(i, all.get(page * 45 + i).getResult());
        if (page > 0) inv.setItem(45, button(Material.SPECTRAL_ARROW, "Previous page"));
        if ((page + 1) * 45 < all.size()) inv.setItem(53, button(Material.SPECTRAL_ARROW, "Next page"));
        books.add(inv);
        pages.put(inv, page);
        p.openInventory(inv);
    }

    private ItemStack shown(RecipeChoice choice) {
        if (choice instanceof RecipeChoice.ExactChoice exact) return exact.getChoices().get(0).clone();
        if (choice instanceof RecipeChoice.MaterialChoice mat) return new ItemStack(mat.getChoices().get(0));
        return null;
    }

    private void openRecipe(Player p, ShapedRecipe r) {
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("How to craft"));
        for (int i = 0; i < 54; i++) inv.setItem(i, button(Material.GRAY_STAINED_GLASS_PANE, " "));
        String[] shape = r.getShape();
        for (int row = 0; row < 3; row++) for (int col = 0; col < 3; col++) {
            char key = row < shape.length && col < shape[row].length() ? shape[row].charAt(col) : ' ';
            inv.setItem((row + 1) * 9 + col + 1, shown(r.getChoiceMap().get(key)));
        }
        if (r.getKey().getKey().equals("legend_dragonfall")) inv.setItem(19, button(Material.NETHERITE_SWORD, "Any other legendary"));
        inv.setItem(24, r.getResult());
        inv.setItem(49, button(Material.ARROW, "Back"));
        books.add(inv);
        p.openInventory(inv);
    }

    @EventHandler public void onBookClick(org.bukkit.event.inventory.InventoryClickEvent e) {
        Inventory inv = e.getView().getTopInventory();
        if (!books.contains(inv)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != inv || e.getCurrentItem() == null) return;
        boolean detail = inv.getItem(49) != null && inv.getItem(49).getType() == Material.ARROW;
        int slot = e.getSlot();
        int page = pages.getOrDefault(inv, 0);
        ItemStack clicked = e.getCurrentItem().clone();
        getServer().getScheduler().runTask(this, () -> {
            if (detail && slot == 49) openBook(p);
            else if (!detail && slot == 45) openBook(p, page - 1);
            else if (!detail && slot == 53) openBook(p, page + 1);
            else if (!detail) modRecipes().stream().filter(r -> r.getResult().isSimilar(clicked)).findFirst().ifPresent(r -> openRecipe(p, r));
        });
    }

    @EventHandler public void onBookDrag(org.bukkit.event.inventory.InventoryDragEvent e) {
        if (books.contains(e.getView().getTopInventory())) e.setCancelled(true);
    }
    @EventHandler public void onBookClose(org.bukkit.event.inventory.InventoryCloseEvent e) { books.remove(e.getInventory()); pages.remove(e.getInventory()); }

    /* ---------- builds ---------- */
    private final Deque<List<org.bukkit.block.BlockState>> builds = new ArrayDeque<>();

    private void set(Block b, Material m) {
        if (b.getType() == Material.BEDROCK || b.getState() instanceof TileState) return;
        builds.peek().add(b.getState());
        b.setType(m, false);
    }

    private Block ahead(Player p, int distance) {
        return p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(distance)).getBlock();
    }

    private void shrine(Player p) {
        builds.push(new ArrayList<>());
        Block mid = ahead(p, 11);
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 7.5) continue;
            Material floor = d > 6.5 ? Material.GILDED_BLACKSTONE : d > 4.5 ? Material.POLISHED_BLACKSTONE_BRICKS
                : d > 3.5 ? Material.AMETHYST_BLOCK : (x == 0 || z == 0) ? Material.CRYING_OBSIDIAN : Material.PURPUR_BLOCK;
            set(mid.getRelative(x, -2, z), Material.POLISHED_BLACKSTONE);
            set(mid.getRelative(x, -1, z), floor);
            for (int y = 0; y <= 9; y++) set(mid.getRelative(x, y, z), Material.AIR);
        }
        // eight pillars: four tall ones joined by a crown, four short ones with crystals
        for (int x : new int[]{-4, 4}) for (int z : new int[]{-4, 4}) {
            for (int y = 0; y <= 5; y++) set(mid.getRelative(x, y, z), y == 0 || y == 5 ? Material.CHISELED_POLISHED_BLACKSTONE : Material.PURPUR_PILLAR);
            set(mid.getRelative(x, 6, z), Material.SEA_LANTERN);
            set(mid.getRelative(x, 7, z), Material.END_ROD);
        }
        for (int i = -3; i <= 3; i++) for (int side : new int[]{-4, 4}) {
            set(mid.getRelative(i, 5, side), Material.PURPUR_SLAB);
            set(mid.getRelative(side, 5, i), Material.PURPUR_SLAB);
        }
        for (int[] o : new int[][]{{6, 0}, {-6, 0}, {0, 6}, {0, -6}}) {
            Block base = mid.getRelative(o[0], 0, o[1]);
            set(base, Material.CHISELED_POLISHED_BLACKSTONE);
            set(base.getRelative(0, 1, 0), Material.AMETHYST_BLOCK);
            set(base.getRelative(0, 2, 0), Material.AMETHYST_CLUSTER);
        }
        // raised altar with the workbench on top
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            set(mid.getRelative(x, 0, z), Material.POLISHED_BLACKSTONE_BRICK_SLAB);
            if (x != 0 && z != 0) set(mid.getRelative(x, 0, z), Material.CHISELED_POLISHED_BLACKSTONE);
            if (x != 0 && z != 0) set(mid.getRelative(x, 1, z), Material.SOUL_LANTERN);
        }
        set(mid, Material.GOLD_BLOCK);
        Block bench = mid.getRelative(0, 1, 0);
        set(bench, Material.CRAFTING_TABLE);
        p.getWorld().strikeLightningEffect(mid.getLocation().add(0.5, 8, 0.5));
        say(p, "Card Shrine built. /card build undo removes it.");
    }

    private void undoBuild(Player p) {
        List<org.bukkit.block.BlockState> last = builds.poll();
        if (last == null) { say(p, "Nothing to undo since the last restart."); return; }
        for (int i = last.size() - 1; i >= 0; i--) last.get(i).update(true, false);
        say(p, "Build removed.");
    }

    /* ---------- cards 34-35 ---------- */
    private boolean eighthSet(Player p, Card c) {
        return switch (c) {
            case WOLF -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.SKELETON) >= 30;
            case BEE -> p.getStatistic(Statistic.USE_ITEM, Material.HONEY_BOTTLE) >= 10;
            default -> false;
        };
    }

    private boolean pets(Player p, Card c, int tier) {
        if (c != Card.WOLF && c != Card.BEE) return false;
        int count = tier == 1 ? 2 : tier == 2 ? 4 : 7;
        for (int i = 0; i < count; i++) {
            Location at = p.getLocation().add((i % 3) - 1, c == Card.BEE ? 1.5 : 0, (i / 3) + 1);
            Mob pet = c == Card.WOLF ? minion(p, Wolf.class, at) : minion(p, Bee.class, at);
            if (pet instanceof Wolf w) { w.setOwner(p); w.setAngry(true); }
            repeat(p, 10, 20, () -> {
                if (!pet.isValid()) return;
                nearby(p, 14).stream().findFirst().ifPresent(t -> {
                    if (pet instanceof Bee b) { b.setAnger(200); b.setHasStung(false); }
                    pet.setTarget(t);
                });
            });
            later(10, () -> { pet.remove(); minions.remove(pet); });
        }
        return true;
    }

    /* ---------- mastery tasks: done while that card is active ---------- */
    private enum Kind { USE, HIT, SAVE, KILL, BURNING_KILL, SNEAK_KILL, FALL_KILL, ARROW_KILL, WATER_KILL, POISON_KILL, NIGHT_KILL, SWORD_KILL, MINE, ORE, CROP, HURT }
    private record Task(Kind kind, int goal, String text) {}
    private static final Map<Card, Task> TASKS = new EnumMap<>(Card.class);
    private static void task(Card c, Kind k, int goal, String text) { TASKS.put(c, new Task(k, goal, text)); }
    static {
        task(Card.ALCHEMIST, Kind.HIT, 100, "Land 100 hits");
        task(Card.VINDICATOR, Kind.KILL, 15, "Get 15 kills");
        task(Card.REVIVE, Kind.SAVE, 3, "Cheat death 3 times");
        task(Card.NETHERITE, Kind.USE, 10, "Use its abilities 10 times");
        task(Card.BARRIER, Kind.USE, 15, "Use its abilities 15 times");
        task(Card.HASTE, Kind.MINE, 300, "Mine 300 blocks");
        task(Card.LIGHTNING, Kind.HIT, 75, "Land 75 hits");
        task(Card.COLLECTOR, Kind.USE, 10, "Take or open 10 times");
        task(Card.FROST, Kind.KILL, 20, "Get 20 kills");
        task(Card.INFERNO, Kind.BURNING_KILL, 20, "Kill 20 burning targets");
        task(Card.ENDER, Kind.USE, 30, "Use its abilities 30 times");
        task(Card.WIND, Kind.USE, 30, "Use its abilities 30 times");
        task(Card.GOLEM, Kind.USE, 10, "Use its abilities 10 times");
        task(Card.VAMPIRE, Kind.KILL, 30, "Get 30 kills");
        task(Card.NINJA, Kind.SNEAK_KILL, 10, "Get 10 kills while sneaking");
        task(Card.GRAVITY, Kind.FALL_KILL, 5, "Kill 5 targets with fall damage");
        task(Card.MEDIC, Kind.USE, 20, "Use its abilities 20 times");
        task(Card.ARCHER, Kind.ARROW_KILL, 25, "Get 25 arrow kills");
        task(Card.WARDEN, Kind.KILL, 25, "Get 25 kills");
        task(Card.AQUA, Kind.WATER_KILL, 10, "Get 10 kills while in water");
        task(Card.VENOM, Kind.POISON_KILL, 20, "Kill 20 poisoned or withered targets");
        task(Card.NATURE, Kind.CROP, 100, "Harvest 100 grown crops");
        task(Card.TIME, Kind.USE, 20, "Use its abilities 20 times");
        task(Card.THORN, Kind.HURT, 50, "Get hurt 50 times");
        task(Card.MAGNET, Kind.ORE, 100, "Mine 100 ores");
        task(Card.COMET, Kind.KILL, 20, "Get 20 kills");
        task(Card.ANGEL, Kind.USE, 20, "Use its abilities 20 times");
        task(Card.SHADOW, Kind.NIGHT_KILL, 25, "Get 25 kills at night");
        task(Card.QUAKE, Kind.USE, 20, "Use its abilities 20 times");
        task(Card.TITAN, Kind.KILL, 30, "Get 30 kills");
        task(Card.PHOENIX, Kind.KILL, 25, "Get 25 kills");
        task(Card.KRAKEN, Kind.WATER_KILL, 15, "Get 15 kills while in water");
        task(Card.SAMURAI, Kind.SWORD_KILL, 40, "Get 40 kills holding a sword");
        task(Card.WOLF, Kind.KILL, 20, "Get 20 kills with your pack");
        task(Card.BEE, Kind.USE, 15, "Use its abilities 15 times");
    }

    private NamespacedKey taskKey(Card c) { return new NamespacedKey(this, "task_" + c.name().toLowerCase()); }

    private void progress(Player p, Card c, Kind kind) {
        Task t = TASKS.get(c);
        if (t.kind() != kind) return;
        var data = p.getPersistentDataContainer();
        int n = data.getOrDefault(taskKey(c), PersistentDataType.INTEGER, 0) + 1;
        data.set(taskKey(c), PersistentDataType.INTEGER, n);
        if (n >= t.goal()) award(p, "task_" + c.name().toLowerCase());
    }

    @EventHandler public void onTaskKill(EntityDeathEvent e) {
        LivingEntity dead = e.getEntity();
        Player p = dead.getKiller();
        if (p == null && dead.getLastDamageCause() instanceof EntityDamageByEntityEvent hit) {
            String owner = hit.getDamager().getPersistentDataContainer().get(minionKey, PersistentDataType.STRING);
            if (owner != null) p = getServer().getPlayer(UUID.fromString(owner));
        }
        if (p == null || p.equals(dead) || equipped(p) == null || dead.getScoreboardTags().contains("card_dummy")
                || dead.getPersistentDataContainer().has(minionKey, PersistentDataType.STRING)) return;
        Card c = equipped(p);
        var last = dead.getLastDamageCause();
        progress(p, c, Kind.KILL);
        if (dead.getFireTicks() > 0) progress(p, c, Kind.BURNING_KILL);
        if (p.isSneaking()) progress(p, c, Kind.SNEAK_KILL);
        if (last != null && last.getCause() == EntityDamageEvent.DamageCause.FALL) progress(p, c, Kind.FALL_KILL);
        if (last instanceof EntityDamageByEntityEvent h && h.getDamager() instanceof AbstractArrow) progress(p, c, Kind.ARROW_KILL);
        if (p.isInWater()) progress(p, c, Kind.WATER_KILL);
        if (dead.hasPotionEffect(PotionEffectType.POISON) || dead.hasPotionEffect(PotionEffectType.WITHER)) progress(p, c, Kind.POISON_KILL);
        if (p.getWorld().getTime() >= 13000) progress(p, c, Kind.NIGHT_KILL);
        if (p.getInventory().getItemInMainHand().getType().name().endsWith("_SWORD")) progress(p, c, Kind.SWORD_KILL);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onTaskBreak(org.bukkit.event.block.BlockBreakEvent e) {
        Player p = e.getPlayer();
        Card c = equipped(p);
        if (c == null) return;
        Block b = e.getBlock();
        progress(p, c, Kind.MINE);
        if (b.getType().name().endsWith("_ORE")) progress(p, c, Kind.ORE);
        if (b.getBlockData() instanceof org.bukkit.block.data.Ageable age && age.getAge() == age.getMaximumAge()) progress(p, c, Kind.CROP);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onTaskHurt(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && equipped(p) != null && e.getFinalDamage() > 0) progress(p, equipped(p), Kind.HURT);
    }

    /* ---------- Dual Card: two slots, one active ---------- */
    private ItemStack dual() {
        return item("Dual Card", "dual", new NamespacedKey(this, "part"), "dual", "Right-click to unlock a second card slot");
    }

    private Card cardOf(ItemStack it) {
        return Card.valueOf(it.getItemMeta().getPersistentDataContainer().get(cardKey, PersistentDataType.STRING).toUpperCase());
    }

    private ItemStack other(Player p) {
        byte[] b = p.getPersistentDataContainer().get(slotKey, PersistentDataType.BYTE_ARRAY);
        return b == null ? null : ItemStack.deserializeBytes(b);
    }

    private boolean has(Player p, Card c) {
        return equipped(p) == c || (other(p) != null && cardOf(other(p)) == c);
    }

    private int level(Player p, Card c) {
        if (equipped(p) == c) return upgraded(p) ? 1 : 0;
        return other(p).getItemMeta().getPersistentDataContainer().has(upKey, PersistentDataType.BYTE) ? 1 : 0;
    }

    private void swapSlots(Player p) {
        ItemStack next = other(p);
        if (next == null || equipped(p) == null) { say(p, "You need two cards equipped."); return; }
        var mine = p.getPersistentDataContainer();
        ItemStack current = equippedItem(p);
        var data = next.getItemMeta().getPersistentDataContainer();
        mine.set(cardKey, PersistentDataType.STRING, data.get(cardKey, PersistentDataType.STRING));
        for (NamespacedKey k : new NamespacedKey[]{upKey, awakeKey}) {
            if (data.has(k, PersistentDataType.BYTE)) mine.set(k, PersistentDataType.BYTE, (byte) 1);
            else mine.remove(k);
        }
        mine.set(slotKey, PersistentDataType.BYTE_ARRAY, current.serializeAsBytes());
        p.playSound(p, Sound.ITEM_BOOK_PAGE_TURN, 1, 1);
    }

    @EventHandler public void onSlotSwap(PlayerInteractEvent e) {
        if (e.getAction() == Action.LEFT_CLICK_AIR && e.getPlayer().isSneaking() && other(e.getPlayer()) != null) swapSlots(e.getPlayer());
    }

    private ItemStack awakenedItem(Card c) {
        ItemStack it = card(c, true);
        ItemMeta m = it.getItemMeta();
        m.getPersistentDataContainer().set(awakeKey, PersistentDataType.BYTE, (byte) 1);
        m.displayName(title(c.title + " Card ★✦", NamedTextColor.LIGHT_PURPLE));
        it.setItemMeta(m);
        return it;
    }

    /* ---------- cards 29-33 ---------- */
    private static final Map<Card, String> NEWEST = Map.of(
        Card.QUAKE, "Mine 20 diamond ore", Card.TITAN, "Kill 3 ravagers", Card.PHOENIX, "Kill 15 wither skeletons",
        Card.KRAKEN, "Catch 50 fish", Card.SAMURAI, "Kill 200 mobs");

    private boolean seventhSet(Player p, Card c) {
        return switch (c) {
            case QUAKE -> p.getStatistic(Statistic.MINE_BLOCK, Material.DIAMOND_ORE) + p.getStatistic(Statistic.MINE_BLOCK, Material.DEEPSLATE_DIAMOND_ORE) >= 20;
            case TITAN -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.RAVAGER) >= 3;
            case PHOENIX -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.WITHER_SKELETON) >= 15;
            case KRAKEN -> p.getStatistic(Statistic.FISH_CAUGHT) >= 50;
            case SAMURAI -> p.getStatistic(Statistic.MOB_KILLS) >= 200;
            default -> eighthSet(p, c);
        };
    }

    private boolean newest(Player p, Card c, int tier, LivingEntity aim) {
        Vector look = p.getLocation().getDirection();
        switch (c) {
            case QUAKE -> {
                if (tier == 1) return each(nearby(p, 5), t -> t.setVelocity(new Vector(0, 0.8, 0)));
                else if (tier == 2) return each(nearby(p, 9), t -> { t.damage(7, p); t.setVelocity(new Vector(0, 0.9, 0)); });
                else repeat(p, 8, 20, () -> each(nearby(p, 10), t -> { t.damage(3); t.setVelocity(new Vector(0, 0.5, 0)); }));
            }
            case TITAN -> {
                int seconds = tier == 1 ? 8 : tier == 2 ? 10 : 12;
                effect(p, PotionEffectType.STRENGTH, seconds, tier);
                effect(p, PotionEffectType.RESISTANCE, seconds, Math.min(tier, 2));
                if (tier == 3) effect(p, PotionEffectType.HEALTH_BOOST, seconds, 3);
            }
            case PHOENIX -> {
                if (tier == 1) { p.setVelocity(look.clone().multiply(1.2).setY(0.8)); effect(p, PotionEffectType.SLOW_FALLING, 7, 1); }
                else if (tier == 2) { heal(p, 8); effect(p, PotionEffectType.FIRE_RESISTANCE, 12, 1); return each(nearby(p, 6), t -> t.setFireTicks(160)) || true; }
                else { heal(p, 20); effect(p, PotionEffectType.REGENERATION, 10, 3); repeat(p, 10, 20, () -> each(nearby(p, 7), t -> t.setFireTicks(60))); }
            }
            case KRAKEN -> {
                if (tier == 1) { if (aim == null) return false; effect(aim, PotionEffectType.SLOWNESS, 7, 7); aim.damage(3, p); }
                else if (tier == 2) return each(nearby(p, 8), t -> { effect(t, PotionEffectType.SLOWNESS, 7, 5); effect(t, PotionEffectType.BLINDNESS, 7, 1); });
                else repeat(p, 8, 20, () -> each(nearby(p, 10), t -> { t.setVelocity(toward(t.getLocation(), p.getLocation(), 0.5)); t.damage(3); }));
            }
            case SAMURAI -> {
                if (tier == 1) { p.setVelocity(look.clone().setY(0.2).multiply(1.5)); effect(p, PotionEffectType.STRENGTH, 6, 1); }
                else if (tier == 2) return each(nearby(p, 5), t -> t.damage(9, p));
                else { effect(p, PotionEffectType.STRENGTH, 10, 2); effect(p, PotionEffectType.SPEED, 10, 2); repeat(p, 10, 20, () -> each(nearby(p, 4), t -> t.damage(4))); }
            }
            default -> { return pets(p, c, tier); }
        }
        return true;
    }

    /* ---------- cards 24-28 ---------- */
    private static final Map<Card, String> LAST = Map.of(
        Card.THORN, "Take 250 hearts of damage", Card.MAGNET, "Mine 64 iron ore", Card.COMET, "Kill 10 ghasts",
        Card.ANGEL, "Fly 2000 blocks with an elytra", Card.SHADOW, "Kill 10 phantoms");

    private boolean sixthSet(Player p, Card c) {
        return switch (c) {
            case THORN -> p.getStatistic(Statistic.DAMAGE_TAKEN) >= 5000;
            case MAGNET -> p.getStatistic(Statistic.MINE_BLOCK, Material.IRON_ORE) + p.getStatistic(Statistic.MINE_BLOCK, Material.DEEPSLATE_IRON_ORE) >= 64;
            case COMET -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.GHAST) >= 10;
            case ANGEL -> p.getStatistic(Statistic.AVIATE_ONE_CM) >= 200000;
            case SHADOW -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.PHANTOM) >= 10;
            default -> seventhSet(p, c);
        };
    }

    private Vector toward(Location from, Location to, double speed) {
        return to.toVector().subtract(from.toVector()).add(new Vector(0, 0.001, 0)).normalize().multiply(speed);
    }

    private boolean last(Player p, Card c, int tier, LivingEntity aim) {
        switch (c) {
            case THORN -> {
                if (tier == 1) { if (aim == null) return false; aim.damage(6, p); effect(aim, PotionEffectType.SLOWNESS, 6, 2); }
                else if (tier == 2) return each(nearby(p, 6), t -> t.damage(7, p));
                else repeat(p, 10, 20, () -> each(nearby(p, 5), t -> t.damage(3)));
            }
            case MAGNET -> {
                if (tier == 1) { if (aim == null) return false; aim.setVelocity(toward(aim.getLocation(), p.getLocation(), 1.4)); }
                else if (tier == 2) return each(nearby(p, 10), t -> t.setVelocity(toward(t.getLocation(), p.getLocation(), 1.1)));
                else repeat(p, 32, 5, () -> each(nearby(p, 12), t -> t.setVelocity(toward(t.getLocation(), p.getLocation(), 0.5))));
            }
            case COMET -> {
                if (tier == 1) p.launchProjectile(SmallFireball.class);
                else if (tier == 2) p.launchProjectile(Fireball.class).setYield(2);
                else repeat(p, 6, 20, () -> each(nearby(p, 12), t -> {
                    SmallFireball ball = t.getWorld().spawn(t.getLocation().add(0, 8, 0), SmallFireball.class);
                    ball.setShooter(p);
                    ball.setDirection(new Vector(0, -1, 0));
                }));
            }
            case ANGEL -> {
                if (tier == 1) { p.setVelocity(new Vector(0, 1.3, 0)); effect(p, PotionEffectType.SLOW_FALLING, 8, 1); }
                else if (tier == 2) { heal(p, 10); effect(p, PotionEffectType.REGENERATION, 8, 2); effect(p, PotionEffectType.SLOW_FALLING, 15, 1); }
                else { effect(p, PotionEffectType.LEVITATION, 6, 3); effect(p, PotionEffectType.RESISTANCE, 12, 2); later(6, () -> effect(p, PotionEffectType.SLOW_FALLING, 10, 1)); }
            }
            case SHADOW -> {
                if (tier == 1) { if (aim == null) return false; effect(aim, PotionEffectType.BLINDNESS, 7, 1); effect(aim, PotionEffectType.SLOWNESS, 7, 2); aim.damage(5, p); }
                else if (tier == 2) return each(nearby(p, 9), t -> { effect(t, PotionEffectType.BLINDNESS, 8, 1); effect(t, PotionEffectType.WEAKNESS, 8, 1); });
                else { effect(p, PotionEffectType.INVISIBILITY, 10, 1); repeat(p, 10, 20, () -> each(nearby(p, 9), t -> { effect(t, PotionEffectType.DARKNESS, 3, 1); t.damage(2); })); }
            }
            default -> { return newest(p, c, tier, aim); }
        }
        return true;
    }

    private ItemStack button(Material type, String name) {
        ItemStack it = new ItemStack(type);
        ItemMeta m = it.getItemMeta();
        m.displayName(title(name, NamedTextColor.YELLOW));
        it.setItemMeta(m);
        return it;
    }

    /* ---------- Collector ---------- */
    private final Map<Inventory, Mob> loot = new HashMap<>();

    // Right-clicking directly on a target
    @EventHandler public void onClickEntity(PlayerInteractEntityEvent e) {
        if (e.getPlayer().isSneaking() && weaponId(e.getPlayer().getInventory().getItemInMainHand()) != null) return;
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        if (p.isSneaking() && (isGear(p.getInventory().getItemInMainHand(), "blade") || isGear(p.getInventory().getItemInMainHand(), "biomeaxe") || isGear(p.getInventory().getItemInMainHand(), "scythe")
                || isGear(p.getInventory().getItemInMainHand(), "dagger"))) return;
        Card c = equipped(p);
        if (hasFirst(c) && left(p, c.name()) == 0) use(p, false);
    }

    private boolean steal(Player p) {
        if (!(p.getTargetEntity(6) instanceof LivingEntity t) || t.getEquipment() == null) return false;
        if (t.getScoreboardTags().contains("card_dummy") && !p.isOp()) return false;
        var gear = t.getEquipment();
        EquipmentSlot slot = gear.getItemInMainHand().isEmpty() ? EquipmentSlot.OFF_HAND : EquipmentSlot.HAND;
        ItemStack it = gear.getItem(slot);
        if (it.isEmpty()) return false;
        gear.setItem(slot, null);
        give(p, it);
        return true;
    }

    private boolean peek(Player p) {
        Entity t = p.getTargetEntity(8);
        if (t != null && t.getScoreboardTags().contains("card_dummy") && !p.isOp()) return false;
        Inventory open = null;
        if (t instanceof InventoryHolder h) open = h.getInventory();
        else if (t instanceof Mob m) {
            if (loot.containsValue(m)) return false;
            var gear = m.getEquipment();
            open = Bukkit.createInventory(null, 9, Component.text("Collected gear"));
            ItemStack[] armor = gear.getArmorContents();
            for (int i = 0; i < 4; i++) open.setItem(i, armor[3 - i]);
            open.setItem(4, gear.getItemInMainHand());
            open.setItem(5, gear.getItemInOffHand());
            gear.clear();
            loot.put(open, m);
        } else {
            Block b = p.getTargetBlockExact(8);
            if (b != null && b.getState() instanceof InventoryHolder h) open = h.getInventory();
        }
        if (open == null) return false;
        Inventory shown = open;
        p.openInventory(shown);
        later(10, () -> { if (p.getOpenInventory().getTopInventory().equals(shown)) p.closeInventory(); });
        return true;
    }

    // Put a mob's gear back when the window closes
    @EventHandler public void onClose(org.bukkit.event.inventory.InventoryCloseEvent e) {
        Mob m = loot.remove(e.getInventory());
        if (m == null || !(e.getPlayer() instanceof Player p)) return;
        Inventory i = e.getInventory();
        boolean alive = m.isValid() && !m.isDead();
        if (alive) {
            var gear = m.getEquipment();
            gear.setArmorContents(new ItemStack[]{i.getItem(3), i.getItem(2), i.getItem(1), i.getItem(0)});
            gear.setItemInMainHand(i.getItem(4));
            gear.setItemInOffHand(i.getItem(5));
        }
        for (int n = alive ? 6 : 0; n < 9; n++) if (i.getItem(n) != null) give(p, i.getItem(n));
    }

    // Close any open view of a player who leaves or dies
    private void closeViews(Player target) {
        new ArrayList<>(target.getInventory().getViewers()).forEach(v -> { if (!v.equals(target)) v.closeInventory(); });
    }
    @EventHandler public void onTargetQuit(PlayerQuitEvent e) { closeViews(e.getPlayer()); }
    @EventHandler public void onTargetDeath(PlayerDeathEvent e) { closeViews(e.getEntity()); }

    /* ---------- crafting items ---------- */
    private ItemStack part(String name, String id, String lore) {
        ItemStack it = item(name, id, new NamespacedKey(this, "part"), id, lore);
        ItemMeta m = it.getItemMeta();
        m.setMaxStackSize(64);
        it.setItemMeta(m);
        return it;
    }
    private ItemStack shard() { return part("Card Shard", "shard", "Craft 4 around a Card Core"); }
    private ItemStack core() { return part("Card Core", "core", "The heart of a Card Upgrader"); }

    private void recipe(String id, ItemStack result, String[] shape, Map<Character, RecipeChoice> parts) {
        NamespacedKey key = new NamespacedKey(this, id);
        ShapedRecipe r = new ShapedRecipe(key, result);
        r.shape(shape);
        parts.forEach(r::setIngredient);
        getServer().removeRecipe(key);
        getServer().addRecipe(r);
    }

    // Stop our paper-based items being used up in normal recipes
    @EventHandler public void onPrepare(org.bukkit.event.inventory.PrepareItemCraftEvent e) {
        if (e.getRecipe() instanceof Keyed k && k.getKey().getNamespace().equals("cardmod")) return;
        for (ItemStack it : e.getInventory().getMatrix())
            if (it != null && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().getKeys().stream()
                    .anyMatch(k -> k.getNamespace().equals("cardmod"))) e.getInventory().setResult(null);
    }

    @EventHandler public void onDiscover(PlayerJoinEvent e) {
        for (Material piece : ROYAL) e.getPlayer().discoverRecipe(new NamespacedKey(this, "royal_" + piece.name().toLowerCase()));
        for (String id : WEAPONS) e.getPlayer().discoverRecipe(new NamespacedKey(this, "legend_" + id));
        for (String id : CHARMS.keySet()) e.getPlayer().discoverRecipe(new NamespacedKey(this, id));
        for (String id : new String[]{"card_shard", "card_core", "card_upgrader", "awaken_card", "dual_card",
                "soulbinder", "recipe_book", "card_ingot", "card_hilt", "charm_pouch"}) e.getPlayer().discoverRecipe(new NamespacedKey(this, id));
    }

    /* ---------- advancements: finish one to earn its card ---------- */
    private static final Map<Card, String> GOALS = Map.of(
        Card.ALCHEMIST, "Drink 5 potions", Card.VINDICATOR, "Kill 3 vindicators", Card.REVIVE, "Use a Totem of Undying",
        Card.NETHERITE, "Wear a full set of netherite armor", Card.BARRIER, "Defeat the Wither", Card.HASTE, "Mine 500 stone or deepslate",
        Card.LIGHTNING, "Kill 20 creepers", Card.COLLECTOR, "Earn all the other cards");

    @SuppressWarnings({"deprecation", "removal"})
    private void advancement(String id, String parent, String model, String title, String text) {
        NamespacedKey key = new NamespacedKey(this, id);
        if (Bukkit.getAdvancement(key) != null) return;
        String link = parent == null ? "\"background\":\"minecraft:gui/advancements/backgrounds/stone\"," : "";
        String json = "{" + (parent == null ? "" : "\"parent\":\"cardmod:" + parent + "\",")
            + "\"display\":{" + link + "\"icon\":{\"id\":\"minecraft:paper\",\"components\":{\"minecraft:item_model\":\"cards:" + model + "\"}},"
            + "\"title\":\"" + title + "\",\"description\":\"" + text + "\"},"
            + "\"criteria\":{\"got\":{\"trigger\":\"minecraft:impossible\"}}}";
        Bukkit.getUnsafe().loadAdvancement(key, json);
    }

    private void loadAdvancements() {
        advancement("root", null, "upgrader", "Card Collector", "Complete challenges to earn cards");
        advancement("first_upgrade", "root", "upgrader", "Power Up", "Upgrade a card");
        advancement("first_awaken", "first_upgrade", "awaken", "Awakened", "Awaken a card");
        for (Card c : Card.values()) {
            String id = c.name().toLowerCase();
            advancement(id, "root", id, c.title + " Card", GOALS.containsKey(c) ? GOALS.get(c) : MORE.containsKey(c) ? MORE.get(c) : LAST.containsKey(c) ? LAST.get(c) : NEWEST.containsKey(c) ? NEWEST.get(c) : c == Card.WOLF ? "Kill 30 skeletons" : c == Card.BEE ? "Drink 10 honey bottles" : EXTRA.get(c));
            advancement("task_" + id, id, id, c.title + " Mastery", TASKS.get(c).text());
        }
    }

    private boolean award(Player p, String id) {
        var a = Bukkit.getAdvancement(new NamespacedKey(this, id));
        if (a == null || p.getAdvancementProgress(a).isDone()) return false;
        p.getAdvancementProgress(a).awardCriteria("got");
        return true;
    }

    private void checkAdvancements(Player p) {
        award(p, "root");
        if (equipped(p) != null && upgraded(p)) award(p, "first_upgrade");
        if (equipped(p) != null && awakened(p)) award(p, "first_awaken");
        for (Card c : Card.values()) {
            boolean done = switch (c) {
                case COLLECTOR -> Arrays.stream(Card.values()).filter(o -> o != Card.COLLECTOR).allMatch(o -> {
                    var a = Bukkit.getAdvancement(new NamespacedKey(this, o.name().toLowerCase()));
                    return a != null && p.getAdvancementProgress(a).isDone();
                });
                default -> earned(p, c);
                case ALCHEMIST -> p.getStatistic(Statistic.USE_ITEM, Material.POTION) >= 5;
                case VINDICATOR -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.VINDICATOR) >= 3;
                case REVIVE -> p.getStatistic(Statistic.USE_ITEM, Material.TOTEM_OF_UNDYING) >= 1;
                case NETHERITE -> Arrays.stream(p.getInventory().getArmorContents())
                    .filter(a -> a != null && a.getType().name().startsWith("NETHERITE_")).count() == 4;
                case BARRIER -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.WITHER) >= 1;
                case HASTE -> p.getStatistic(Statistic.MINE_BLOCK, Material.STONE) + p.getStatistic(Statistic.MINE_BLOCK, Material.DEEPSLATE) >= 500;
                case LIGHTNING -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.CREEPER) >= 20;
            };
            if (done) {
                award(p, c.name().toLowerCase());
                if (claim(c, p)) give(p, card(c, false));
            }
        }
    }

    /* ---------- test dummy ---------- */
    private void dummy(Player p) {
        Location at = p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(3));
        at.setYaw(p.getLocation().getYaw() + 180);
        at.setPitch(0);
        p.getWorld().spawn(at, Zombie.class, z -> {
            z.addScoreboardTag("card_dummy");
            z.customName(Component.text("Dummy", NamedTextColor.RED));
            z.setCustomNameVisible(true);
            z.setAdult();
            z.setAware(false);
            z.setSilent(true);
            z.setShouldBurnInDay(false);
            z.setRemoveWhenFarAway(false);
            z.setCanPickupItems(false);
            var gear = z.getEquipment();
            gear.setHelmet(maxed(Material.NETHERITE_HELMET, Enchantment.PROTECTION, Enchantment.RESPIRATION, Enchantment.AQUA_AFFINITY));
            gear.setChestplate(maxed(Material.NETHERITE_CHESTPLATE, Enchantment.PROTECTION));
            gear.setLeggings(maxed(Material.NETHERITE_LEGGINGS, Enchantment.PROTECTION, Enchantment.SWIFT_SNEAK));
            gear.setBoots(maxed(Material.NETHERITE_BOOTS, Enchantment.PROTECTION, Enchantment.FEATHER_FALLING, Enchantment.DEPTH_STRIDER));
            gear.setItemInMainHand(maxed(Material.NETHERITE_SWORD, Enchantment.SHARPNESS));
            for (EquipmentSlot slot : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HAND })
                gear.setDropChance(slot, 0);
        });
    }

    private ItemStack maxed(Material type, Enchantment... enchants) {
        ItemStack it = new ItemStack(type);
        for (Enchantment e : enchants) it.addUnsafeEnchantment(e, e.getMaxLevel());
        it.addUnsafeEnchantment(Enchantment.UNBREAKING, 3);
        it.addUnsafeEnchantment(Enchantment.MENDING, 1);
        return it;
    }

    /* ---------- equip, upgrade, use ---------- */
    @EventHandler public void onClick(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK)) return;
        ItemStack it = e.getItem();
        Player p = e.getPlayer();
        if (it == null || !it.hasItemMeta()) { rightClickAbility(e); return; }
        var data = it.getItemMeta().getPersistentDataContainer();
        var mine = p.getPersistentDataContainer();
        if (data.has(upgraderKey, PersistentDataType.STRING)) {
            e.setCancelled(true);
            if (equipped(p) == null || upgraded(p)) { say(p, "Equip a card that isn't upgraded first."); return; }
            mine.set(upKey, PersistentDataType.BYTE, (byte) 1);
            it.setAmount(it.getAmount() - 1);
            p.playSound(p, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
        } else if ("awaken".equals(data.get(new NamespacedKey(this, "part"), PersistentDataType.STRING))) {
            e.setCancelled(true);
            if (!upgraded(p) || awakened(p)) { say(p, "Equip an upgraded card that isn't awakened."); return; }
            mine.set(awakeKey, PersistentDataType.BYTE, (byte) 1);
            it.setAmount(it.getAmount() - 1);
            p.playSound(p, Sound.ENTITY_ENDER_DRAGON_GROWL, 0.6f, 1.4f);
        } else if (charmId(it) != null) {
            e.setCancelled(true);
            slotCharm(p, it);
        } else if ("pouch".equals(data.get(new NamespacedKey(this, "part"), PersistentDataType.STRING))) {
            e.setCancelled(true);
            if (charmSlots(p) >= 3) { say(p, "You already have all three charm slots."); return; }
            mine.set(new NamespacedKey(this, "charm_slots"), PersistentDataType.INTEGER, charmSlots(p) + 1);
            it.setAmount(it.getAmount() - 1);
            say(p, "Charm slot unlocked.");
        } else if ("soulbinder".equals(data.get(new NamespacedKey(this, "part"), PersistentDataType.STRING))) {
            e.setCancelled(true);
            NamespacedKey bound = new NamespacedKey(this, "bound_uses");
            if (mine.getOrDefault(bound, PersistentDataType.INTEGER, 0) > 0) { say(p, "You are already bound."); return; }
            mine.set(bound, PersistentDataType.INTEGER, 2);
            it.setAmount(it.getAmount() - 1);
        } else if ("dual".equals(data.get(new NamespacedKey(this, "part"), PersistentDataType.STRING))) {
            e.setCancelled(true);
            if (mine.has(dualKey, PersistentDataType.BYTE)) { say(p, "You already have two card slots."); return; }
            mine.set(dualKey, PersistentDataType.BYTE, (byte) 1);
            it.setAmount(it.getAmount() - 1);
            say(p, "Second slot unlocked. Right-click another card. Sneak + left-click swaps cards.");
        } else if (data.has(cardKey, PersistentDataType.STRING)) {
            Card incoming = cardOf(it);
            if (other(p) != null && cardOf(other(p)) == incoming) { e.setCancelled(true); say(p, "That card is already in your other slot."); return; }
            if (mine.has(dualKey, PersistentDataType.BYTE) && other(p) == null && equipped(p) != null && equipped(p) != incoming) {
                e.setCancelled(true);
                mine.set(slotKey, PersistentDataType.BYTE_ARRAY, it.serializeAsBytes());
                it.setAmount(0);
                say(p, incoming.title + " is in your second slot.");
                return;
            }
            e.setCancelled(true);
            Card old = equipped(p);
            ItemStack oldItem = old == null ? null : equippedItem(p);
            mine.set(cardKey, PersistentDataType.STRING, data.get(cardKey, PersistentDataType.STRING));
            if (data.has(upKey, PersistentDataType.BYTE)) mine.set(upKey, PersistentDataType.BYTE, (byte) 1);
            else mine.remove(upKey);
            if (data.has(awakeKey, PersistentDataType.BYTE)) mine.set(awakeKey, PersistentDataType.BYTE, (byte) 1);
            else mine.remove(awakeKey);
            it.setAmount(0);
            if (oldItem != null) give(p, oldItem);
        } else rightClickAbility(e);
    }

    // First ability: right-click with empty hand (on a block), sword, axe, pickaxe or mace
    private void rightClickAbility(PlayerInteractEvent e) {
        if (e.getPlayer().isSneaking() && weaponId(e.getItem()) != null) return;
        Player p = e.getPlayer();
        Card c = equipped(p);
        if (!hasFirst(c) || (p.isSneaking() && (isGear(e.getItem(), "mace") || isGear(e.getItem(), "blade") || isGear(e.getItem(), "biomeaxe") || isGear(e.getItem(), "scythe") || isGear(e.getItem(), "dagger")))) return;
        if (e.getClickedBlock() != null && e.getClickedBlock().getType().isInteractable()) return;
        ItemStack it = e.getItem();
        if (it != null) {
            String n = it.getType().name();
            if (!n.endsWith("_SWORD") && !n.endsWith("_AXE") && !n.endsWith("_PICKAXE") && !n.equals("MACE")) return;
        }
        if (left(p, c.name()) == 0) use(p, false);
    }

    // Upgraded ability: offhand key (F). Sneak + F still swaps hands.
    @EventHandler public void onSwap(PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        if (p.isSneaking()) {
            if (awakened(p)) { e.setCancelled(true); third(p); }
            return;
        }
        if (!upgraded(p) || equipped(p) == Card.ALCHEMIST) return;
        e.setCancelled(true);
        use(p, true);
    }

    @EventHandler public void onCardDeath(PlayerDeathEvent e) {
        Player p = e.getEntity();
        Card c = equipped(p);
        if (c == null) return;
        NamespacedKey bound = new NamespacedKey(this, "bound_uses");
        int saves = p.getPersistentDataContainer().getOrDefault(bound, PersistentDataType.INTEGER, 0);
        if (saves > 0) {
            p.getPersistentDataContainer().set(bound, PersistentDataType.INTEGER, saves - 1);
            say(p, "Your Soulbinder kept your cards. Saves left: " + (saves - 1));
            return;
        }
        e.getDrops().add(equippedItem(p));
        if (other(p) != null) e.getDrops().add(other(p));
        if (p.getPersistentDataContainer().has(dualKey, PersistentDataType.BYTE)) e.getDrops().add(dual());
        p.getPersistentDataContainer().remove(slotKey);
        p.getPersistentDataContainer().remove(dualKey);
        p.getPersistentDataContainer().remove(cardKey);
        p.getPersistentDataContainer().remove(upKey);
                p.getPersistentDataContainer().remove(awakeKey);
    }

    private void use(Player p, boolean ult) {
        Card c = equipped(p);
        if (c == null) { say(p, "Equip a card first: hold it and right-click."); return; }
        if (ult && !upgraded(p)) { say(p, "Upgrade this card first."); return; }
        String key = c.name() + (ult ? "_UP" : "");
        if (left(p, key) > 0) { say(p, "Ready in " + left(p, key) + "s."); return; }
        switch (c) {
            case ALCHEMIST -> say(p, "Alchemist is passive: land 5 hits.");
            case VINDICATOR -> { if (ult) ravager(p); else vexes(p); cool(p, key, c.cooldown); }
            case REVIVE -> {
                if (!ult) say(p, "Revive's normal ability is passive: it saves you from death.");
                else if (helmets(p)) cool(p, key, c.cooldown);
                else say(p, "No one within 10 blocks.");
            }
            case NETHERITE -> {
                if (netherite(p, ult)) cool(p, key, c.cooldown);
                else say(p, ult ? "No one within 8 blocks." : "Look at a player or mob within 10 blocks.");
            }
            case BARRIER -> {
                if (!ult) {
                    if (trap(p)) cool(p, key, c.cooldown); else say(p, "No one within 8 blocks.");
                } else {
                    Block look = p.getTargetBlockExact(30);
                    if (look != null) { pit(look); cool(p, key, 90); }
                    else say(p, "Look at a block to open a pit.");
                }
            }
            default -> {
                if (extra(p, c, ult ? 2 : 1)) cool(p, key, c.cooldown);
                else say(p, "No target in range.");
            }
            case COLLECTOR -> {
                if (ult ? peek(p) : steal(p)) cool(p, key, c.cooldown);
                else say(p, ult ? "Look at a player, mob or container." : "Look at someone holding an item.");
            }
            case LIGHTNING -> {
                if (!ult) say(p, "Lightning's first ability is passive: hit 3 times.");
                else if (bigBolt(p)) cool(p, key, c.cooldown);
                else say(p, "Look at a block within 40 blocks.");
            }
            case HASTE -> {
                if (!ult) say(p, "Haste II is always on while this card is equipped.");
                else { drill(p); cool(p, key, c.cooldown); }
            }
        }
    }

    /* ---------- Haste drill: breaks 3x3 where you look for 10 seconds ---------- */
    private void drill(Player p) {
        ItemStack tool = new ItemStack(Material.NETHERITE_PICKAXE);
        new BukkitRunnable() {
            int runs = 0;
            public void run() {
                if (++runs > 50 || !p.isOnline() || p.isDead()) { cancel(); return; }
                Block hit = p.getTargetBlockExact(5);
                var face = p.getTargetBlockFace(5);
                if (hit == null || face == null) return;
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                    Block x = face.getModY() != 0 ? hit.getRelative(a, 0, b)
                        : face.getModX() != 0 ? hit.getRelative(0, a, b) : hit.getRelative(a, b, 0);
                    if (x.getType().isAir() || x.isLiquid() || x.getType().getHardness() < 0 || x.getState() instanceof TileState) continue;
                    if (new org.bukkit.event.block.BlockBreakEvent(x, p).callEvent()) x.breakNaturally(tool);
                }
                p.playSound(p, Sound.BLOCK_STONE_BREAK, 1, 0.6f);
            }
        }.runTaskTimer(this, 0, 4);
    }

    /* ---------- Alchemist ---------- */
    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onHit(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player p) || !(e.getEntity() instanceof LivingEntity)) return;
        if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        if (equipped(p) != null) progress(p, equipped(p), Kind.HIT);
        if (has(p, Card.LIGHTNING) && zaps.merge(p.getUniqueId(), 1, Integer::sum) >= 3) {
            zaps.remove(p.getUniqueId());
            LivingEntity victim = (LivingEntity) e.getEntity();
            getServer().getScheduler().runTaskLater(this, () -> {
                victim.getWorld().strikeLightningEffect(victim.getLocation());
                victim.damage(5);
            }, 11);
        }
        if (!has(p, Card.ALCHEMIST)) return;
        if (hits.merge(p.getUniqueId(), 1, Integer::sum) < 5) return;
        hits.remove(p.getUniqueId());
        PotionEffectType[] good = { PotionEffectType.SPEED, PotionEffectType.STRENGTH, PotionEffectType.REGENERATION,
            PotionEffectType.RESISTANCE, PotionEffectType.FIRE_RESISTANCE, PotionEffectType.JUMP_BOOST, PotionEffectType.HASTE };
        p.addPotionEffect(new PotionEffect(good[new Random().nextInt(good.length)], 12 * 20, level(p, Card.ALCHEMIST)));
        p.playSound(p, Sound.BLOCK_BREWING_STAND_BREW, 1, 1.4f);
    }

    /* ---------- Lightning: breaks stone and wood, then storms for 6 seconds ---------- */
    private boolean bigBolt(Player p) {
        Block hit = p.getTargetBlockExact(40);
        if (hit == null) return false;
        for (int x = -4; x <= 4; x++) for (int y = -4; y <= 4; y++) for (int z = -4; z <= 4; z++) {
            if (x * x + y * y + z * z > 18) continue;
            Block b = hit.getRelative(x, y, z);
            Material m = b.getType();
            boolean breakable = Tag.BASE_STONE_OVERWORLD.isTagged(m) || Tag.STONE_BRICKS.isTagged(m)
                || m == Material.COBBLESTONE || Tag.LOGS.isTagged(m) || Tag.PLANKS.isTagged(m)
                || Tag.WOODEN_STAIRS.isTagged(m) || Tag.WOODEN_SLABS.isTagged(m) || Tag.WOODEN_FENCES.isTagged(m);
            if (breakable && new org.bukkit.event.block.BlockBreakEvent(b, p).callEvent()) b.breakNaturally();
        }
        Location at = hit.getLocation().add(0.5, 1, 0.5);
        new BukkitRunnable() {
            int strikes = 0;
            public void run() {
                if (++strikes > 6) { cancel(); return; }
                for (int i = -1; i <= 1; i++) at.getWorld().strikeLightningEffect(at.clone().add(i * 1.5, 0, 0));
                for (Entity x : at.getWorld().getNearbyEntities(at, 4, 4, 4))
                    if (x instanceof LivingEntity le && !x.equals(p)) le.damage(5);
            }
        }.runTaskTimer(this, 0, 20);
        return true;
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
        if (!(e.getEntity() instanceof Player p) || !has(p, Card.REVIVE) || e.getFinalDamage() < p.getHealth()) return;
        if (e.getCause() == EntityDamageEvent.DamageCause.VOID || e.getCause() == EntityDamageEvent.DamageCause.KILL) return;
        var inv = p.getInventory();
        if (inv.getItemInMainHand().getType() == Material.TOTEM_OF_UNDYING || inv.getItemInOffHand().getType() == Material.TOTEM_OF_UNDYING) return;
        String key = p.getUniqueId() + "totem";
        if (cooldowns.getOrDefault(key, 0L) > System.currentTimeMillis()) return;
        cooldowns.put(key, System.currentTimeMillis() + 120_000);
        e.setCancelled(true);
        progress(p, Card.REVIVE, Kind.SAVE);
        p.setHealth(Math.min(12, p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue()));
        p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 200, 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 200, 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 200, 0));
        p.playEffect(EntityEffect.TOTEM_RESURRECT);
    }

    private boolean helmets(Player p) {
        List<LivingEntity> targets = nearby(p, 10);
        for (LivingEntity x : targets) {
            if (x instanceof Mob m) {
                ItemStack old = m.getEquipment().getHelmet();
                m.getEquipment().setHelmet(null);
                later(15, () -> m.getEquipment().setHelmet(old));
                new BukkitRunnable() {
                    int time = 0;
                    public void run() {
                        if (++time > 15 || !m.isValid()) { cancel(); return; }
                        m.damage(1, p);
                    }
                }.runTaskTimer(this, 20, 20);
                continue;
            }
            Player t = (Player) x;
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
        List<LivingEntity> targets;
        if (up) targets = nearby(p, 5).stream().limit(3).toList();
        else {
            Entity x = p.getTargetEntity(10);
            targets = x != null && nearby(p, 12).contains(x) ? List.of((LivingEntity) x) : List.of();
        }
        for (LivingEntity target : targets) {
            if (target instanceof Mob m) {
                ItemStack[] old = m.getEquipment().getArmorContents();
                m.getEquipment().setArmorContents(new ItemStack[4]);
                later(6, () -> m.getEquipment().setArmorContents(old));
                continue;
            }
            Player t = (Player) target;
            t.closeInventory();
            strip(t);
            List<ItemStack> items = new ArrayList<>(Arrays.asList(t.getInventory().getStorageContents()));
            Collections.shuffle(items.subList(0, 9));
            t.getInventory().setStorageContents(items.toArray(new ItemStack[0]));
            stripped.put(t.getUniqueId(), System.currentTimeMillis() + 6000);
            t.playSound(t, Sound.ITEM_SHIELD_BREAK, 1, 0.6f);
        }
        return !targets.isEmpty();
    }

    /* ---------- Barrier ---------- */
    private boolean trap(Player p) {
        Chunk chunk = p.getLocation().getChunk();
        List<Player> victims = p.getWorld().getPlayers().stream()
            .filter(o -> !o.equals(p) && o.getGameMode() != GameMode.SPECTATOR && o.getLocation().getChunk().equals(chunk)).toList();
        boolean mobs = Arrays.stream(chunk.getEntities()).anyMatch(x -> x instanceof Mob);
        if ((victims.isEmpty() && !mobs) || walls.containsKey(p.getUniqueId())) return false;
        int base = p.getLocation().getBlockY();
        Set<Block> built = new HashSet<>();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = base - 3; y <= base + 8; y++) {
            if (x != 0 && x != 15 && z != 0 && z != 15 && y != base + 8) continue;
            if (y < chunk.getWorld().getMinHeight() || y >= chunk.getWorld().getMaxHeight()) continue;
            Block b = chunk.getBlock(x, y, z);
            if (b.getType().isAir()) { b.setType(Material.BARRIER, false); built.add(b); cages.add(b); }
        }
        walls.put(p.getUniqueId(), built);
        victims.forEach(v -> trapped.add(v.getUniqueId()));
        later(10, () -> {
            built.forEach(b -> { if (b.getType() == Material.BARRIER) b.setType(Material.AIR, false); cages.remove(b); });
            walls.remove(p.getUniqueId());
            victims.forEach(v -> trapped.remove(v.getUniqueId()));
        });
        say(p, "Chunk sealed. Face your wall and tap sneak to step through.");
        return true;
    }

    // The owner can step through their own wall
    @EventHandler public void onSneak(PlayerToggleSneakEvent e) {
        Player p = e.getPlayer();
        Set<Block> mine = walls.get(p.getUniqueId());
        if (!e.isSneaking() || mine == null) return;
        Vector d = p.getLocation().getDirection().setY(0);
        if (d.lengthSquared() < 0.01) return;
        d.normalize();
        if (!mine.contains(p.getLocation().add(d).getBlock())) return;
        Location out = p.getLocation().add(d.multiply(2.2));
        if (out.getBlock().isPassable() && out.clone().add(0, 1, 0).getBlock().isPassable()) p.teleport(out);
    }

    @EventHandler public void onTeleport(PlayerTeleportEvent e) {
        var cause = e.getCause();
        if (cause != PlayerTeleportEvent.TeleportCause.ENDER_PEARL && cause != PlayerTeleportEvent.TeleportCause.CONSUMABLE_EFFECT) return;
        if (trapped.contains(e.getPlayer().getUniqueId())) e.setCancelled(true);
    }

    // Temporary 7x7 pit, 10 deep. Blocks return after 15 seconds.
    private final List<List<org.bukkit.block.BlockState>> pits = new ArrayList<>();

    private void pit(Block center) {
        List<org.bukkit.block.BlockState> saved = new ArrayList<>();
        for (int y = 0; y > -10; y--) for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            Block b = center.getRelative(x, y, z);
            if (b.getType().isAir() || b.getType() == Material.BEDROCK || b.getType() == Material.END_PORTAL_FRAME
                    || b.getState() instanceof TileState) continue;
            saved.add(b.getState());
            b.setType(Material.AIR, false);
        }
        pits.add(saved);
        later(15, () -> {
            if (!pits.remove(saved)) return;
            Location mid = center.getLocation().add(0.5, -4.5, 0.5);
            for (Entity x : center.getWorld().getNearbyEntities(mid, 3.5, 5.5, 3.5))
                if (x instanceof LivingEntity) { Location up = x.getLocation(); up.setY(center.getY() + 1); x.teleport(up); }
            saved.forEach(st -> st.update(true, false));
        });
    }

    /* ---------- charms: up to three slots ---------- */
    private record Charm(String name, String lore, PotionEffectType effect, int level, Material ingredient) {}

    private static final Map<String, Charm> CHARMS = moreCharms(Map.of(
        "swiftcharm", new Charm("Swift Charm", "Speed while slotted", PotionEffectType.SPEED, 0, Material.SUGAR),
        "powercharm", new Charm("Power Charm", "Strength while slotted", PotionEffectType.STRENGTH, 0, Material.BLAZE_ROD),
        "stonecharm", new Charm("Stone Charm", "Resistance while slotted", PotionEffectType.RESISTANCE, 0, Material.IRON_BLOCK),
        "embercharm", new Charm("Ember Charm", "Fire resistance while slotted", PotionEffectType.FIRE_RESISTANCE, 0, Material.MAGMA_CREAM),
        "owlcharm", new Charm("Owl Charm", "Night vision while slotted", PotionEffectType.NIGHT_VISION, 0, Material.GOLDEN_CARROT),
        "heartcharm", new Charm("Heart Charm", "Four extra hearts while slotted", PotionEffectType.HEALTH_BOOST, 1, Material.GOLDEN_APPLE),
        "cloudcharm", new Charm("Cloud Charm", "No fall damage while slotted", null, 0, Material.FEATHER),
        "luckcharm", new Charm("Lucky Charm", "Luck while slotted", PotionEffectType.LUCK, 0, Material.EMERALD),
        "tidecharm", new Charm("Tide Charm", "Water breathing while slotted", PotionEffectType.WATER_BREATHING, 0, Material.NAUTILUS_SHELL),
        "vampcharm", new Charm("Vampire Charm", "Melee hits heal you while slotted", null, 0, Material.FERMENTED_SPIDER_EYE)));

    private static Map<String, Charm> moreCharms(Map<String, Charm> base) {
        Map<String, Charm> all = new LinkedHashMap<>(base);
        all.put("minecharm", new Charm("Miner's Charm", "Haste while slotted", PotionEffectType.HASTE, 1, Material.REDSTONE_BLOCK));
        all.put("leapcharm", new Charm("Rabbit Charm", "Higher jumps while slotted", PotionEffectType.JUMP_BOOST, 1, Material.RABBIT_FOOT));
        all.put("lifecharm", new Charm("Life Charm", "Regeneration while slotted", PotionEffectType.REGENERATION, 0, Material.GHAST_TEAR));
        all.put("seacharm", new Charm("Sea Charm", "Fast swimming while slotted", PotionEffectType.DOLPHINS_GRACE, 0, Material.HEART_OF_THE_SEA));
        all.put("feastcharm", new Charm("Feast Charm", "Never get hungry while slotted", PotionEffectType.SATURATION, 0, Material.COOKED_BEEF));
        all.put("spikecharm", new Charm("Thorn Charm", "Attackers take damage", null, 0, Material.CACTUS));
        return all;
    }

    private static final int[] CHARM_SLOTS = {3, 4, 5};
    private final Set<Inventory> charmMenus = new HashSet<>();

    private NamespacedKey charmKey(int n) { return new NamespacedKey(this, "charm_slot" + (n == 0 ? "" : n + 1)); }

    private int charmSlots(Player p) {
        return p.getPersistentDataContainer().getOrDefault(new NamespacedKey(this, "charm_slots"), PersistentDataType.INTEGER, 1);
    }

    private ItemStack charm(String id) {
        Charm c = CHARMS.get(id);
        return item(c.name(), id, new NamespacedKey(this, "part"), id, c.lore(), "Right-click to slot it");
    }

    private String charmId(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        String id = it.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(this, "part"), PersistentDataType.STRING);
        return id != null && CHARMS.containsKey(id) ? id : null;
    }

    private ItemStack slotted(Player p, int n) {
        byte[] b = p.getPersistentDataContainer().get(charmKey(n), PersistentDataType.BYTE_ARRAY);
        return b == null ? null : ItemStack.deserializeBytes(b);
    }

    private boolean wears(Player p, String id) {
        for (int n = 0; n < 3; n++) if (id.equals(charmId(slotted(p, n)))) return true;
        return false;
    }

    private void slotCharm(Player p, ItemStack it) {
        if (wears(p, charmId(it))) { say(p, "You already have that charm slotted."); return; }
        for (int n = 0; n < charmSlots(p); n++) {
            if (slotted(p, n) != null) continue;
            p.getPersistentDataContainer().set(charmKey(n), PersistentDataType.BYTE_ARRAY, it.asOne().serializeAsBytes());
            it.setAmount(it.getAmount() - 1);
            say(p, "Charm slotted.");
            return;
        }
        say(p, "Your charm slots are full. Use /card charm to swap.");
    }

    private void charmTick(Player p) {
        for (int n = 0; n < 3; n++) {
            String id = charmId(slotted(p, n));
            if (id == null) continue;
            Charm c = CHARMS.get(id);
            if (c.effect() != null) effect(p, c.effect(), c.effect() == PotionEffectType.NIGHT_VISION ? 15 : 2, c.level() + 1);
        }
    }

    private void openCharmSlot(Player p) {
        Inventory inv = Bukkit.createInventory(null, 9, Component.text("Charm Slots"));
        for (int i = 0; i < 9; i++) inv.setItem(i, button(Material.GRAY_STAINED_GLASS_PANE, " "));
        for (int n = 0; n < 3; n++) {
            if (n >= charmSlots(p)) { inv.setItem(CHARM_SLOTS[n], button(Material.RED_STAINED_GLASS_PANE, "Locked: use a Charm Pouch")); continue; }
            inv.setItem(CHARM_SLOTS[n], slotted(p, n));
            p.getPersistentDataContainer().remove(charmKey(n));
        }
        charmMenus.add(inv);
        p.openInventory(inv);
    }

    private boolean openSlot(Player p, int raw) { return raw >= 3 && raw < 3 + charmSlots(p); }

    @EventHandler public void onCharmClick(org.bukkit.event.inventory.InventoryClickEvent e) {
        if (!charmMenus.contains(e.getView().getTopInventory()) || !(e.getWhoClicked() instanceof Player p)) return;
        int raw = e.getRawSlot();
        if (e.getClick() == org.bukkit.event.inventory.ClickType.DOUBLE_CLICK || (raw >= 0 && raw < 9 && !openSlot(p, raw))) e.setCancelled(true);
    }

    @EventHandler public void onCharmDrag(org.bukkit.event.inventory.InventoryDragEvent e) {
        if (charmMenus.contains(e.getView().getTopInventory()) && e.getWhoClicked() instanceof Player p
                && e.getRawSlots().stream().anyMatch(i -> i < 9 && !openSlot(p, i))) e.setCancelled(true);
    }

    @EventHandler public void onCharmClose(org.bukkit.event.inventory.InventoryCloseEvent e) {
        if (!charmMenus.remove(e.getInventory()) || !(e.getPlayer() instanceof Player p)) return;
        for (int n = 0; n < charmSlots(p); n++) {
            ItemStack it = e.getInventory().getItem(CHARM_SLOTS[n]);
            if (it == null) continue;
            if (charmId(it) != null && !wears(p, charmId(it))) {
                p.getPersistentDataContainer().set(charmKey(n), PersistentDataType.BYTE_ARRAY, it.asOne().serializeAsBytes());
                if (it.getAmount() > 1) give(p, it.asQuantity(it.getAmount() - 1));
            } else give(p, it);
        }
    }

    @EventHandler public void onCharmFall(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && e.getCause() == EntityDamageEvent.DamageCause.FALL && wears(p, "cloudcharm"))
            e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true) public void onCharmHit(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Player p && e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK && wears(p, "vampcharm"))
            heal(p, 1);
    }

    @EventHandler public void onCharmDeath(PlayerDeathEvent e) {
        Player p = e.getEntity();
        if (e.getKeepInventory()) return;
        for (int n = 0; n < 3; n++) {
            ItemStack it = slotted(p, n);
            if (it == null) continue;
            e.getDrops().add(it);
            p.getPersistentDataContainer().remove(charmKey(n));
        }
    }

    /* ---------- new materials ---------- */
    private ItemStack cardIngot() { return part("Card Ingot", "cardingot", "Forged for the Card Blade"); }
    private ItemStack hilt() { return part("Card Hilt", "hilt", "The grip of the Card Blade"); }
    private ItemStack pouch() { return part("Charm Pouch", "pouch", "Right-click for another charm slot (max 3)"); }

    /* ---------- Card Blade ---------- */
    private ItemStack blade() {
        ItemStack it = gear(Material.NETHERITE_SWORD, "Card Blade", "blade", "Sneak + right-click:");
        it.addUnsafeEnchantment(Enchantment.SHARPNESS, 6);
        ItemMeta m = it.getItemMeta();
        m.setItemModel(new NamespacedKey("cards", "blade"));
        m.lore(List.of(line("Sneak + right-click:", NamedTextColor.GRAY),
            line("▸ Ahead: Dash Slash (15s)", NamedTextColor.AQUA), line("▸ Look down: Shockwave (25s)", NamedTextColor.AQUA),
            line("▸ Look up: Card Storm (45s)", NamedTextColor.AQUA), line("Hits heal and speed up cards, once per 3s", NamedTextColor.GRAY), line("ONE OF A KIND", NamedTextColor.RED)));
        it.setItemMeta(m);
        return it;
    }

    private boolean ready(Player p, String move, int seconds) {
        String key = p.getUniqueId() + "blade_" + move;
        long left = cooldowns.getOrDefault(key, 0L) - System.currentTimeMillis();
        if (left > 0) { say(p, "Ready in " + (left + 999) / 1000 + "s."); return false; }
        cooldowns.put(key, System.currentTimeMillis() + seconds * 1000L);
        return true;
    }

    private void bladeAbility(Player p) {
        float pitch = p.getLocation().getPitch();
        if (pitch > 55) {
            if (!ready(p, "shock", 25)) return;
            for (LivingEntity t : nearby(p, 7)) { t.damage(12, p); t.setVelocity(new Vector(0, 1.1, 0)); }
            p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation(), 150, 4, 0.2, 4, 0.05);
        } else if (pitch < -55) {
            if (!ready(p, "storm", 45)) return;
            repeat(p, 6, 20, () -> nearby(p, 10).forEach(t -> { t.getWorld().strikeLightningEffect(t.getLocation()); t.damage(6, p); }));
        } else {
            if (!ready(p, "dash", 15)) return;
            p.setVelocity(p.getLocation().getDirection().multiply(1.8).setY(0.3));
            Set<LivingEntity> struck = new HashSet<>();
            repeat(p, 6, 2, () -> nearby(p, 3).forEach(t -> { if (struck.add(t)) t.damage(14, p); }));
        }
        p.playSound(p, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1, 0.7f);
    }

    @EventHandler public void onBladeUse(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (e.getHand() == EquipmentSlot.HAND && p.isSneaking() && isGear(e.getItem(), "blade")
                && (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK)) bladeAbility(p);
    }

    @EventHandler public void onBladeUseOn(PlayerInteractEntityEvent e) {
        Player p = e.getPlayer();
        if (e.getHand() == EquipmentSlot.HAND && p.isSneaking() && isGear(p.getInventory().getItemInMainHand(), "blade")) bladeAbility(p);
    }

    private final Map<UUID, Long> bladeProc = new HashMap<>();

    @EventHandler(ignoreCancelled = true) public void onBlade(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player p) || e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK
                || !isGear(p.getInventory().getItemInMainHand(), "blade")
                || bladeProc.getOrDefault(p.getUniqueId(), 0L) > System.currentTimeMillis()) return;
        bladeProc.put(p.getUniqueId(), System.currentTimeMillis() + 3000);
        heal(p, 2);
        String own = p.getUniqueId().toString();
        cooldowns.replaceAll((k, v) -> k.startsWith(own) && !k.contains("blade_") && !k.endsWith("totem") ? v - 1000 : v);
    }

    /* ---------- Biome Axe: one power per kind of biome ---------- */
    private ItemStack biomeAxe() {
        ItemStack it = gear(Material.NETHERITE_AXE, "Biome Axe", "biomeaxe", "Sneak + right-click:");
        it.addUnsafeEnchantment(Enchantment.SHARPNESS, 5);
        ItemMeta m = it.getItemMeta();
        m.setItemModel(new NamespacedKey("cards", "biomeaxe"));
        m.lore(List.of(line("Sneak + right-click (20s):", NamedTextColor.GRAY),
            line("▸ Cold: Blizzard", NamedTextColor.AQUA), line("▸ Water: Tidal Wave", NamedTextColor.BLUE),
            line("▸ Hot or Nether: Inferno", NamedTextColor.RED), line("▸ Forest or swamp: Overgrowth", NamedTextColor.GREEN),
            line("▸ Anywhere else: Earthquake", NamedTextColor.GOLD), line("ONE OF A KIND", NamedTextColor.RED)));
        it.setItemMeta(m);
        return it;
    }

    private boolean matches(String biome, String... words) {
        return Arrays.stream(words).anyMatch(biome::contains);
    }

    private void biomePower(Player p) {
        String key = p.getUniqueId() + "biomeaxe";
        long left = cooldowns.getOrDefault(key, 0L) - System.currentTimeMillis();
        if (left > 0) { say(p, "Ready in " + (left + 999) / 1000 + "s."); return; }
        cooldowns.put(key, System.currentTimeMillis() + 20_000);
        String biome = p.getLocation().getBlock().getBiome().getKey().getKey();
        if (matches(biome, "snowy", "frozen", "ice", "jagged_peaks", "grove")) {
            say(p, "Blizzard!");
            repeat(p, 8, 20, () -> nearby(p, 8).forEach(t -> {
                effect(t, PotionEffectType.SLOWNESS, 2, 4); t.setFreezeTicks(200); t.damage(3, p);
            }));
        } else if (matches(biome, "ocean", "river", "beach")) {
            say(p, "Tidal Wave!");
            nearby(p, 9).forEach(t -> {
                t.damage(10, p);
                t.setVelocity(toward(p.getLocation(), t.getLocation(), 1.8).setY(0.7));
            });
            effect(p, PotionEffectType.DOLPHINS_GRACE, 15, 2);
            effect(p, PotionEffectType.WATER_BREATHING, 15, 1);
        } else if (matches(biome, "desert", "badlands", "savanna", "nether", "crimson", "warped", "soul_sand", "basalt")) {
            say(p, "Inferno!");
            effect(p, PotionEffectType.FIRE_RESISTANCE, 12, 1);
            repeat(p, 6, 20, () -> nearby(p, 8).forEach(t -> { t.setFireTicks(80); t.damage(3, p); }));
            p.getWorld().spawnParticle(Particle.FLAME, p.getLocation(), 200, 4, 0.5, 4, 0.02);
        } else if (matches(biome, "forest", "jungle", "taiga", "swamp")) {
            say(p, "Overgrowth!");
            nearby(p, 8).forEach(t -> {
                t.damage(6, p);
                effect(t, PotionEffectType.SLOWNESS, 6, 7);
                effect(t, PotionEffectType.POISON, 8, 2);
            });
            effect(p, PotionEffectType.REGENERATION, 8, 3);
        } else {
            say(p, "Earthquake!");
            nearby(p, 9).forEach(t -> { t.damage(12, p); t.setVelocity(new Vector(0, 1.1, 0)); });
            effect(p, PotionEffectType.RESISTANCE, 8, 2);
        }
        p.playSound(p, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1, 0.5f);
    }

    @EventHandler public void onAxeUse(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (e.getHand() == EquipmentSlot.HAND && p.isSneaking() && isGear(e.getItem(), "biomeaxe")
                && (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK)) {
            e.setCancelled(true);
            biomePower(p);
        }
    }

    @EventHandler public void onAxeUseOn(PlayerInteractEntityEvent e) {
        Player p = e.getPlayer();
        if (e.getHand() == EquipmentSlot.HAND && p.isSneaking() && isGear(p.getInventory().getItemInMainHand(), "biomeaxe")) biomePower(p);
    }

    /* ---------- Soul Scythe and Shadow Dagger ---------- */
    private ItemStack weapon(Material type, String name, String id, int sharpness, String ability) {
        ItemStack it = gear(type, name, id, "Sneak + right-click:");
        it.addUnsafeEnchantment(Enchantment.SHARPNESS, sharpness);
        ItemMeta m = it.getItemMeta();
        m.setItemModel(new NamespacedKey("cards", id));
        List<Component> lore = new ArrayList<>(List.of(line("Sneak + right-click:", NamedTextColor.GRAY), line("▸ Ahead: " + ability, NamedTextColor.AQUA)));
        lore.addAll(altLore(id));
        lore.add(line("ONE OF A KIND", NamedTextColor.RED));
        m.lore(lore);
        it.setItemMeta(m);
        return it;
    }

    private ItemStack scythe() { return weapon(Material.NETHERITE_HOE, "Soul Scythe", "scythe", 8, "Soul Reap: hit all nearby and heal (20s)"); }
    private ItemStack dagger() { return weapon(Material.NETHERITE_SWORD, "Shadow Dagger", "dagger", 4, "Shadow Step: strike from behind (18s)"); }

    private void weaponPower(Player p, ItemStack held) {
        boolean reap = isGear(held, "scythe");
        if (!reap && !isGear(held, "dagger")) return;
        if (altPower(p, weaponId(held))) return;
        String key = p.getUniqueId() + (reap ? "scythe" : "dagger");
        long left = cooldowns.getOrDefault(key, 0L) - System.currentTimeMillis();
        if (left > 0) { say(p, "Ready in " + (left + 999) / 1000 + "s."); return; }
        if (reap) {
            List<LivingEntity> targets = nearby(p, 6);
            if (targets.isEmpty()) { say(p, "No one in range."); return; }
            targets.forEach(t -> {
                t.damage(10, p);
                effect(t, PotionEffectType.WITHER, 6, 2);
                heal(p, 3);
            });
            p.getWorld().spawnParticle(Particle.SOUL, p.getLocation().add(0, 1, 0), 120, 3, 0.5, 3, 0.05);
        } else {
            if (!(p.getTargetEntity(14) instanceof LivingEntity t)) { say(p, "Look at a target within 14 blocks."); return; }
            Location behind = t.getLocation().subtract(t.getLocation().getDirection().setY(0).normalize());
            if (behind.getBlock().isPassable()) p.teleport(behind);
            t.damage(14, p);
            effect(t, PotionEffectType.BLINDNESS, 6, 1);
            effect(p, PotionEffectType.INVISIBILITY, 6, 1);
        }
        cooldowns.put(key, System.currentTimeMillis() + (reap ? 20_000 : 18_000));
        p.playSound(p, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1, 0.6f);
    }

    @EventHandler public void onWeaponUse(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (e.getHand() != EquipmentSlot.HAND || !p.isSneaking()
                || (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK)) return;
        if (isGear(e.getItem(), "scythe") || isGear(e.getItem(), "dagger")) {
            e.setCancelled(true);
            weaponPower(p, e.getItem());
        }
    }

    @EventHandler public void onWeaponUseOn(PlayerInteractEntityEvent e) {
        Player p = e.getPlayer();
        if (e.getHand() == EquipmentSlot.HAND && p.isSneaking()) weaponPower(p, p.getInventory().getItemInMainHand());
    }

    /* ---------- weapons are single use and made by ritual ---------- */
    private static final int RITUAL_SECONDS = 20 * 60;
    private static final long RITUAL_COOLDOWN = 2 * 60 * 60 * 1000L;
    private org.bukkit.boss.BossBar ritualBar;

    private ItemStack weaponFor(String id) {
        return switch (id) {
            case "mace" -> mace();
            case "blade" -> blade();
            case "biomeaxe" -> biomeAxe();
            case "scythe" -> scythe();
            case "dagger" -> dagger();
            case "hammer" -> hammer();
            case "dragonfall" -> dragonfall();
            default -> null;
        };
    }

    private void runRitual() {
        World w = getServer().getWorld(getConfig().getString("ritual.world", ""));
        if (w == null) return;
        int x = getConfig().getInt("ritual.x"), y = getConfig().getInt("ritual.y"), z = getConfig().getInt("ritual.z");
        String id = getConfig().getString("ritual.weapon");
        ritualBar = Bukkit.createBossBar("Weapon ritual", org.bukkit.boss.BarColor.PURPLE, org.bukkit.boss.BarStyle.SEGMENTED_20);
        new BukkitRunnable() {
            public void run() {
                int left = getConfig().getInt("ritual.left") - 1;
                Location at = new Location(w, x + 0.5, y + 1.2, z + 0.5);
                boolean loaded = w.isChunkLoaded(x >> 4, z >> 4);
                if (loaded && w.getBlockAt(x, y, z).getType() != Material.CRAFTING_TABLE) {
                    for (Object o : getConfig().getList("ritual.items", List.of())) if (o instanceof ItemStack it) w.dropItemNaturally(at, it);
                    Bukkit.broadcast(Component.text("The weapon ritual was broken!", NamedTextColor.RED));
                    end(false);
                    return;
                }
                if (left <= 0) {
                    var drop = w.dropItem(at, weaponFor(id));
                    getConfig().set("forged." + id, "forged");
                    for (Object o : getConfig().getList("ritual.items", List.of()))
                        if (o instanceof ItemStack used && weaponId(used) != null) {
                            getConfig().set("forged." + weaponId(used), "consumed");
                            getConfig().set("holder." + weaponId(used), null);
                        }
                    drop.setUnlimitedLifetime(true);
                    drop.setInvulnerable(true);
                    w.strikeLightningEffect(at);
                    Bukkit.broadcast(Component.text("The weapon ritual is complete!", NamedTextColor.GOLD));
                    end(true);
                    return;
                }
                getConfig().set("ritual.left", left);
                if (left % 30 == 0) saveConfig();
                ritualBar.setTitle("Weapon ritual " + left / 60 + ":" + String.format("%02d", left % 60));
                ritualBar.setProgress(Math.min(1, left / (double) RITUAL_SECONDS));
                ritualBar.removeAll();
                for (Player p : w.getPlayers()) if (p.getLocation().distanceSquared(at) < 48 * 48) ritualBar.addPlayer(p);
                if (loaded) w.spawnParticle(Particle.END_ROD, at, 30, 1.5, 1, 1.5, 0.02);
            }
            private void end(boolean finished) {
                ritualBar.removeAll();
                ritualBar = null;
                getConfig().set("ritual", null);
                if (finished) getConfig().set("ritual_next", System.currentTimeMillis() + RITUAL_COOLDOWN);
                saveConfig();
                cancel();
            }
        }.runTaskTimer(this, 20, 20);
    }

    /* ---------- legendary weapons: one of each, and they grow with kills ---------- */
    private static final String[] WEAPONS = {"mace", "blade", "biomeaxe", "scythe", "dagger", "hammer", "dragonfall"};

    private String weaponId(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        String id = it.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(this, "gear"), PersistentDataType.STRING);
        return id != null && Arrays.asList(WEAPONS).contains(id) ? id : null;
    }

    private String rank(int points) { return points >= 50 ? "Mythic" : points >= 25 ? "Legendary" : points >= 10 ? "Seasoned" : "New"; }

    private int points(ItemStack it) {
        return it.getItemMeta().getPersistentDataContainer().getOrDefault(new NamespacedKey(this, "points"), PersistentDataType.INTEGER, 0);
    }

    // Remember who last carried each weapon; Mythic weapons glow with particles
    private void weaponTick(Player p) {
        for (ItemStack it : p.getInventory().getContents()) {
            String id = weaponId(it);
            if (id == null) continue;
            String path = "holder." + id;
            String now = p.getName() + "|" + rank(points(it));
            if (!now.equals(getConfig().getString(path))) { getConfig().set(path, now); saveConfig(); }
        }
        ItemStack held = p.getInventory().getItemInMainHand();
        if (weaponId(held) != null && points(held) >= 50)
            p.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, p.getLocation().add(0, 1, 0), 4, 0.4, 0.6, 0.4, 0.01);
    }

    // A mob is worth 1 point and a player 5. Ranks add Sharpness.
    @EventHandler public void onWeaponKill(EntityDeathEvent e) {
        LivingEntity dead = e.getEntity();
        Player p = dead.getKiller();
        if (p == null || p.equals(dead) || dead.getScoreboardTags().contains("card_dummy")
                || dead.getPersistentDataContainer().has(minionKey, PersistentDataType.STRING)) return;
        ItemStack it = p.getInventory().getItemInMainHand();
        if (weaponId(it) == null) return;
        int before = points(it);
        int after = before + (dead instanceof Player ? 5 : 1);
        ItemMeta m = it.getItemMeta();
        m.getPersistentDataContainer().set(new NamespacedKey(this, "points"), PersistentDataType.INTEGER, after);
        List<Component> lore = new ArrayList<>(m.hasLore() ? m.lore() : List.of());
        lore.removeIf(c -> net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(c).startsWith("Rank:")
            || net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(c).startsWith("Last victim:"));
        lore.add(line("Rank: " + rank(after) + " (" + after + " points)", NamedTextColor.GOLD));
        if (dead instanceof Player victim) lore.add(line("Last victim: " + victim.getName(), NamedTextColor.DARK_RED));
        m.lore(lore);
        if (!rank(before).equals(rank(after))) {
            m.addEnchant(Enchantment.SHARPNESS, m.getEnchantLevel(Enchantment.SHARPNESS) + 1, true);
            Bukkit.broadcast(Component.text(p.getName() + "'s weapon is now " + rank(after) + "!", NamedTextColor.GOLD));
        }
        it.setItemMeta(m);
    }

    @EventHandler public void onWeaponDrop(ItemSpawnEvent e) {
        if (weaponId(e.getEntity().getItemStack()) == null) return;
        e.getEntity().setUnlimitedLifetime(true);
        e.getEntity().setInvulnerable(true);
    }

    private void legends(CommandSender to) {
        to.sendMessage(title("✦ Legendary Weapons", NamedTextColor.GOLD));
        for (String id : WEAPONS) {
            String name = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(weaponFor(id).getItemMeta().displayName());
            String holder = getConfig().getString("holder." + id);
            String status = id.equals(getConfig().getString("ritual.weapon")) ? "being forged now"
                : "consumed".equals(getConfig().getString("forged." + id)) ? "consumed to forge Dragonfall"
                : holder != null ? "last held by " + holder.split("\\|")[0] + " (" + holder.split("\\|")[1] + ")"
                : getConfig().contains("forged." + id) ? "forged, not picked up" : "not yet forged";
            to.sendMessage(line("  " + name + ": " + status, NamedTextColor.AQUA));
        }
    }

    /* ---------- Royal Flush armor: plain diamond look, full set bonus ---------- */
    private static final Material[] ROYAL = {Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE, Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS};

    private ItemStack royal(Material type) {
        String piece = type.name().substring(type.name().indexOf('_') + 1).toLowerCase();
        return gear(type, "Royal Flush " + piece, "royal", "Full set: Speed, Resistance, 25% shorter card cooldowns");
    }

    private boolean royalSet(Player p) {
        return Arrays.stream(p.getInventory().getArmorContents()).filter(a -> isGear(a, "royal")).count() == 4;
    }

    private void royalTick(Player p) {
        if (!royalSet(p)) return;
        effect(p, PotionEffectType.SPEED, 2, 1);
        effect(p, PotionEffectType.RESISTANCE, 2, 1);
    }

    /* ---------- The Void Dealer: takes the Ender Dragon's place ---------- */
    private int voidTicks;
    private boolean revamping;

    private WitherSkeleton voidBoss(World w) {
        return w.getEntitiesByClass(WitherSkeleton.class).stream()
            .filter(x -> x.getScoreboardTags().contains("void_dealer") && !x.getScoreboardTags().contains("void_summoned") && !x.isDead()).findFirst().orElse(null);
    }

    // Runs every second. The real dragon is parked out of reach until the Void Dealer dies,
    // so the exit portal, egg and gateway still work as normal.
    private void endTick() {
        for (World w : getServer().getWorlds()) {
            if (w.getEnvironment() != World.Environment.THE_END) continue;
            List<Player> near = w.getPlayers().stream().filter(p -> p.getGameMode() != GameMode.SPECTATOR
                && Math.hypot(p.getLocation().getX(), p.getLocation().getZ()) < 150).toList();
            if (near.isEmpty() || !w.isChunkLoaded(0, 0) || !w.getChunkAt(0, 0).isEntitiesLoaded()) continue;
            if (!getConfig().getBoolean("end_revamped." + w.getName()) && !revamping) revampEnd(w);
            for (Player p : near) w.spawnParticle(Particle.REVERSE_PORTAL, p.getLocation().add(0, 2, 0), 40, 8, 4, 8, 0.02);
            var dragons = w.getEntitiesByClass(EnderDragon.class);
            if (dragons.isEmpty()) continue;
            EnderDragon dragon = dragons.iterator().next();
            if (dragon.getHealth() <= 0) continue;
            dragon.setAI(false);
            dragon.setInvulnerable(true);
            dragon.setSilent(true);
            dragon.teleport(new Location(w, 0, 250, 0));
            var battle = w.getEnderDragonBattle();
            if (battle != null) battle.getBossBar().setVisible(false);
            WitherSkeleton boss = voidBoss(w);
            if (boss == null) spawnVoidBoss(new Location(w, 8.5, w.getHighestBlockYAt(8, 8) + 1, 8.5));
        }
    }

    private WitherSkeleton spawnVoidBoss(Location at) {
        World w = at.getWorld();
        WitherSkeleton boss = w.spawn(at, WitherSkeleton.class, x -> {
            x.addScoreboardTag("void_dealer");
            x.customName(Component.text("The Void Dealer", NamedTextColor.DARK_PURPLE));
            x.setCustomNameVisible(true);
            x.setRemoveWhenFarAway(false);
            x.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).setBaseValue(1024);
            x.setHealth(1024);
            x.getAttribute(org.bukkit.attribute.Attribute.SCALE).setBaseValue(3);
            x.setInvisible(true);
            x.getAttribute(org.bukkit.attribute.Attribute.ATTACK_DAMAGE).setBaseValue(18);
            x.getAttribute(org.bukkit.attribute.Attribute.KNOCKBACK_RESISTANCE).setBaseValue(1);
            x.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, PotionEffect.INFINITE_DURATION, 1));
            x.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, PotionEffect.INFINITE_DURATION, 1));
            x.getEquipment().clear();
        });
        voidTicks = 0;
        attach(boss);
        w.strikeLightningEffect(at);
        for (Player p : w.getPlayers()) say(p, "The dragon is gone. The Void Dealer deals you in.");
        return boss;
    }

    private void fight(WitherSkeleton boss, List<Player> near) {
        World w = boss.getWorld();
        double health = boss.getHealth() / 1024;
        Location where = boss.getLocation();
        if (!boss.getScoreboardTags().contains("void_summoned") && (where.getY() < 40 || Math.hypot(where.getX(), where.getZ()) > 60))
            boss.teleport(new Location(w, 8.5, w.getHighestBlockYAt(8, 8) + 1, 8.5));
        List<Player> targets = near.stream().filter(p -> p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE).toList();
        if (targets.isEmpty()) return;
        boolean rage = health < 0.4;
        if (rage) effect(boss, PotionEffectType.STRENGTH, 3, 2);
        if (++voidTicks % (7 - phaseFor(health)) != 0) return;
        Player victim = targets.get(new Random().nextInt(targets.size()));
        boss.setTarget(victim);
        int phase = phaseFor(health);
        int[] pool = phase == 1 ? new int[]{0, 5, 1} : phase == 2 ? new int[]{0, 5, 1, 2, 3, 4, 7}
            : phase == 3 ? new int[]{0, 5, 2, 4, 6, 7, 8, 9} : new int[]{5, 6, 6, 8, 9, 10, 2};
        int pick = pool[new Random().nextInt(pool.length)];
        if (pick == 0 || pick == 1 || pick == 3 || pick == 4) act(boss, 3);
        if (pick == 2) act(boss, 7);
        switch (pick) {
            case 5 -> act(boss, 1);
            case 6 -> { act(boss, 2); later(1, () -> targets.forEach(p -> { if (p.getLocation().distanceSquared(boss.getLocation()) < 144) { p.damage(20, boss); p.setVelocity(new Vector(0, 1, 0)); } })); }
            case 7 -> {
                act(boss, 3);
                List<Location> spots = targets.stream().map(Player::getLocation).toList();
                for (int i = 0; i < targets.size(); i++) targets.get(i).teleport(spots.get((i + 1) % spots.size()));
                targets.forEach(p -> { p.damage(8, boss); say(p, "Shuffle!"); });
            }
            case 8 -> { act(boss, 3); targets.forEach(p -> p.setVelocity(toward(p.getLocation(), boss.getLocation(), 1.7))); later(2, () -> targets.forEach(p -> { if (p.getLocation().distanceSquared(boss.getLocation()) < 100) p.damage(18, boss); })); }
            case 9 -> { act(boss, 2); for (Player p : targets) for (int k = 0; k < 4; k++) { SmallFireball ball = w.spawn(p.getLocation().add(k - 1.5, 12, 0), SmallFireball.class); ball.setShooter(boss); ball.setDirection(new Vector(0, -1, 0)); } }
            case 10 -> {
                act(boss, 3);
                if (health < 0.5 && boss.getScoreboardTags().add("void_doubled")) {
                    boss.setHealth(Math.min(1024, boss.getHealth() + 250));
                    targets.forEach(p -> say(p, "Double Down! The Void Dealer heals."));
                } else targets.forEach(p -> { effect(p, PotionEffectType.LEVITATION, 6, 2); effect(p, PotionEffectType.SLOWNESS, 6, 3); });
            }
            case 0 -> targets.forEach(p -> { w.strikeLightningEffect(p.getLocation()); p.damage(10, boss); });
            case 1 -> targets.forEach(p -> { p.setVelocity(new Vector(0, 1.3, 0)); say(p, "Void Toss!"); });
            case 2 -> {
                boss.teleport(victim.getLocation());
                victim.damage(16, boss);
                w.playSound(victim.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 2, 0.5f);
            }
            case 3 -> {
                if (w.getEntitiesByClass(Vex.class).size() < 8)
                    for (int i = 0; i < 4; i++) w.spawn(boss.getLocation().add(i - 2, 4, 0), Vex.class, v -> v.setTarget(victim));
            }
            default -> targets.forEach(p -> {
                effect(p, PotionEffectType.DARKNESS, 6, 1);
                effect(p, PotionEffectType.WITHER, 6, 2);
            });
        }
    }

    @EventHandler public void onVoidHurt(EntityDamageEvent e) {
        if (!e.getEntity().getScoreboardTags().contains("void_dealer")) return;
        var cause = e.getCause();
        if (cause == EntityDamageEvent.DamageCause.FALL || cause == EntityDamageEvent.DamageCause.SUFFOCATION
                || cause == EntityDamageEvent.DamageCause.LIGHTNING) e.setCancelled(true);
    }

    @EventHandler public void onVoidDeath(EntityDeathEvent e) {
        if (!e.getEntity().getScoreboardTags().contains("void_dealer")) return;
        World w = e.getEntity().getWorld();
        ItemStack shards = shard(), cores = core();
        shards.setAmount(32);
        cores.setAmount(8);
        e.getDrops().add(shards);
        e.getDrops().add(cores);
        e.getDrops().add(new ItemStack(Material.NETHERITE_INGOT, 6));
        e.setDroppedExp(3000);
        if (e.getEntity().getScoreboardTags().contains("void_summoned")) return;
        for (EnderDragon dragon : w.getEntitiesByClass(EnderDragon.class)) {
            dragon.teleport(new Location(w, 0, 90, 0));
            dragon.setInvulnerable(false);
            dragon.setAI(true);
            dragon.setHealth(0);
        }
        Bukkit.broadcast(Component.text("The Void Dealer has been defeated!", NamedTextColor.GOLD));
    }

    // One time: turn the central island into a giant card table with eight void towers
    private void revampEnd(World w) {
        revamping = true;
        new BukkitRunnable() {
            int x = -48;
            public void run() {
                for (int n = 0; n < 4 && x <= 48; n++, x++)
                    for (int z = -48; z <= 48; z++) {
                        double d = Math.hypot(x, z);
                        if (d > 48 || d < 6) continue;
                        Block top = w.getHighestBlockAt(x, z);
                        if (top.getType() != Material.END_STONE) continue;
                        Material m = d > 45 ? Material.CRYING_OBSIDIAN : d > 42 ? Material.GILDED_BLACKSTONE
                            : Math.abs(d - 24) < 1.5 ? Material.AMETHYST_BLOCK
                            : (Math.floorDiv(x, 6) + Math.floorDiv(z, 6)) % 2 == 0 ? Material.PURPUR_BLOCK : Material.POLISHED_BLACKSTONE_BRICKS;
                        top.setType(m, false);
                    }
                if (x <= 48) return;
                for (int i = 0; i < 8; i++) {
                    int tx = (int) Math.round(36 * Math.cos(i * Math.PI / 4)), tz = (int) Math.round(36 * Math.sin(i * Math.PI / 4));
                    Block base = w.getHighestBlockAt(tx, tz);
                    if (base.isEmpty()) continue;
                    for (int y = 1; y <= 12; y++) base.getRelative(0, y, 0).setType(y % 4 == 0 ? Material.CRYING_OBSIDIAN : Material.PURPUR_PILLAR, false);
                    base.getRelative(0, 13, 0).setType(Material.SEA_LANTERN, false);
                    base.getRelative(0, 14, 0).setType(Material.END_ROD, false);
                }
                getConfig().set("end_revamped." + w.getName(), true);
                saveConfig();
                revamping = false;
                cancel();
            }
        }.runTaskTimer(this, 0, 1);
    }

    // Recipes need an exact match, so swap materials from older versions for current ones
    private void refreshMaterials(Player p) {
        Map<String, ItemStack> current = Map.of("shard", shard(), "core", core(), "cardingot", cardIngot(), "hilt", hilt());
        ItemStack[] items = p.getInventory().getContents();
        for (int i = 0; i < items.length; i++) {
            ItemStack it = items[i];
            if (it == null || !it.hasItemMeta()) continue;
            String id = it.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(this, "part"), PersistentDataType.STRING);
            ItemStack fresh = id == null ? null : current.get(id);
            if (fresh != null && !it.isSimilar(fresh)) p.getInventory().setItem(i, fresh.asQuantity(it.getAmount()));
        }
    }

    /* ---------- Thunder Hammer and Dragonfall ---------- */
    private ItemStack heavy(Material type, String name, String id, double damage, double speed, int sharpness, String ability) {
        ItemStack it = weapon(type, name, id, sharpness, ability);
        ItemMeta m = it.getItemMeta();
        // the player's own 1 damage and 4 attack speed are added on top of these
        m.addAttributeModifier(org.bukkit.attribute.Attribute.ATTACK_DAMAGE, new org.bukkit.attribute.AttributeModifier(
            new NamespacedKey(this, "damage"), damage - 1, org.bukkit.attribute.AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        m.addAttributeModifier(org.bukkit.attribute.Attribute.ATTACK_SPEED, new org.bukkit.attribute.AttributeModifier(
            new NamespacedKey(this, "speed"), speed - 4, org.bukkit.attribute.AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        it.setItemMeta(m);
        return it;
    }

    private ItemStack hammer() { return heavy(Material.NETHERITE_PICKAXE, "Thunder Hammer", "hammer", 9, 0.9, 3, "Thunder Slam: lightning and a launch (25s)"); }
    private ItemStack dragonfall() { return heavy(Material.NETHERITE_SWORD, "Dragonfall", "dragonfall", 9.5, 1.6, 10, "Dragon's Wrath: huge blast around you (30s)"); }

    private void heavyPower(Player p, ItemStack held) {
        String id = weaponId(held);
        boolean dragon = "dragonfall".equals(id);
        if (!dragon && !"hammer".equals(id)) return;
        if (altPower(p, id)) return;
        String key = p.getUniqueId() + id;
        long left = cooldowns.getOrDefault(key, 0L) - System.currentTimeMillis();
        if (left > 0) { say(p, "Ready in " + (left + 999) / 1000 + "s."); return; }
        cooldowns.put(key, System.currentTimeMillis() + (dragon ? 30_000 : 25_000));
        for (LivingEntity t : nearby(p, dragon ? 10 : 7)) {
            if (dragon) {
                t.damage(22, p);
                effect(t, PotionEffectType.WITHER, 8, 2);
            } else {
                t.getWorld().strikeLightningEffect(t.getLocation());
                t.damage(13, p);
                effect(t, PotionEffectType.SLOWNESS, 6, 3);
            }
            t.setVelocity(new Vector(0, dragon ? 1.3 : 0.9, 0));
        }
        if (dragon) {
            effect(p, PotionEffectType.STRENGTH, 10, 2);
            effect(p, PotionEffectType.RESISTANCE, 10, 2);
            p.getWorld().spawnParticle(Particle.REVERSE_PORTAL, p.getLocation().add(0, 1, 0), 400, 5, 1, 5, 0.1);
            p.playSound(p, Sound.ENTITY_ENDER_DRAGON_GROWL, 1, 1);
        } else p.playSound(p, Sound.BLOCK_ANVIL_LAND, 1, 0.6f);
    }

    @EventHandler public void onHeavyUse(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (e.getHand() != EquipmentSlot.HAND || !p.isSneaking()
                || (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK)) return;
        String id = weaponId(e.getItem());
        if ("hammer".equals(id) || "dragonfall".equals(id)) {
            e.setCancelled(true);
            heavyPower(p, e.getItem());
        }
    }

    @EventHandler public void onHeavyUseOn(PlayerInteractEntityEvent e) {
        Player p = e.getPlayer();
        if (e.getHand() == EquipmentSlot.HAND && p.isSneaking()) heavyPower(p, p.getInventory().getItemInMainHand());
    }

    /* ---------- extra abilities: look up or down while using ---------- */
    private List<Component> altLore(String id) {
        String[] names = switch (id) {
            case "mace" -> new String[]{"Sky Breaker", "Iron Stance"};
            case "scythe" -> new String[]{"Death Mark", "Soul Harvest"};
            case "dagger" -> new String[]{"Smoke Veil", "Fan of Knives"};
            case "hammer" -> new String[]{"Storm Call", "Anvil Guard"};
            case "dragonfall" -> new String[]{"Dragon Flight", "Dragon Breath"};
            default -> null;
        };
        if (names == null) return List.of();
        return List.of(line("▸ Look up: " + names[0], NamedTextColor.AQUA), line("▸ Look down: " + names[1], NamedTextColor.AQUA));
    }

    // Returns true when the player is aiming up or down, so the normal ability is skipped
    private boolean altPower(Player p, String id) {
        float pitch = p.getLocation().getPitch();
        if (Math.abs(pitch) <= 55) return false;
        boolean up = pitch < 0;
        String key = p.getUniqueId() + id + (up ? "_up" : "_down");
        long left = cooldowns.getOrDefault(key, 0L) - System.currentTimeMillis();
        if (left > 0) { say(p, "Ready in " + (left + 999) / 1000 + "s."); return true; }
        cooldowns.put(key, System.currentTimeMillis() + ("dragonfall".equals(id) ? 40_000 : 30_000));
        switch (id) {
            case "mace" -> {
                if (up) nearby(p, 7).forEach(t -> { t.damage(8, p); t.setVelocity(new Vector(0, 1.5, 0)); });
                else { effect(p, PotionEffectType.RESISTANCE, 8, 3); effect(p, PotionEffectType.ABSORPTION, 15, 3); }
            }
            case "scythe" -> {
                if (up) nearby(p, 12).forEach(t -> {
                    effect(t, PotionEffectType.GLOWING, 10, 1);
                    effect(t, PotionEffectType.WEAKNESS, 8, 2);
                    effect(t, PotionEffectType.WITHER, 8, 1);
                });
                else {
                    int souls = Math.max(1, Math.min(4, nearby(p, 8).size()));
                    effect(p, PotionEffectType.STRENGTH, 10, Math.min(3, souls));
                    effect(p, PotionEffectType.ABSORPTION, 15, souls);
                }
            }
            case "dagger" -> {
                if (up) { effect(p, PotionEffectType.INVISIBILITY, 8, 1); effect(p, PotionEffectType.SPEED, 8, 3); }
                else nearby(p, 6).forEach(t -> { t.damage(9, p); effect(t, PotionEffectType.POISON, 6, 2); });
            }
            case "hammer" -> {
                if (up) repeat(p, 6, 20, () -> nearby(p, 10).forEach(t -> { t.getWorld().strikeLightningEffect(t.getLocation()); t.damage(5, p); }));
                else {
                    effect(p, PotionEffectType.RESISTANCE, 8, 3);
                    nearby(p, 7).forEach(t -> effect(t, PotionEffectType.SLOWNESS, 6, 6));
                }
            }
            case "dragonfall" -> {
                if (up) {
                    p.setVelocity(p.getLocation().getDirection().setY(0).multiply(1.2).setY(2));
                    leaping.add(p.getUniqueId());
                    later(1, () -> effect(p, PotionEffectType.SLOW_FALLING, 10, 1));
                } else repeat(p, 8, 20, () -> {
                    p.getWorld().spawnParticle(Particle.FLAME, p.getLocation().add(0, 0.5, 0), 150, 4, 0.3, 4, 0.02);
                    nearby(p, 7).forEach(t -> t.damage(6, p));
                });
            }
            default -> { }
        }
        p.playSound(p, Sound.BLOCK_BEACON_ACTIVATE, 1, 1.4f);
        return true;
    }

    /* ---------- crafting a legendary starts its ritual at that table ---------- */
    private void legend(String id, String[] shape, Map<Character, RecipeChoice> parts) {
        recipe("legend_" + id, weaponFor(id), shape, parts);
    }

    private String legendId(org.bukkit.inventory.Recipe r) {
        return r instanceof Keyed k && k.getKey().getNamespace().equals("cardmod") && k.getKey().getKey().startsWith("legend_")
            ? k.getKey().getKey().substring(7) : null;
    }

    // Weapons may only be used as an ingredient for Dragonfall, which needs exactly one
    @EventHandler(priority = EventPriority.HIGH) public void onLegendPrepare(org.bukkit.event.inventory.PrepareItemCraftEvent e) {
        String id = legendId(e.getRecipe());
        if (id == null) return;
        long used = Arrays.stream(e.getInventory().getMatrix()).filter(it -> weaponId(it) != null).count();
        boolean wrong = Arrays.stream(e.getInventory().getMatrix()).anyMatch(it -> "dragonfall".equals(weaponId(it)));
        if (wrong || used != (id.equals("dragonfall") ? 1 : 0)) e.getInventory().setResult(null);
    }

    @EventHandler public void onLegendCraft(org.bukkit.event.inventory.CraftItemEvent e) {
        String id = legendId(e.getRecipe());
        if (id == null || !(e.getWhoClicked() instanceof Player p)) return;
        e.setCancelled(true);
        var inv = e.getInventory();
        Location table = inv.getLocation();
        if (inv.getType() != org.bukkit.event.inventory.InventoryType.WORKBENCH || table == null) { say(p, "Use a crafting table."); return; }
        if (getConfig().contains("ritual.weapon")) { say(p, "A ritual is already running."); return; }
        if (getConfig().contains("forged." + id)) { say(p, "That weapon already exists. There is only one."); return; }
        long wait = getConfig().getLong("ritual_next") - System.currentTimeMillis();
        if (wait > 0) { say(p, "Rituals are cooling down for " + (wait / 60000 + 1) + " more minutes."); return; }
        ItemStack[] matrix = inv.getMatrix();
        List<ItemStack> taken = new ArrayList<>();
        for (ItemStack it : matrix) {
            if (it == null || it.isEmpty()) continue;
            taken.add(it.asOne());
            it.setAmount(it.getAmount() - 1);
        }
        inv.setMatrix(matrix);
        getConfig().set("ritual.weapon", id);
        getConfig().set("ritual.world", table.getWorld().getName());
        getConfig().set("ritual.x", table.getBlockX());
        getConfig().set("ritual.y", table.getBlockY());
        getConfig().set("ritual.z", table.getBlockZ());
        getConfig().set("ritual.left", RITUAL_SECONDS);
        getConfig().set("ritual.items", taken);
        saveConfig();
        Bukkit.broadcast(Component.text(p.getName() + " started a weapon ritual at x " + table.getBlockX() + ", y " + table.getBlockY()
            + ", z " + table.getBlockZ() + ". It finishes in 20 minutes.", NamedTextColor.LIGHT_PURPLE));
        runRitual();
        getServer().getScheduler().runTask(this, () -> p.closeInventory());
    }

    @EventHandler public void onCrafter(org.bukkit.event.block.CrafterCraftEvent e) {
        if (legendId(e.getRecipe()) != null) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true) public void onSpikes(EntityDamageByEntityEvent e) {
        if (e.getEntity() instanceof Player p && e.getDamager() instanceof LivingEntity attacker
                && e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK && wears(p, "spikecharm"))
            attacker.damage(3);
    }

    // A swing effect for each legendary
    @EventHandler(ignoreCancelled = true) public void onSwingEffect(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player p)) return;
        String id = weaponId(p.getInventory().getItemInMainHand());
        if (id == null) return;
        Particle particle = switch (id) {
            case "hammer" -> Particle.ELECTRIC_SPARK;
            case "biomeaxe" -> Particle.HAPPY_VILLAGER;
            case "dragonfall" -> Particle.REVERSE_PORTAL;
            case "scythe" -> Particle.SOUL;
            case "dagger" -> Particle.SMOKE;
            default -> Particle.END_ROD;
        };
        e.getEntity().getWorld().spawnParticle(particle, e.getEntity().getLocation().add(0, 1, 0), 20, 0.4, 0.5, 0.4, 0.05);
    }

    /* ---------- Void Dealer model and animations: display entities that follow an invisible boss ---------- */
    private static final String[] PARTS = {"head", "body", "rarm", "larm", "rleg", "lleg"};
    private static final float[][] PIVOTS = {{0, 33, 0}, {0, 25, 0}, {-9, 31, 0}, {9, 31, 0}, {-3, 17, 0}, {3, 17, 0}};
    private static final float MODEL_SCALE = 2.4f;

    private static final class Rig {
        final List<ItemDisplay> parts = new ArrayList<>();
        org.bukkit.boss.BossBar bar;
        Location last;
        int ticks, action, age, phase = 1;
        boolean died;
        float walk;
    }

    private final Map<UUID, Rig> rigs = new HashMap<>();

    private ItemStack modelItem(String model) {
        ItemStack it = new ItemStack(Material.PAPER);
        ItemMeta m = it.getItemMeta();
        m.setItemModel(new NamespacedKey("cards", model));
        it.setItemMeta(m);
        return it;
    }

    private ItemDisplay display(Location at, String model) {
        return at.getWorld().spawn(at, ItemDisplay.class, d -> {
            d.setItemStack(modelItem(model));
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            d.setPersistent(false);
            d.setTeleportDuration(2);
            d.setViewRange(3f);
        });
    }

    // Clips are keyframes: time, head, lean, twist, right arm x/z, left arm x/z, height in model units
    private static final float[][][] CLIPS = {
        {},
        { // 1 card toss
            {0, 0, 0, 0, 0, 0, 0, 0, 0}, {10, -.15f, -.12f, -.6f, -2.9f, .3f, -.6f, -.3f, 1}, {14, .15f, .25f, .5f, -.5f, -.1f, .4f, -.2f, -1},
            {20, .1f, .2f, .4f, -.2f, 0, .3f, -.1f, 0}, {30, 0, 0, 0, 0, 0, 0, 0, 0}},
        { // 2 two-handed slam
            {0, 0, 0, 0, 0, 0, 0, 0, 0}, {12, -.35f, -.3f, 0, -3.1f, .2f, -3.1f, -.2f, 5}, {16, .3f, .6f, 0, -.5f, .1f, -.5f, -.1f, -3},
            {24, .3f, .55f, 0, -.4f, .1f, -.4f, -.1f, -3}, {34, 0, 0, 0, 0, 0, 0, 0, 0}},
        { // 3 casting
            {0, 0, 0, 0, 0, 0, 0, 0, 0}, {10, -.35f, -.15f, 0, -.4f, 1.8f, -.4f, -1.8f, 5}, {20, -.4f, -.18f, .2f, -.6f, 2.1f, -.6f, -2.1f, 7},
            {30, -.4f, -.18f, -.2f, -.6f, 2f, -.6f, -2f, 7}, {40, 0, 0, 0, 0, 0, 0, 0, 0}},
        { // 4 new phase
            {0, 0, 0, 0, 0, 0, 0, 0, 0}, {12, .6f, .55f, 0, .5f, -.3f, .5f, .3f, -4}, {22, -.7f, -.25f, 0, -.3f, 2.5f, -.3f, -2.5f, 12},
            {30, -.65f, -.2f, .35f, -.3f, 2.3f, -.3f, -2.3f, 13}, {38, -.65f, -.2f, -.35f, -.3f, 2.5f, -.3f, -2.5f, 12}, {50, 0, 0, 0, 0, 0, 0, 0, 0}},
        { // 5 rising when summoned
            {0, .6f, .4f, 0, 0, 0, 0, 0, -50}, {28, .3f, .2f, 0, -.2f, .3f, -.2f, -.3f, 0}, {34, -.5f, -.2f, 0, -.4f, 2.2f, -.4f, -2.2f, 5},
            {44, 0, 0, 0, 0, 0, 0, 0, 0}},
        { // 6 death
            {0, 0, 0, 0, 0, 0, 0, 0, 0}, {14, -.6f, -.3f, 0, -.5f, 1.6f, -.5f, -1.6f, 7}, {24, -.6f, -.3f, .3f, -.5f, 1.4f, -.5f, -1.4f, 7},
            {40, .5f, 1.3f, 0, -1.2f, .4f, -1.2f, -.4f, -12}, {54, .6f, 1.55f, 0, -1.5f, .3f, -1.5f, -.3f, -34}},
        { // 7 melee swing
            {0, 0, 0, 0, 0, 0, 0, 0, 0}, {6, -.1f, -.1f, -.45f, -2.4f, .4f, .3f, -.2f, 0}, {10, .1f, .25f, .5f, .3f, -.2f, -.3f, -.2f, 0},
            {16, 0, 0, 0, 0, 0, 0, 0, 0}}
    };

    private float[] pose(int action, int age) {
        float[] out = new float[9];
        float[][] clip = CLIPS[action];
        for (int i = 1; i < clip.length; i++) {
            if (age > clip[i][0]) continue;
            float t = (age - clip[i - 1][0]) / (clip[i][0] - clip[i - 1][0]);
            t = t * t * (3 - 2 * t); // ease in and out
            for (int n = 1; n < 9; n++) out[n] = clip[i - 1][n] + (clip[i][n] - clip[i - 1][n]) * t;
            return out;
        }
        return out;
    }

    private int phaseFor(double health) { return health > 0.7 ? 1 : health > 0.4 ? 2 : health > 0.15 ? 3 : 4; }

    private void act(WitherSkeleton boss, int action) {
        Rig rig = rigs.get(boss.getUniqueId());
        if (rig != null && rig.action != 6) { rig.action = action; rig.age = 0; }
    }

    private void detach(UUID id) {
        Rig rig = rigs.remove(id);
        if (rig == null) return;
        rig.parts.forEach(Entity::remove);
        rig.bar.removeAll();
    }

    private void attach(WitherSkeleton boss) {
        if (rigs.containsKey(boss.getUniqueId())) return;
        Rig rig = new Rig();
        rig.bar = Bukkit.createBossBar("The Void Dealer", org.bukkit.boss.BarColor.PURPLE, org.bukkit.boss.BarStyle.SEGMENTED_10);
        rig.last = boss.getLocation();
        rig.phase = phaseFor(boss.getHealth() / 1024);
        rig.action = 5;
        for (String part : PARTS) rig.parts.add(display(boss.getLocation(), "void_" + part));
        rigs.put(boss.getUniqueId(), rig);
        UUID id = boss.getUniqueId();
        new BukkitRunnable() {
            public void run() {
                if (rigs.get(id) != rig) { cancel(); return; }
                if (!rig.died && (!boss.isValid() || boss.isDead())) { detach(id); cancel(); return; }
                rig.ticks += 2;
                if (rig.action > 0) rig.age += 2;
                animate(boss, rig);
                if (rig.died) {
                    rig.bar.removeAll();
                    if (rig.age >= 54) { detach(id); cancel(); }
                    return;
                }
                if (rig.ticks % 20 != 0) return;
                List<Player> near = boss.getWorld().getPlayers().stream().filter(p -> p.getGameMode() != GameMode.SPECTATOR
                    && p.getLocation().distanceSquared(boss.getLocation()) < 60 * 60).toList();
                double health = boss.getHealth() / 1024;
                rig.bar.removeAll();
                near.forEach(rig.bar::addPlayer);
                rig.bar.setProgress(Math.max(0, Math.min(1, health)));
                rig.bar.setTitle("The Void Dealer - Phase " + rig.phase);
                rig.bar.setColor(rig.phase == 1 ? org.bukkit.boss.BarColor.PURPLE : rig.phase == 2 ? org.bukkit.boss.BarColor.BLUE
                    : rig.phase == 3 ? org.bukkit.boss.BarColor.RED : org.bukkit.boss.BarColor.YELLOW);
                if (near.isEmpty()) return;
                if (phaseFor(health) > rig.phase) nextPhase(boss, rig, near);
                else if (rig.action != 4 && rig.action != 5) fight(boss, near);
            }
        }.runTaskTimer(this, 1, 2);
    }

    private void nextPhase(WitherSkeleton boss, Rig rig, List<Player> near) {
        rig.phase++;
        act(boss, 4);
        boss.setInvulnerable(true);
        later(3, () -> boss.setInvulnerable(false));
        String name = switch (rig.phase) { case 2 -> "Raise the Stakes"; case 3 -> "High Roller"; default -> "ALL IN"; };
        for (Player p : near) {
            p.showTitle(net.kyori.adventure.title.Title.title(title("Phase " + rig.phase, NamedTextColor.DARK_PURPLE), line(name, NamedTextColor.GOLD)));
            p.playSound(p, Sound.ENTITY_WITHER_SPAWN, 0.7f, 0.6f + rig.phase * 0.15f);
        }
        // the shockwave lands as he throws his arms out
        later(1, () -> {
            if (boss.isDead()) return;
            World w = boss.getWorld();
            for (int i = 0; i < 12; i++) w.strikeLightningEffect(boss.getLocation().add(8 * Math.cos(i * Math.PI / 6), 0, 8 * Math.sin(i * Math.PI / 6)));
            for (Player p : near)
                if (p.getWorld().equals(w) && p.getLocation().distanceSquared(boss.getLocation()) < 200)
                    p.setVelocity(toward(boss.getLocation(), p.getLocation(), 1.8).setY(0.8));
            if (rig.phase == 3)
                for (int i = 0; i < 3; i++) w.spawn(boss.getLocation().add(i * 3 - 3, 0, 3), WitherSkeleton.class, x -> x.setPersistent(false));
            if (rig.phase == 4) {
                effect(boss, PotionEffectType.SPEED, 600, 3);
                effect(boss, PotionEffectType.STRENGTH, 600, 2);
            }
        });
    }

    @EventHandler public void onDealerDies(EntityDeathEvent e) {
        Rig rig = rigs.get(e.getEntity().getUniqueId());
        if (rig == null) return;
        rig.died = true;
        rig.action = 6;
        rig.age = 0;
        rig.last = e.getEntity().getLocation();
        e.getEntity().getWorld().playSound(rig.last, Sound.ENTITY_ENDER_DRAGON_DEATH, 2, 0.8f);
    }

    @EventHandler(ignoreCancelled = true) public void onDealerSwing(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof WitherSkeleton boss) || e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        Rig rig = rigs.get(boss.getUniqueId());
        if (rig != null && rig.action == 0) act(boss, 7);
    }

    private void animate(WitherSkeleton boss, Rig rig) {
        Location now = rig.died ? rig.last.clone() : boss.getLocation();
        boolean floating = rig.phase >= 3;
        double moved = rig.died ? 0 : Math.hypot(now.getX() - rig.last.getX(), now.getZ() - rig.last.getZ());
        rig.last = now.clone();
        rig.walk += ((moved > 0.02 ? 1 : 0) - rig.walk) * 0.25f; // blend walking in and out
        float step = rig.ticks * (rig.phase == 4 ? 0.45f : 0.3f);
        float swing = floating ? 0 : (float) Math.sin(step) * 0.65f * rig.walk;
        float breathe = (float) Math.sin(rig.ticks * 0.08);

        float[] p = rig.action == 0 ? new float[9] : pose(rig.action, rig.age);
        float length = rig.action == 0 ? 0 : CLIPS[rig.action][CLIPS[rig.action].length - 1][0];
        if (rig.action == 1 && rig.age == 14) cardToss(boss);
        if (rig.action == 2 && rig.age == 16) {
            boss.getWorld().spawnParticle(Particle.EXPLOSION, now, 16, 5, 0.2, 5);
            boss.getWorld().playSound(now, Sound.ENTITY_GENERIC_EXPLODE, 2, 0.6f);
        }
        if (rig.action == 3 || rig.action == 4) boss.getWorld().spawnParticle(Particle.REVERSE_PORTAL, now.clone().add(0, 5, 0), 25, 2, 2, 2, 0.08);
        if (rig.action == 5) boss.getWorld().spawnParticle(Particle.SQUID_INK, now, 25, 1.5, 0.1, 1.5, 0.02);
        if (rig.action > 0 && rig.action != 6 && rig.age >= length) rig.action = 0;

        float headTurn = 0, headTilt = 0;
        if (!rig.died) {
            float diff = ((boss.getEyeLocation().getYaw() - boss.getBodyYaw()) % 360 + 540) % 360 - 180;
            headTurn = (float) Math.toRadians(-Math.max(-50, Math.min(50, diff)));
            if (boss.getTarget() != null) {
                Vector look = boss.getTarget().getEyeLocation().toVector().subtract(boss.getEyeLocation().toVector());
                headTilt = (float) Math.max(-0.5, Math.min(0.5, -Math.atan2(look.getY(), Math.hypot(look.getX(), look.getZ()))));
            }
        }
        float hover = floating && !rig.died ? 6 + breathe * 2.5f : Math.abs((float) Math.sin(step)) * 1.4f * rig.walk + breathe * 0.3f;
        float lift = p[8] + hover;
        float[] rx = {p[1] + headTilt, p[2] + 0.12f * rig.walk, p[4] - swing * 0.8f + breathe * 0.05f, p[6] + swing * 0.8f - breathe * 0.05f,
            floating ? 0.25f + breathe * 0.08f : swing, floating ? 0.35f - breathe * 0.08f : -swing};
        float[] ry = {headTurn, p[3] + swing * 0.12f, 0, 0, 0, 0};
        float[] rz = {0, 0, p[5] + 0.06f + breathe * 0.04f + (floating ? 0.35f : 0), p[7] - 0.06f - breathe * 0.04f - (floating ? 0.35f : 0), 0, 0};

        Location at = now.clone();
        at.setYaw(rig.died ? rig.parts.get(0).getLocation().getYaw() : boss.getBodyYaw());
        at.setPitch(0);
        float k = MODEL_SCALE / 16f;
        // head and arms follow the torso as it leans and twists around the hips
        org.joml.Quaternionf torso = new org.joml.Quaternionf().rotateY(ry[1]).rotateX(rx[1]);
        for (int i = 0; i < rig.parts.size(); i++) {
            ItemDisplay d = rig.parts.get(i);
            org.joml.Vector3f pos = new org.joml.Vector3f(-PIVOTS[i][0], PIVOTS[i][1], -PIVOTS[i][2]);
            org.joml.Quaternionf rot = new org.joml.Quaternionf().rotateY(ry[i]).rotateZ(rz[i]).rotateX(rx[i]);
            if (i < 4) {
                pos.sub(0, 17, 0).rotate(torso).add(0, 17, 0);
                if (i != 1) rot = new org.joml.Quaternionf(torso).mul(rot);
            }
            pos.add(0, lift, 0).mul(k);
            d.teleport(at);
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(2);
            d.setTransformation(new org.bukkit.util.Transformation(pos, rot,
                new org.joml.Vector3f(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE), new org.joml.Quaternionf()));
        }
    }

    private void cardToss(WitherSkeleton boss) {
        Location from = boss.getLocation().add(0, 5, 0);
        Player target = boss.getTarget() instanceof Player p ? p : boss.getWorld().getPlayers().stream()
            .filter(p -> p.getGameMode() == GameMode.SURVIVAL && p.getLocation().distanceSquared(from) < 1600).findFirst().orElse(null);
        if (target == null) return;
        Vector aim = toward(from, target.getLocation().add(0, 1, 0), 1.1);
        String[] faces = {"alchemist", "netherite", "barrier", "lightning", "shadow"};
        for (int n = -2; n <= 2; n++) {
            Vector step = aim.clone().rotateAroundY(n * 0.18);
            ItemDisplay card = display(from, faces[n + 2]);
            new BukkitRunnable() {
                int life = 0;
                public void run() {
                    Location next = card.getLocation().add(step);
                    next.setYaw(life * 45f);
                    card.teleport(next);
                    for (Entity x : next.getWorld().getNearbyEntities(next, 1, 1, 1))
                        if (x instanceof Player hit && hit.getGameMode() == GameMode.SURVIVAL) {
                            hit.damage(9, boss);
                            card.remove(); cancel(); return;
                        }
                    if (++life > 40 || next.getBlock().getType().isSolid()) { card.remove(); cancel(); }
                }
            }.runTaskTimer(this, 0, 1);
        }
        boss.getWorld().playSound(from, Sound.ITEM_BOOK_PAGE_TURN, 3, 0.5f);
    }

}
