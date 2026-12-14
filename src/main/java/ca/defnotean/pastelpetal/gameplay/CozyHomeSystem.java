package ca.defnotean.pastelpetal.gameplay;

import ca.defnotean.pastelpetal.PastelPetalMod;
import ca.defnotean.pastelpetal.block.AbstractPastelBlock;
import ca.defnotean.pastelpetal.block.CafeTreatBlock;
import ca.defnotean.pastelpetal.block.FairyLightsBlock;
import ca.defnotean.pastelpetal.block.FireflyJarBlock;
import ca.defnotean.pastelpetal.block.ModBlocks;
import ca.defnotean.pastelpetal.block.PastelWaystoneBlock;
import ca.defnotean.pastelpetal.block.PlushieBlock;
import ca.defnotean.pastelpetal.block.SeatBlock;
import ca.defnotean.pastelpetal.block.StrawberryBushBlock;
import ca.defnotean.pastelpetal.block.VanityMirrorBlock;
import ca.defnotean.pastelpetal.entity.SeatEntity;
import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.social.Social;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Evaluates cozy sanctuary room scores, sends decorating reports,
 * and powers seated Tea Party Hangout bonuses.
 */
public final class CozyHomeSystem {
    private static final int SCAN_RADIUS_XZ = 9;
    private static final int SCAN_MIN_DY = -4;
    private static final int SCAN_MAX_DY = 5;
    private static final int MAX_SCORE = 120;

    private static final int SEATED_CHECK_INTERVAL = 40;
    private static final int ROOM_RESCAN_INTERVAL = 120;
    private static final double TEA_PARTY_RADIUS_SQ = 8.0 * 8.0;
    private static final int TEA_PARTY_PETAL_INTERVAL = 300; // ~15 seconds
    private static final int TEA_PARTY_PETAL_AMOUNT = 2;
    public static final int TEA_PARTY_DAY_CAP = 120;

    private static final Map<UUID, Integer> LAST_EVAL_TICK = new HashMap<>();

    private record CachedRoom(ServerLevel level, BlockPos origin, int tick, RoomScan scan) {}
    private static final Map<UUID, CachedRoom> REPORTS = new HashMap<>();
    private static boolean registered = false;

    public record RoomScan(
        int score,
        int plushies,
        int lighting,
        int cafeTreats,
        int florals,
        int architecture,
        int variety
    ) {
        public int nextTier(){return score<15?15:score<35?35:score<60?60:score<85?85:MAX_SCORE;}
        public String tip(){return buildDecoratingTip(this);}
        public int decorations(){return plushies+lighting+cafeTreats+florals+architecture;}
    }

    private CozyHomeSystem() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        ServerLifecycleEvents.SERVER_STARTED.register(server -> clearTracking());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> clearTracking());
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID uuid = handler.getPlayer().getUUID();
            REPORTS.remove(uuid);
            LAST_EVAL_TICK.remove(uuid);
        });

        ServerTickEvents.END_SERVER_TICK.register(CozyHomeSystem::onServerTick);
    }

    public static int evaluateRoomScore(ServerPlayer player) {
        return report(player).score();
    }

    public static RoomScan report(ServerPlayer player) {
        RoomScan scan = scanRoom(player);
        updateProfileRoomScore(player, scan.score());
        return scan;
    }

    public static String getTierName(int score) {
        if (score < 15) {
            return "Starter Nook";
        }
        if (score < 35) {
            return "Soft Cottage";
        }
        if (score < 60) {
            return "Dreamy Café";
        }
        if (score < 85) {
            return "Pastel Sanctuary";
        }
        return "Enchanted Cozy Palace";
    }

    public static void sendRoomReport(ServerPlayer player) {
        RoomScan scan = scanRoom(player);
        updateProfileRoomScore(player, scan.score());

        String tier = getTierName(scan.score());
        String tip = buildDecoratingTip(scan);

        player.sendSystemMessage(
            Component.literal("[PastelPetal] ✿ Cozy Sanctuary Report ✿").withColor(0xFFB7D5)
        );
        player.sendSystemMessage(
            Component.literal("  • Score: ")
                .withColor(0xD4B5FF)
                .append(Component.literal(scan.score() + " / " + MAX_SCORE).withColor(0xFFF2B2))
                .append(Component.literal(" • Tier: ").withColor(0xD4B5FF))
                .append(Component.literal(tier).withColor(0xB5F0D8))
        );
        player.sendSystemMessage(
            Component.literal("  • Plushies: " + scan.plushies()
                + " | Lighting: " + scan.lighting()
                + " | Café & Treats: " + scan.cafeTreats()).withColor(0xFFFFFF)
        );
        player.sendSystemMessage(
            Component.literal("  • Florals/Sakura: " + scan.florals()
                + " | Pastel Architecture: " + scan.architecture()).withColor(0xFFFFFF)
        );
        player.sendSystemMessage(
            Component.literal("  • Tip: " + tip).withColor(0xFFD1B3)
        );
    }

    public static void onPlayerSeated(ServerPlayer player) {
        if (!seated(player)) {
            return;
        }

        ServerLevel level = player.level();
        int serverTick = level.getServer().getTickCount();
        UUID uuid = player.getUUID();
        Integer lastEval = LAST_EVAL_TICK.get(uuid);

        if (lastEval == null || (serverTick - lastEval) >= ROOM_RESCAN_INTERVAL) {
            evaluateRoomScore(player);
            LAST_EVAL_TICK.put(uuid, serverTick);
        }

        var diary=Social.diary(player);
        long tick=level.getServer().overworld().getGameTime();
        if(diary.noTea || tick<diary.nextTea)return;
        var other=seatedFriend(player,level);
        if(other==null)return;
        long day=java.time.LocalDate.now(java.time.ZoneOffset.UTC).toEpochDay();
        if(day>diary.teaDay) {diary.teaDay=day;diary.teaEarned=0;}
        diary.nextTea=tick+TEA_PARTY_PETAL_INTERVAL;
        Social.activity(player,other,"tea_party");
        if(diary.teaEarned>=TEA_PARTY_DAY_CAP)return;
        int award=Math.min(TEA_PARTY_PETAL_AMOUNT,TEA_PARTY_DAY_CAP-diary.teaEarned);
        diary.teaEarned+=award;
        CozyProfileManager.addPetals(player,award,diary.social.quiet?null:"Tea party");
        float fx=Comfort.Option.DRIFT.strength(diary.comfort);
        if(fx>0 && !diary.simple) {
            level.sendParticles(player,ParticleTypes.HEART,false,false,
                player.getX(),player.getY()+1.35,player.getZ(),fx==1?2:1,.35,.2,.35,.01);
        }
    }

    private static void onServerTick(MinecraftServer server) {
        if ((server.getTickCount() % SEATED_CHECK_INTERVAL) != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isSpectator() && player.getVehicle() instanceof SeatEntity) {
                onPlayerSeated(player);
            }
        }
    }

    private static boolean seated(ServerPlayer player) {
        return player!=null && !player.isSpectator() && player.isAlive() && !player.isRemoved()
            && player.getVehicle() instanceof SeatEntity seat && !seat.mobile() && !seat.isRemoved();
    }
    static ServerPlayer seatedFriend(ServerPlayer player,ServerLevel level) {
        if(!seated(player) || Social.diary(player).noTea)return null;
        for(ServerPlayer other:level.players()) {
            if(player!=other && seated(other) && other.distanceToSqr(player)<=TEA_PARTY_RADIUS_SQ
                    && Social.mutual(player,other) && !Social.diary(other).noTea)return other;
        }
        return null;
    }

    private static void updateProfileRoomScore(ServerPlayer player, int score) {
        CozyProfile profile = CozyProfileManager.get(player);
        if (profile.roomScore != score) {
            profile.roomScore = score;
            CozyProfileManager.markDirty();
        }
        if (score>profile.diary.bestRoom) {
            int before=profile.diary.bestRoom;
            profile.diary.bestRoom=score;
            if(!getTierName(before).equals(getTierName(score)))
                profile.diary.remember("My room reached "+getTierName(score)+" with "+score+" points.");
            CozyProfileManager.markDirty();
        }
        if (score >= 50) {
            CozyProfileManager.unlockTitle(player, "cozy_architect");
        }
    }

    private static RoomScan scanRoom(ServerPlayer player) {
        int tick = player.level().getServer().getTickCount();
        CachedRoom last = REPORTS.get(player.getUUID());
        if (last != null && last.level == player.level() && last.origin.equals(player.blockPosition())
                && tick - last.tick < 40) return last.scan;
        RoomScan result = inspectRoom(player);
        REPORTS.put(player.getUUID(), new CachedRoom(player.level(), player.blockPosition().immutable(), tick, result));
        return result;
    }

    private static RoomScan inspectRoom(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos origin = player.blockPosition();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        Map<Block, Integer> blockCounts = new HashMap<>();
        Set<Block> pastelTypes = new HashSet<>();

        int plushies = 0;
        int lighting = 0;
        int cafeTreats = 0;
        int florals = 0;
        int architecture = 0;
        double rawPoints = 0.0;

        for (int dx = -SCAN_RADIUS_XZ; dx <= SCAN_RADIUS_XZ; dx++) {
            for (int dz = -SCAN_RADIUS_XZ; dz <= SCAN_RADIUS_XZ; dz++) {
                int wx = origin.getX() + dx;
                int wz = origin.getZ() + dz;
                if (!level.isLoaded(cursor.set(wx, origin.getY(), wz))) {
                    continue;
                }
                for (int dy = SCAN_MIN_DY; dy <= SCAN_MAX_DY; dy++) {
                    int wy = origin.getY() + dy;
                    if (wy < level.getMinY() || wy > level.getMaxY()) {
                        continue;
                    }
                    cursor.set(wx, wy, wz);
                    BlockState state = level.getBlockState(cursor);
                    if (state.isAir()) {
                        continue;
                    }

                    Block block = state.getBlock();
                    if (block instanceof net.minecraft.world.level.block.BedBlock
                            && state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.BED_PART)
                            ==net.minecraft.world.level.block.state.properties.BedPart.FOOT)continue;
                    Category category = classifyBlock(block, state);
                    if (category == null) {
                        continue;
                    }

                    switch (category) {
                        case PLUSHIE -> plushies++;
                        case LIGHTING -> lighting++;
                        case CAFE -> cafeTreats++;
                        case FLORAL -> florals++;
                        case ARCHITECTURE -> architecture++;
                    }

                    boolean isPastel = isPastelBlock(block);
                    if (isPastel) {
                        pastelTypes.add(block);
                    }

                    int seenIndex = blockCounts.merge(block, 1, Integer::sum) - 1;
                    rawPoints += scoreBlockOccurrence(block, state, category, isPastel, seenIndex);
                }
            }
        }

        int populatedCategories = 0;
        if (plushies > 0) populatedCategories++;
        if (lighting > 0) populatedCategories++;
        if (cafeTreats > 0) populatedCategories++;
        if (florals > 0) populatedCategories++;
        if (architecture > 0) populatedCategories++;

        double categoryBonus = populatedCategories * 3.0;
        double varietyBonus = Math.min(15, pastelTypes.size());
        int totalScore = Math.max(0, Math.min(MAX_SCORE, (int) Math.round(rawPoints + categoryBonus + varietyBonus)));

        return new RoomScan(totalScore, plushies, lighting, cafeTreats, florals, architecture, pastelTypes.size());
    }

    private enum Category {
        PLUSHIE,
        LIGHTING,
        CAFE,
        FLORAL,
        ARCHITECTURE
    }

    private static boolean isPastelBlock(Block block) {
        if (block instanceof AbstractPastelBlock || block instanceof CafeTreatBlock || block instanceof StrawberryBushBlock) {
            return true;
        }
        return BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(PastelPetalMod.MOD_ID);
    }

    private static Category classifyBlock(Block block, BlockState state) {
        var piece = ca.defnotean.pastelpetal.studio.Workshop.piece(block);
        if (piece != null) {
            return switch (piece.category()) {
                case "Kitchen" -> Category.CAFE;
                case "Garden" -> Category.FLORAL;
                case "Lighting" -> Category.LIGHTING;
                default -> piece.light() > 0 ? Category.LIGHTING : Category.ARCHITECTURE;
            };
        }
        if (block instanceof PlushieBlock) {
            return Category.PLUSHIE;
        }
        if (block instanceof FairyLightsBlock
            || block instanceof FireflyJarBlock
            || block instanceof PastelWaystoneBlock
            || block == Blocks.LANTERN
            || block == Blocks.SOUL_LANTERN
            || block == Blocks.CANDLE
            || state.is(BlockTags.CANDLES)
            || block == Blocks.AMETHYST_CLUSTER
            || block == Blocks.SEA_LANTERN) {
            return Category.LIGHTING;
        }
        if (block instanceof CafeTreatBlock || block == ModBlocks.CAFE_TABLE) {
            return Category.CAFE;
        }
        if (block instanceof ca.defnotean.pastelpetal.nature.WindowBox || block == ModBlocks.FLOWER_BOX
            || block instanceof StrawberryBushBlock
            || block == Blocks.FLOWER_POT
            || block instanceof FlowerPotBlock
            || state.is(BlockTags.FLOWER_POTS)
            || block == Blocks.CHERRY_LEAVES
            || block == Blocks.PINK_PETALS
            || state.is(BlockTags.FLOWERS)) {
            return Category.FLORAL;
        }
        if (block instanceof SeatBlock
            || block instanceof VanityMirrorBlock
            || block == ModBlocks.PICNIC_BLANKET
            || block == ModBlocks.PASTEL_CURTAIN
            || isPastelBlock(block)
            || block == Blocks.BOOKSHELF
            || block == Blocks.CHISELED_BOOKSHELF
            || block == Blocks.CHERRY_PLANKS
            || block == Blocks.CHERRY_LOG
            || block == Blocks.STRIPPED_CHERRY_LOG
            || block == Blocks.CHERRY_WOOD
            || block == Blocks.CHERRY_STAIRS
            || block == Blocks.CHERRY_SLAB
            || block == Blocks.CHERRY_DOOR
            || block == Blocks.CHERRY_TRAPDOOR
            || block == Blocks.CHERRY_FENCE
            || state.is(BlockTags.BEDS)
            || state.is(BlockTags.WOOL_CARPETS)
            || state.is(BlockTags.WOOL)) {
            return Category.ARCHITECTURE;
        }
        return null;
    }

    private static double scoreBlockOccurrence(
        Block block,
        BlockState state,
        Category category,
        boolean isPastel,
        int seenIndex
    ) {
        if (isPastel) {
            if (block instanceof VanityMirrorBlock) {
                return switch (seenIndex) {
                    case 0 -> 5.0;
                    case 1 -> 2.5;
                    default -> 0.0;
                };
            }
            return switch (category) {
                case PLUSHIE, CAFE -> switch (seenIndex) {
                    case 0 -> 5.0;
                    case 1 -> 3.0;
                    case 2 -> 2.0;
                    default -> 0.0;
                };
                case LIGHTING -> switch (seenIndex) {
                    case 0 -> 5.0;
                    case 1 -> 3.0;
                    case 2 -> 2.0;
                    case 3 -> 1.0;
                    default -> 0.0;
                };
                case FLORAL, ARCHITECTURE -> switch (seenIndex) {
                    case 0 -> 4.0;
                    case 1 -> 2.5;
                    case 2 -> 1.5;
                    case 3 -> 1.0;
                    default -> 0.0;
                };
            };
        }

        if (block == Blocks.BOOKSHELF
            || block == Blocks.CHISELED_BOOKSHELF
            || block == Blocks.AMETHYST_CLUSTER
            || state.is(BlockTags.BEDS)) {
            return switch (seenIndex) {
                case 0 -> 3.0;
                case 1 -> 2.0;
                case 2 -> 1.0;
                default -> 0.0;
            };
        }

        if (block == Blocks.LANTERN
            || block == Blocks.SOUL_LANTERN
            || block == Blocks.SEA_LANTERN
            || block == Blocks.CANDLE
            || state.is(BlockTags.CANDLES)
            || block == Blocks.FLOWER_POT
            || block instanceof FlowerPotBlock
            || state.is(BlockTags.FLOWER_POTS)) {
            return switch (seenIndex) {
                case 0 -> 2.5;
                case 1 -> 1.5;
                case 2 -> 1.0;
                default -> 0.0;
            };
        }

        if (block == Blocks.CHERRY_LEAVES || block == Blocks.PINK_PETALS || state.is(BlockTags.FLOWERS)) {
            return switch (seenIndex) {
                case 0 -> 1.5;
                case 1 -> 1.0;
                case 2, 3 -> 0.5;
                default -> 0.0;
            };
        }

        // Cherry wood & wool/carpets
        return seenIndex < 4 ? 1.0 : 0.0;
    }

    private static String buildDecoratingTip(RoomScan scan) {
        if (scan.score() >= 85) {
            return "Your sanctuary is an Enchanted Cozy Palace! Invite a bestie to sit nearby for Tea Party Petals.";
        }
        if (scan.plushies() == 0) {
            return "Any of the twelve plushies can help you reach the next tier.";
        }
        if (scan.lighting() == 0) {
            return "Hang Fairy Lights or set down a Firefly Jar, Lantern, or Candles for warm glow!";
        }
        if (scan.cafeTreats() == 0) {
            return "Set up a Café Table with Boba Tea, Matcha Latte, Macarons, or Strawberry Cake!";
        }
        if (scan.florals() == 0) {
            return "Add Flower Boxes, Strawberry Bushes, or Cherry Leaves to bring sakura charm indoors!";
        }
        if (scan.architecture() < 3) {
            return "Place Pastel Sofas, Pastel Curtains, Picnic Blankets, or Bookshelves for comfort!";
        }

        int nextThreshold = scan.score() < 15 ? 15 : scan.score() < 35 ? 35 : scan.score() < 60 ? 60 : 85;
        String nextTier = getTierName(nextThreshold);
        return "Mix more unique PastelPetal decor types (waystones, different plushies, treats) to reach "
            + nextTier + " (" + nextThreshold + "+)!";
    }

    private static void clearTracking() {
        REPORTS.clear();
        LAST_EVAL_TICK.clear();
    }
}
