package ca.defnotean.pastelpetal.studio;

import ca.defnotean.pastelpetal.gameplay.WorldEffects;
import ca.defnotean.pastelpetal.block.AbstractPastelBlock;
import ca.defnotean.pastelpetal.block.SeatBlock;
import ca.defnotean.pastelpetal.entity.AbstractPastelPetEntity;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.journal.PetalSounds;
import ca.defnotean.pastelpetal.studio.Workshop.Piece;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FurnitureBlock extends AbstractPastelBlock {
    @FunctionalInterface public interface Animation {
        void tick(Workshop.Piece piece,BlockState state,Level level,BlockPos pos,net.minecraft.util.RandomSource random);
    }
    private static Animation animation;
    public static void setAnimation(Animation listener) {animation=listener;}
    @Override public void animateTick(BlockState state,Level level,BlockPos pos,net.minecraft.util.RandomSource random) {
        if(animation!=null && level.isClientSide())animation.tick(piece,state,level,pos,random);
    }
    protected final Piece piece;
    private final VoxelShape[] shapes;
    private static final VoxelShape[] OPEN_DRAPE=createHorizontalShapes(Shapes.or(
        box(0,0,11,3.5,15,14),box(12.5,0,11,16,15,14),box(0,14,13,16,16,15)));

    FurnitureBlock(Piece piece,Properties props) {
        super(props);
        this.piece=piece;
        this.shapes=createHorizontalShapes(piece.shape());
    }
    @Override protected boolean hasFacing(){return true;}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context) {
        if(piece.kind().equals("drape") && state.getValue(BlockStateProperties.OPEN))
            return getHorizontalShape(OPEN_DRAPE,state);
        return getHorizontalShape(shapes,state);
    }
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack) {
        super.setPlacedBy(level,pos,state,placer,stack);
        if(placer instanceof ServerPlayer p) {
            Workshop.placed(p,piece);
            if(piece.kind().equals("cafe") && level.getBlockEntity(pos) instanceof FurnitureEntity f) {
                f.counter().owner=p.getStringUUID();
                f.setChanged();
            }
        }
    }
    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if(stack.is(ModItems.SPARKLE_WAND) || stack.has(DataComponents.DYE))
            return super.useItemOn(stack,state,level,pos,player,hand,hit);
        if(player.isShiftKeyDown())return InteractionResult.PASS;
        if(piece.kind().equals("bowl") && !stack.isEmpty()) {
            if(!player.mayBuild())return InteractionResult.FAIL;
            if(player instanceof ServerPlayer p) {
                if(state.getValue(BlockStateProperties.OPEN))hint(p,"The bowl is already full.");
                else if(stack.is(Items.CARROT)||stack.is(Items.APPLE)||stack.is(Items.COD)||stack.is(Items.SALMON)
                        ||stack.is(Items.SWEET_BERRIES)||stack.is(ModItems.STRAWBERRY)||stack.is(ModItems.STAR_COOKIE)) {
                    if(level.setBlock(pos,state.setValue(BlockStateProperties.OPEN,true),Block.UPDATE_ALL)) {
                        stack.consume(1,p);
                        WorldEffects.home(level, pos, SoundEvents.ITEM_PICKUP,SoundSource.BLOCKS,.5f,.8f);
                        hint(p,"A snack for a little visitor");
                    }
                } else hint(p,"Try a berry, carrot, apple, cod, salmon or star cookie.");
            }
            return InteractionResult.SUCCESS;
        }
        if(!stack.isEmpty() && (piece.display() || piece.kind().equals("record"))) {
            if(!player.mayBuild())return InteractionResult.FAIL;
            if(player instanceof ServerPlayer p && level.getBlockEntity(pos) instanceof FurnitureEntity f)
                f.place(p,stack,hit);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if(player.isShiftKeyDown() || piece.kind().equals("decor"))return InteractionResult.PASS;
        if(piece.seat())return SeatBlock.sit(state,level,pos,player,piece.top()/16);
        if(!(player instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        if(piece.slots()>0 && !piece.kind().equals("cafe")) {
            if(!player.mayBuild())return InteractionResult.FAIL;
            if(level.getBlockEntity(pos) instanceof FurnitureEntity f) f.use(p,hit);
            return InteractionResult.SUCCESS;
        }
        switch(piece.kind()) {
            case "bowl" -> hint(p,state.getValue(BlockStateProperties.OPEN) ? "Snack ready" : "Add a berry, carrot, apple, cod, salmon or star cookie.");
            case "light","tap","drape" -> {
                if (!p.mayBuild()) return InteractionResult.FAIL;
                boolean on=!state.getValue(BlockStateProperties.OPEN);
                level.setBlock(pos,state.setValue(BlockStateProperties.OPEN,on),Block.UPDATE_ALL);
                var sound=switch(piece.kind()) {
                    case "tap" -> SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT;
                    case "drape" -> SoundEvents.BUNDLE_INSERT;
                    default -> SoundEvents.UI_BUTTON_CLICK.value();
                };
                WorldEffects.home(level, pos, sound,SoundSource.BLOCKS,.42f,on?1.38f:1.07f);
            }
            case "toy" -> {
                WorldEffects.home(level, pos, SoundEvents.ITEM_PICKUP,SoundSource.BLOCKS,.5f,1.9f);
                var pets=level.getEntitiesOfClass(AbstractPastelPetEntity.class,new AABB(pos).inflate(8),
                    pet -> pet.isAlive() && pet.isOwnedBy(p) && !pet.isOrderedToSit() && !pet.isPassenger());
                if(pets.isEmpty()) hint(p,"Ask a companion to follow you here.");
                else {
                    var pet=pets.getFirst();
                    pet.getNavigation().moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,1.15);
                    pet.getJumpControl().jump();
                    WorldEffects.particles(p.level(), ParticleTypes.NOTE,pos.getX()+.5,pos.getY()+.6,pos.getZ()+.5,1,0,.15,0,0);
                }
            }
            case "chime" -> WorldEffects.home(level, pos, PetalSounds.get(piece.id().equals("keyboard")?"turn":"chimes"),
                    SoundSource.BLOCKS,.5f,1f+level.getRandom().nextFloat()*.25f);
            default -> Workshop.use(p,pos,piece);
        }
        return InteractionResult.SUCCESS;
    }
    static void hint(ServerPlayer player,String text) { player.sendOverlayMessage(Component.literal(text).withColor(0xffd9bf)); }

    static final class WithItems extends FurnitureBlock implements EntityBlock {
        WithItems(Piece piece,Properties props) { super(piece,props); }
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new FurnitureEntity(pos,state); }
    }
    static final class Switch extends FurnitureBlock {
        Switch(Piece piece,Properties props) {
            super(piece,props);
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.OPEN,piece.kind().equals("light")));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(BlockStateProperties.OPEN);
        }
    }
}
