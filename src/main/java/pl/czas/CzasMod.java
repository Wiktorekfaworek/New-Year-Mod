package pl.czas;

import com.mojang.brigadier.CommandDispatcher;
import it.unimi.dsi.fastutil.ints.IntList;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;

import java.util.List;
import java.util.Map;

public class CzasMod implements ModInitializer {
    private static final Map<String, Integer> PORY = Map.ofEntries(
            Map.entry("dzień", 1000), Map.entry("dzien", 1000),
            Map.entry("południe", 6000), Map.entry("poludnie", 6000), Map.entry("midday", 6000),
            Map.entry("popołudniu", 9000), Map.entry("popoludniu", 9000), Map.entry("afternoon", 9000),
            Map.entry("wieczór", 12000), Map.entry("wieczor", 12000), Map.entry("evening", 12000),
            Map.entry("noc", 13000),
            Map.entry("północ", 18000), Map.entry("polnoc", 18000), Map.entry("midnight", 18000));

    // kolejność taka sama jak w DyeColor
    private static final String[] KOLORY = {
            "biały", "pomarańczowy", "karmazynowy", "jasnoniebieski",
            "żółty", "jasnozielony", "różowy", "szary",
            "jasnoszary", "błękitny", "fioletowy", "niebieski",
            "brązowy", "zielony", "czerwony", "czarny"};

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> {
            registerTime(dispatcher);
            registerFireworks(dispatcher);
        });
    }

    private static void registerTime(CommandDispatcher<CommandSourceStack> dispatcher) {
        // te same pory działają pod /time i /czas
        for (String komenda : List.of("time", "czas")) {
            PORY.forEach((nazwa, ticks) -> dispatcher.register(Commands.literal(komenda)
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .then(Commands.literal(nazwa).executes(ctx -> {
                        ctx.getSource().getServer().getCommands()
                                .performPrefixedCommand(ctx.getSource(), "time set " + ticks);
                        return 1;
                    }))));
        }
    }

    private static void registerFireworks(CommandDispatcher<CommandSourceStack> dispatcher) {
        registerFireworks(dispatcher, "fajerwerki", "pokaz");
        registerFireworks(dispatcher, "fireworks", "show");
    }

    private static void registerFireworks(CommandDispatcher<CommandSourceStack> dispatcher,
                                          String komenda, String pokaz) {
        dispatcher.register(Commands.literal(komenda)
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                // /fajerwerki, /fireworks - daje po 64 rakiety w każdym kolorze
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    for (DyeColor color : DyeColor.values()) {
                        player.getInventory().placeItemBackInInventory(rocket(color, 64));
                    }
                    return 16;
                })
                // /fajerwerki pokaz, /fireworks show - odpala 16 rakiet w kole
                .then(Commands.literal(pokaz).executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    ServerLevel level = ctx.getSource().getLevel();
                    DyeColor[] colors = DyeColor.values();
                    for (int i = 0; i < colors.length; i++) {
                        double angle = 2 * Math.PI * i / colors.length;
                        level.addFreshEntity(new FireworkRocketEntity(level,
                                player.getX() + 6 * Math.cos(angle),
                                player.getY() + 1,
                                player.getZ() + 6 * Math.sin(angle),
                                rocket(colors[i], 1)));
                    }
                    return colors.length;
                })));
    }

    private static ItemStack rocket(DyeColor color, int count) {
        ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET, count);
        FireworkExplosion explosion = new FireworkExplosion(
                FireworkExplosion.Shape.LARGE_BALL,
                IntList.of(color.getFireworkColor()),
                IntList.of(),
                true, true);
        stack.set(DataComponents.FIREWORKS, new Fireworks(2, List.of(explosion)));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Fajerwerk " + KOLORY[color.ordinal()]));
        return stack;
    }
}
