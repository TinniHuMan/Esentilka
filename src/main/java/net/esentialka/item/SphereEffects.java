package net.esentialka.item;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.server.level.ServerPlayer;

public final class SphereEffects {
    private SphereEffects() {}

    public static void initialize() {
        ServerTickEvents.END_PLAYER_TICK.register(SphereEffects::applyOffhandEffect);
    }

    private static void applyOffhandEffect(ServerPlayer player) {
        var held = player.getOffhandItem();

        if (held.is(ModItems.WIND_SPHERE)) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 45, 0, true, false, false));
        } else if (held.is(ModItems.FLAME_SPHERE)) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 45, 0, true, false, false));
        } else if (held.is(ModItems.TIDE_SPHERE)) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 45, 0, true, false, false));
        } else if (held.is(ModItems.EARTH_SPHERE)) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 45, 0, true, false, false));
        }
    }
}
