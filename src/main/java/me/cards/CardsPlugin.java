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
        recipe("card_workbench", workbench(), new String[]{"SSS", "ITI", "III"},
            Map.of('S', new RecipeChoice.ExactChoice(shard), 'I', new RecipeChoice.MaterialChoice(Material.IRON_INGOT),
                   'T', new RecipeChoice.MaterialChoice(Material.CRAFTING_TABLE)));
        recipe("dual_card", dual(), new String[]{"DCD", "S S", "DCD"},
            Map.of('D', new RecipeChoice.MaterialChoice(Material.DIAMOND), 'C', new RecipeChoice.ExactChoice(core),
                   'S', new RecipeChoice.ExactChoice(shard)));
        recipe("dealer_ticket", ticket(), new String[]{"SPS", "PCP", "SPS"},
            Map.of('S', new RecipeChoice.ExactChoice(shard), 'C', new RecipeChoice.ExactChoice(core),
                   'P', new RecipeChoice.MaterialChoice(Material.PAPER)));
        gadgetRecipe("card_compass", compass(), Material.COMPASS, Material.PAPER, shard);
        gadgetRecipe("recharge_crystal", recharge(), null, Material.REDSTONE, shard);
        gadgetRecipe("silencer", silencer(), null, Material.IRON_INGOT, shard);
        recipe("soulbinder", soulbinder(), new String[]{"DSD", "NCN", "DSD"},
            Map.of('D', new RecipeChoice.MaterialChoice(Material.DIAMOND_BLOCK), 'N', new RecipeChoice.MaterialChoice(Material.NETHERITE_INGOT),
                   'S', new RecipeChoice.ExactChoice(shard), 'C', new RecipeChoice.ExactChoice(core)));
        gadgetRecipe("grapple", extraGadget("grapple"), null, Material.STRING, shard);
        gadgetRecipe("cleanse", extraGadget("cleanse"), null, Material.GOLDEN_CARROT, shard);
        gadgetRecipe("smoke", extraGadget("smoke"), null, Material.GUNPOWDER, shard);
        gadgetRecipe("recall", extraGadget("recall"), null, Material.ENDER_PEARL, shard);
        gadgetRecipe("feather", extraGadget("feather"), null, Material.FEATHER, shard);
        gadgetRecipe("storm", extraGadget("storm"), null, Material.COPPER_INGOT, shard);
        gadgetRecipe("guard", extraGadget("guard"), null, Material.OBSIDIAN, shard);
        gadgetRecipe("tonic", extraGadget("tonic"), null, Material.SUGAR, shard);
        gadgetRecipe("miner", extraGadget("miner"), null, Material.COAL, shard);
        gadgetRecipe("eye", extraGadget("eye"), null, Material.GLOW_BERRIES, shard);
        gadgetRecipe("icebomb", extraGadget("icebomb"), null, Material.SNOWBALL, shard);
        gadgetRecipe("firebomb", extraGadget("firebomb"), null, Material.BLAZE_POWDER, shard);
        gadgetRecipe("gravorb", extraGadget("gravorb"), null, Material.PHANTOM_MEMBRANE, shard);
        gadgetRecipe("ironskin", extraGadget("ironskin"), null, Material.IRON_BLOCK, shard);
        gadgetRecipe("tide", extraGadget("tide"), null, Material.PRISMARINE_SHARD, shard);
        gadgetRecipe("thunder", extraGadget("thunder"), null, Material.LIGHTNING_ROD, shard);
        gadgetRecipe("lodestone", extraGadget("lodestone"), null, Material.LAPIS_LAZULI, shard);
        gadgetRecipe("mend", extraGadget("mend"), null, Material.GLISTERING_MELON_SLICE, shard);
        CHARMS.forEach((id, c) -> {
            recipe(id, charm(id), new String[]{"A A", " S ", "A A"},
                Map.of('A', new RecipeChoice.MaterialChoice(c.ingredient()), 'S', new RecipeChoice.ExactChoice(shard)));
        });
        recipe("card_blade", blade(), new String[]{" C ", " C ", " N "},
            Map.of('C', new RecipeChoice.ExactChoice(core), 'N', new RecipeChoice.MaterialChoice(Material.NETHERITE_SWORD)));
        for (Material piece : SET)
            recipe("gambler_" + piece.name().toLowerCase(), gambler(piece), new String[]{" S ", "SXS", " S "},
                Map.of('S', new RecipeChoice.ExactChoice(shard), 'X', new RecipeChoice.MaterialChoice(piece)));
        recipe("card_mace", mace(), new String[]{" C ", "SMS", " C "},
            Map.of('C', new RecipeChoice.ExactChoice(core), 'S', new RecipeChoice.ExactChoice(shard),
                   'M', new RecipeChoice.MaterialChoice(Material.MACE)));
        recipe("recipe_book", recipeBook(), new String[]{"S", "B"},
            Map.of('S', new RecipeChoice.ExactChoice(shard), 'B', new RecipeChoice.MaterialChoice(Material.BOOK)));
        recipe("card_bow", cardBow(), new String[]{" S ", "CBC", " S "},
            Map.of('S', new RecipeChoice.ExactChoice(shard), 'C', new RecipeChoice.ExactChoice(core), 'B', new RecipeChoice.MaterialChoice(Material.BOW)));
        recipe("card_pickaxe", cardPick(), new String[]{"SCS", " P "},
            Map.of('S', new RecipeChoice.ExactChoice(shard), 'C', new RecipeChoice.ExactChoice(core), 'P', new RecipeChoice.MaterialChoice(Material.DIAMOND_PICKAXE)));
        recipe("card_shield", cardShield(), new String[]{"SCS", " H "},
            Map.of('S', new RecipeChoice.ExactChoice(shard), 'C', new RecipeChoice.ExactChoice(core), 'H', new RecipeChoice.MaterialChoice(Material.SHIELD)));
        loadAdvancements();
        getServer().getScheduler().runTaskTimer(this, () -> getServer().getOnlinePlayers().forEach(this::checkAdvancements), 40, 40);

        // HUD above the XP bar
        getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player p : getServer().getOnlinePlayers()) {
                charmTick(p);
                Card c = equipped(p);
                if (c == null) continue;
                if (awakened(p)) p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 4, 0.4, 0.6, 0.4, 0.01);
                if (has(p, Card.HASTE)) p.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 40, 1));
                long left = left(p, c.name());
                long ult = left(p, (second(p) != null ? second(p) : c).name() + "_UP");
                p.sendActionBar(Component.text(String.valueOf(c.icon), NamedTextColor.WHITE)
                    .append(Component.text(" " + c.title + " Lv" + cardLevel(p, c) + (second(p) != null ? " + " + second(p).title : "") + (other(p) != null ? " [" + cardOf(other(p)).title + "]" : "") + (upgraded(p) ? " ★" : "") + (left > 0 ? "  " + left + "s" : "  READY")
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
        bosses.forEach((b, bar) -> { bar.removeAll(); b.remove(); });
        new ArrayList<>(menus).forEach(i -> new ArrayList<>(i.getViewers()).forEach(HumanEntity::closeInventory));
        new ArrayList<>(charmMenus).forEach(i -> new ArrayList<>(i.getViewers()).forEach(HumanEntity::closeInventory));
        new ArrayList<>(books).forEach(i -> new ArrayList<>(i.getViewers()).forEach(HumanEntity::closeInventory));
        new ArrayList<>(benches).forEach(i -> new ArrayList<>(i.getViewers()).forEach(HumanEntity::closeInventory));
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
        int cut = (equipped(p) == null ? 0 : 5 * cardLevel(p, equipped(p))) + (fullSet(p) ? 25 : 0);
        cooldowns.put(p.getUniqueId() + key, System.currentTimeMillis() + seconds * 10L * (100 - cut));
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
    @Override public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (a.length == 1 && a[0].equalsIgnoreCase("unequip") && s instanceof Player p) {
            Card c = equipped(p);
            if (c != null) {
                give(p, equippedItem(p));
                if (other(p) != null) { give(p, other(p)); p.getPersistentDataContainer().remove(slotKey); }
                p.getPersistentDataContainer().remove(cardKey);
                p.getPersistentDataContainer().remove(upKey);
                p.getPersistentDataContainer().remove(awakeKey);
                p.getPersistentDataContainer().remove(fuseKey);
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
            else if (a[1].equalsIgnoreCase("arena")) arena(p);
            else if (a[1].equalsIgnoreCase("library")) library(p);
            else if (a[1].equalsIgnoreCase("undo")) undoBuild(p);
            else return false;
            return true;
        }
        if (a.length == 1 && a[0].equalsIgnoreCase("charm") && s instanceof Player p) { openCharmSlot(p); return true; }
        if (a.length == 2 && a[0].equalsIgnoreCase("duel") && s instanceof Player p) { challenge(p, getServer().getPlayer(a[1])); return true; }
        if (a.length == 1 && a[0].equalsIgnoreCase("accept") && s instanceof Player p) { accept(p); return true; }
        if (a.length == 1 && a[0].equalsIgnoreCase("joker") && s instanceof Player p && p.isOp()) { joker(p.getLocation()); return true; }
        if (a.length >= 1 && a[0].equalsIgnoreCase("abilities")) {
            for (Card c : Card.values()) {
                if (a.length > 1 && !c.name().equalsIgnoreCase(a[1])) continue;
                s.sendMessage(title("✦ " + c.title, NamedTextColor.GOLD));
                for (String text : abilities(c)) s.sendMessage(line("  " + text, NamedTextColor.AQUA));
            }
            return true;
        }
        if (a.length == 1 && a[0].equalsIgnoreCase("recipes") && s instanceof Player p) { openBook(p); return true; }
        if (a.length == 1 && a[0].equalsIgnoreCase("quest") && s instanceof Player p) { quest(p); return true; }
        if (a.length == 1 && a[0].equalsIgnoreCase("owners")) {
            for (Card c : Card.values()) say(s, c.title + ": " + getConfig().getString("claimed." + c.name(), "unclaimed"));
            return true;
        }
        if (a.length == 2 && a[0].equalsIgnoreCase("reset") && s.isOp()) {
            for (Card c : Card.values()) if (a[1].equalsIgnoreCase("all") || a[1].equalsIgnoreCase(c.name())) getConfig().set("claimed." + c.name(), null);
            saveConfig();
            say(s, "Claim reset.");
            return true;
        }
        if (a.length == 1 && a[0].equalsIgnoreCase("menu") && s instanceof Player p) { openMenu(p); return true; }
        if (a.length == 1 && a[0].equalsIgnoreCase("recycle") && s instanceof Player p) { recycle(p); return true; }
        if (a.length == 1 && a[0].equalsIgnoreCase("boss") && s instanceof Player p && p.isOp()) { boss(p.getLocation()); return true; }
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
        if (a[1].equalsIgnoreCase("compass")) { give(t, compass()); return true; }
        if (a[1].equalsIgnoreCase("recharge")) { give(t, recharge()); return true; }
        if (a[1].equalsIgnoreCase("soulbinder")) { give(t, soulbinder()); return true; }
        if (a[1].equalsIgnoreCase("silencer")) { give(t, silencer()); return true; }
        if (a[1].equalsIgnoreCase("bow")) { give(t, cardBow()); return true; }
        if (a[1].equalsIgnoreCase("pickaxe")) { give(t, cardPick()); return true; }
        if (a[1].equalsIgnoreCase("shield")) { give(t, cardShield()); return true; }
        if (a[1].equalsIgnoreCase("book")) { give(t, recipeBook()); return true; }
        if (a[1].equalsIgnoreCase("mace")) { give(t, mace()); return true; }
        if (a[1].equalsIgnoreCase("blade")) { give(t, blade()); return true; }
        if (a[1].equalsIgnoreCase("gambler")) { for (Material m : SET) give(t, gambler(m)); return true; }
        if (CHARMS.containsKey(a[1].toLowerCase())) { give(t, charm(a[1].toLowerCase())); return true; }
        ItemStack extra = extraGadget(a[1].toLowerCase());
        if (extra != null) { give(t, extra); return true; }
        if (a[1].equalsIgnoreCase("ticket")) { give(t, ticket()); return true; }
        if (a[1].equalsIgnoreCase("dual")) { give(t, dual()); return true; }
        if (a[1].equalsIgnoreCase("workbench")) { give(t, workbench()); return true; }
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
        if (second(p) != null) fuse(it, equipped(p), second(p));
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
        if (silenced(p)) return;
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

    /* ---------- gadgets ---------- */
    private static final Set<String> GADGETS = Set.of("compass", "recharge", "soulbinder", "silencer", "grapple", "cleanse", "smoke", "recall", "mend", "feather", "storm", "guard", "tonic", "miner", "eye", "icebomb", "firebomb", "gravorb", "ironskin", "tide", "thunder", "lodestone");
    private final Map<UUID, Long> silence = new HashMap<>();

    private ItemStack compass() { return part("Card Compass", "compass", "Finds the nearest card holder"); }
    private ItemStack recharge() { return part("Recharge Crystal", "recharge", "Resets your cooldowns"); }
    private ItemStack soulbinder() { return part("Soulbinder", "soulbinder", "Keeps your equipped cards for your next 2 deaths"); }
    private ItemStack silencer() { return part("Silencer", "silencer", "Look at a player: blocks their abilities for 10s"); }

    private ItemStack extraGadget(String id) {
        return switch (id) {
            case "grapple" -> part("Grappling Hook", id, "Pulls you to the block you look at");
            case "cleanse" -> part("Cleanse Charm", id, "Removes bad effects and silence");
            case "smoke" -> part("Smoke Bomb", id, "Blinds those nearby and hides you");
            case "recall" -> part("Recall Stone", id, "Teleports you to your spawn point");
            case "mend" -> part("Healing Totem", id, "Heals you and nearby players");
            case "feather" -> part("Rocket Feather", id, "Launches you high without fall damage");
            case "storm" -> part("Storm Bottle", id, "Calls lightning where you look");
            case "guard" -> part("Guard Charm", id, "Damage resistance for 10s");
            case "tonic" -> part("Speed Tonic", id, "Speed III for 15s");
            case "miner" -> part("Miner Charm", id, "Haste III and night vision for 30s");
            case "eye" -> part("Night Eye", id, "Night vision, and nearby enemies glow");
            case "icebomb" -> part("Frost Orb", id, "Freezes everything near you");
            case "firebomb" -> part("Fire Bomb", id, "Sets everything near you alight");
            case "gravorb" -> part("Gravity Orb", id, "Lifts everything near you");
            case "ironskin" -> part("Iron Skin", id, "Extra absorption hearts for 30s");
            case "tide" -> part("Tide Pearl", id, "Water breathing and fast swimming for 60s");
            case "thunder" -> part("Thunder Rod", id, "Lightning strikes every enemy near you");
            case "lodestone" -> part("Magnet Shard", id, "Pulls dropped items to you");
            default -> null;
        };
    }

    // A plus shape of one material around a Card Shard, or shards around a centre item
    private void gadgetRecipe(String id, ItemStack result, Material centre, Material around, ItemStack shard) {
        RecipeChoice exact = new RecipeChoice.ExactChoice(shard);
        recipe(id, result, new String[]{" A ", "ABA", " A "},
            Map.of('A', centre == null ? new RecipeChoice.MaterialChoice(around) : exact,
                   'B', centre == null ? exact : new RecipeChoice.MaterialChoice(centre)));
    }

    private boolean silenced(Player p) {
        if (silence.getOrDefault(p.getUniqueId(), 0L) <= System.currentTimeMillis()) return false;
        say(p, "Your cards are silenced.");
        return true;
    }

    private void gadget(Player p, ItemStack it, String id) {
        switch (id) {
            case "compass" -> {
                var found = p.getWorld().getPlayers().stream().filter(o -> !o.equals(p) && equipped(o) != null)
                    .min(Comparator.comparingDouble((Player o) -> o.getLocation().distanceSquared(p.getLocation())));
                if (found.isEmpty()) { say(p, "No card holders in this world."); return; }
                Location to = found.get().getLocation();
                say(p, found.get().getName() + " holds " + equipped(found.get()).title + ": " + (int) to.distance(p.getLocation())
                    + " blocks away at x " + to.getBlockX() + ", z " + to.getBlockZ());
                return; // the compass is not used up
            }
            case "recharge" -> cooldowns.keySet().removeIf(k -> k.startsWith(p.getUniqueId().toString()));
            case "soulbinder" -> {
                NamespacedKey bound = new NamespacedKey(this, "bound_uses");
                if (p.getPersistentDataContainer().getOrDefault(bound, PersistentDataType.INTEGER, 0) > 0) { say(p, "You are already bound."); return; }
                p.getPersistentDataContainer().set(bound, PersistentDataType.INTEGER, 2);
            }
            case "grapple" -> {
                String key = p.getUniqueId() + "grapple";
                Block b = p.getTargetBlockExact(30);
                if (b == null || cooldowns.getOrDefault(key, 0L) > System.currentTimeMillis()) return;
                cooldowns.put(key, System.currentTimeMillis() + 8000);
                p.setVelocity(toward(p.getLocation(), b.getLocation().add(0.5, 2, 0.5), 1.8));
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 120, 0));
                return; // reusable
            }
            case "cleanse" -> {
                for (PotionEffectType t : new PotionEffectType[]{PotionEffectType.POISON, PotionEffectType.WITHER, PotionEffectType.SLOWNESS,
                        PotionEffectType.BLINDNESS, PotionEffectType.DARKNESS, PotionEffectType.WEAKNESS, PotionEffectType.LEVITATION,
                        PotionEffectType.MINING_FATIGUE}) p.removePotionEffect(t);
                p.setFireTicks(0);
                silence.remove(p.getUniqueId());
            }
            case "smoke" -> {
                nearby(p, 6).forEach(t -> effect(t, PotionEffectType.BLINDNESS, 6, 1));
                effect(p, PotionEffectType.INVISIBILITY, 6, 1);
                p.getWorld().spawnParticle(Particle.LARGE_SMOKE, p.getLocation().add(0, 1, 0), 200, 2, 1, 2, 0.02);
            }
            case "recall" -> {
                Location home = p.getRespawnLocation();
                p.teleport(home != null ? home : getServer().getWorlds().get(0).getSpawnLocation());
            }
            case "feather" -> {
                p.setVelocity(new Vector(0, 1.8, 0));
                effect(p, PotionEffectType.SLOW_FALLING, 10, 1);
            }
            case "storm" -> {
                Block b = p.getTargetBlockExact(30);
                if (b == null) { say(p, "Look at a block within 30 blocks."); return; }
                Location at = b.getLocation().add(0.5, 1, 0.5);
                b.getWorld().strikeLightningEffect(at);
                for (Entity x : b.getWorld().getNearbyEntities(at, 3, 3, 3))
                    if (x instanceof LivingEntity le && !x.equals(p)) le.damage(8, p);
            }
            case "guard" -> effect(p, PotionEffectType.RESISTANCE, 10, 2);
            case "tonic" -> effect(p, PotionEffectType.SPEED, 15, 3);
            case "miner" -> { effect(p, PotionEffectType.HASTE, 30, 3); effect(p, PotionEffectType.NIGHT_VISION, 30, 1); }
            case "eye" -> {
                effect(p, PotionEffectType.NIGHT_VISION, 60, 1);
                nearby(p, 30).forEach(t -> effect(t, PotionEffectType.GLOWING, 10, 1));
            }
            case "icebomb" -> {
                if (!each(nearby(p, 6), t -> { effect(t, PotionEffectType.SLOWNESS, 6, 4); t.setFreezeTicks(240); })) return;
            }
            case "firebomb" -> {
                if (!each(nearby(p, 6), t -> { t.setFireTicks(120); t.damage(3, p); })) return;
            }
            case "gravorb" -> {
                if (!each(nearby(p, 6), t -> effect(t, PotionEffectType.LEVITATION, 6, 2))) return;
            }
            case "ironskin" -> effect(p, PotionEffectType.ABSORPTION, 30, 4);
            case "tide" -> { effect(p, PotionEffectType.WATER_BREATHING, 60, 1); effect(p, PotionEffectType.DOLPHINS_GRACE, 60, 1); }
            case "thunder" -> {
                if (!each(nearby(p, 8), t -> { t.getWorld().strikeLightningEffect(t.getLocation()); t.damage(6, p); })) return;
            }
            case "lodestone" -> {
                for (Entity x : p.getNearbyEntities(15, 15, 15)) if (x instanceof Item) x.teleport(p.getLocation());
            }
            case "mend" -> {
                effect(p, PotionEffectType.REGENERATION, 8, 3);
                for (Entity x : p.getNearbyEntities(6, 6, 6)) if (x instanceof Player o) effect(o, PotionEffectType.REGENERATION, 8, 2);
            }
            case "silencer" -> {
                if (!(p.getTargetEntity(8) instanceof Player t)) { say(p, "Look at a player within 8 blocks."); return; }
                silence.put(t.getUniqueId(), System.currentTimeMillis() + 10_000);
                say(t, "Your cards are silenced for 10s.");
            }
            default -> { return; }
        }
        it.setAmount(it.getAmount() - 1);
        p.playSound(p, Sound.BLOCK_BEACON_POWER_SELECT, 1, 1.5f);
    }

    /* ---------- charms and the charm slot ---------- */
    private record Charm(String name, String lore, PotionEffectType effect, int level, Material ingredient) {}

    private static final Map<String, Charm> CHARMS = Map.of(
        "swiftcharm", new Charm("Swift Charm", "Speed while slotted", PotionEffectType.SPEED, 0, Material.SUGAR),
        "powercharm", new Charm("Power Charm", "Strength while slotted", PotionEffectType.STRENGTH, 0, Material.BLAZE_ROD),
        "stonecharm", new Charm("Stone Charm", "Resistance while slotted", PotionEffectType.RESISTANCE, 0, Material.IRON_BLOCK),
        "embercharm", new Charm("Ember Charm", "Fire resistance while slotted", PotionEffectType.FIRE_RESISTANCE, 0, Material.MAGMA_CREAM),
        "owlcharm", new Charm("Owl Charm", "Night vision while slotted", PotionEffectType.NIGHT_VISION, 0, Material.GOLDEN_CARROT),
        "heartcharm", new Charm("Heart Charm", "Four extra hearts while slotted", PotionEffectType.HEALTH_BOOST, 1, Material.GOLDEN_APPLE),
        "cloudcharm", new Charm("Cloud Charm", "No fall damage while slotted", null, 0, Material.FEATHER),
        "luckcharm", new Charm("Lucky Charm", "Luck while slotted", PotionEffectType.LUCK, 0, Material.EMERALD));

    private final Set<Inventory> charmMenus = new HashSet<>();

    private NamespacedKey charmKey() { return new NamespacedKey(this, "charm_slot"); }

    private ItemStack charm(String id) {
        Charm c = CHARMS.get(id);
        return item(c.name(), id, new NamespacedKey(this, "part"), id, c.lore(), "Right-click to slot it");
    }

    private String charmId(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        String id = it.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(this, "part"), PersistentDataType.STRING);
        return id != null && CHARMS.containsKey(id) ? id : null;
    }

    private ItemStack slotted(Player p) {
        byte[] b = p.getPersistentDataContainer().get(charmKey(), PersistentDataType.BYTE_ARRAY);
        return b == null ? null : ItemStack.deserializeBytes(b);
    }

    private void charmTick(Player p) {
        String id = charmId(slotted(p));
        if (id == null) return;
        Charm c = CHARMS.get(id);
        if (c.effect() != null) effect(p, c.effect(), c.effect() == PotionEffectType.NIGHT_VISION ? 15 : 2, c.level() + 1);
    }

    private void openCharmSlot(Player p) {
        Inventory inv = Bukkit.createInventory(null, 9, Component.text("Charm Slot"));
        for (int i = 0; i < 9; i++) if (i != 4) inv.setItem(i, button(Material.GRAY_STAINED_GLASS_PANE, " "));
        inv.setItem(4, slotted(p));
        p.getPersistentDataContainer().remove(charmKey());
        charmMenus.add(inv);
        p.openInventory(inv);
    }

    @EventHandler public void onCharmClick(org.bukkit.event.inventory.InventoryClickEvent e) {
        if (!charmMenus.contains(e.getView().getTopInventory())) return;
        int slot = e.getRawSlot();
        if (e.getClick() == org.bukkit.event.inventory.ClickType.DOUBLE_CLICK || (slot >= 0 && slot < 9 && slot != 4)) e.setCancelled(true);
    }

    @EventHandler public void onCharmDrag(org.bukkit.event.inventory.InventoryDragEvent e) {
        if (charmMenus.contains(e.getView().getTopInventory()) && e.getRawSlots().stream().anyMatch(i -> i < 9 && i != 4))
            e.setCancelled(true);
    }

    @EventHandler public void onCharmClose(org.bukkit.event.inventory.InventoryCloseEvent e) {
        if (!charmMenus.remove(e.getInventory()) || !(e.getPlayer() instanceof Player p)) return;
        ItemStack it = e.getInventory().getItem(4);
        if (it == null) return;
        if (charmId(it) != null && it.getAmount() == 1) p.getPersistentDataContainer().set(charmKey(), PersistentDataType.BYTE_ARRAY, it.serializeAsBytes());
        else give(p, it);
    }

    @EventHandler public void onCharmFall(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && e.getCause() == EntityDamageEvent.DamageCause.FALL
                && "cloudcharm".equals(charmId(slotted(p)))) e.setCancelled(true);
    }

    @EventHandler public void onCharmDeath(PlayerDeathEvent e) {
        Player p = e.getEntity();
        ItemStack it = slotted(p);
        if (it == null || e.getKeepInventory()) return;
        e.getDrops().add(it);
        p.getPersistentDataContainer().remove(charmKey());
    }

    /* ---------- Card Blade ---------- */
    private ItemStack gear(Material type, String name, String id, String lore) {
        ItemStack it = new ItemStack(type);
        ItemMeta m = it.getItemMeta();
        m.displayName(title(name, NamedTextColor.LIGHT_PURPLE));
        m.lore(List.of(line(lore, NamedTextColor.GRAY)));
        m.getPersistentDataContainer().set(new NamespacedKey(this, "gear"), PersistentDataType.STRING, id);
        it.setItemMeta(m);
        return it;
    }

    private boolean isGear(ItemStack it, String id) {
        return it != null && it.hasItemMeta()
            && id.equals(it.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(this, "gear"), PersistentDataType.STRING));
    }

    private ItemStack blade() {
        ItemStack it = gear(Material.NETHERITE_SWORD, "Card Blade", "blade", "Each hit takes 1s off your card cooldowns");
        it.addUnsafeEnchantment(Enchantment.SHARPNESS, 6);
        ItemMeta m = it.getItemMeta();
        m.setItemModel(new NamespacedKey("cards", "blade"));
        it.setItemMeta(m);
        return it;
    }

    @EventHandler(ignoreCancelled = true) public void onBlade(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player p) || e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK
                || !isGear(p.getInventory().getItemInMainHand(), "blade")) return;
        cooldowns.replaceAll((k, v) -> k.startsWith(p.getUniqueId().toString()) && !k.endsWith("totem") ? v - 1000 : v);
    }

    /* ---------- Gambler armor set: 25% shorter cooldowns ---------- */
    private static final Material[] SET = {Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE, Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS};

    private ItemStack gambler(Material type) {
        String part = type.name().substring(type.name().indexOf('_') + 1).toLowerCase();
        ItemStack it = gear(type, "Gambler's " + part, "gambler", "Full set: 25% shorter card cooldowns");
        it.addUnsafeEnchantment(Enchantment.PROTECTION, 3);
        return it;
    }

    private boolean fullSet(Player p) {
        return Arrays.stream(p.getInventory().getArmorContents()).filter(a -> isGear(a, "gambler")).count() == 4;
    }

    /* ---------- card levels: 10 kills per level, max 5, 5% shorter cooldowns each ---------- */
    private int cardLevel(Player p, Card c) {
        return Math.min(5, p.getPersistentDataContainer().getOrDefault(
            new NamespacedKey(this, "xp_" + c.name().toLowerCase()), PersistentDataType.INTEGER, 0) / 10);
    }

    @EventHandler public void onCardXp(EntityDeathEvent e) {
        Player p = e.getEntity().getKiller();
        if (p == null || equipped(p) == null || e.getEntity().getScoreboardTags().contains("card_dummy")) return;
        Card c = equipped(p);
        NamespacedKey key = new NamespacedKey(this, "xp_" + c.name().toLowerCase());
        int before = cardLevel(p, c);
        p.getPersistentDataContainer().set(key, PersistentDataType.INTEGER,
            p.getPersistentDataContainer().getOrDefault(key, PersistentDataType.INTEGER, 0) + 1);
        if (cardLevel(p, c) > before) say(p, c.title + " reached level " + cardLevel(p, c) + "!");
    }

    /* ---------- duels: nobody dies, nothing drops ---------- */
    private final Map<UUID, UUID> challenges = new HashMap<>();
    private final Map<UUID, UUID> duels = new HashMap<>();

    private void challenge(Player p, Player target) {
        if (target == null || target.equals(p)) { say(p, "Pick another online player."); return; }
        challenges.put(target.getUniqueId(), p.getUniqueId());
        say(target, p.getName() + " challenges you to a card duel. Type /card accept");
        say(p, "Challenge sent.");
    }

    private void accept(Player p) {
        UUID from = challenges.remove(p.getUniqueId());
        Player other = from == null ? null : getServer().getPlayer(from);
        if (other == null || duels.containsKey(from) || duels.containsKey(p.getUniqueId())) { say(p, "No duel to accept."); return; }
        duels.put(from, p.getUniqueId());
        duels.put(p.getUniqueId(), from);
        for (Player x : List.of(p, other)) {
            heal(x, 100);
            say(x, "Duel started!");
        }
    }

    private void endDuel(Player loser) {
        UUID id = duels.remove(loser.getUniqueId());
        if (id == null) return;
        duels.remove(id);
        Player winner = getServer().getPlayer(id);
        if (winner == null) return;
        heal(winner, 100);
        Bukkit.broadcast(Component.text(winner.getName() + " beat " + loser.getName() + " in a card duel!", NamedTextColor.GOLD));
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onDuelHit(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player p) || !duels.containsKey(p.getUniqueId()) || e.getFinalDamage() < p.getHealth()) return;
        Entity source = e.getDamager();
        if (source instanceof Projectile shot && shot.getShooter() instanceof Player shooter) source = shooter;
        if (!source.getUniqueId().equals(duels.get(p.getUniqueId()))) return;
        e.setCancelled(true);
        heal(p, 100);
        endDuel(p);
    }

    @EventHandler public void onDuelQuit(PlayerQuitEvent e) { endDuel(e.getPlayer()); }
    @EventHandler public void onDuelDeath(PlayerDeathEvent e) { endDuel(e.getEntity()); }

    /* ---------- boss: The Joker ---------- */
    private void joker(Location at) {
        Zombie z = at.getWorld().spawn(at.clone().add(3, 0, 3), Zombie.class, x -> {
            x.addScoreboardTag("card_joker");
            x.setAdult();
            x.setShouldBurnInDay(false);
            x.customName(Component.text("The Joker", NamedTextColor.GREEN));
            x.setCustomNameVisible(true);
            x.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).setBaseValue(200);
            x.setHealth(200);
            x.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, PotionEffect.INFINITE_DURATION, 0));
            x.getEquipment().setItemInMainHand(new ItemStack(Material.GOLDEN_SWORD));
            ItemStack hat = new ItemStack(Material.PAPER);
            ItemMeta hm = hat.getItemMeta();
            hm.setItemModel(new NamespacedKey("cards", "joker_hat"));
            hat.setItemMeta(hm);
            x.getEquipment().setHelmet(hat);
            x.getEquipment().setDropChance(EquipmentSlot.HEAD, 0);
        });
        new BukkitRunnable() {
            public void run() {
                if (!z.isValid() || z.isDead()) { cancel(); return; }
                if (!(z.getTarget() instanceof Player t)) return;
                Location mine = z.getLocation();
                z.teleport(t.getLocation());
                t.teleport(mine);
                say(t, "The Joker swapped places with you!");
            }
        }.runTaskTimer(this, 100, 120);
    }

    @EventHandler public void onJoker(EntityDeathEvent e) {
        LivingEntity dead = e.getEntity();
        if (dead.getScoreboardTags().contains("card_joker")) {
            ItemStack loot = shard();
            loot.setAmount(12);
            e.getDrops().add(loot);
            e.setDroppedExp(300);
        } else if (dead instanceof Zombie && dead.getKiller() != null && dead.getWorld().getTime() >= 13000
                && !dead.getScoreboardTags().contains("card_dummy")
                && !dead.getPersistentDataContainer().has(minionKey, PersistentDataType.STRING)
                && new Random().nextInt(100) == 0) {
            joker(dead.getLocation());
            say(dead.getKiller(), "The Joker has appeared!");
        }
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
        ItemStack it = gear(Material.MACE, "Card Mace", "mace", "Sneak + right-click to leap. Smash to send a shockwave");
        ItemMeta m = it.getItemMeta();
        m.setItemModel(new NamespacedKey("cards", "mace"));
        it.setItemMeta(m);
        return it;
    }

    @EventHandler public void onMaceLeap(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (e.getHand() != EquipmentSlot.HAND || (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK)
                || !p.isSneaking() || !isGear(e.getItem(), "mace")) return;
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

    private void openBook(Player p) {
        Inventory inv = Bukkit.createInventory(null, 54, Component.text("Card Recipes: click an item"));
        for (ShapedRecipe r : modRecipes()) inv.addItem(r.getResult());
        books.add(inv);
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
        ItemStack clicked = e.getCurrentItem().clone();
        getServer().getScheduler().runTask(this, () -> {
            if (detail && slot == 49) openBook(p);
            else if (!detail) modRecipes().stream().filter(r -> r.getResult().isSimilar(clicked)).findFirst().ifPresent(r -> openRecipe(p, r));
        });
    }

    @EventHandler public void onBookDrag(org.bukkit.event.inventory.InventoryDragEvent e) {
        if (books.contains(e.getView().getTopInventory())) e.setCancelled(true);
    }
    @EventHandler public void onBookClose(org.bukkit.event.inventory.InventoryCloseEvent e) { books.remove(e.getInventory()); }

    /* ---------- Card Bow, Pickaxe and Shield ---------- */
    private ItemStack cardBow() { return gear(Material.BOW, "Card Bow", "bow", "Arrows burst on impact without breaking blocks"); }
    private ItemStack cardPick() { return gear(Material.DIAMOND_PICKAXE, "Card Pickaxe", "pickaxe", "Mines a whole ore vein at once"); }
    private ItemStack cardShield() { return gear(Material.SHIELD, "Card Shield", "shield", "Blocking a hit throws the attacker back"); }

    @EventHandler(ignoreCancelled = true) public void onBowShot(EntityShootBowEvent e) {
        if (e.getEntity() instanceof Player && isGear(e.getBow(), "bow")) e.getProjectile().addScoreboardTag("card_arrow");
    }

    @EventHandler public void onBowHit(ProjectileHitEvent e) {
        if (!e.getEntity().getScoreboardTags().remove("card_arrow")) return;
        Entity shooter = e.getEntity().getShooter() instanceof Entity x ? x : null;
        e.getEntity().getWorld().createExplosion(e.getEntity().getLocation(), 2f, false, false, shooter);
        e.getEntity().remove();
    }

    private boolean veining;

    @EventHandler(ignoreCancelled = true) public void onVein(org.bukkit.event.block.BlockBreakEvent e) {
        Player p = e.getPlayer();
        ItemStack tool = p.getInventory().getItemInMainHand();
        Material ore = e.getBlock().getType();
        if (veining || !isGear(tool, "pickaxe") || !ore.name().endsWith("_ORE")) return;
        veining = true;
        Deque<Block> open = new ArrayDeque<>(List.of(e.getBlock()));
        Set<Block> seen = new HashSet<>(open);
        while (!open.isEmpty() && seen.size() < 32) {
            Block from = open.poll();
            for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
                Block b = from.getRelative(x, y, z);
                if (b.getType() != ore || !seen.add(b)) continue;
                open.add(b);
                if (new org.bukkit.event.block.BlockBreakEvent(b, p).callEvent()) b.breakNaturally(tool);
            }
        }
        veining = false;
    }

    @EventHandler public void onShieldBlock(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player p) || !p.isBlocking() || !(e.getDamager() instanceof LivingEntity attacker)) return;
        if (!isGear(p.getInventory().getItemInMainHand(), "shield") && !isGear(p.getInventory().getItemInOffHand(), "shield")) return;
        Vector away = toward(p.getLocation(), attacker.getLocation(), 1.2).setY(0.4);
        getServer().getScheduler().runTask(this, () -> attacker.setVelocity(away));
    }

    /* ---------- quests: rewards are shards and XP, never cards ---------- */
    private static final EntityType[] QUEST_MOBS = {EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.CREEPER};

    private NamespacedKey questKey(String name) { return new NamespacedKey(this, "quest_" + name); }

    private void quest(Player p) {
        var data = p.getPersistentDataContainer();
        if (!data.has(questKey("mob"), PersistentDataType.STRING)) {
            long ready = data.getOrDefault(questKey("ready"), PersistentDataType.LONG, 0L);
            if (ready > System.currentTimeMillis()) {
                say(p, "Next quest in " + (ready - System.currentTimeMillis()) / 60000 + " minutes.");
                return;
            }
            data.set(questKey("mob"), PersistentDataType.STRING, QUEST_MOBS[new Random().nextInt(QUEST_MOBS.length)].name());
            data.set(questKey("left"), PersistentDataType.INTEGER, 15);
        }
        say(p, "Quest: kill " + data.get(questKey("left"), PersistentDataType.INTEGER) + " more "
            + data.get(questKey("mob"), PersistentDataType.STRING).toLowerCase() + "s.");
    }

    @EventHandler public void onQuestKill(EntityDeathEvent e) {
        Player p = e.getEntity().getKiller();
        if (p == null) return;
        var data = p.getPersistentDataContainer();
        String mob = data.get(questKey("mob"), PersistentDataType.STRING);
        if (mob == null || !e.getEntity().getType().name().equals(mob)) return;
        int left = data.getOrDefault(questKey("left"), PersistentDataType.INTEGER, 1) - 1;
        if (left > 0) { data.set(questKey("left"), PersistentDataType.INTEGER, left); return; }
        data.remove(questKey("mob"));
        data.set(questKey("ready"), PersistentDataType.LONG, System.currentTimeMillis() + 3_600_000);
        ItemStack reward = shard();
        reward.setAmount(4);
        give(p, reward);
        p.giveExp(100);
        say(p, "Quest complete: 4 Card Shards and 100 XP.");
    }

    /* ---------- library build ---------- */
    private void library(Player p) {
        builds.push(new ArrayList<>());
        Block mid = ahead(p, 9);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            boolean wall = Math.abs(x) == 5 || Math.abs(z) == 5;
            boolean corner = Math.abs(x) == 5 && Math.abs(z) == 5;
            set(mid.getRelative(x, -1, z), Material.DARK_OAK_PLANKS);
            set(mid.getRelative(x, 5, z), Material.SPRUCE_PLANKS);
            for (int y = 0; y < 5; y++) {
                boolean door = y < 3 && (x == 0 || z == 0);
                Material m = !wall || door ? Material.AIR : corner ? Material.DARK_OAK_LOG : y == 3 ? Material.DARK_OAK_PLANKS : Material.BOOKSHELF;
                set(mid.getRelative(x, y, z), m);
            }
        }
        for (int x : new int[]{-3, 3}) for (int z : new int[]{-3, 3}) set(mid.getRelative(x, 4, z), Material.SEA_LANTERN);
        set(mid, Material.CARTOGRAPHY_TABLE);
        mid.getChunk().getPersistentDataContainer().set(spot(mid), PersistentDataType.BYTE, (byte) 1);
        set(mid.getRelative(2, 0, 2), Material.LECTERN);
        set(mid.getRelative(-2, 0, -2), Material.ENCHANTING_TABLE);
        say(p, "Card Library built. /card build undo removes it.");
    }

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
        set(bench, Material.CARTOGRAPHY_TABLE);
        bench.getChunk().getPersistentDataContainer().set(spot(bench), PersistentDataType.BYTE, (byte) 1);
        p.getWorld().strikeLightningEffect(mid.getLocation().add(0.5, 8, 0.5));
        say(p, "Card Shrine built. /card build undo removes it.");
    }

    private void arena(Player p) {
        builds.push(new ArrayList<>());
        Block mid = ahead(p, 16);
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > 12.5) continue;
            set(mid.getRelative(x, -1, z), d < 2 ? Material.CRYING_OBSIDIAN : Material.DEEPSLATE_TILES);
            for (int y = 0; y <= 6; y++) set(mid.getRelative(x, y, z), Material.AIR);
            boolean gate = Math.abs(x) <= 1;
            if (d > 11.5 && !gate) {
                for (int y = 0; y < 3; y++) set(mid.getRelative(x, y, z), Material.DEEPSLATE_BRICKS);
                if ((x + z) % 5 == 0) set(mid.getRelative(x, 3, z), Material.SOUL_LANTERN);
            }
        }
        say(p, "Dealer Arena built. Use a Dealer Ticket inside to fight.");
    }

    private void undoBuild(Player p) {
        List<org.bukkit.block.BlockState> last = builds.poll();
        if (last == null) { say(p, "Nothing to undo since the last restart."); return; }
        for (int i = last.size() - 1; i >= 0; i--) last.get(i).update(true, false);
        say(p, "Build removed.");
    }

    /* ---------- recycling ---------- */
    private ItemStack ticket() { return part("Dealer Ticket", "ticket", "Right-click to summon The Dealer"); }

    private void recycle(Player p) {
        ItemStack it = p.getInventory().getItemInMainHand();
        if (!it.hasItemMeta() || !it.getItemMeta().getPersistentDataContainer().has(cardKey, PersistentDataType.STRING)) {
            say(p, "Hold the card you want to recycle.");
            return;
        }
        boolean up = it.getItemMeta().getPersistentDataContainer().has(upKey, PersistentDataType.BYTE);
        p.getInventory().setItemInMainHand(null);
        ItemStack shards = shard();
        shards.setAmount(up ? 4 : 2);
        give(p, shards);
    }

    /* ---------- boss: The Dealer ---------- */
    private final Map<WitherSkeleton, org.bukkit.boss.BossBar> bosses = new HashMap<>();

    private void boss(Location at) {
        WitherSkeleton b = at.getWorld().spawn(at.clone().add(3, 0, 3), WitherSkeleton.class, x -> {
            x.addScoreboardTag("card_boss");
            x.setPersistent(false);
            x.customName(Component.text("The Dealer", NamedTextColor.DARK_PURPLE));
            x.setCustomNameVisible(true);
            var hp = x.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
            hp.setBaseValue(300);
            x.setHealth(300);
        });
        var bar = Bukkit.createBossBar("The Dealer", org.bukkit.boss.BarColor.PURPLE, org.bukkit.boss.BarStyle.SOLID);
        bosses.put(b, bar);
        new BukkitRunnable() {
            int ticks = 0;
            public void run() {
                if (!b.isValid() || b.isDead()) { bar.removeAll(); bosses.remove(b); cancel(); return; }
                bar.setProgress(Math.max(0, Math.min(1, b.getHealth() / 300)));
                bar.removeAll();
                List<Player> close = b.getWorld().getPlayers().stream().filter(o -> o.getLocation().distanceSquared(b.getLocation()) < 900).toList();
                close.forEach(bar::addPlayer);
                if (++ticks % 8 != 0) return;
                for (Player o : close) {
                    if (o.getGameMode() == GameMode.CREATIVE || o.getGameMode() == GameMode.SPECTATOR) continue;
                    switch (new Random().nextInt(3)) {
                        case 0 -> { o.getWorld().strikeLightningEffect(o.getLocation()); o.damage(6, b); }
                        case 1 -> o.setVelocity(new Vector(0, 1.1, 0));
                        default -> o.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 120, 1));
                    }
                }
            }
        }.runTaskTimer(this, 0, 20);
    }

    @EventHandler public void onBossDeath(EntityDeathEvent e) {
        if (!e.getEntity().getScoreboardTags().contains("card_boss")) return;
        ItemStack cores = core();
        cores.setAmount(3);
        e.getDrops().add(cores);
        e.setDroppedExp(500);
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
        if (data.has(fuseKey, PersistentDataType.STRING)) mine.set(fuseKey, PersistentDataType.STRING, data.get(fuseKey, PersistentDataType.STRING));
        else mine.remove(fuseKey);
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

    /* ---------- Card Workbench ---------- */
    private final Set<Inventory> benches = new HashSet<>();

    private ItemStack workbench() {
        ItemStack it = new ItemStack(Material.CARTOGRAPHY_TABLE);
        ItemMeta m = it.getItemMeta();
        m.displayName(title("Card Workbench", NamedTextColor.GOLD));
        m.getPersistentDataContainer().set(benchKey, PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(m);
        return it;
    }

    private NamespacedKey spot(Block b) { return new NamespacedKey(this, "bench_" + b.getX() + "_" + b.getY() + "_" + b.getZ()); }

    private boolean isBench(Block b) {
        return b != null && b.getType() == Material.CARTOGRAPHY_TABLE && b.getChunk().getPersistentDataContainer().has(spot(b), PersistentDataType.BYTE);
    }

    @EventHandler(ignoreCancelled = true) public void onBenchPlace(org.bukkit.event.block.BlockPlaceEvent e) {
        var data = e.getBlockPlaced().getChunk().getPersistentDataContainer();
        ItemMeta m = e.getItemInHand().getItemMeta();
        if (m != null && m.getPersistentDataContainer().has(benchKey, PersistentDataType.BYTE))
            data.set(spot(e.getBlockPlaced()), PersistentDataType.BYTE, (byte) 1);
        else data.remove(spot(e.getBlockPlaced()));
    }

    @EventHandler(ignoreCancelled = true) public void onBenchBreak(org.bukkit.event.block.BlockBreakEvent e) {
        Block b = e.getBlock();
        if (!isBench(b)) return;
        e.setDropItems(false);
        b.getChunk().getPersistentDataContainer().remove(spot(b));
        b.getWorld().dropItemNaturally(b.getLocation(), workbench());
    }

    private ItemStack button(Material type, String name) {
        ItemStack it = new ItemStack(type);
        ItemMeta m = it.getItemMeta();
        m.displayName(title(name, NamedTextColor.YELLOW));
        it.setItemMeta(m);
        return it;
    }

    private void openBench(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, Component.text("Combine two upgraded cards"));
        for (int i = 0; i < 27; i++) if (i != 11 && i != 15) inv.setItem(i, button(Material.GRAY_STAINED_GLASS_PANE, " "));
        inv.setItem(13, button(Material.ANVIL, "Combine: left = main, right = F ability"));
        benches.add(inv);
        p.openInventory(inv);
    }

    private Card second(Player p) {
        String id = p.getPersistentDataContainer().get(fuseKey, PersistentDataType.STRING);
        return id == null ? null : Card.valueOf(id.toUpperCase());
    }

    private void fuse(ItemStack it, Card main, Card other) {
        ItemMeta m = it.getItemMeta();
        m.getPersistentDataContainer().set(fuseKey, PersistentDataType.STRING, other.name().toLowerCase());
        m.displayName(title(main.title + " + " + other.title + " Card", NamedTextColor.LIGHT_PURPLE));
        it.setItemMeta(m);
    }

    private Card fusable(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        var d = it.getItemMeta().getPersistentDataContainer();
        String id = d.get(cardKey, PersistentDataType.STRING);
        if (id == null || !d.has(upKey, PersistentDataType.BYTE) || d.has(fuseKey, PersistentDataType.STRING)) return null;
        return Card.valueOf(id.toUpperCase());
    }

    @EventHandler public void onBenchClick(org.bukkit.event.inventory.InventoryClickEvent e) {
        Inventory inv = e.getView().getTopInventory();
        if (!benches.contains(inv) || !(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClick() == org.bukkit.event.inventory.ClickType.DOUBLE_CLICK) { e.setCancelled(true); return; }
        int slot = e.getRawSlot();
        if (slot < 0 || slot >= 27 || slot == 11 || slot == 15) return;
        e.setCancelled(true);
        if (slot != 13) return;
        Card main = fusable(inv.getItem(11)), other = fusable(inv.getItem(15));
        if (main == null || other == null || main == other) { say(p, "Put in two different upgraded cards that aren't combined."); return; }
        if (other == Card.ALCHEMIST) { say(p, "Alchemist has no F ability, so put it on the left."); return; }
        ItemStack result = inv.getItem(11).clone();
        fuse(result, main, other);
        inv.setItem(11, null);
        inv.setItem(15, null);
        give(p, result);
        award(p, "first_fusion");
        p.playSound(p, Sound.BLOCK_ANVIL_USE, 1, 1.2f);
    }

    @EventHandler public void onBenchDrag(org.bukkit.event.inventory.InventoryDragEvent e) {
        if (benches.contains(e.getView().getTopInventory()) && e.getRawSlots().stream().anyMatch(i -> i < 27 && i != 11 && i != 15))
            e.setCancelled(true);
    }

    @EventHandler public void onBenchClose(org.bukkit.event.inventory.InventoryCloseEvent e) {
        if (!benches.remove(e.getInventory()) || !(e.getPlayer() instanceof Player p)) return;
        for (int i : new int[]{11, 15}) if (e.getInventory().getItem(i) != null) give(p, e.getInventory().getItem(i));
    }

    /* ---------- Collector ---------- */
    private final Map<Inventory, Mob> loot = new HashMap<>();

    // Right-clicking directly on a target
    @EventHandler public void onClickEntity(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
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
        for (String id : new String[]{"card_blade", "card_mace", "gambler_diamond_helmet", "gambler_diamond_chestplate",
                "gambler_diamond_leggings", "gambler_diamond_boots"}) e.getPlayer().discoverRecipe(new NamespacedKey(this, id));
        for (String id : new String[]{"recipe_book", "card_bow", "card_pickaxe", "card_shield"}) e.getPlayer().discoverRecipe(new NamespacedKey(this, id));
        for (String id : CHARMS.keySet()) e.getPlayer().discoverRecipe(new NamespacedKey(this, id));
        for (String id : new String[]{"card_shard", "card_core", "card_upgrader", "awaken_card", "card_workbench", "dual_card", "dealer_ticket", "card_compass", "recharge_crystal", "silencer", "soulbinder", "grapple", "cleanse", "smoke", "recall", "mend", "feather", "storm", "guard", "tonic", "miner", "eye", "icebomb", "firebomb", "gravorb", "ironskin", "tide", "thunder", "lodestone"}) e.getPlayer().discoverRecipe(new NamespacedKey(this, id));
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
        advancement("first_fusion", "first_upgrade", "collector", "Fusion", "Combine two cards at a Card Workbench");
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
        if (isBench(e.getClickedBlock()) && !p.isSneaking()) { e.setCancelled(true); openBench(p); return; }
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
        } else if ("ticket".equals(data.get(new NamespacedKey(this, "part"), PersistentDataType.STRING))) {
            e.setCancelled(true);
            it.setAmount(it.getAmount() - 1);
            boss(p.getLocation());
        } else if (charmId(it) != null) {
            e.setCancelled(true);
            ItemStack old = slotted(p);
            mine.set(charmKey(), PersistentDataType.BYTE_ARRAY, it.serializeAsBytes());
            it.setAmount(0);
            if (old != null) give(p, old);
            say(p, "Charm slotted.");
        } else if (GADGETS.contains(data.getOrDefault(new NamespacedKey(this, "part"), PersistentDataType.STRING, ""))) {
            e.setCancelled(true);
            gadget(p, it, data.get(new NamespacedKey(this, "part"), PersistentDataType.STRING));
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
            if (data.has(fuseKey, PersistentDataType.STRING)) mine.set(fuseKey, PersistentDataType.STRING, data.get(fuseKey, PersistentDataType.STRING));
            else mine.remove(fuseKey);
            it.setAmount(0);
            if (oldItem != null) give(p, oldItem);
        } else rightClickAbility(e);
    }

    // First ability: right-click with empty hand (on a block), sword, axe, pickaxe or mace
    private void rightClickAbility(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        Card c = equipped(p);
        if (!hasFirst(c) || (p.isSneaking() && isGear(e.getItem(), "mace"))) return;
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
        if (!upgraded(p) || (equipped(p) == Card.ALCHEMIST && second(p) == null)) return;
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
                p.getPersistentDataContainer().remove(fuseKey);
    }

    private void use(Player p, boolean ult) {
        Card c = ult && second(p) != null ? second(p) : equipped(p);
        if (c == null) { say(p, "Equip a card first: hold it and right-click."); return; }
        if (silenced(p)) return;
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

}
