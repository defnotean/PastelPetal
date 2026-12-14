package ca.defnotean.pastelpetal.client.journal;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class Stationery {
    final int edge, cloth, trim, ink, soft, paper, score, wash, shadow, onTrim;
    private static final int[][] PALETTE = {
        {0x743749,0xb54661,0xf3a7a0,0x502f40,0x925368,0xfff5df,0x307568,0xffdfd3},
        {0x3f5547,0x537349,0xbdd197,0x354c43,0x6f6343,0xfff7df,0x995246,0xe3ebc6},
        {0x372447,0x7855a1,0xae91de,0xffefeb,0xe1c8f1,0x423455,0x9de2cd,0x59456d},
        {0x57352c,0x9f6345,0xd69665,0x542f2c,0x815231,0xffefd6,0x8e5544,0xf5dbbc},
        {0x235264,0x306f8c,0x97e3e0,0x204858,0x396782,0xe8faf7,0x407770,0xc4eae7},
        {0x5b4479,0x79549c,0xd8bce9,0x503965,0x765181,0xfff3ff,0x327473,0xecdaf7},
        {0x44543a,0x5d733f,0xd2dc8e,0x31402e,0x5b683e,0xfaf6db,0x537639,0xe1ecc2},
        {0x411426,0x93314a,0xe48281,0xfff3dc,0xffbdc7,0x392730,0xf7b282,0x5c3544}
    };

    Stationery(int theme, boolean contrast) {
        int[] p = PALETTE[Math.floorMod(theme, PALETTE.length)];
        boolean dark = theme == 2 || theme == 7;
        edge = 0xff000000 | p[0];
        cloth = contrast ? edge : 0xff000000 | p[1];
        trim = 0xff000000 | p[2];
        ink = contrast ? (dark ? 0xffffffff : 0xff101010) : 0xff000000 | p[3];
        soft = contrast ? ink : 0xff000000 | p[4];
        paper = contrast ? (dark ? 0xff171221 : 0xfffffff8) : 0xff000000 | p[5];
        onTrim = contrast ? 0xff101010 : dark ? 0xff270f27 : ink;
        score = contrast ? ink : 0xff000000 | p[6];
        wash = 0xff000000 | p[7];
        shadow = dark ? 0x40000000 : 0x2264372b;
    }
    static final int GOLD = 0xffffd383;
    private static final Map<String, Identifier> ART = new HashMap<>();
    static void sprite(GuiGraphicsExtractor g, String key, int x, int y, int w, int h) {
        var id = ART.computeIfAbsent(key, k -> Identifier.fromNamespaceAndPath("pastelpetal", "textures/gui/journal/" + k + ".png"));
        g.blit(GuiPipeline.TEXTURED, id, x, y, 0, 0, w, h, w, h);
    }
    static ItemStack stack(String icon) {
        if (icon.startsWith("item:recipe/")) {
            var design=ca.defnotean.pastelpetal.cafe.Recipes.Design.parse(icon.substring(12));
            return design==null ? new ItemStack(Items.PAPER) : design.create("");
        }
        Identifier id = Identifier.tryParse(icon.substring(5));
        return new ItemStack(id == null ? Items.PAPER : BuiltInRegistries.ITEM.getValue(id));
    }
    static void icon(GuiGraphicsExtractor g, String key, int x, int y) {
        if (key.startsWith("swatch")) {
            int tone = ca.defnotean.pastelpetal.fashion.Look.RGB[Integer.parseInt(key.substring(6))];
            box(g,x+1,y+1,14,14,0xff68485b);
            box(g,x+2,y+2,12,12,0xff000000|tone);
            g.fill(x+3,y+3,x+12,y+5,0x60ffffff);
            g.fill(x+3,y+11,x+13,y+13,0x44291232);
        } else if (key.startsWith("item:")) g.item(stack(key), x, y);
        else sprite(g, key, x, y, 16, 16);
    }
    static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        if (w < 3 || h < 3) { g.fill(x, y, x+w, y+h, color); return; }
        g.fill(x+1, y, x+w-1, y+h, color);
        g.fill(x, y+1, x+1, y+h-1, color);
        g.fill(x+w-1, y+1, x+w, y+h-1, color);
    }
    static String fit(Font f, String s, int max) {
        return f.width(s) <= max ? s : f.plainSubstrByWidth(s, Math.max(0, max - f.width("..."))) + "...";
    }
    static void center(GuiGraphicsExtractor g, Font f, String text, int x, int y, int color, int max) {
        String label = fit(f, text, max);
        g.text(f, label, x - f.width(label)/2, y, color, false);
    }
    void binding(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        int m = x+w/2;
        box(g,x+1,y+5,w+2,h+2,0x630e0716);
        box(g,x-1,y+1,w+2,h+3,edge);
        box(g,x,y,w,h+1,cloth);
        box(g,x+2,y+1,w-4,h-3,trim);
        box(g,x+3,y+2,w-6,h-5,cloth);
        for (int dx = 7; dx < w-8; dx+=5) {
            g.fill(x+dx,y+3,x+dx+2,y+4,trim);
            g.fill(x+dx,y+h-5,x+dx+2,y+h-4,trim);
        }
        for (int l : new int[]{x+7,m+1}) {
            int pw=w/2-8;
            box(g,l-1,y+9,pw+2,h-14,edge);
            box(g,l,y+8,pw,h-14,0xffd6bda6);
            box(g,l,y+6,pw,h-14,0xffeccdb0);
            box(g,l,y+5,pw,h-15,paper);
        }
        g.fill(m-10,y+5,m-6,y+h-10,shadow);
        g.fill(m-6,y+5,m+1,y+h-10,0x403a1b26);
        g.fill(m+1,y+5,m+7,y+h-10,shadow);
        for (int pos : new int[]{y+25,y+35,y+h/2-6,y+h/2+4,y+h-40,y+h-30}) {
            box(g,m-6,pos-1,4,5,edge);
            box(g,m+2,pos-1,4,5,edge);
            box(g,m-6,pos,12,4,0xffa76945);
            g.fill(m-5,pos,m+5,pos+2,GOLD);
            g.fill(m-3,pos,m,pos+1,0xfffff4d3);
        }
        int q=m-25;
        box(g,q,y+h-22,12,26,edge);
        g.fill(q+1,y+h-21,q+11,y+h+4,cloth);
        for(int i=0;i<5;i++) {
            g.fill(q+i,y+h+5-i,q+i+1,y+h+6-i,edge);
            g.fill(q+11-i,y+h+5-i,q+12-i,y+h+6-i,edge);
        }
        g.fill(q+2,y+h-21,q+3,y+h,trim);
        sprite(g,"star",q+2,y+h-14,8,8);
    }
}
