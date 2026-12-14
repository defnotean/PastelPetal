package ca.defnotean.pastelpetal.item;

import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class FriendshipBraceletItem extends Item implements CozyTooltip {
    private static final String TAG_LINKED_UUID = "LinkedUuid";
    private static final String TAG_LINKED_NAME = "LinkedName";
    private static final int SAKURA_PINK = 0xFFB7D5;
    private static final int LAVENDER = 0xD4B5FF;
    private static final int COOLDOWN_TICKS = 300; // 15 seconds

    public FriendshipBraceletItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(
        ItemStack stack,
        Player player,
        LivingEntity target,
        InteractionHand hand
    ) {
        if (!(target instanceof Player friend) || friend == player) {
            return super.interactLivingEntity(stack, player, target, hand);
        }

        if (player.level() instanceof ServerLevel serverLevel) {
            if(player.getCooldowns().isOnCooldown(stack))return InteractionResult.FAIL;
            if (player instanceof ServerPlayer a && friend instanceof ServerPlayer b
                    && !ca.defnotean.pastelpetal.social.Social.permitsVisit(a,b)) {
                a.sendOverlayMessage(Component.literal("This player is not taking visits."));
                return InteractionResult.FAIL;
            }
            String friendName = friend.getPlainTextName();
            String old=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getStringOr(TAG_LINKED_UUID,"");
            if(old.equals(friend.getStringUUID())) {
                if(player instanceof ServerPlayer p)p.sendOverlayMessage(Component.literal("Already linked. Use the bracelet in the air to request a visit."));
                return InteractionResult.SUCCESS;
            }
            VisitRequests.consume(player.getUUID());
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                tag.putString(TAG_LINKED_UUID, friend.getUUID().toString());
                tag.putString(TAG_LINKED_NAME, friendName);
            });

            player.sendSystemMessage(
                Component.literal("♡ Linked Friendship Bracelet with " + friendName + ". Use it to request a visit.").withColor(SAKURA_PINK)
            );
            if(friend instanceof ServerPlayer targetPlayer && !ca.defnotean.pastelpetal.social.Social.book(targetPlayer).quiet)
                friend.sendSystemMessage(
                Component.literal("♡ " + player.getPlainTextName() + " linked a Friendship Bracelet with you!")
                    .withColor(SAKURA_PINK)
            );

            player.getCooldowns().addCooldown(stack,20);
            spawnHearts(serverLevel, friend.getX(), friend.getY() + 1.2, friend.getZ(), 4);
            spawnHearts(serverLevel, player.getX(), player.getY() + 1.2, player.getZ(), 6);
            WorldEffects.sound(serverLevel, Comfort.Option.CELEBRATIONS, friend.getX(), friend.getY(), friend.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS,
                0.9f,
                1.25f
            );

        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        String uuidStr = tag.getStringOr(TAG_LINKED_UUID, "");
        if (uuidStr.isEmpty()) {
            if (!level.isClientSide()) {
                player.sendSystemMessage(
                    Component.literal("♡ Right-click another player to link your Friendship Bracelet!")
                        .withColor(SAKURA_PINK)
                );
            }
            return InteractionResult.PASS;
        }

        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        if(player.isShiftKeyDown()) {
            CustomData.update(DataComponents.CUSTOM_DATA,stack,t->{t.remove(TAG_LINKED_UUID);t.remove(TAG_LINKED_NAME);});
            VisitRequests.consume(player.getUUID());
            serverPlayer.sendOverlayMessage(Component.literal("Bracelet unlinked."));
            return InteractionResult.SUCCESS;
        }
        if (serverPlayer.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }

        UUID friendUuid;
        try {
            friendUuid = UUID.fromString(uuidStr);
        } catch (IllegalArgumentException e) {
            serverPlayer.sendSystemMessage(
                Component.literal("Bracelet link data was invalid. Right-click your friend to re-link!")
                    .withColor(SAKURA_PINK)
            );
            return InteractionResult.FAIL;
        }

        ServerPlayer friend = serverLevel.getServer().getPlayerList().getPlayer(friendUuid);
        String savedName = tag.getStringOr(TAG_LINKED_NAME, "your bestie");
        if (friend == null) {
            serverPlayer.sendSystemMessage(
                Component.literal("♡ " + savedName + " is not online right now.").withColor(SAKURA_PINK)
            );
            return InteractionResult.FAIL;
        }
        if (friend == serverPlayer) {
            serverPlayer.sendSystemMessage(
                Component.literal("♡ You are already right next to yourself!").withColor(SAKURA_PINK)
            );
            return InteractionResult.FAIL;
        }

        String currentName = friend.getPlainTextName();
        if (!currentName.equals(savedName)) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.putString(TAG_LINKED_NAME, currentName));
        }

        if (friend.isSpectator() || serverPlayer.isSpectator() || !friend.isAlive() || !serverPlayer.isAlive()) {
            serverPlayer.sendSystemMessage(Component.literal("Visits require two active players."));
            return InteractionResult.FAIL;
        }
        if (!VisitRequests.approved(serverPlayer, friend)) return InteractionResult.SUCCESS;
        ServerLevel targetLevel = friend.level();
        Vec3 dest = SafeLanding.find(targetLevel, friend.blockPosition(), false);
        if (dest == null) {
            serverPlayer.sendSystemMessage(Component.literal("No safe landing nearby. Ask your friend to move to open ground."));
            return InteractionResult.FAIL;
        }

        spawnHearts(serverLevel, serverPlayer.getX(), serverPlayer.getY() + 1.0, serverPlayer.getZ(), 8);
        WorldEffects.sound(serverLevel, Comfort.Option.CELEBRATIONS, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
            SoundEvents.AMETHYST_BLOCK_CHIME,
            SoundSource.PLAYERS,
            0.8f,
            1.1f
        );

        if (!serverPlayer.teleportTo(
            targetLevel,
            dest.x, dest.y, dest.z,
            Set.of(),
            friend.getYRot(),
            friend.getXRot(),
            true
        )) return InteractionResult.FAIL;
        VisitRequests.consume(serverPlayer.getUUID());
        serverPlayer.fallDistance = 0;
        serverPlayer.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);

        spawnHearts(targetLevel, dest.x, dest.y + 1.1, dest.z, 14);
        WorldEffects.particles(targetLevel,
            ParticleTypes.END_ROD,
            dest.x, dest.y + 1.0, dest.z,
            10, 0.45, 0.5, 0.45, 0.02
        );
        WorldEffects.sound(targetLevel, Comfort.Option.CELEBRATIONS, dest.x, dest.y, dest.z,
            SoundEvents.AMETHYST_BLOCK_CHIME,
            SoundSource.PLAYERS,
            1.0f,
            1.3f
        );

        serverPlayer.sendSystemMessage(
            Component.literal("♡ Teleported to " + currentName + "!").withColor(SAKURA_PINK)
        );
        friend.sendSystemMessage(
            Component.literal("♡ " + serverPlayer.getPlainTextName() + " warped to you with their Friendship Bracelet!")
                .withColor(SAKURA_PINK)
        );
        return InteractionResult.SUCCESS;
    }

    private static void spawnHearts(ServerLevel level, double x, double y, double z, int count) {
        WorldEffects.particles(level, ParticleTypes.HEART, x, y, z, count, 0.45, 0.4, 0.45, 0.02);
    }

    @Override
    public void describe(ItemStack stack, Consumer<Component> tooltipAdder) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        String linkedName = tag.getStringOr(TAG_LINKED_NAME, "");
        if (!linkedName.isEmpty()) {
            tooltipAdder.accept(Component.literal("Linked Bestie: " + linkedName).withColor(SAKURA_PINK));
            tooltipAdder.accept(
                Component.translatableWithFallback(
                    "tooltip.pastelpetal.friendship_bracelet.linked",
                    "Request a visit, then use again after approval"
                ).withColor(LAVENDER)
            );
            tooltipAdder.accept(Component.literal("Sneak and use in the air to unlink").withColor(LAVENDER));
        } else {
            tooltipAdder.accept(
                Component.translatableWithFallback(
                    "tooltip.pastelpetal.friendship_bracelet.unlinked",
                    "Right-click a player to link!"
                ).withColor(LAVENDER)
            );
        }
    }
}
