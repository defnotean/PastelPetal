package ca.defnotean.pastelpetal.command;

import ca.defnotean.pastelpetal.gameplay.Celebration;
import ca.defnotean.pastelpetal.gameplay.BestieSocialSystem;
import ca.defnotean.pastelpetal.gameplay.CozyGachaSystem;
import ca.defnotean.pastelpetal.gameplay.CozyHomeSystem;
import ca.defnotean.pastelpetal.gameplay.CozyProfile;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.gameplay.CozyQuestManager;
import ca.defnotean.pastelpetal.gameplay.CozyWorldEventManager;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.item.PlushieBackpackItem;
import ca.defnotean.pastelpetal.magic.AuraManager;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.minecraft.commands.arguments.IntegerArgument;
import ca.defnotean.pastelpetal.gameplay.Supplies;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import ca.defnotean.pastelpetal.item.VisitRequests;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

public final class CozyCommand {
    private static final int SAKURA_PINK = 0xFFB7D5;
    private static final int LAVENDER = 0xD4B5FF;
    private static final int MINT = 0xB5F0D8;
    private static final int PEACH = 0xFFD1B3;
    private static final int BUTTERCREAM = 0xFFF2B2;
    private static final int SKY = 0xB5E2FF;

    private CozyCommand() {
    }

    public static void register() {
        VisitRequests.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(
                Commands.literal("cozy")
                    .executes(CozyCommand::executeHelp)
                    .then(Commands.literal("help").executes(CozyCommand::executeHelp))
                    .then(Commands.literal("journal").executes(ctx -> {
                        ca.defnotean.pastelpetal.journal.Desk.open(ctx.getSource().getPlayerOrException(),
                            ca.defnotean.pastelpetal.journal.Journal::contents);
                        return 1;
                    }))
                    .then(Commands.literal("kit").executes(CozyCommand::executeKit))
                    .then(buildAuraNode())
                    .then(buildProfileNode())
                    .then(buildQuestNode("quest"))
                    .then(buildQuestNode("quests"))
                    .then(Commands.literal("gacha").executes(CozyCommand::executeGacha))
                    .then(buildShopNode())
                    .then(Commands.literal("home").executes(CozyCommand::executeHome))
                    .then(buildTitleNode())
                    .then(buildEmoteNode())
                    .then(buildGiftNode())
                    .then(visitReply("accept", true))
                    .then(visitReply("decline", false))
                    .then(Commands.literal("besties").executes(CozyCommand::executeBesties))
                    .then(Commands.literal("bag").executes(CozyCommand::executeBag))
                    .then(Commands.literal("backpack").executes(CozyCommand::executeBackpack))
                    .then(buildEventNode())
            )
        );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildAuraNode() {
        LiteralArgumentBuilder<CommandSourceStack> node = Commands.literal("aura")
            .executes(CozyCommand::executeHelp);
        for (String mode : AuraManager.MODES) {
            node.then(Commands.literal(mode).executes(ctx -> executeAura(ctx, mode)));
        }
        return node;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildProfileNode() {
        return Commands.literal("profile")
            .executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                BestieSocialSystem.sendProfile(player, player);
                return 1;
            })
            .then(
                Commands.argument("target", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer viewer = ctx.getSource().getPlayerOrException();
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                        BestieSocialSystem.sendProfile(viewer, target);
                        return 1;
                    })
            );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildQuestNode(String literalName) {
        return Commands.literal(literalName)
            .executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                CozyQuestManager.sendQuestsSummary(player);
                return 1;
            })
            .then(Commands.literal("refresh").executes(CozyCommand::executeQuestRefresh));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildShopNode() {
        LiteralArgumentBuilder<CommandSourceStack> buyNode = Commands.literal("buy");
        for (var entry : CozyGachaSystem.stock()) {
            String key=entry.key();
            buyNode.then(Commands.literal(key).executes(ctx -> executeShopBuy(ctx, key)));
        }
        return Commands.literal("shop")
            .executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                CozyGachaSystem.sendShopList(player);
                return 1;
            })
            .then(Commands.argument("page", IntegerArgument.integer(1,CozyGachaSystem.shopPages()))
                .executes(ctx -> {
                    CozyGachaSystem.sendShopList(ctx.getSource().getPlayerOrException(),IntegerArgument.getInteger(ctx,"page"));
                    return 1;
                }))
            .then(buyNode);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildTitleNode() {
        LiteralArgumentBuilder<CommandSourceStack> node = Commands.literal("title")
            .executes(CozyCommand::executeTitleList);
        for (String key : CozyProfileManager.getAllTitleKeys()) {
            node.then(Commands.literal(key).executes(ctx -> executeSetTitle(ctx, key)));
        }
        return node;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildEmoteNode() {
        LiteralArgumentBuilder<CommandSourceStack> node = Commands.literal("emote")
            .executes(CozyCommand::executeEmoteList);
        for (String key : BestieSocialSystem.EMOTE_KEYS) {
            node.then(Commands.literal(key).executes(ctx -> executeEmote(ctx, key)));
        }
        return node;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> visitReply(String name, boolean accept) {
        return Commands.literal(name).then(Commands.argument("visitor", EntityArgument.player())
            .executes(ctx -> VisitRequests.reply(ctx.getSource().getPlayerOrException(),
                EntityArgument.getPlayer(ctx, "visitor"), accept)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildGiftNode() {
        return Commands.literal("gift")
            .then(
                Commands.argument("target", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer sender = ctx.getSource().getPlayerOrException();
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                        return BestieSocialSystem.sendGift(sender, target) ? 1 : 0;
                    })
            );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildEventNode() {
        return Commands.literal("event")
            .executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                CozyWorldEventManager.sendStatus(player);
                return 1;
            })
            .then(
                Commands.literal("sakura_breeze")
                    .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                    .executes(ctx -> executeTriggerEvent(ctx, CozyWorldEventManager.EventType.SAKURA_BREEZE))
            )
            .then(
                Commands.literal("wishing_starfall")
                    .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                    .executes(ctx -> executeTriggerEvent(ctx, CozyWorldEventManager.EventType.WISHING_STARFALL))
            )
            .then(
                Commands.literal("firefly_festival")
                    .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                    .executes(ctx -> executeTriggerEvent(ctx, CozyWorldEventManager.EventType.FIREFLY_FESTIVAL))
            )
            .then(
                Commands.literal("cafe_rush")
                    .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                    .executes(ctx -> executeTriggerEvent(ctx, CozyWorldEventManager.EventType.CAFE_RUSH))
            )
            .then(
                Commands.literal("stop")
                    .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                    .executes(CozyCommand::executeStopEvent)
            );
    }

    private static int executeKit(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return claimBasket(context.getSource().getPlayerOrException());
    }

    public static int claimBasket(ServerPlayer player) {
        CommandSourceStack source = player.createCommandSourceStack();

        CozyProfile profile = CozyProfileManager.get(player);
        if (profile.kitClaimed) {
            source.sendFailure(Component.literal("You already claimed your Starter Basket in this world."));
            return 0;
        }
        if (!player.isAlive() || player.isSpectator() || player.isRemoved() || !basketFits(player)) {
            source.sendFailure(Component.literal("Claim your basket while playing with space for all 16 stacks."));
            return 0;
        }
        profile.kitClaimed = true;
        CozyProfileManager.markDirty();
        if (!CozyProfileManager.saveDirty()) {
            profile.kitClaimed = false;
            source.sendFailure(Component.literal("Could not save your claim. Your basket is still available."));
            return 0;
        }

        basket().forEach(stack -> Supplies.deliver(player,stack));
        var welcome = Celebration.personal(player);
        welcome.sendParticles(
            ParticleTypes.HEART,
            player.getX(), player.getY() + 1.2, player.getZ(),
            10, 0.5, 0.4, 0.5, 0.02
        );
        welcome.sendParticles(
            ParticleTypes.CHERRY_LEAVES,
            player.getX(), player.getY() + 1.4, player.getZ(),
            14, 0.6, 0.4, 0.6, 0.02
        );
        welcome.sound(SoundEvents.AMETHYST_BLOCK_CHIME, .8f, 1.2f);

        source.sendSuccess(
            () -> Component.literal("✿ Received your Pastel Starter Basket! Have a cozy adventure!").withColor(SAKURA_PINK),
            false
        );
        return 1;
    }

    private static int executeAura(CommandContext<CommandSourceStack> context, String mode) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();

        AuraManager.choose(player, mode);
        Celebration.personal(player).sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.3f);
        source.sendSuccess(
            () -> Component.literal("✦ Cozy aura set to " + AuraManager.displayName(mode) + "!").withColor(MINT),
            false
        );
        return 1;
    }

    private static int executeQuestRefresh(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        int result = CozyQuestManager.refreshQuests(player);
        if (result < 0) {
            source.sendFailure(
                Component.literal("♡ You need 20 Petals to refresh incomplete quests!").withColor(SAKURA_PINK)
            );
            return 0;
        }
        if (result == 0) {
            source.sendSuccess(
                () -> Component.literal("✿ All quests were complete! Refreshed your cozy quests for free!").withColor(MINT),
                false
            );
        } else {
            source.sendSuccess(
                () -> Component.literal("✿ Spent 20 Petals to refresh your cozy quests!").withColor(PEACH),
                false
            );
        }
        CozyQuestManager.sendQuestsSummary(player);
        return 1;
    }

    private static int executeGacha(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        return CozyGachaSystem.startPull(player) ? 1 : 0;
    }

    private static int executeShopBuy(CommandContext<CommandSourceStack> context, String itemKey) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        return CozyGachaSystem.buyShopItem(player, itemKey) ? 1 : 0;
    }

    private static int executeHome(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        CozyHomeSystem.sendRoomReport(player);
        return 1;
    }

    private static int executeTitleList(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        CozyProfile profile = CozyProfileManager.get(player);
        player.sendSystemMessage(
            Component.literal("✿ Cozy Titles (Active: " + CozyProfileManager.getTitleDisplay(profile.title) + ")").withColor(SAKURA_PINK)
        );
        for (String key : CozyProfileManager.getAllTitleKeys()) {
            boolean unlocked = profile.unlockedTitles != null && profile.unlockedTitles.contains(key);
            String mark = unlocked ? "✔ " : "◇ ";
            int color = unlocked ? MINT : LAVENDER;
            player.sendSystemMessage(
                Component.literal("  " + mark + CozyProfileManager.getTitleDisplay(key) + "  /cozy title " + key).withColor(color)
                    .withStyle(style -> unlocked ? style.withClickEvent(new ClickEvent.SuggestCommand("/cozy title "+key))
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal("Choose this title"))) :
                        style.withHoverEvent(new HoverEvent.ShowText(Component.literal(CozyProfileManager.getTitleUnlockHint(key)))))
            );
        }
        return 1;
    }

    private static int executeSetTitle(CommandContext<CommandSourceStack> context, String key) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        if (CozyProfileManager.setTitle(player, key)) {
            source.sendSuccess(
                () -> Component.literal("✿ Active title set to " + CozyProfileManager.getTitleDisplay(key) + "!").withColor(BUTTERCREAM),
                false
            );
            return 1;
        }
        source.sendFailure(
            Component.literal("♡ Title '" + CozyProfileManager.getTitleDisplay(key) + "' is still locked!").withColor(SAKURA_PINK)
        );
        return 0;
    }

    private static int executeEmoteList(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        player.sendSystemMessage(
            Component.literal("♡ Emotes: /cozy emote <" + String.join("|", BestieSocialSystem.EMOTE_KEYS) + ">")
                .withColor(SAKURA_PINK)
        );
        return 1;
    }

    private static int executeEmote(CommandContext<CommandSourceStack> context, String key) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        BestieSocialSystem.triggerEmote(player, key);
        return 1;
    }

    private static int executeBesties(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        BestieSocialSystem.sendBesties(player);
        return 1;
    }

    private static int executeBag(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        if (PlushieBackpackItem.openWornBackpack(player)) {
            return 1;
        }
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.getItem() instanceof PlushieBackpackItem) {
            PlushieBackpackItem.openBackpack(player, mainHand, () -> {});
            return 1;
        }
        ItemStack offHand = player.getOffhandItem();
        if (offHand.getItem() instanceof PlushieBackpackItem) {
            PlushieBackpackItem.openBackpack(player, offHand, () -> {});
            return 1;
        }
        source.sendFailure(
            Component.literal("♡ Equip a Plushie Backpack (/cozy backpack or Shift+Right-Click) or hold one to open it!")
                .withColor(SAKURA_PINK)
        );
        return 0;
    }

    private static int executeBackpack(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        PlushieBackpackItem.openBackpackSlotMenu(player);
        return 1;
    }

    private static int executeTriggerEvent(
        CommandContext<CommandSourceStack> context,
        CozyWorldEventManager.EventType type
    ) {
        CommandSourceStack source = context.getSource();
        CozyWorldEventManager.triggerEvent(source.getServer(), type);
        source.sendSuccess(
            () -> Component.literal("✦ Started world event: " + CozyWorldEventManager.getDisplayName(type) + "!").withColor(MINT),
            true
        );
        return 1;
    }

    private static int executeStopEvent(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        CozyWorldEventManager.stopEvent(source.getServer());
        source.sendSuccess(
            () -> Component.literal("✿ Stopped the active cozy world event.").withColor(PEACH),
            true
        );
        return 1;
    }

    private static int executeHelp(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        source.sendSuccess(
            () -> Component.literal("✿ ═══ PastelPetal Cozy Commands ═══ ✿").withColor(SAKURA_PINK),
            false
        );
        source.sendSuccess(
            () -> Component.literal("  /cozy profile [player] — View cozy profile, Petals & room tier").withColor(LAVENDER),
            false
        );
        source.sendSuccess(
            () -> Component.literal("  /cozy quest [refresh] — View or refresh daily cozy quests").withColor(LAVENDER),
            false
        );
        source.sendSuccess(
            () -> Component.literal("  /cozy gacha | /cozy shop [page] | /cozy shop buy <item> — Mystery Capsule & Petal Shop").withColor(PEACH),
            false
        );
        source.sendSuccess(
            () -> Component.literal("  /cozy home — Inspect your Sanctuary Room Score & coziness tier").withColor(MINT),
            false
        );
        source.sendSuccess(
            () -> Component.literal("  /cozy title [key] — View or equip unlocked cozy titles").withColor(BUTTERCREAM),
            false
        );
        source.sendSuccess(
            () -> Component.literal("  /cozy emote <heart|twirl|cheer|blush|star|wave|tea> — Cute nearby emote").withColor(SAKURA_PINK),
            false
        );
        source.sendSuccess(() -> Component.literal("  /cozy accept <player> | /cozy decline <player> — Allow or cancel a visit").withColor(MINT), false);
        source.sendSuccess(
            () -> Component.literal("  /cozy gift <player> | /cozy besties — Gift items & view bestie circle").withColor(SKY),
            false
        );
        source.sendSuccess(
            () -> Component.literal("  /cozy aura <" + String.join("|", AuraManager.MODES) + "> — Particle aura").withColor(MINT),
            false
        );
        source.sendSuccess(
            () -> Component.literal("  /cozy bag | /cozy backpack — Open or equip your Plushie Backpack").withColor(PEACH),
            false
        );
        source.sendSuccess(
            () -> Component.literal("  /cozy event [type|stop] | /cozy kit — World events & one-time Starter Basket").withColor(LAVENDER),
            false
        );
        return 1;
    }

    private static List<ItemStack> basket() {
        return List.of(
            new ItemStack(ModItems.SPARKLE_WAND),
            new ItemStack(ModItems.FRIENDSHIP_BRACELET),
            new ItemStack(ModItems.SPARKLE_CHARM),
            new ItemStack(ModItems.WAYSTONE_CHARM),
            new ItemStack(ModItems.CAT_EARS),
            new ItemStack(ModItems.FAIRY_WINGS),
            new ItemStack(ModItems.BOBA_TEA),
            new ItemStack(ModItems.STRAWBERRY_CAKE),
            new ItemStack(ModItems.BUNNY_PLUSHIE),
            new ItemStack(ModItems.PASTEL_SOFA),
            new ItemStack(ModItems.FLOWER_BOX),
            new ItemStack(ModItems.PASTEL_WAYSTONE),
            new ItemStack(ModItems.PASTEL_BUNNY_SPAWN_EGG, 2),
            new ItemStack(ModItems.CORGI_PUP_SPAWN_EGG),
            new ItemStack(ModItems.SAKURA_KITTY_SPAWN_EGG),
            new ItemStack(ModItems.STAR_FAIRY_SPAWN_EGG)
        );
    }

    public static boolean basketFits(ServerPlayer player) {
        return Supplies.fitsAll(player,basket());
    }
}
