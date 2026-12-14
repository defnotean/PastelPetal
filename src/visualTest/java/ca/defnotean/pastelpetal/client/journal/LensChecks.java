package ca.defnotean.pastelpetal.client.journal;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.file.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.*;

public final class LensChecks {
    private LensChecks(){}
    private static boolean hidden;
    private static CameraType type;
    private static float facing,tilt;
    private static int userFov;
    private static void check(boolean ok,String line){if(!ok)throw new AssertionError(line);}
    public static void snapshot(Minecraft mc){
        userFov=mc.options.fov().get();
        hidden=mc.gui.hud.isHidden();
        type=mc.options.getCameraType();
        facing=mc.player.getYRot();tilt=mc.player.getXRot();
    }
    public static void lens(Minecraft mc,CameraType expected) {
        check(mc.gui.screen() instanceof ViewfinderScreen && mc.options.getCameraType()==expected &&
            mc.gui.hud.isHidden(),"Camera did not enter live "+expected+" view");
    }
    public static void restored(Minecraft mc) {
        check(Camera.magnification()==1 && mc.options.fov().get()==userFov,"Left the lens zoomed");
        check(mc.options.getCameraType()==type && hidden==mc.gui.hud.isHidden(),"Did not restore perspective or HUD");
        check(Math.abs(mc.player.getYRot()-facing)<.01 && Math.abs(mc.player.getXRot()-tilt)<.01,"Unexpected rotation");
    }
    public static void zoom(Minecraft mc,int times){
        var lens=mc.gameRenderer.mainCamera().getFov();
        double expected=Math.toDegrees(2*Math.atan(Math.tan(Math.toRadians(userFov*.5))/times));
        check(mc.options.fov().get()==userFov && Camera.magnification()==times &&
            Math.abs(lens-expected)<.5,"Wrong magnification "+times+"x, expected "+expected+", got "+lens);
    }
    public static void wheel(Minecraft mc){
        var screen=mc.gui.screen();
        check(screen.mouseScrolled(screen.width*.5,screen.height*.5,0,1),"Cannot zoom with mouse wheel");
    }
    public static void aim(Minecraft mc){
        var screen=mc.gui.screen();
        double x=screen.width/2.,y=screen.height/2.;
        var primary=new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0);
        var drag=new MouseButtonEvent(x+23,y-15,primary);
        check(screen.mouseClicked(new MouseButtonEvent(x,y,primary),false),"Cannot drag preview");
        check(screen.mouseDragged(drag,23,-15),"No preview drag");
        screen.mouseReleased(drag);
        check(mc.player.getYRot()<facing-2 && mc.player.getXRot()>tilt+1,"Drag did not change aim");
        screen.keyPressed(new KeyEvent(InputConstants.KEY_HOME,0,0,false));
        screen.keyPressed(new KeyEvent(InputConstants.KEY_RIGHT,0,InputConstants.MOD_SHIFT,false));
        check(Math.abs(mc.player.getYRot()-facing-.25)<.01,"Precise aim");
        screen.keyPressed(new KeyEvent(InputConstants.KEY_HOME,0,0,false));
    }
    private static int[] crop(String name) throws IOException {
        var folder=Path.of("screenshots");
        try(var files=Files.list(folder)){
            var file=files.filter(f->f.getFileName().toString().matches("[0-9]+_"+name+"\\.png"))
                .max(java.util.Comparator.comparingLong(f->f.toFile().lastModified())).orElseThrow();
            try(var in=Files.newInputStream(file);var image=NativeImage.read(in)){
                return Film.crop(image).samples(Film.SIDE);
            }
        }
    }
    private static int error(int a,int b){
        return Math.abs((a>>16&255)-(b>>16&255))+Math.abs((a>>8&255)-(b>>8&255))+Math.abs((a&255)-(b&255));
    }
    public static void saved(Minecraft mc){
        check(System.getenv("PETAL_QA_DESKTOP")!=null,"Isolated capture required");
        try{
            var actual=Film.open(Film.roll(mc).getFirst()).samples(Film.SIDE);
            var plain=crop("withoutgrid");
            var grid=crop("throughlens");
            long all=0,guideMatch=0,cleanMatch=0;
            int count=0,changed=0;
            for(int y=12;y<Film.SIDE-45;y++)for(int x=12;x<Film.SIDE-12;x++){
                int p=y*Film.SIDE+x;
                long delta=error(plain[p],actual[p]);
                all+=delta;count++;
                if((Math.abs(x-128)<6 || Math.abs(x-256)<6 || Math.abs(y-128)<6 || Math.abs(y-256)<6) && error(plain[p],grid[p])>21) {
                    guideMatch+=error(grid[p],actual[p]);cleanMatch+=delta;changed++;
                }
            }
            System.out.println("Live crop mean RGB error "+(double)all/(3*count)+" over "+count+" pixels, guide comparison "+changed);
            check(all<12L*3*count,"Saved photo does not match square preview");
            check(changed>600 && cleanMatch*2<guideMatch,"Grid visible in the saved photo");
        }catch(IOException e){throw new AssertionError(e);}
    }
}
