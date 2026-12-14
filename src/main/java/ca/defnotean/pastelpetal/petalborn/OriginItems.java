package ca.defnotean.pastelpetal.petalborn;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.item.CozyTooltip;
import ca.defnotean.pastelpetal.journal.PetalSounds;
import ca.defnotean.pastelpetal.journal.Comfort;
import ca.defnotean.pastelpetal.social.Social;
import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.*;
import java.util.function.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;

import static ca.defnotean.pastelpetal.petalborn.Petalborn.*;

public final class OriginItems {
    private OriginItems(){}
    private static final List<Item> ITEMS=new ArrayList<>();
    public static List<Item> all(){return Collections.unmodifiableList(ITEMS);}
    public static final List<String> GEM_NAMES=List.of("Amethyst Bell","Jade Fern","Tideglass Spire","Apricot Prism");
    public static final List<Item> CRYSTALS=new ArrayList<>();
    public static Item PEARL,SHELL,MOREL,MERINGUE,SODA,PARFAIT,FROSTED,TONIC,TEA,KNOT,LILY;
    private static Item item(String name,Function<Item.Properties,Item> make){
        var key=ResourceKey.create(Registries.ITEM,Workshop.id(name));
        Item it=Registry.register(BuiltInRegistries.ITEM,key,make.apply(new Item.Properties().setId(key)));
        ITEMS.add(it);
        return it;
    }
    private static Item ornament(String name,int style,int light){
        var key=ResourceKey.create(Registries.BLOCK,Workshop.id(name));
        var settings=BlockBehaviour.Properties.of().setId(key).noOcclusion().strength(.52f).lightLevel(s->light)
            .sound(style==4?BlockSoundSets.WOOL:BlockSoundSets.AMETHYST_BLOCK);
        var block=Registry.register(BuiltInRegistries.BLOCK,key,style==4?new Knot(settings):new Ornament(settings,style));
        return item(name,p->new Trinket(block,p.useBlockDescriptionPrefix(),style));
    }
    private static Item kitchen(String id,String tip,int meal,boolean drink){
        return item(id,p->new Specialty(drink?p.stacksTo(16).food(new FoodProperties(meal,.42f,true),Consumables.DEFAULT_DRINK)
            .usingConvertsTo(Items.GLASS_BOTTLE):p.stacksTo(16).food(new FoodProperties(meal,.58f,true)),tip));
    }
    public static void register(){
        PEARL=item("humming_pearl",p->new SeaGlass(p.stacksTo(16),true));
        SHELL=item("river_shell",p->new SeaGlass(p.stacksTo(16),false));
        MOREL=kitchen("glow_morel","A little night vision from the woods.",3,false);
        MERINGUE=kitchen("cloud_meringue","Float on a cushion of air.",5,false);
        SODA=kitchen("moon_soda","One sip for a swift swim.",4,true);
        PARFAIT=kitchen("starlace_parfait","A few golden hearts for the road.",8,false);
        FROSTED=kitchen("winking_bun","A little spring in every step.",6,false);
        TONIC=kitchen("meadow_tonic","Soothes poison and helps you recover.",2,true);
        TEA=kitchen("sunleaf_tea","A warm cup that keeps the cold away.",3,true);
        int style=0;
        for(String key:List.of("amethyst_bell","jade_fern","tideglass_spire","apricot_prism"))
            CRYSTALS.add(ornament(key,style++,14));
        KNOT=ornament("hearth_knot",4,15);
        LILY=ornament("moonpool_lily",5,12);
    }
    public static boolean special(ItemStack item){
        return item.is(MERINGUE) || item.is(SODA) || item.is(PARFAIT) || item.is(FROSTED);
    }
    private static final class Trinket extends BlockItem implements CozyTooltip {
        final int kind;
        Trinket(Block b,Properties props,int kind){super(b,props);this.kind=kind;}
        @Override public InteractionResult useOn(UseOnContext ctx){
            // In shallow water the ordinary block trace reaches the bottom first.
            // Let use() resolve the surface, and never replace a fluid at the shoreline.
            if(kind==5 && !ctx.getLevel().getFluidState(new BlockPlaceContext(ctx).getClickedPos()).isEmpty())
                return InteractionResult.PASS;
            return super.useOn(ctx);
        }
        @Override public InteractionResult use(Level world,Player player,InteractionHand hand){
            if(kind!=5)return super.use(world,player,hand);
            var hit=getPlayerPOVHitResult(world,player,ClipContext.Fluid.SOURCE_ONLY);
            var water=hit.getBlockPos();
            if(hit.getType()!=HitResult.Type.BLOCK || !world.getFluidState(water).isSource()
                    || !world.getFluidState(water).is(net.minecraft.tags.FluidTags.SUPPORTS_LILY_PAD)
                    || !world.getBlockState(water.above()).isAir())return InteractionResult.PASS;
            if(!player.mayUseItemAt(water.above(),Direction.UP,player.getItemInHand(hand))
                    || player instanceof ServerPlayer p && !Surroundings.writable(p,water.above()))return InteractionResult.FAIL;
            var above=new BlockHitResult(hit.getLocation(),Direction.UP,water.above(),false);
            return place(new BlockPlaceContext(player,hand,player.getItemInHand(hand),above));
        }
        @Override public void describe(ItemStack s,Consumer<Component> line){
            line.accept(Component.literal(switch(kind){
                case 4 -> "A protective charm. Use with an empty hand to rest by it.";
                case 5 -> "A light from the pond. Tap to see the butterflies again.";
                default -> "Made with glass and light. Place it and tap to hear its note.";
            }).withColor(0xffcebc));
        }
    }
    private static final class Specialty extends Item implements CozyTooltip {
        final String tip;
        Specialty(Properties props,String tip){super(props);this.tip=tip;}
        @Override public void describe(ItemStack s,Consumer<Component> line){line.accept(Component.literal(tip).withColor(0xffcbdf));}
        @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity eater){
            var result=super.finishUsingItem(stack,level,eater);
            if(eater instanceof ServerPlayer p){
                if(this==MERINGUE)Passage.gentle(p,MobEffects.SLOW_FALLING,600);
                if(this==SODA)Passage.gentle(p,MobEffects.DOLPHINS_GRACE,540);
                if(this==PARFAIT)Passage.gentle(p,MobEffects.ABSORPTION,1200);
                if(this==FROSTED)Passage.gentle(p,MobEffects.JUMP_BOOST,450);
                if(this==MOREL)p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.NIGHT_VISION,900));
                if(this==TONIC){
                    p.removeEffect(MobEffects.POISON);
                    Passage.gentle(p,MobEffects.REGENERATION,180);
                }
                if(this==TEA){
                    p.setTicksFrozen(0);Passage.gentle(p,MobEffects.RESISTANCE,500);
                }
                if(this==MERINGUE || this==SODA || this==PARFAIT || this==FROSTED){
                    CozyQuestManager.recordProgress(p,"treat",1);
                    Social.diary(p).increment("tasted");
                    if(this!=FROSTED)Epilogue.mark(p,Origin.SUGAR,this==MERINGUE?0:this==SODA?1:2);
                }
            }
            return result;
        }
    }
    /** Small musical souvenirs. No origin required to enjoy a friend's gift. */
    private static final class SeaGlass extends Item implements CozyTooltip {
        final boolean pearl;
        SeaGlass(Properties props,boolean pearl){super(props);this.pearl=pearl;}
        @Override public void describe(ItemStack s,Consumer<Component> line){
            line.accept(Component.literal(pearl?"Listen to a note of the sea. Helps you breathe underwater.":"Play a little river song. Helps you swim.").withColor(0x93dfeb));
        }
        @Override public InteractionResult use(Level w,Player by,InteractionHand hand){
            if(by instanceof ServerPlayer p && ready(p)){
                var held=p.getItemInHand(hand);
                if(p.getCooldowns().isOnCooldown(held))return InteractionResult.PASS;
                p.getCooldowns().addCooldown(held,500);
                Passage.gentle(p,pearl?MobEffects.WATER_BREATHING:MobEffects.DOLPHINS_GRACE,180);
                Spirit.scene(p,Spirit.Scene.NOTE,(pearl?Origin.SIREN:Origin.OTTER).ordinal(),p.getEyePosition(),p.getLookAngle(),48);
                WorldEffects.sound(p.level(),Comfort.Option.MAGIC,p.getX(),p.getY(),p.getZ(),PetalSounds.get("chimes"),SoundSource.PLAYERS,.48f,pearl?.88f:1.18f);
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static final class Knot extends Ornament {
        Knot(BlockBehaviour.Properties settings){
            super(settings,4);
            registerDefaultState(stateDefinition.any().setValue(HORIZONTAL_FACING,Direction.NORTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            b.add(HORIZONTAL_FACING);
        }
        @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx){
            return defaultBlockState().setValue(HORIZONTAL_FACING,ctx.getHorizontalDirection().getOpposite());
        }
        @Override protected BlockState rotate(BlockState s,Rotation rot){
            return s.setValue(HORIZONTAL_FACING,rot.rotate(s.getValue(HORIZONTAL_FACING)));
        }
        @Override protected BlockState mirror(BlockState s,Mirror mirror){
            return s.rotate(mirror.getRotation(s.getValue(HORIZONTAL_FACING)));
        }
    }
    private static class Ornament extends Block {
        final int kind;
        Ornament(BlockBehaviour.Properties settings,int kind){super(settings);this.kind=kind;}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter level,BlockPos pos,CollisionContext ctx){
            return switch(kind){
                case 4 -> s.getValue(HORIZONTAL_FACING).getAxis()==Direction.Axis.X?
                    Block.box(5,0,2,11,15,14):Block.box(2,0,5,14,15,11);
                case 5 -> Block.box(1,0,1,15,4,15);
                default -> Block.box(2,0,2,14,14,14);
            };
        }
        @Override public void setPlacedBy(Level world,BlockPos pos,BlockState state,LivingEntity who,ItemStack stack){
            super.setPlacedBy(world,pos,state,who,stack);
            if(who instanceof ServerPlayer p){
                if(kind<4){Epilogue.mark(p,Origin.CRYSTAL,kind);moment(p,Origin.CRYSTAL,3);}
                CozyQuestManager.recordProgress(p,"decor",1);
            }
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit){
            if(!(player instanceof ServerPlayer p) || !ready(p) || !p.isWithinBlockInteractionRange(pos,0))
                return InteractionResult.SUCCESS;
            var time=world.getGameTime();
            var diary=Social.diary(p);
            if(kind==4 && Journey.waiting(time,diary.origins.wardAfter)){
                hint(p,"The knot is holding  ·  Wait a little before resting again");
                return InteractionResult.SUCCESS;
            }
            if(Journey.waiting(time,diary.nextMagicBell))return InteractionResult.SUCCESS;
            var at=Vec3.atCenterOf(pos);
            switch(kind){
                case 4 -> {
                    var c=book(p);
                    if(c.current()==Origin.WITCH && c.path().weakness && !Surroundings.sheltered(p,pos.above())){
                        hint(p,"Your Hearth Knot needs a roof");return InteractionResult.SUCCESS;
                    }
                    c.wardAfter=time+900;CozyProfileManager.markDirty();
                    if(c.current()==Origin.WITCH){
                        var j=active(p);
                        j.hearth=pos.immutable();j.hearthUntil=time+1200;
                    }
                    Passage.gentle(p,MobEffects.RESISTANCE,1200);
                    Passage.gentle(p,MobEffects.REGENERATION,120);
                    Spirit.scene(p,Spirit.Scene.CHARM,Origin.WITCH.ordinal(),at,100);
                    moment(p,Origin.WITCH,3);hint(p,"Hearth Knot  ·  One minute of protection");
                }
                case 5 -> Spirit.scene(p,Spirit.Scene.LILY,5,at.add(0,-.19,0),128);
                default -> Spirit.scene(p,Spirit.Scene.GEM,kind,at,at.add(0,1.2,0),34);
            }
            diary.nextMagicBell=time+(kind==5?100:14);
            MagicNotes.ornament(p,pos,kind);
            return InteractionResult.SUCCESS;
        }
    }
}
