package ca.defnotean.pastelpetal.gameplay;

import ca.defnotean.pastelpetal.journal.Labels;
import ca.defnotean.pastelpetal.item.ModItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/**
 * Handles PastelPetal Mystery Capsule Gacha pulls (with 3-beat unboxing & pity) and direct Petal Shop purchases.
 */
public final class CozyGachaSystem {
    public static final int PULL_COST = 35;

    private static final int SAKURA_PINK = 0xFFB7D5;
    private static final int LAVENDER = 0xD4B5FF;
    private static final int MINT = 0xB5F0D8;
    private static final int BUTTERCREAM = 0xFFF2B2;

    private static final int BEAT_TWO_TICK = 20;
    private static final int BEAT_THREE_TICK = 45;
    private static final int RARE_PITY_THRESHOLD = 5;
    private static final int MYTHIC_PITY_THRESHOLD = 10;
    private static final double MYTHIC_CHANCE = 0.10;
    private static final double RARE_CHANCE = 0.35;

    public record ShopEntry(String key, String displayName, Item item, int count, int price) {
        ItemStack createStack() {
            return new ItemStack(item, count);
        }
    }

    public record GachaDrop(Item item, int count) {
        ItemStack createStack() {
            return new ItemStack(item, count);
        }
    }

    private static final class PullSession {
        final ServerPlayer buyer;
        PullSession(ServerPlayer buyer) { this.buyer=buyer; }
        int ticksElapsed = 0;
    }

    private static final Map<UUID, PullSession> ACTIVE_PULLS = new ConcurrentHashMap<>();
    private static final Map<String, ShopEntry> SHOP_ITEMS = new LinkedHashMap<>();

    static {
        registerShop("boba_tea", "Boba Tea", ModItems.BOBA_TEA, 1, 20);
        registerShop("matcha_latte", "Matcha Latte", ModItems.MATCHA_LATTE, 1, 18);
        registerShop("strawberry_cake", "Strawberry Cake", ModItems.STRAWBERRY_CAKE, 1, 22);
        registerShop("star_cookie", "Star Cookie (x2)", ModItems.STAR_COOKIE, 2, 15);
        registerShop("plush_bunny", "Bunny Plushie", ModItems.BUNNY_PLUSHIE, 1, 30);
        registerShop("plush_cat", "Cat Plushie", ModItems.CAT_PLUSHIE, 1, 30);
        registerShop("plush_bear", "Bear Plushie", ModItems.BEAR_PLUSHIE, 1, 30);
        registerShop("fairy_lights", "Fairy Lights (x2)", ModItems.FAIRY_LIGHTS, 2, 25);
        registerShop("cat_ears", "Cat Ears", ModItems.CAT_EARS, 1, 45);
        registerShop("bunny_ears", "Bunny Ears", ModItems.BUNNY_EARS, 1, 45);
        registerShop("flower_crown", "Flower Crown", ModItems.FLOWER_CROWN, 1, 50);
        registerShop("ribbon_bow", "Ribbon Bow", ModItems.RIBBON_BOW, 1, 40);
        registerShop("friendship_bracelet", "Friendship Bracelet", ModItems.FRIENDSHIP_BRACELET, 1, 55);
        registerShop("sparkle_wand", "Sparkle Wand", ModItems.SPARKLE_WAND, 1, 75);
        registerShop("pastel_star_charm", "Sparkle Star Charm", ModItems.SPARKLE_CHARM, 1, 65);
        registerShop("waystone_charm", "Waystone Charm", ModItems.WAYSTONE_CHARM, 1, 60);
        registerShop("fox_egg", "Peach Fox Spawn Egg", ModItems.PEACH_FOX_SPAWN_EGG, 1, 60);
        registerShop("moose_egg", "Mochi Moose Spawn Egg", ModItems.MOCHI_MOOSE_SPAWN_EGG, 1, 60);
        registerShop("bunny_backpack", "Bunny Plushie Backpack", ModItems.BUNNY_BACKPACK, 1, 70);
        registerShop("fox_backpack", "Fox Plushie Backpack", ModItems.FOX_BACKPACK, 1, 70);
        registerShop("bear_backpack", "Bear Plushie Backpack", ModItems.BEAR_BACKPACK, 1, 70);
        registerShop("moose_backpack", "Moose Plushie Backpack", ModItems.MOOSE_BACKPACK, 1, 70);
        registerShop("pastel_beret", "Pastel Beret", ModItems.PASTEL_BERET, 1, 45);
        registerShop("heart_sunglasses", "Heart Sunglasses", ModItems.HEART_SUNGLASSES, 1, 50);
        registerShop("star_halo", "Star Halo", ModItems.STAR_HALO, 1, 65);
        registerShop("sakura_parasol", "Sakura Parasol", ModItems.SAKURA_PARASOL, 1, 80);
        registerShop("bunny_egg", "Pastel Bunny Spawn Egg", ModItems.PASTEL_BUNNY_SPAWN_EGG, 1, 60);
        registerShop("kitty_egg", "Sakura Kitty Spawn Egg", ModItems.SAKURA_KITTY_SPAWN_EGG, 1, 60);
        registerShop("corgi_egg", "Corgi Pup Spawn Egg", ModItems.CORGI_PUP_SPAWN_EGG, 1, 60);
        registerShop("fairy_egg", "Star Fairy Spawn Egg", ModItems.STAR_FAIRY_SPAWN_EGG, 1, 65);
        registerShop("strawberry", "Strawberries (x4)", ModItems.STRAWBERRY, 4, 8);
        registerShop("macaron_box", "Macaron Box", ModItems.MACARON_BOX, 1, 20);
        registerShop("flower_box", "Flower Box", ModItems.FLOWER_BOX, 1, 15);
        registerShop("picnic_blanket", "Picnic Blanket", ModItems.PICNIC_BLANKET, 1, 25);
        registerShop("pastel_sofa", "Pastel Sofa", ModItems.PASTEL_SOFA, 1, 20);
        registerShop("pastel_chair", "Pastel Chair", ModItems.PASTEL_CHAIR, 1, 15);
        registerShop("cafe_table", "Café Table", ModItems.CAFE_TABLE, 1, 20);
        registerShop("pastel_curtain", "Pastel Curtain (x2)", ModItems.PASTEL_CURTAIN, 2, 18);
        registerShop("pastel_waystone", "Pastel Waystone", ModItems.PASTEL_WAYSTONE, 1, 55);
        registerShop("firefly_jar", "Firefly Jar", ModItems.FIREFLY_JAR, 1, 30);
        registerShop("fairy_wings", "Fairy Wings", ModItems.FAIRY_WINGS, 1, 85);
        registerShop("vanity_mirror", "Pastel Vanity Mirror", ModItems.VANITY_MIRROR, 1, 60);
    }

    private static final List<GachaDrop> COMMON_POOL = List.of(
        new GachaDrop(ModItems.BOBA_TEA, 2),
        new GachaDrop(ModItems.MATCHA_LATTE, 2),
        new GachaDrop(ModItems.STRAWBERRY_CAKE, 1),
        new GachaDrop(ModItems.MACARON_BOX, 1),
        new GachaDrop(ModItems.STAR_COOKIE, 3),
        new GachaDrop(ModItems.STRAWBERRY, 4),
        new GachaDrop(ModItems.FAIRY_LIGHTS, 2),
        new GachaDrop(ModItems.FLOWER_BOX, 1),
        new GachaDrop(ModItems.PICNIC_BLANKET, 1),
        new GachaDrop(ModItems.PASTEL_SOFA, 1),
        new GachaDrop(ModItems.PASTEL_CHAIR, 1),
        new GachaDrop(ModItems.CAFE_TABLE, 1),
        new GachaDrop(ModItems.PASTEL_CURTAIN, 2)
    );

    private static final List<GachaDrop> RARE_POOL = List.of(
        new GachaDrop(ModItems.BUNNY_PLUSHIE, 1),
        new GachaDrop(ModItems.CAT_PLUSHIE, 1),
        new GachaDrop(ModItems.BEAR_PLUSHIE, 1),
        new GachaDrop(ModItems.CAT_EARS, 1),
        new GachaDrop(ModItems.BUNNY_EARS, 1),
        new GachaDrop(ModItems.FLOWER_CROWN, 1),
        new GachaDrop(ModItems.RIBBON_BOW, 1),
        new GachaDrop(ModItems.FRIENDSHIP_BRACELET, 1),
        new GachaDrop(ModItems.SPARKLE_CHARM, 1),
        new GachaDrop(ModItems.WAYSTONE_CHARM, 1),
        new GachaDrop(ModItems.FIREFLY_JAR, 1),
        new GachaDrop(ModItems.PASTEL_WAYSTONE, 1),
        new GachaDrop(ModItems.PEACH_FOX_SPAWN_EGG, 1),
        new GachaDrop(ModItems.MOCHI_MOOSE_SPAWN_EGG, 1),
        new GachaDrop(ModItems.PASTEL_BERET, 1),
        new GachaDrop(ModItems.HEART_SUNGLASSES, 1),
        new GachaDrop(ModItems.VANITY_MIRROR, 1),
        new GachaDrop(ModItems.BUNNY_BACKPACK, 1),
        new GachaDrop(ModItems.FOX_BACKPACK, 1),
        new GachaDrop(ModItems.BEAR_BACKPACK, 1),
        new GachaDrop(ModItems.MOOSE_BACKPACK, 1)
    );

    private static final List<GachaDrop> MYTHIC_POOL = List.of(
        new GachaDrop(ModItems.FAIRY_WINGS, 1),
        new GachaDrop(ModItems.SPARKLE_WAND, 1),
        new GachaDrop(ModItems.CAT_EARS, 1),
        new GachaDrop(ModItems.BUNNY_EARS, 1),
        new GachaDrop(ModItems.FLOWER_CROWN, 1),
        new GachaDrop(ModItems.RIBBON_BOW, 1),
        new GachaDrop(ModItems.BUNNY_PLUSHIE, 1),
        new GachaDrop(ModItems.CAT_PLUSHIE, 1),
        new GachaDrop(ModItems.BEAR_PLUSHIE, 1),
        new GachaDrop(ModItems.SPARKLE_CHARM, 1),
        new GachaDrop(ModItems.PEACH_FOX_SPAWN_EGG, 1),
        new GachaDrop(ModItems.MOCHI_MOOSE_SPAWN_EGG, 1),
        new GachaDrop(ModItems.STAR_HALO, 1),
        new GachaDrop(ModItems.SAKURA_PARASOL, 1),
        new GachaDrop(ModItems.BUNNY_BACKPACK, 1),
        new GachaDrop(ModItems.FOX_BACKPACK, 1),
        new GachaDrop(ModItems.BEAR_BACKPACK, 1),
        new GachaDrop(ModItems.MOOSE_BACKPACK, 1)
    );

    private CozyGachaSystem() {
    }

    private static void registerShop(String key, String displayName, Item item, int count, int price) {
        SHOP_ITEMS.put(key, new ShopEntry(key, displayName, item, count, price));
    }

    public static void register() {
        for(var toy:ca.defnotean.pastelpetal.collection.Plushies.all())
            if(!toy.classic())registerShop(toy.shopKey(),toy.name()+" Plushie",toy.item(),1,30);
        ServerTickEvents.END_SERVER_TICK.register(CozyGachaSystem::tickPulls);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(server -> ACTIVE_PULLS.clear());
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register(
            (handler, server) -> ACTIVE_PULLS.remove(handler.getPlayer().getUUID()));
    }

    public static List<ShopEntry> stock() { return List.copyOf(SHOP_ITEMS.values()); }
    public static List<GachaDrop> prizes(int grade) {
        return switch (grade) { case 2 -> MYTHIC_POOL; case 1 -> RARE_POOL; default -> COMMON_POOL; };
    }

    public static String odds(CozyProfile p) {
        if (p.pityCounter + 1 >= MYTHIC_PITY_THRESHOLD) return "100% mythic";
        if (p.pityCounter + 1 >= RARE_PITY_THRESHOLD) return "90% rare, 10% mythic";
        return "58.5% common, 31.5% rare, 10% mythic";
    }

    public static String stamp(int grade, GachaDrop entry) {
        return "capsule:" + grade + ":" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(entry.item());
    }

    static GachaDrop choose(CozyProfile p, int grade) {
        var pool = prizes(grade);
        var unowned = pool.stream().filter(v -> !p.diary.discoveries.contains(stamp(grade, v))).toList();
        var choices = unowned.isEmpty() ? pool : unowned;
        GachaDrop prize = choices.get(ThreadLocalRandom.current().nextInt(choices.size()));
        p.diary.collect(stamp(grade, prize));
        return prize;
    }

    public static boolean startPull(ServerPlayer player) {
        if (player == null || !player.isAlive() || player.isRemoved() || player.isSpectator()) {
            return false;
        }
        if(player.getInventory().getFreeSlot()<0){
            player.sendSystemMessage(Component.literal("Keep one inventory slot open for your surprise.").withColor(LAVENDER));
            return false;
        }
        UUID uuid = player.getUUID();
        if (ACTIVE_PULLS.containsKey(uuid)) {
            player.sendSystemMessage(
                Component.literal("♡ Your Mystery Capsule is still unboxing! Wait just a moment~")
                    .withColor(LAVENDER)
            );
            return false;
        }

        CozyProfile profile = CozyProfileManager.get(player);
        if (profile.petals < PULL_COST) {
            player.sendSystemMessage(
                Component.literal(
                    "♡ Need " + PULL_COST + " Petals to open a Mystery Capsule! (You have " + profile.petals + " Petals)"
                ).withColor(SAKURA_PINK)
            );
            return false;
        }

        ACTIVE_PULLS.put(uuid, new PullSession(player));
        playBeatOne(player);
        return true;
    }

    private static final int PAGE_SIZE=7;
    public static int shopPages() { return Math.ceilDiv(SHOP_ITEMS.size(),PAGE_SIZE); }

    public static void sendShopList(ServerPlayer player) { sendShopList(player,1); }

    public static void sendShopList(ServerPlayer player,int page) {
        if (player==null || page<1 || page>shopPages())return;
        var profile=CozyProfileManager.get(player);
        player.sendSystemMessage(Component.literal("✿ Petal Shop  "+page+" / "+shopPages()+"   ·   "+profile.petals+" Petals").withColor(SAKURA_PINK));
        var stock=stock();
        int first=(page-1)*PAGE_SIZE;
        for (var entry : stock.subList(first, Math.min(stock.size(),first+PAGE_SIZE))) {
            String command="/cozy shop buy "+entry.key();
            player.sendSystemMessage(Component.literal("  "+entry.displayName()+"  ·  "+entry.price()+" Petals").withColor(LAVENDER)
                .withStyle(style -> style.withClickEvent(new ClickEvent.SuggestCommand(command))
                    .withHoverEvent(new HoverEvent.ShowText(Component.literal("Prepare purchase  ·  "+command)))));
        }
        var links=Component.empty();
        if(page>1)links.append(link("‹ Back","/cozy shop "+(page-1)));
        links.append(link("  Open journal  ","/cozy journal"));
        if(page<shopPages())links.append(link("Next ›","/cozy shop "+(page+1)));
        player.sendSystemMessage(links);
    }

    private static Component link(String label,String command) {
        return Component.literal(label).withColor(MINT).withStyle(style ->
            style.withClickEvent(new ClickEvent.RunCommand(command))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(command))));
    }

    public static boolean buyShopItem(ServerPlayer player, String itemKey) {
        if (player == null || itemKey == null || !player.isAlive() || player.isRemoved() || player.isSpectator()) {
            return false;
        }
        ShopEntry entry = SHOP_ITEMS.get(itemKey);
        if (entry == null) {
            player.sendSystemMessage(
                Component.literal("♡ Unknown shop item '" + itemKey + "'. Run /cozy shop to see all items.")
                    .withColor(SAKURA_PINK)
            );
            return false;
        }

        ItemStack purchased=entry.createStack();
        if (!Supplies.fits(player,purchased)) {
            player.sendSystemMessage(Component.literal("Make room for this purchase first. You kept your Petals.").withColor(LAVENDER));
            return false;
        }
        CozyProfile profile = CozyProfileManager.get(player);
        if (!CozyProfileManager.spendPetals(player, entry.price())) {
            player.sendSystemMessage(
                Component.literal(
                    "♡ Need " + entry.price() + " Petals for " + entry.displayName()
                        + " (you have " + profile.petals + " Petals)."
                ).withColor(SAKURA_PINK)
            );
            return false;
        }

        Supplies.deliver(player, purchased);

        var burst = Celebration.personal(player);
        burst.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.25f);
        burst.sendParticles(
            ParticleTypes.HEART,
            player.getX(), player.getY() + 1.2, player.getZ(),
            6, 0.35, 0.25, 0.35, 0.02
        );
        burst.sendParticles(
            ParticleTypes.CHERRY_LEAVES,
            player.getX(), player.getY() + 1.4, player.getZ(),
            10, 0.45, 0.3, 0.45, 0.02
        );

        player.sendSystemMessage(
            Component.literal(
                "✿ Purchased " + entry.displayName() + " for " + entry.price()
                    + " Petals! (Remaining: " + profile.petals + ")"
            ).withColor(MINT)
        );
        return true;
    }

    private static void tickPulls(MinecraftServer server) {
        if (ACTIVE_PULLS.isEmpty()) {
            return;
        }
        List<UUID> completed = new ArrayList<>();
        for (Map.Entry<UUID, PullSession> entry : ACTIVE_PULLS.entrySet()) {
            UUID uuid = entry.getKey();
            PullSession session = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player != session.buyer || !player.isAlive() || player.isRemoved() || player.isSpectator()) {
                completed.add(uuid);
                continue;
            }

            session.ticksElapsed++;
            if (session.ticksElapsed == BEAT_TWO_TICK) {
                playBeatTwo(player);
            } else if (session.ticksElapsed >= BEAT_THREE_TICK) {
                completed.add(uuid);
                // Charge at delivery so disconnecting during the animation never costs Petals.
                if (player.getInventory().getFreeSlot()<0) {
                    player.sendSystemMessage(Component.literal("Capsule canceled. Inventory full. You kept your Petals."));
                } else if (CozyProfileManager.spendPetals(player, PULL_COST)) {
                    revealCapsule(player);
                } else {
                    player.sendSystemMessage(Component.literal("Capsule canceled. No Petals were charged."));
                }
            }
        }
        for (UUID uuid : completed) {
            ACTIVE_PULLS.remove(uuid);
        }
    }

    private static void playBeatOne(ServerPlayer player) {
        var burst = Celebration.personal(player);
        spawnRingParticles(burst, player.getX(), player.getY() + 1.0, player.getZ(), 0.75, 10, false);
        burst.sendParticles(
            ParticleTypes.CHERRY_LEAVES,
            player.getX(), player.getY() + 1.2, player.getZ(),
            12, 0.45, 0.35, 0.45, 0.02
        );
        burst.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.0f);
        player.sendOverlayMessage(
            Component.literal("✦ Opening Mystery Capsule... ✦").withColor(SAKURA_PINK)
        );
    }

    private static void playBeatTwo(ServerPlayer player) {
        var burst = Celebration.personal(player);
        spawnRingParticles(burst, player.getX(), player.getY() + 1.55, player.getZ(), 0.9, 14, true);
        burst.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.35f);
        player.sendOverlayMessage(
            Component.literal("✦ Something shiny is glowing inside! ✦").withColor(LAVENDER)
        );
    }

    private static void revealCapsule(ServerPlayer player) {
        CozyProfile profile = CozyProfileManager.get(player);
        profile.gachaPulls += 1;
        profile.pityCounter += 1;

        ThreadLocalRandom random = ThreadLocalRandom.current();
        boolean isMythic = profile.pityCounter >= MYTHIC_PITY_THRESHOLD || random.nextDouble() < MYTHIC_CHANCE;
        boolean isRare = !isMythic && (profile.pityCounter >= RARE_PITY_THRESHOLD || random.nextDouble() < RARE_CHANCE);

        var burst = Celebration.personal(player);
        ItemStack reward;

        if (isMythic) {
            profile.pityCounter = 0;
            GachaDrop drop = choose(profile, 2);
            reward = drop.createStack();
            reward.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            reward.set(
                DataComponents.LORE,
                new ItemLore(List.of(Component.literal("✦ Collector Edition • PastelPetal Gacha ✦").withColor(SAKURA_PINK)))
            );

            burst.sendParticles(
                ParticleTypes.CHERRY_LEAVES,
                player.getX(), player.getY() + 1.4, player.getZ(),
                32, 0.85, 0.65, 0.85, 0.04
            );
            burst.sendParticles(
                ParticleTypes.FIREWORK,
                player.getX(), player.getY() + 1.5, player.getZ(),
                24, 0.65, 0.65, 0.65, 0.12
            );
            burst.sendParticles(
                ParticleTypes.HEART,
                player.getX(), player.getY() + 1.3, player.getZ(),
                18, 0.65, 0.5, 0.65, 0.03
            );
            burst.sendParticles(
                ParticleTypes.END_ROD,
                player.getX(), player.getY() + 1.4, player.getZ(),
                20, 0.65, 0.55, 0.65, 0.04
            );
            burst.sound(SoundEvents.PLAYER_LEVELUP, 1.0f, 1.3f);
            burst.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.5f);

            player.sendOverlayMessage(
                Component.literal("★ MYTHIC COLLECTOR EDITION: " + Labels.item(reward) + "! ★")
                    .withColor(BUTTERCREAM)
            );
            player.sendSystemMessage(Component.literal("★ Collector Edition  ·  "+Labels.item(reward)
                + "  ·  Mythic counter reset").withColor(SAKURA_PINK));
        } else if (isRare) {
            GachaDrop drop = choose(profile, 1);
            reward = drop.createStack();

            burst.sendParticles(
                ParticleTypes.HEART,
                player.getX(), player.getY() + 1.3, player.getZ(),
                10, 0.5, 0.4, 0.5, 0.02
            );
            burst.sendParticles(
                ParticleTypes.CHERRY_LEAVES,
                player.getX(), player.getY() + 1.4, player.getZ(),
                16, 0.6, 0.45, 0.6, 0.03
            );
            burst.sendParticles(
                ParticleTypes.END_ROD,
                player.getX(), player.getY() + 1.3, player.getZ(),
                12, 0.45, 0.4, 0.45, 0.03
            );
            burst.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.35f);

            player.sendOverlayMessage(
                Component.literal("✦ Rare Pull: " + Labels.item(reward) + "! ✦").withColor(LAVENDER)
            );
            player.sendSystemMessage(
                Component.literal(
                    "✦ Rare Pull! You unboxed " + Labels.item(reward)
                        + "! (Mythic pity: " + profile.pityCounter + "/" + MYTHIC_PITY_THRESHOLD + ")"
                ).withColor(LAVENDER)
            );
        } else {
            GachaDrop drop = choose(profile, 0);
            reward = drop.createStack();

            burst.sendParticles(
                ParticleTypes.CHERRY_LEAVES,
                player.getX(), player.getY() + 1.3, player.getZ(),
                10, 0.45, 0.35, 0.45, 0.02
            );
            burst.sendParticles(
                ParticleTypes.HAPPY_VILLAGER,
                player.getX(), player.getY() + 1.2, player.getZ(),
                8, 0.45, 0.35, 0.45, 0.02
            );
            burst.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.85f, 1.15f);

            String label = reward.getCount() > 1
                ? reward.getCount() + "x " + Labels.item(reward)
                : Labels.item(reward);
            player.sendOverlayMessage(
                Component.literal("✿ Capsule Opened: " + label + "! ✿").withColor(MINT)
            );
            player.sendSystemMessage(
                Component.literal(
                    "✿ You unboxed " + label + "! (Pity: " + profile.pityCounter + "/" + MYTHIC_PITY_THRESHOLD + ")"
                ).withColor(MINT)
            );
        }

        Supplies.deliver(player, reward);
        CozyProfileManager.markDirty();
        CozyProfileManager.checkMilestoneTitles(player);
    }

    private static void spawnRingParticles(
        Celebration burst,
        double cx,
        double cy,
        double cz,
        double radius,
        int points,
        boolean withHearts
    ) {
        for (int i = 0; i < points; i++) {
            double angle = (2.0 * Math.PI * i) / points;
            double px = cx + Math.cos(angle) * radius;
            double pz = cz + Math.sin(angle) * radius;
            burst.sendParticles(ParticleTypes.END_ROD, px, cy, pz, 1, 0.03, 0.04, 0.03, 0.01);
            if (withHearts && i % 2 == 0) {
                burst.sendParticles(ParticleTypes.HEART, px, cy + 0.15, pz, 1, 0.04, 0.05, 0.04, 0.01);
            }
        }
    }


}
