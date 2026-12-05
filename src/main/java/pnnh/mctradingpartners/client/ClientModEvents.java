package pnnh.mctradingpartners.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import pnnh.mctradingpartners.MCTradingPartners;

import net.minecraft.commands.CommandSourceStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

@EventBusSubscriber(modid = MCTradingPartners.MOD_ID, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {
    }

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(LiteralArgumentBuilder.<CommandSourceStack>literal("mctp_client")
                .then(LiteralArgumentBuilder.<CommandSourceStack>literal("editor")
                        .executes(ctx -> {
                            ClientScreens.openListing("");
                            return 1;
                        })
                        .then(com.mojang.brigadier.builder.RequiredArgumentBuilder
                                .<CommandSourceStack, String>argument("shop", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    ClientScreens.openListing(StringArgumentType.getString(ctx, "shop"));
                                    return 1;
                                }))));
    }
}
