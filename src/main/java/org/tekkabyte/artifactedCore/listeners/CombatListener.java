package org.tekkabyte.artifactedCore.listeners;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityCombustByBlockEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;
import org.tekkabyte.artifactedCore.core.DevModeService;
import org.tekkabyte.artifactedCore.core.PlacedBlockService;
import org.tekkabyte.artifactedCore.core.PlayerVitalsService;
import org.tekkabyte.artifactedCore.core.PrestigeService;
import org.tekkabyte.artifactedCore.core.RaidService;
import org.tekkabyte.artifactedCore.core.RespawnService;
import org.tekkabyte.artifactedCore.customize.PlayerCustomizationService;
import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.upgrades.UpgradeService;
import org.tekkabyte.artifactedCore.upgrades.WeaponItemTemplates;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CombatListener implements Listener {
    private static final long LAST_HIT_CREDIT_WINDOW_MS = 30_000L;
    private static final double MACE_SMASH_DAMAGE_MULTIPLIER = 0.5d;
    private static final long SOUL_CAMPFIRE_BURN_PROTECTION_MS = 2000L;
    private static final double BASIC_HELMET_DAMAGE_REDUCTION_PERCENT = 2.5d;
    private static final double NOVICE_HELMET_DAMAGE_REDUCTION_PERCENT = 5.0d;
    private static final double WARRIOR_HELMET_DAMAGE_REDUCTION_PERCENT = 7.5d;
    private static final double TURTLE_HELMET_DAMAGE_REDUCTION_PERCENT = 6.5d;
    private static final double EXPADITIONIST_HELMET_DAMAGE_REDUCTION_PERCENT = 6.5d;
    private static final double DIAMOND_HELMET_DAMAGE_REDUCTION_PERCENT = 0.0d;

    private static final double BASIC_CHESTPLATE_DAMAGE_REDUCTION_PERCENT = 2.5d;
    private static final double NOVICE_CHESTPLATE_DAMAGE_REDUCTION_PERCENT = 5.0d;
    private static final double WARRIOR_CHESTPLATE_DAMAGE_REDUCTION_PERCENT = 7.5d;
    private static final double ABSORPTION_CHESTPLATE_DAMAGE_REDUCTION_PERCENT = 6.5d;
    private static final double DIAMOND_CHESTPLATE_DAMAGE_REDUCTION_PERCENT = 0.0d;

    private static final double BASIC_LEGGINGS_DAMAGE_REDUCTION_PERCENT = 2.5d;
    private static final double NOVICE_LEGGINGS_DAMAGE_REDUCTION_PERCENT = 5.0d;
    private static final double WARRIOR_LEGGINGS_DAMAGE_REDUCTION_PERCENT = 7.5d;
    private static final double SWIFT_PANTS_DAMAGE_REDUCTION_PERCENT = 6.5d;
    private static final double NINJA_PANTS_DAMAGE_REDUCTION_PERCENT = 7.0d;
    private static final double DIAMOND_LEGGINGS_DAMAGE_REDUCTION_PERCENT = 0.0d;

    private static final double BASIC_BOOTS_DAMAGE_REDUCTION_PERCENT = 2.5d;
    private static final double NOVICE_BOOTS_DAMAGE_REDUCTION_PERCENT = 5.0d;
    private static final double WARRIOR_BOOTS_DAMAGE_REDUCTION_PERCENT = 7.5d;
    private static final double QUICK_BOOTS_DAMAGE_REDUCTION_PERCENT = 5.0d;
    private static final double RUNNER_BOOTS_DAMAGE_REDUCTION_PERCENT = 5.5d;
    private static final double FEATHER_BOOTS_DAMAGE_REDUCTION_PERCENT = 5.5d;
    private static final double DIAMOND_BOOTS_DAMAGE_REDUCTION_PERCENT = 0.0d;

    private final RaidService raids;
    private final DevModeService devMode;
    private final RespawnService respawn;
    private final PlayerVitalsService vitals;
    private final DataService data;
    private final PlayerCustomizationService customization;
    private final UpgradeService upgrades;
    private final PlacedBlockService placedBlocks;
    private final Map<UUID, RecentAttacker> recentAttackers = new HashMap<>();
    private final Map<UUID, Long> soulCampfireProtectionUntil = new HashMap<>();

    public CombatListener(RaidService raids, DevModeService devMode, RespawnService respawn, PlayerVitalsService vitals, DataService data, PlayerCustomizationService customization, UpgradeService upgrades, PlacedBlockService placedBlocks) {
        this.raids = raids;
        this.devMode = devMode;
        this.respawn = respawn;
        this.vitals = vitals;
        this.data = data;
        this.customization = customization;
        this.upgrades = upgrades;
        this.placedBlocks = placedBlocks;
    }

    @EventHandler
    public void onFall(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (e.isCancelled()) return;
        if (devMode.isEnabled(p)) return;
        if (respawn.hasRespawnInvulnerability(p.getUniqueId())) {
            e.setCancelled(true);
            return;
        }

        if (e.getCause() == EntityDamageEvent.DamageCause.FALL) {
            if (PrestigeService.hasNoFallDamage(data.get(p.getUniqueId()))) {
                e.setCancelled(true);
                return;
            }
            vitals.cancelFocus(p);
            return;
        }

        if ((e.getCause() == EntityDamageEvent.DamageCause.CAMPFIRE
                || e.getCause() == EntityDamageEvent.DamageCause.HOT_FLOOR
                || e.getCause() == EntityDamageEvent.DamageCause.FIRE
                || e.getCause() == EntityDamageEvent.DamageCause.FIRE_TICK)
                && hasSoulCampfireProtection(p)) {
            markSoulCampfireProtection(p);
            p.setFireTicks(0);
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        Player player = e.getPlayer();
        if (devMode.isEnabled(player)) return;
        if (e.getTo() == null) return;
        if (sameBlock(e.getFrom(), e.getTo()) && !isTrackedSoulCampfireContact(player)) return;
        if (isTrackedSoulCampfireContact(player)) {
            markSoulCampfireProtection(player);
            player.setFireTicks(0);
        }
    }

    @EventHandler
    public void onCombust(EntityCombustEvent e) {
        if (!(e.getEntity() instanceof Player player)) return;
        if (devMode.isEnabled(player)) return;
        if (!hasSoulCampfireProtection(player)) return;
        markSoulCampfireProtection(player);
        player.setFireTicks(0);
        e.setCancelled(true);
    }

    @EventHandler
    public void onCombustByBlock(EntityCombustByBlockEvent e) {
        if (!(e.getEntity() instanceof Player player)) return;
        if (devMode.isEnabled(player)) return;
        Block combuster = e.getCombuster();
        if (placedBlocks.isTrackedKind(combuster, PlacedBlockService.TrackedBlockKind.SOUL_CAMPFIRE)
                || hasSoulCampfireProtection(player)) {
            markSoulCampfireProtection(player);
            player.setFireTicks(0);
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerHit(EntityDamageByEntityEvent e) {
        if (e.isCancelled()) return;

        Player attacker = resolvePlayerAttacker(e.getDamager());
        if (attacker == null) return;
        if (devMode.isEnabled(attacker)) return;

        if (!(e.getEntity() instanceof Player victim)) return;
        if (devMode.isEnabled(victim)) return;
        if (attacker.getUniqueId().equals(victim.getUniqueId())) return;
        if (respawn.hasRespawnInvulnerability(attacker.getUniqueId())) {
            respawn.clearRespawnInvulnerability(attacker.getUniqueId());
            attacker.sendMessage("§cRespawn invulnerability removed.");
        }

        if (e.getDamageSource().getDamageType() == DamageType.MACE_SMASH) {
            e.setDamage(e.getDamage() * MACE_SMASH_DAMAGE_MULTIPLIER);
        }

        vitals.cancelFocus(victim);
        recentAttackers.put(victim.getUniqueId(), new RecentAttacker(attacker.getUniqueId(), System.currentTimeMillis()));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onArmorDamageBalance(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player player)) return;
        if (devMode.isEnabled(player)) return;
        if (!e.isApplicable(EntityDamageEvent.DamageModifier.ARMOR)) return;
        if (isCombatSpearHit(e)) {
            e.setDamage(EntityDamageEvent.DamageModifier.ARMOR, 0d);
            return;
        }

        double damageBeforeArmor = damageBeforeArmor(e);
        double totalReductionPercent = Math.min(100.0d, additiveArmorReductionPercent(player));
        double customArmorReduction = -(damageBeforeArmor * totalReductionPercent / 100.0d);

        e.setDamage(EntityDamageEvent.DamageModifier.ARMOR, customArmorReduction);
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent e) {
        Player victim = e.getPlayer();
        if (devMode.isEnabled(victim)) return;

        clearSkriptCombatState(victim);
        vitals.cancelFocus(victim);
        customization.playDeathEffect(victim);

        Player killer = victim.getKiller();
        if (killer == null) {
            killer = resolveRecentAttacker(victim);
        }
        respawn.rememberDeath(victim, killer == null ? null : killer.getUniqueId());
        recentAttackers.remove(victim.getUniqueId());
        if (killer == null) return;
        if (devMode.isEnabled(killer)) return;

        customization.playKillEffect(killer, victim);
        raids.handlePlayerKill(killer, victim);
    }

    private Player resolvePlayerAttacker(Entity damager) {
        if (damager instanceof Player player) return player;
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        return null;
    }

    private Player resolveRecentAttacker(Player victim) {
        RecentAttacker recent = recentAttackers.get(victim.getUniqueId());
        if (recent == null) return null;
        if ((System.currentTimeMillis() - recent.hitAtMs) > LAST_HIT_CREDIT_WINDOW_MS) return null;

        Player attacker = victim.getServer().getPlayer(recent.attackerId);
        if (attacker == null || !attacker.isOnline()) return null;
        return attacker;
    }

    private double damageBeforeArmor(EntityDamageEvent event) {
        double damage = event.getDamage(EntityDamageEvent.DamageModifier.BASE);
        damage += applicableDamage(event, EntityDamageEvent.DamageModifier.INVULNERABILITY_REDUCTION);
        damage += applicableDamage(event, EntityDamageEvent.DamageModifier.FREEZING);
        damage += applicableDamage(event, EntityDamageEvent.DamageModifier.HARD_HAT);
        damage += applicableDamage(event, EntityDamageEvent.DamageModifier.BLOCKING);
        return damage;
    }

    private double applicableDamage(EntityDamageEvent event, EntityDamageEvent.DamageModifier modifier) {
        return event.isApplicable(modifier) ? event.getDamage(modifier) : 0d;
    }

    private boolean isCombatSpearHit(EntityDamageEvent event) {
        if (!(event instanceof EntityDamageByEntityEvent byEntity)) return false;

        Player attacker = resolvePlayerAttacker(byEntity.getDamager());
        if (attacker == null) return false;

        ItemStack weapon = attacker.getInventory().getItemInMainHand();
        String weaponId = upgrades.upgradeItemId(weapon);
        if (weaponId == null || weaponId.isBlank()) return false;

        String combatSpearId = upgrades.previewUpgradeItemId(Material.IRON_SPEAR, WeaponItemTemplates.COMBAT_SPEAR.plainName());
        return combatSpearId.equals(weaponId);
    }

    private double additiveArmorReductionPercent(Player player) {
        double totalReductionPercent = 0d;
        for (ItemStack armorItem : player.getInventory().getArmorContents()) {
            totalReductionPercent += incomingArmorReductionPercent(armorItem);
        }
        return totalReductionPercent;
    }

    private double incomingArmorReductionPercent(ItemStack armorItem) {
        String upgradeItemId = upgrades.upgradeItemId(armorItem);
        if (upgradeItemId == null || upgradeItemId.isBlank()) {
            return 0d;
        }

        return switch (upgradeItemId) {
            case "upgrade:leather_helmet:basic_helmet" -> BASIC_HELMET_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:chainmail_helmet:novice_helmet" -> NOVICE_HELMET_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:iron_helmet:warrior_helmet" -> WARRIOR_HELMET_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:turtle_helmet:turtle_helmet" -> TURTLE_HELMET_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:leather_helmet:expaditionist_helmet" -> EXPADITIONIST_HELMET_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:diamond_helmet:diamond_helmet" -> DIAMOND_HELMET_DAMAGE_REDUCTION_PERCENT;

            case "upgrade:leather_chestplate:basic_chestplate" -> BASIC_CHESTPLATE_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:chainmail_chestplate:novice_chestplate" -> NOVICE_CHESTPLATE_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:iron_chestplate:warrior_chestplate" -> WARRIOR_CHESTPLATE_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:golden_chestplate:absorption_chestplate" -> ABSORPTION_CHESTPLATE_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:diamond_chestplate:diamond_chestplate" -> DIAMOND_CHESTPLATE_DAMAGE_REDUCTION_PERCENT;

            case "upgrade:leather_leggings:basic_leggings" -> BASIC_LEGGINGS_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:chainmail_leggings:novice_leggings" -> NOVICE_LEGGINGS_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:iron_leggings:warrior_leggings" -> WARRIOR_LEGGINGS_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:leather_leggings:swift_pants" -> SWIFT_PANTS_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:leather_leggings:ninja_pants" -> NINJA_PANTS_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:diamond_leggings:diamond_leggings" -> DIAMOND_LEGGINGS_DAMAGE_REDUCTION_PERCENT;

            case "upgrade:leather_boots:basic_boots" -> BASIC_BOOTS_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:chainmail_boots:novice_boots" -> NOVICE_BOOTS_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:iron_boots:warrior_boots" -> WARRIOR_BOOTS_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:golden_boots:quick_boots" -> QUICK_BOOTS_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:golden_boots:runner_boots" -> RUNNER_BOOTS_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:leather_boots:feather_boots" -> FEATHER_BOOTS_DAMAGE_REDUCTION_PERCENT;
            case "upgrade:diamond_boots:diamond_boots" -> DIAMOND_BOOTS_DAMAGE_REDUCTION_PERCENT;
            default -> 0d;
        };
    }

    private boolean isTrackedSoulCampfireContact(Player player) {
        if (player == null) {
            return false;
        }

        BoundingBox box = player.getBoundingBox();
        int minX = (int) Math.floor(box.getMinX());
        int maxX = (int) Math.floor(box.getMaxX());
        int minZ = (int) Math.floor(box.getMinZ());
        int maxZ = (int) Math.floor(box.getMaxZ());
        int footY = (int) Math.floor(box.getMinY());

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                Block atFeet = player.getWorld().getBlockAt(x, footY, z);
                Block below = player.getWorld().getBlockAt(x, footY - 1, z);
                if (placedBlocks.isTrackedKind(atFeet, PlacedBlockService.TrackedBlockKind.SOUL_CAMPFIRE)
                        || placedBlocks.isTrackedKind(below, PlacedBlockService.TrackedBlockKind.SOUL_CAMPFIRE)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasSoulCampfireProtection(Player player) {
        if (player == null) {
            return false;
        }
        if (isTrackedSoulCampfireContact(player)) {
            return true;
        }
        Long until = soulCampfireProtectionUntil.get(player.getUniqueId());
        if (until == null) {
            return false;
        }
        if (System.currentTimeMillis() <= until) {
            return true;
        }
        soulCampfireProtectionUntil.remove(player.getUniqueId());
        return false;
    }

    private void markSoulCampfireProtection(Player player) {
        if (player == null) {
            return;
        }
        soulCampfireProtectionUntil.put(player.getUniqueId(), System.currentTimeMillis() + SOUL_CAMPFIRE_BURN_PROTECTION_MS);
    }

    private boolean sameBlock(org.bukkit.Location a, org.bukkit.Location b) {
        if (a == null || b == null) {
            return false;
        }
        if (a.getWorld() == null || b.getWorld() == null || !a.getWorld().equals(b.getWorld())) {
            return false;
        }
        return a.getBlockX() == b.getBlockX()
                && a.getBlockY() == b.getBlockY()
                && a.getBlockZ() == b.getBlockZ();
    }

    private void clearSkriptCombatState(Player player) {
        if (player == null) {
            return;
        }
        Plugin skript = Bukkit.getPluginManager().getPlugin("Skript");
        if (skript == null || !skript.isEnabled()) {
            return;
        }

        player.removeMetadata("combat", skript);
        player.removeMetadata("combat;looping", skript);
        player.removeMetadata("combat;bossbar", skript);
        player.removeMetadata("spell;combat;length", skript);
        player.removeMetadata("combat;immune", skript);
    }

    private static final class RecentAttacker {
        private final UUID attackerId;
        private final long hitAtMs;

        private RecentAttacker(UUID attackerId, long hitAtMs) {
            this.attackerId = attackerId;
            this.hitAtMs = hitAtMs;
        }
    }
}
