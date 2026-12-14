package ca.defnotean.pastelpetal.studio;

import ca.defnotean.pastelpetal.PastelPetalMod;
import ca.defnotean.pastelpetal.gameplay.CozyProfileManager;
import ca.defnotean.pastelpetal.gameplay.CozyQuestManager;
import ca.defnotean.pastelpetal.journal.Desk;
import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Shared definitions for the crafting book, creative tab, furniture and journal. */
public final class Workshop {
    private Workshop() {}
    public record Piece(String id, String name, String category, String kind, int cost, double[][] boxes, int light,
                        double top, String tip, String flags, boolean active, String ingredient, String base,
                        List<String> pattern, int count) {
        public boolean thin() { return flags.equals("thin"); }
        boolean bed() { return kind.equals("bed"); }
        public boolean seat() { return switch(kind) {
            case "seat","lounge","swing","bath" -> true;
            default -> false;
        }; }
        public int slots() { return switch(kind) {
            case "storage" -> 27;
            case "cafe" -> 9;
            case "record","frame","flutter" -> 1;
            case "string","shelf" -> 2;
            case "vase" -> 3;
            case "tank","surface" -> 4;
            default -> 0;
        }; }
        public boolean display() { return slots()>0 && slots()<=4 && !kind.equals("record"); }
        public boolean player() { return kind.equals("movie") || kind.equals("music") || kind.equals("wishes"); }
        public boolean hasEntity() { return slots()>0 || player(); }
        VoxelShape shape() {
            VoxelShape shape=Shapes.empty();
            for (double[] b:boxes)
                shape=Shapes.or(shape, Block.box(b[0],b[1],b[2],b[3],b[4],b[5]));
            return shape;
        }
        public Item item() { return ITEMS.get(id); }
        public Block block() { return BLOCKS.get(id); }
    }

    private static final Map<String,Item> ITEMS=new LinkedHashMap<>();
    private static final Map<String,Block> BLOCKS=new LinkedHashMap<>();
    private static final Map<Block,Piece> BY_BLOCK=new IdentityHashMap<>();
    private static final Map<String,Piece> CATALOG=new LinkedHashMap<>();
    private static final Map<String,Station> STATIONS=new HashMap<>();
    public static BlockEntityType<FurnitureEntity> INVENTORY;
    public static Piece piece(Block b) { return BY_BLOCK.get(b); }
    public static Piece get(String key) { return CATALOG.get(key); }
    public static Collection<Piece> all() { return Collections.unmodifiableCollection(CATALOG.values()); }
    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(PastelPetalMod.MOD_ID,path); }

    @FunctionalInterface public interface Station { void open(Desk d, Site site); }
    /** Station actions must validate location again when a player selects a recipe or service. */
    public record Site(ResourceKey<Level> level, BlockPos pos, Piece piece) {
        public boolean available(ServerPlayer p) {
            return p.isAlive() && !p.isSpectator() && p.level().dimension().equals(level)
                && p.position().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos))<=36 && p.level().getBlockState(pos).is(piece.block());
        }
        public boolean check(Desk d) {
            if (available(d.player())) return true;
            d.say("Move closer to the " + piece.name());
            return false;
        }
    }
    public static void station(String kind,Station station) {
        if(STATIONS.putIfAbsent(kind,station)!=null)throw new IllegalStateException("Duplicate workshop station "+kind);
    }
    static void use(ServerPlayer p,BlockPos pos,Piece piece) {
        Site site=new Site(p.level().dimension(),pos.immutable(),piece);
        Station station=STATIONS.get(piece.kind);
        if (station!=null) Desk.open(p,d -> station.open(d,site));
        else Desk.open(p,d -> Catalogue.detail(d,piece));
    }
    public static void register() {
        Set<Block> stores=new LinkedHashSet<>();
        try (var reader=new InputStreamReader(Objects.requireNonNull(Workshop.class.getResourceAsStream("/pastelpetal/workshop.json")),StandardCharsets.UTF_8)) {
            for (Piece p:new Gson().fromJson(reader,Piece[].class)) {
                if (CATALOG.putIfAbsent(p.id,p)!=null || p.cost<=0 || p.boxes.length==0)
                    throw new IllegalStateException("Invalid workshop piece "+p.id);
                var key=ResourceKey.create(Registries.BLOCK,id(p.id));
                var props=BlockBehaviour.Properties.of().setId(key).noOcclusion().strength(.7f)
                    .sound(p.seat() || p.bed() ? BlockSoundSets.WOOL : BlockSoundSets.WOOD);
                if(p.thin())props.noCollision();
                if(p.light>0)props.lightLevel(s -> !p.active || s.getValue(BlockStateProperties.OPEN) ? p.light : 0);
                Block block;
                if(p.bed())block=new QuiltBed(p,props.pushReaction(PushReaction.POPPED));
                else if(p.hasEntity())block=new FurnitureBlock.WithItems(p,props.pushReaction(PushReaction.IMMOVEABLE));
                else if(p.active)block=new FurnitureBlock.Switch(p,props);
                else block=new FurnitureBlock(p,props);
                Registry.register(BuiltInRegistries.BLOCK,key,block);
                var itemKey=ResourceKey.create(Registries.ITEM,id(p.id));
                Item.Properties settings=new Item.Properties().setId(itemKey).useBlockDescriptionPrefix();
                if(p.bed())settings.stacksTo(1);
                Item item=Registry.register(BuiltInRegistries.ITEM,itemKey,new BlockItem(block,settings));
                BLOCKS.put(p.id,block);ITEMS.put(p.id,item);BY_BLOCK.put(block,p);
                if(p.hasEntity()) stores.add(block);
            }
        } catch(IOException e) { throw new UncheckedIOException(e); }
        INVENTORY=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,id("furniture"),
            new BlockEntityType<>(FurnitureEntity::new,Set.copyOf(stores)));
        station("salon",(d,s) -> {
            switch(s.piece().id()){
                case "floor_mirror","vanity_table" -> ca.defnotean.pastelpetal.journal.Journal.vanity(d);
                case "makeup_kit" -> ca.defnotean.pastelpetal.fashion.Salon.face(d);
                default -> ca.defnotean.pastelpetal.fashion.Salon.open(d);
            }
        });
        station("nails",(d,s) -> ca.defnotean.pastelpetal.fashion.Salon.nails(d));
        station("album",(d,s) -> ca.defnotean.pastelpetal.photo.Albums.sketchpad(d));
        station("wishes",ca.defnotean.pastelpetal.petalborn.WishingPool::open);
    }

    private static final class QuiltBed extends BedBlock {
        private final Piece piece;
        QuiltBed(Piece piece,BlockBehaviour.Properties props) {
            super(switch(piece.id) {
                case "cloud_bed" -> DyeColor.LIGHT_BLUE;
                case "star_bed" -> DyeColor.PURPLE;
                default -> DyeColor.PINK;
            },props);
            this.piece=piece;
        }
        @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity by,ItemStack stack) {
            super.setPlacedBy(level,pos,state,by,stack);
            if(by instanceof ServerPlayer p) {
                CozyQuestManager.recordProgress(p,"decor",1);
                placed(p,piece);
            }
        }
    }
    static void placed(ServerPlayer player,Piece piece) {
        ca.defnotean.pastelpetal.petalborn.Petalborn.madeHome(player);
        var diary=CozyProfileManager.get(player).diary;
        if (diary.collect("built:"+piece.id)) {
            int n=diary.increment("built");
            if(n%10==0)diary.remember("Made a home for "+n+" designs. The latest was "+piece.name+".");
        }
    }
}
