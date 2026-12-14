package ca.defnotean.pastelpetal.cafe;

import java.util.*;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Saved with the till, kept out of block update packets. Original stock lives in the container. */
public final class Counter {
    public String owner="";
    String name="Petal Café";
    boolean open;
    int price=6;
    final List<String> menu=new ArrayList<>(List.of("butter_croissant","berry_waffle","drink"));
    public void read(ValueInput in) {
        owner=in.getStringOr("ShopOwner","");
        name=in.getStringOr("CafeName","Petal Café");
        if(name.isBlank()||name.length()>60)name="Petal Café";
        open=in.getBooleanOr("ShopOpen",false);
        price=Math.clamp(in.getIntOr("PetalPrice",6),1,30);
        menu.clear();
        for(String s:in.getStringOr("Menu","").split(","))if(menu.size()<6&&!menu.contains(s)
                && (Recipes.BOOK.containsKey(s)||s.equals("drink")||s.equals("cake")))menu.add(s);
        if(menu.isEmpty())menu.add("butter_croissant");
    }
    public void write(ValueOutput out) {
        out.putString("ShopOwner",owner);
        out.putString("CafeName",name);
        out.putBoolean("ShopOpen",open);
        out.putInt("PetalPrice",price);
        out.putString("Menu",String.join(",",menu));
    }
}
