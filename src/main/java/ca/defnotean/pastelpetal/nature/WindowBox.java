package ca.defnotean.pastelpetal.nature;

import ca.defnotean.pastelpetal.gameplay.*;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.season.SkyDates;
import ca.defnotean.pastelpetal.social.Social;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** A cut-and-come-again garden. Mature blooms never wither between play sessions. */
public final class WindowBox extends Block implements BonemealableBlock {
    public static final IntegerProperty BLOOM=IntegerProperty.create("bloom",0,7), AGE=BlockStateProperties.AGE_3;
    public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    private static final int DELAY=260;
    private static final VoxelShape[] SHAPES=new VoxelShape[8];
    static {
        for(int age=0;age<4;age++)for(int horizontal=0;horizontal<2;horizontal++){
            int side=horizontal==0?0:2,end=horizontal==0?2:0;
            SHAPES[2*age+horizontal]=Shapes.or(Block.box(side,0,end,16-side,6,16-end),
                Block.box(side+1,5,end+1,15-side,9+age*2,15-end));
        }
    }
    public WindowBox(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(AGE,0).setValue(BLOOM,0).setValue(FACING,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BLOOM,AGE,FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(BLOOM,SkyDates.festival(ctx.getLevel().getOverworldClockTime()))
            .setValue(FACING,ctx.getHorizontalDirection().getOpposite());
    }
    @Override protected BlockState rotate(BlockState state,Rotation rotation){
        return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));
    }
    @Override protected BlockState mirror(BlockState state,Mirror mirror){return state.rotate(mirror.getRotation(state.getValue(FACING)));}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx) {
        return SHAPES[state.getValue(AGE)*2+(state.getValue(FACING).getAxis()==Direction.Axis.X?1:0)];
    }
    @Override protected VoxelShape getCollisionShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx){
        return state.getValue(FACING).getAxis()==Direction.Axis.X?Block.box(2,0,0,14,6,16):Block.box(0,0,2,16,6,14);
    }
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity by,ItemStack stack){
        super.setPlacedBy(level,pos,state,by,stack);
        if(by instanceof ServerPlayer player)CozyQuestManager.recordProgress(player,"decor",1);
    }
    @Override protected void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moved){
        super.onPlace(state,level,pos,old,moved);
        if(level instanceof ServerLevel l && state.getValue(AGE)<3)l.scheduleTick(pos,this,DELAY+l.getRandom().nextInt(24));
    }
    public static boolean grow(ServerLevel world,BlockPos pos,BlockState state,int amount) {
        int age=state.getValue(AGE);
        if(age>=3 || amount<=0 || world.getBlockState(pos)!=state)return false;
        int next=Math.min(3,age+amount);
        var change=state.setValue(AGE,next);
        if(age<2)change=change.setValue(BLOOM,SkyDates.festival(world.getOverworldClockTime()));
        if(!world.setBlock(pos,change,Block.UPDATE_ALL))return false;
        if(next<3)world.scheduleTick(pos,state.getBlock(),DELAY+world.getRandom().nextInt(24));
        return true;
    }
    @Override protected void tick(BlockState state,ServerLevel world,BlockPos pos,RandomSource rng){
        if(state.getValue(AGE)>=3)return;
        boolean rain=world.isRainingAt(pos.above());
        if(rain || world.getMaxLocalRawBrightness(pos.above())>=9)grow(world,pos,state,rain?2:1);
        else world.scheduleTick(pos,this,DELAY+rng.nextInt(24));
    }
    @Override public boolean isValidBonemealTarget(LevelReader level,BlockPos pos,BlockState state,BonemealSource source){
        return state.getValue(AGE)<3;
    }
    @Override public boolean isBonemealSuccess(Level world,RandomSource r,BlockPos pos,BlockState state,BonemealSource source){return true;}
    @Override public void performBonemeal(ServerLevel world,RandomSource r,BlockPos pos,BlockState state,BonemealSource source){
        grow(world,pos,state,1);
    }
    @Override protected InteractionResult useItemOn(ItemStack held,BlockState state,Level level,BlockPos pos,
        Player player,InteractionHand hand,BlockHitResult hit) {
        if(player.isShiftKeyDown())return InteractionResult.PASS;
        if(held.is(Items.BONE_MEAL) && state.getValue(AGE)<3)return InteractionResult.PASS;
        var cutting=Garden.match(held);
        if(cutting==null || !cutting.seasonal())return InteractionResult.TRY_WITH_EMPTY_HAND;
        if(!player.mayBuild())return InteractionResult.FAIL;
        if(player instanceof ServerPlayer p) {
            if(state.getValue(AGE)>=2)Social.notify(p,"Pick the current flowers before replanting");
            else if(Supplies.plain(held,cutting.item()) && level.setBlockAndUpdate(pos,state.setValue(BLOOM,cutting.index()).setValue(AGE,2))) {
                held.consume(1,p);
                p.level().scheduleTick(pos,this,DELAY);
                Social.notify(p,cutting.name()+" buds  ·  One stage to go");
            }
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player who,BlockHitResult hit) {
        if(who.isShiftKeyDown())return InteractionResult.PASS;
        if(who instanceof ServerPlayer p) {
            int age=state.getValue(AGE);
            var bloom=Garden.all().get(state.getValue(BLOOM));
            if(age<3) {
                Social.notify(p,bloom.name()+"  ·  "+age+" / 3  ·  Sun, rain or bone meal");
            } else if(who.mayBuild() && level.getBlockState(pos)==state && level.setBlockAndUpdate(pos,state
                .setValue(BLOOM,SkyDates.festival(level.getOverworldClockTime())).setValue(AGE,0))) {
                level.scheduleTick(pos,this,DELAY);
                Desk.give(p,new ItemStack(bloom.item(),2));
                var diary=Social.diary(p);
                if(diary.collect("garden:"+bloom.id()))diary.increment("harvests");
                CozyQuestManager.recordProgress(p,"garden",1);
                WorldEffects.home(level, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,SoundSource.BLOCKS,.55f,1.28f);
                WorldEffects.particles(p.level(), ParticleTypes.HAPPY_VILLAGER,pos.getX()+.5,pos.getY()+.86,pos.getZ()+.5,4,.27,.13,.24,.08);
                Social.notify(p,"Picked 2 × "+bloom.name());
            }
        }
        return InteractionResult.SUCCESS;
    }
}
