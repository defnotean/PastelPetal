package ca.defnotean.pastelpetal.client.journal;

import java.util.Arrays;
import java.util.HashSet;
import net.minecraft.client.Minecraft;

public final class QuiltChecks {
    public static void exercise(){
        var patterns=new HashSet<Integer>();
        for(int style=0;style<8;style++){
            var full=QuiltPattern.read("quilt","65535/"+style);
            int[] original=full.colors();
            for(int pixel:original)if(pixel>>>24!=255)throw new AssertionError("Hole in the quilt");
            if(!patterns.add(Arrays.hashCode(original)))throw new AssertionError("Duplicate cloth");
            if(!Arrays.equals(original,full.copy().samples(128)))throw new AssertionError("Stitches changed at camera size");
        }
        var empty=QuiltPattern.read("quilt","0/0").colors();
        for(int i=0;i<16;i++){
            var colors=QuiltPattern.read("quilt",(1<<i)+"/0").colors();
            int n=0;
            for(int k=0;k<colors.length;k++)if(colors[k]!=empty[k]){
                int x=k%128-4-i%4*30, y=k/128-4-i/4*30;
                if(x<0 || x>=30 || y<0 || y>=30)throw new AssertionError("Misplaced patch "+i);
                n++;
            }
            if(n<300 || QuiltPattern.read("patch/"+i,"")==null)throw new AssertionError("Missing patch "+i);
        }
    }
    public static byte[] check(Minecraft mc,int before){
        try{
            var files=Film.roll(mc);
            if(files.size()!=before+1)throw new AssertionError("Saved a picture without consent");
            var stored=Film.open(files.getFirst());
            if(!stored.caption.equals("Our quilt"))throw new AssertionError("Unwanted personal information in caption");
            int[] expected=QuiltPattern.read("quilt","65535/0").colors();
            if(!Arrays.equals(expected,stored.samples(128)))throw new AssertionError("Private pattern readback differs");
            stored.display(mc);
            return stored.paper();
        }catch(java.io.IOException e){throw new AssertionError(e);}
    }
}
