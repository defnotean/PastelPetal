package ca.defnotean.pastelpetal.client.journal;

import ca.defnotean.pastelpetal.block.PastelColor;
import ca.defnotean.pastelpetal.cafe.Recipes;
import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.nature.Perfumery;
import ca.defnotean.pastelpetal.studio.Workshop;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static ca.defnotean.pastelpetal.client.journal.Stationery.*;

/** Inspect the same model a table uses, without creating an entity, ordering a piece or changing inventory. */
final class ModelPreview {
    static final String[] SWATCHES={"Sakura","Lavender","Mint","Peach","Cream","Sky"};
    private final ItemStack original;
    private final Workshop.Piece piece;
    private ItemStack sample;
    private float yaw,pitch,zoom;
    private boolean active;
    private int color;

    private ModelPreview(ItemStack stack,Workshop.Piece piece){
        original=stack;
        this.piece=piece;
        reset();
    }

    static ModelPreview forArt(String art){
        if(art.startsWith("fragrance/")){
            try{
                var sample=Perfumery.bottle(Integer.parseInt(art.substring(10)));
                if(!sample.isEmpty())return new ModelPreview(sample,null);
            } catch(NumberFormatException ignored){}
        }
        if(!art.startsWith("item:"))return null;
        ItemStack stack=stack(art);
        if(stack.isEmpty())return null;
        if(stack.getItem() instanceof BlockItem block){
            var piece=Workshop.piece(block.getBlock());
            if(piece!=null)return new ModelPreview(stack,piece);
        }
        if(Recipes.treat(stack) || stack.is(ModItems.STRAWBERRY) || stack.is(Recipes.BOX))return new ModelPreview(stack,null);
        return null;
    }

    boolean canDye(){return piece!=null && !piece.kind().equals("bed");}
    boolean canSwitch(){return piece!=null && piece.active();}
    private String setting(boolean on){return switch(piece.kind()){
        case "bowl"->on?"Full":"Empty";
        case "drape"->on?"Open":"Closed";
        default->on?"On":"Off";
    };}
    String switchLabel(){return setting(!active);}
    int swatch(){return color;}
    void reset(){
        yaw=-26;
        pitch=piece==null?22:16;
        zoom=1;
        active=false;
        recolor(0);
    }
    void rotate(double dx,double dy){
        yaw=(float)(yaw+dx)%360;
        pitch=(float)Math.clamp(pitch+dy,-12,82);
    }
    void tilt(){pitch=pitch<32?47:pitch<62?78:10;}
    void zoom(double delta){zoom=(float)Math.clamp(zoom+delta*.1,.65,1.65);}
    void toggle(){active=!active;recolor(color);}
    void recolor(int n){
        color=n;
        sample=original.copy();
        if(!canDye())return;
        String name="preview/"+PastelColor.byIndex(n).getSerializedName()+(active?"/active":"");
        sample.set(DataComponents.CUSTOM_MODEL_DATA,new CustomModelData(List.of(),List.of(),List.of(name),List.of()));
    }
    String title(){
        return original.getHoverName().getString()+(canDye()?"  ·  "+SWATCHES[color]:"")+
            (canSwitch()?"  ·  "+setting(active):"");
    }

    ItemEntityRenderState state(Minecraft mc){
        var state=new ItemEntityRenderState();
        state.entityType=EntityTypes.ITEM;
        state.count=1;
        state.lightCoords=0x00f000f0;
        mc.getItemModelResolver().updateForTopItem(state.item,sample,ItemDisplayContext.FIXED,mc.level,null,0);
        return state;
    }

    void draw(Minecraft mc,GuiGraphicsExtractor g,Font font,Stationery paper,int width,int height){
        int w=Math.min(width-12,510)&~1,x=(width-w)/2,mid=width/2;
        int y=6,bottom=height-(canDye()?51:29);
        box(g,x,y,w,bottom-y,paper.edge);
        box(g,x+2,y+2,w-4,bottom-y-4,paper.paper);
        box(g,x+5,y+5,w-10,18,paper.wash);
        center(g,font,title(),mid,y+10,paper.ink,w-58);
        sprite(g,"star",x+9,y+7,13,13);
        sprite(g,"star",x+w-22,y+7,13,13);
        int top=y+26,floor=bottom-17;
        for(int i=x+12;i<x+w-15;i+=5)g.fill(i,floor,i+3,floor+1,paper.trim);
        String hint=canDye()?"Drag to turn  ·  Scroll to zoom  ·  Dye after placing":"Drag or use arrows  ·  Scroll to zoom";
        center(g,font,hint,mid,bottom-12,paper.soft,w-15);
        var state=state(mc);
        var bounds=state.item.getModelBoundingBox();
        if(state.item.isEmpty())return;
        // The vanilla item renderer places the bottom at 1/16 above the floor plus a 0.1 bob at tick zero.
        var tilt=new Quaternionf().rotationX((float)Math.toRadians(-pitch));
        var rotation=new Quaternionf().rotationZ((float)Math.PI).mul(tilt).rotateY((float)Math.toRadians(yaw));
        var center=new Vector3f((float)bounds.getCenter().x,(float)(bounds.getYsize()*.5+.1625),
            (float)bounds.getCenter().z).rotate(rotation).negate();
        var radii=new Vector3f((float)bounds.getXsize()/2,(float)bounds.getYsize()/2,(float)bounds.getZsize()/2);
        float rx=.01f,ry=.01f;
        for(int i=0;i<8;i++){
            var corner=new Vector3f(radii).mul((i&1)==0?1:-1,(i&2)==0?1:-1,(i&4)==0?1:-1).rotate(rotation);
            rx=Math.max(rx,Math.abs(corner.x));ry=Math.max(ry,Math.abs(corner.y));
        }
        float size=.435f*zoom*Math.min((w-14)/rx,(floor-top)/ry);
        if(Float.isFinite(size) && size>0)
            g.entity(state,size,center,rotation,tilt,x+6,top,x+w-6,floor-1);
    }
}
