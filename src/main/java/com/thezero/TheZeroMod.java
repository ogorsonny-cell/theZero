package com.thezero;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(TheZeroMod.ID)
public class TheZeroMod {
    public static final String ID = "thezero";

    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ID);

    public static final Supplier<EntityType<TheZeroBoss>> BOSS = ENTITIES.registerEntityType("the_zero", TheZeroBoss::new,
            MobCategory.MONSTER, b -> b.sized(0.75F, 2.65F).eyeHeight(2.35F).fireImmune().clientTrackingRange(12));

    public static final Supplier<Item> SPAWN_EGG = ITEMS.registerItem("the_zero_spawn_egg", SpawnEggItem::new,
            p -> p.spawns(BOSS.get()));

    /** ROZKAZ: blokuje chodzenie i skakanie; efekt sam wygasa, nawet gdy boss zginie. */
    public static final DeferredHolder<MobEffect, MobEffect> ROZKAZ = EFFECTS.register("rozkaz",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0x8B0000) {}
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("rozkaz_speed"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.JUMP_STRENGTH, id("rozkaz_jump"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    public static final DeferredHolder<SoundEvent, SoundEvent> S_SPAWN = sound("spawn");
    public static final DeferredHolder<SoundEvent, SoundEvent> S_AMBIENT = sound("ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> S_HURT = sound("hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> S_DEATH = sound("death");
    public static final DeferredHolder<SoundEvent, SoundEvent> S_COMMAND = sound("command");
    public static final DeferredHolder<SoundEvent, SoundEvent> S_CHARGE = sound("charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> S_LIGHTNING = sound("lightning");
    public static final DeferredHolder<SoundEvent, SoundEvent> S_SUMMON = sound("summon");
    public static final DeferredHolder<SoundEvent, SoundEvent> S_TELEPORT = sound("teleport");
    public static final DeferredHolder<SoundEvent, SoundEvent> S_WAVE = sound("wave");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_1 = sound("music_phase1");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_2 = sound("music_phase2");

    public TheZeroMod(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        SOUNDS.register(modBus);
        EFFECTS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> e.put(BOSS.get(), TheZeroBoss.createAttributes().build()));
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(SPAWN_EGG.get());
        });
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }
}
