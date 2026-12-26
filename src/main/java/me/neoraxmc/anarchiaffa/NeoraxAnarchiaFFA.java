package me.neoraxmc.anarchiaffa;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

/**
 * PRAWA AUTORSKIE (C) 2026 neoraxMC.aternos.me
 * Zakaz kopiowania, dekompilacji oraz odsprzedazy bez zgody autora.
 */
public class NeoraxAnarchiaFFA extends JavaPlugin implements Listener, CommandExecutor {

    private final Map<UUID, Long> combat = new HashMap<>();
    private final Map<UUID, Long> pearlCd = new HashMap<>();
    private final Map<UUID, Long> koxCd = new HashMap<>();
    private final Map<UUID, Long> refCd = new HashMap<>();
    private final Map<UUID, Long> rtpCd = new HashMap<>();
    private final Map<UUID, Long> reportCd = new HashMap<>();
    private final Map<UUID, Integer> streak = new HashMap<>();
    private final Map<UUID, Integer> schowekKox = new HashMap<>();
    private final Map<UUID, Integer> schowekRef = new HashMap<>();
    private final Map<UUID, Location> spawnTeleport = new HashMap<>();
    private Location spawnLoc;

    private final String PREFIX = "&8[&4&lANARCHIA FFA&8] ";
    private final int LIMIT_KOX = 2;
    private final int LIMIT_REF = 12;

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        String[] cmds = {"rtp", "kit", "spawn", "setspawn", "schowek", "report", "killstreak"};
        for (String c : cmds) {
            if (getCommand(c) != null) getCommand(c).setExecutor(this);
        }
        spawnLoc = Bukkit.getWorlds().get(0).getSpawnLocation();

        Bukkit.getScheduler().runTaskTimer(this, () -> {
            long now = System.currentTimeMillis();
            for (Player p : Bukkit.getOnlinePlayers()) {
                checkLimits(p);
                if (combat.containsKey(p.getUniqueId())) {
                    long left = (combat.get(p.getUniqueId()) - now) / 1000L;
                    if (left > 0) {
                        p.sendActionBar(color("&c⚔ ANTYLOGOUT &8» &7Nie wylogowuj sie przez: &e&l" + left + "s"));
                    } else {
                        combat.remove(p.getUniqueId());
                        p.sendActionBar(color("&a✔ Mozesz sie bezpiecznie wylogowac!"));
                    }
                }
            }
        }, 20L, 20L);
    }

    private Component color(String s) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(s);
    }

    // 1. Anty-Nogi (Pajeczyny znikaja po 12s) + 9. Blokada Krysztalow i Kotwic
    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        Material m = e.getBlock().getType();
        if (m == Material.COBWEB) {
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (e.getBlock().getType() == Material.COBWEB) e.getBlock().setType(Material.AIR);
            }, 240L);
        } else if (m == Material.RESPAWN_ANCHOR && !e.getPlayer().hasPermission("neorax.ffa.admin")) {
            e.setCancelled(true);
            e.getPlayer().sendMessage(color(PREFIX + "&cKotwice odrodzenia sa zablokowane na FFA!"));
        }
    }

    @EventHandler
    public void onCrystalSpawn(EntitySpawnEvent e) {
        if (e.getEntity() instanceof EnderCrystal) {
            e.setCancelled(true);
        }
    }

    // 2. Szybkie efekty Koxa + 4. Cooldown na Kox i Ref
    @EventHandler
    public void onConsume(PlayerItemConsumeEvent e) {
        Player p = e.getPlayer();
        Material m = e.getItem().getType();
        long now = System.currentTimeMillis();

        if (m == Material.ENCHANTED_GOLDEN_APPLE) {
            if (koxCd.containsKey(p.getUniqueId()) && koxCd.get(p.getUniqueId()) > now) {
                long left = (koxCd.get(p.getUniqueId()) - now) / 1000L + 1;
                e.setCancelled(true);
                p.sendMessage(color(PREFIX + "&cKolejnego Koxa zjesz za &e" + left + "s&c!"));
                return;
            }
            koxCd.put(p.getUniqueId(), now + 30000L);
            p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 160, 2));
            p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 2400, 3));
        } else if (m == Material.GOLDEN_APPLE) {
            if (refCd.containsKey(p.getUniqueId()) && refCd.get(p.getUniqueId()) > now) {
                long left = (refCd.get(p.getUniqueId()) - now) / 1000L + 1;
                e.setCancelled(true);
                p.sendMessage(color(PREFIX + "&cKolejnego Refa zjesz za &e" + left + "s&c!"));
                return;
            }
            refCd.put(p.getUniqueId(), now + 8000L);
        }
    }

    // 3. Cooldown na Perly (12s)
    @EventHandler
    public void onPearl(ProjectileLaunchEvent e) {
        if (e.getEntity().getShooter() instanceof Player p && e.getEntityType().name().equals("ENDER_PEARL")) {
            long now = System.currentTimeMillis();
            if (pearlCd.containsKey(p.getUniqueId()) && pearlCd.get(p.getUniqueId()) > now) {
                long left = (pearlCd.get(p.getUniqueId()) - now) / 1000L + 1;
                e.setCancelled(true);
                p.sendMessage(color(PREFIX + "&cKolejna perle rzucisz za &e" + left + "s&c!"));
                return;
            }
            pearlCd.put(p.getUniqueId(), now + 12000L);
        }
    }

    // AntyLogout przy uderzeniu
    @EventHandler
    public void onDamage(EntityDamageByEntityEvent e) {
        if (e.getEntity() instanceof Player victim && e.getDamager() instanceof Player attacker && victim != attacker) {
            combat.put(victim.getUniqueId(), System.currentTimeMillis() + 20000L);
            combat.put(attacker.getUniqueId(), System.currentTimeMillis() + 20000L);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        if (combat.containsKey(p.getUniqueId()) && combat.get(p.getUniqueId()) > System.currentTimeMillis()) {
            combat.remove(p.getUniqueId());
            p.setHealth(0.0);
            Bukkit.broadcast(color(PREFIX + "&cGracz &e" + p.getName() + " &cwylogowal sie podczas walki i zginal!"));
        }
        streak.remove(p.getUniqueId());
    }

    // 5. Nagroda za zabojstwo + 6. Glowa gracza + 11. Killstreak
    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player victim = e.getEntity();
        combat.remove(victim.getUniqueId());
        streak.put(victim.getUniqueId(), 0);

        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) skull.getItemMeta();
        if (meta != null) {
            meta.setOwningPlayer(victim);
            meta.displayName(color("&cGlowa gracza &e" + victim.getName()));
            skull.setItemMeta(meta);
        }
        e.getDrops().add(skull);

        Player killer = victim.getKiller();
        if (killer != null && killer != victim) {
            String ipK = killer.getAddress() != null ? killer.getAddress().getAddress().getHostAddress() : "1";
            String ipV = victim.getAddress() != null ? victim.getAddress().getAddress().getHostAddress() : "2";
            if (!ipK.equals(ipV)) {
                killer.setHealth(Math.min(20.0, killer.getHealth() + 8.0));
                killer.getInventory().addItem(new ItemStack(Material.GOLDEN_APPLE, 2));
                int ks = streak.getOrDefault(killer.getUniqueId(), 0) + 1;
                streak.put(killer.getUniqueId(), ks);
                killer.sendMessage(color(PREFIX + "&aZabiles &e" + victim.getName() + "&a! Otrzymales &c+4 ❤ &aoraz &e2x Ref&a! Seria: &6&l" + ks));
                if (ks % 5 == 0) {
                    killer.getInventory().addItem(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1));
                    Bukkit.broadcast(color(PREFIX + "&6Gracz &e" + killer.getName() + " &6osiagnal serie &c&l" + ks + " zabojstw &6z rzedu!"));
                }
            }
        }
    }

    // 12. Auto-Totem Info
    @EventHandler
    public void onTotem(EntityResurrectEvent e) {
        if (!e.isCancelled() && e.getEntity() instanceof Player p) {
            p.sendActionBar(color("&6&l⚡ ZUZYTO TOTEM NIESMIERTELNOSCI! ⚡"));
            p.playSound(p.getLocation(), Sound.ITEM_TOTEM_USE, 1f, 1.2f);
        }
    }

    // 15. Blokada Craftingow (Koxy, TNT, Krysztaly)
    @EventHandler
    public void onCraft(CraftItemEvent e) {
        Material m = e.getRecipe().getResult().getType();
        if (m == Material.ENCHANTED_GOLDEN_APPLE || m == Material.TNT || m == Material.END_CRYSTAL) {
            e.setCancelled(true);
            e.getWhoClicked().sendMessage(color(PREFIX + "&cTen przedmiot jest zablokowany w craftingu na FFA!"));
        }
    }

    // 13. Limity w ekwipunku + Schowek
    private void checkLimits(Player p) {
        int koxCount = 0;
        int refCount = 0;
        for (ItemStack item : p.getInventory().getContents()) {
            if (item == null) continue;
            if (item.getType() == Material.ENCHANTED_GOLDEN_APPLE) koxCount += item.getAmount();
            if (item.getType() == Material.GOLDEN_APPLE) refCount += item.getAmount();
        }
        if (koxCount > LIMIT_KOX) {
            int excess = koxCount - LIMIT_KOX;
            p.getInventory().removeItem(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, excess));
            schowekKox.put(p.getUniqueId(), schowekKox.getOrDefault(p.getUniqueId(), 0) + excess);
            p.sendMessage(color(PREFIX + "&eNadmiar Koxow (&6" + excess + "&e) przeniesiono do &6/schowek&e!"));
        }
        if (refCount > LIMIT_REF) {
            int excess = refCount - LIMIT_REF;
            p.getInventory().removeItem(new ItemStack(Material.GOLDEN_APPLE, excess));
            schowekRef.put(p.getUniqueId(), schowekRef.getOrDefault(p.getUniqueId(), 0) + excess);
            p.sendMessage(color(PREFIX + "&eNadmiar Refow (&6" + excess + "&e) przeniesiono do &6/schowek&e!"));
        }
    }

    private void openSchowek(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, color("&8Schowek FFA — Wyplac limity"));
        int k = schowekKox.getOrDefault(p.getUniqueId(), 0);
        int r = schowekRef.getOrDefault(p.getUniqueId(), 0);

        ItemStack koxItem = new ItemStack(Material.ENCHANTED_GOLDEN_APPLE);
        ItemMeta km = koxItem.getItemMeta();
        km.displayName(color("&6&lKOXY W SCHOWKU: &e" + k));
        km.lore(List.of(color("&7Kliknij, aby dobrac do limitu (" + LIMIT_KOX + ")")));
        koxItem.setItemMeta(km);

        ItemStack refItem = new ItemStack(Material.GOLDEN_APPLE);
        ItemMeta rm = refItem.getItemMeta();
        rm.displayName(color("&e&lREFY W SCHOWKU: &f" + r));
        rm.lore(List.of(color("&7Kliknij, aby dobrac do limitu (" + LIMIT_REF + ")")));
        refItem.setItemMeta(rm);

        inv.setItem(11, koxItem);
        inv.setItem(15, refItem);
        p.openInventory(inv);
    }

    @EventHandler
    public void onInvClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String title = LegacyComponentSerializer.legacyAmpersand().serialize(e.getView().title());
        if (title.contains("Schowek FFA")) {
            e.setCancelled(true);
            if (e.getSlot() == 11) {
                int stored = schowekKox.getOrDefault(p.getUniqueId(), 0);
                if (stored > 0) {
                    schowekKox.put(p.getUniqueId(), stored - 1);
                    p.getInventory().addItem(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1));
                    openSchowek(p);
                }
            } else if (e.getSlot() == 15) {
                int stored = schowekRef.getOrDefault(p.getUniqueId(), 0);
                if (stored > 0) {
                    schowekRef.put(p.getUniqueId(), stored - 1);
                    p.getInventory().addItem(new ItemStack(Material.GOLDEN_APPLE, 1));
                    openSchowek(p);
                }
            }
        }
    }

    // 10. Anty-ucieczka przy /spawn
    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        Player p = e.getPlayer();
        if (spawnTeleport.containsKey(p.getUniqueId())) {
            if (e.getFrom().getBlockX() != e.getTo().getBlockX() || e.getFrom().getBlockZ() != e.getTo().getBlockZ()) {
                spawnTeleport.remove(p.getUniqueId());
                p.sendMessage(color(PREFIX + "&cPoruszyles sie! Teleportacja na spawn anulowana."));
            }
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) return true;
        long now = System.currentTimeMillis();

        switch (cmd.getName().toLowerCase()) {
            case "rtp" -> {
                if (rtpCd.containsKey(p.getUniqueId()) && rtpCd.get(p.getUniqueId()) > now) {
                    long left = (rtpCd.get(p.getUniqueId()) - now) / 1000L + 1;
                    p.sendMessage(color(PREFIX + "&cKolejne RTP za &e" + left + "s&c!"));
                    return true;
                }
                Random r = new Random();
                int x = r.nextInt(1000) - 500;
                int z = r.nextInt(1000) - 500;
                int y = p.getWorld().getHighestBlockYAt(x, z) + 1;
                p.teleport(new Location(p.getWorld(), x + 0.5, y, z + 0.5));
                rtpCd.put(p.getUniqueId(), now + 15000L);
                p.sendMessage(color(PREFIX + "&aPrzeteleportowano w losowe miejsce (&eX:" + x + " Z:" + z + "&a)!"));
            }
            case "kit" -> {
                ItemStack helmet = new ItemStack(Material.DIAMOND_HELMET);
                helmet.addEnchantment(Enchantment.PROTECTION, 4);
                ItemStack chest = new ItemStack(Material.DIAMOND_CHESTPLATE);
                chest.addEnchantment(Enchantment.PROTECTION, 4);
                ItemStack legs = new ItemStack(Material.DIAMOND_LEGGINGS);
                legs.addEnchantment(Enchantment.PROTECTION, 4);
                ItemStack boots = new ItemStack(Material.DIAMOND_BOOTS);
                boots.addEnchantment(Enchantment.PROTECTION, 4);
                ItemStack sword = new ItemStack(Material.DIAMOND_SWORD);
                sword.addEnchantment(Enchantment.SHARPNESS, 5);

                p.getInventory().addItem(helmet, chest, legs, boots, sword,
                        new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 2),
                        new ItemStack(Material.GOLDEN_APPLE, 12),
                        new ItemStack(Material.ENDER_PEARL, 4),
                        new ItemStack(Material.COBWEB, 8));
                p.sendMessage(color(PREFIX + "&aOtrzymales zestaw bojowy &eAnarchia FFA&a!"));
            }
            case "setspawn" -> {
                spawnLoc = p.getLocation();
                p.sendMessage(color(PREFIX + "&aUstawiono nowy punkt spawnu FFA!"));
            }
            case "spawn" -> {
                if (combat.containsKey(p.getUniqueId()) && combat.get(p.getUniqueId()) > now) {
                    p.sendMessage(color(PREFIX + "&cNie mozesz uzyc /spawn podczas walki!"));
                    return true;
                }
                spawnTeleport.put(p.getUniqueId(), p.getLocation());
                p.sendMessage(color(PREFIX + "&eNie ruszaj sie przez &65 sekund&e, trwa teleportacja na spawn..."));
                Bukkit.getScheduler().runTaskLater(this, () -> {
                    if (spawnTeleport.containsKey(p.getUniqueId())) {
                        spawnTeleport.remove(p.getUniqueId());
                        p.teleport(spawnLoc);
                        p.sendMessage(color(PREFIX + "&aPrzeteleportowano na spawn!"));
                    }
                }, 100L);
            }
            case "schowek" -> openSchowek(p);
            case "killstreak" -> {
                int ks = streak.getOrDefault(p.getUniqueId(), 0);
                p.sendMessage(color(PREFIX + "&7Twoja aktualna seria zabojstw: &6&l" + ks));
            }
            case "report" -> {
                if (args.length < 2) {
                    p.sendMessage(color(PREFIX + "&7Uzycie: &e/report <nick> <powod>"));
                    return true;
                }
                if (reportCd.containsKey(p.getUniqueId()) && reportCd.get(p.getUniqueId()) > now) {
                    p.sendMessage(color(PREFIX + "&cOdczekaj chwile przed kolejnym zgloszeniem!"));
                    return true;
                }
                reportCd.put(p.getUniqueId(), now + 30000L);
                String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                p.sendMessage(color(PREFIX + "&aZgloszenie zostalo wyslane do administracji!"));
                for (Player admin : Bukkit.getOnlinePlayers()) {
                    if (admin.hasPermission("neorax.ffa.admin")) {
                        admin.sendMessage(color("&8[&c&lREPORT&8] &e" + p.getName() + " &7zglosil &c" + args[0] + " &8» &f" + reason));
                    }
                }
            }
        }
        return true;
    }
}
