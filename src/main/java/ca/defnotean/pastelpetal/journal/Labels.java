package ca.defnotean.pastelpetal.journal;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/** Plain journal text also works on a dedicated server with no client language loaded. */
public final class Labels {
    private Labels(){}
    private static final Map<String,String> EN=load();
    private static Map<String,String> load() {
        var data=Labels.class.getResourceAsStream("/assets/pastelpetal/lang/en_us.json");
        try(var reader=new InputStreamReader(Objects.requireNonNull(data),StandardCharsets.UTF_8)) {
            return Map.copyOf(new Gson().fromJson(reader,new TypeToken<Map<String,String>>(){}));
        } catch(IOException bad){throw new UncheckedIOException(bad);}
    }
    private static String resolve(String value,String key) {
        String natural=Desk.clean(value,96);
        if(natural.isBlank()||natural.equals(key)) {
            String label=EN.get(key);
            if(label!=null)return label;
            return Desk.human(key.substring(key.lastIndexOf('.')+1));
        }
        return EN.getOrDefault(natural,natural);
    }
    public static String item(ItemStack stack) {
        return resolve(stack.getHoverName().getString(),stack.getItem().getDescriptionId());
    }
    public static String pet(Entity pet) {
        return resolve(pet.getName().getString(),pet.getType().getDescriptionId());
    }
}
