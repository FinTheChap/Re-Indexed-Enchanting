package com.finthechap.reindexed;

import io.papermc.paper.event.entity.EntityEquipmentChangedEvent;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.tag.DamageTypeTags;

import java.util.List;

final class Combat implements Listener {
    private static final NamespacedKey CHAINMAIL = new NamespacedKey("indexed", "chainmail");
    private static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private static boolean enabled(String setting) {
        return ReIndexed.get().getConfig().getBoolean("combat." + setting);
    }

    /** 1 more armor point per piece. It belongs to the wearer and is never saved, so the items don't change. */
    @EventHandler
    public void onEquip(EntityEquipmentChangedEvent event) {
        AttributeInstance armor = event.getEntity().getAttribute(Attribute.ARMOR);
        if (armor == null || event.getEquipmentChanges().keySet().stream().noneMatch(ARMOR::contains) || !enabled("chainmail-bonus")) {
            return;
        }
        var equipment = event.getEntity().getEquipment();
        long pieces = ARMOR.stream().filter(slot -> equipment.getItem(slot).getType().name().startsWith("CHAINMAIL_")).count();
        armor.removeModifier(CHAINMAIL);
        if (pieces > 0) {
            armor.addTransientModifier(new AttributeModifier(CHAINMAIL, pieces, AttributeModifier.Operation.ADD_NUMBER));
        }
    }

    /**
     * No protection after a projectile hit, so every arrow of a volley counts. The server starts that protection right
     * after this event, with the length set here. A hit during the protection from another attack doesn't start a new one.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onProjectile(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof LivingEntity target) || !DamageTypeTags.IS_PROJECTILE.isTagged(event.getDamageSource().getDamageType())) {
            return;
        }
        int normal = target.getMaximumNoDamageTicks();
        if (normal > 0 && target.getNoDamageTicks() <= normal / 2 && enabled("no-protection-after-projectiles")) {
            target.setMaximumNoDamageTicks(0);
            target.getScheduler().run(ReIndexed.get(), task -> target.setMaximumNoDamageTicks(normal), null);
        }
    }
}
