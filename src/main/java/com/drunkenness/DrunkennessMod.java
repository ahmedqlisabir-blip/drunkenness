package com.drunkenness;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(DrunkennessMod.MODID)
public class DrunkennessMod {
    public static final String MODID = "drunkenness";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<Item> WHISKEY = ITEMS.register("whiskey", () -> new AlcoholItem(38F, 1, false, "Выдержанный и обжигающий"));
    public static final RegistryObject<Item> BEER = ITEMS.register("beer", () -> new AlcoholItem(12F, 3, false, "Пенный и лёгкий"));
    public static final RegistryObject<Item> ABSINTHE = ITEMS.register("absinthe", () -> new AlcoholItem(48F, 1, false, "Зелёная фея... крайне крепко"));
    public static final RegistryObject<Item> APERITIVO = ITEMS.register("aperitivo", () -> new AlcoholItem(26F, 2, false, "Горько-сладкий цитрус"));
    public static final RegistryObject<Item> HERBAL_LIQUEUR = ITEMS.register("herbal_liqueur", () -> new AlcoholItem(32F, 2, true, "Травы и лёгкая храбрость"));
    public static final RegistryObject<Item> WINE = ITEMS.register("wine", () -> new AlcoholItem(22F, 2, false, "Тёрпкий красный букет"));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("alcohol", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.drunkenness"))
            .icon(() -> new ItemStack(WHISKEY.get()))
            .displayItems((p, out) -> {
                out.accept(BEER.get()); out.accept(WINE.get()); out.accept(APERITIVO.get());
                out.accept(HERBAL_LIQUEUR.get()); out.accept(WHISKEY.get()); out.accept(ABSINTHE.get());
            }).build());

    public DrunkennessMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        TABS.register(bus);
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(DrunkNetwork::register));
    }
}
