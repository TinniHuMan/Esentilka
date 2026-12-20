package net.esentialka.item;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public final class SphereEffects {
    private SphereEffects() {}

    public static void initialize() {
        ServerTickEvents.END_WORLD_TICK.register(SphereEffects::applyWorldEffects);
    }

    private static void applyWorldEffects(ServerLevel world) {
        for (ServerPlayer player : world.players()) {
            applyOffhandEffect(player);
        }
    }

    private static void applyOffhandEffect(ServerPlayer player) {
        var held = player.getOffhandItem();

        if (held.is(ModItems.WIND_SPHERE)) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 45, 0, true, false, false));
        } else if (held.is(ModItems.FLAME_SPHERE)) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 45, 0, true, false, false));
        } else if (held.is(ModItems.TIDE_SPHERE)) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 45, 0, true, false, false));
        } else if (held.is(ModItems.EARTH_SPHERE)) {
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 45, 0, true, false, false));
        }
    }
}
