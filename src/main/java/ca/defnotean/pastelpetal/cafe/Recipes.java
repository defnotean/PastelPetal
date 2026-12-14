package ca.defnotean.pastelpetal.cafe;

import ca.defnotean.pastelpetal.item.ModItems;
import ca.defnotean.pastelpetal.journal.Desk;
import ca.defnotean.pastelpetal.studio.Workshop;
import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.level.Level;

public final class Recipes {
    private Recipes() {}
    public static final Map<String,Recipe> BOOK=new LinkedHashMap<>();
    private static final Map<String,Item> ITEMS=new LinkedHashMap<>();
    public static Item DRINK, CAKE, BOX;
    public record Recipe(String id,String name,List<String> ingredients,String note,int festival) {
        public Item item() {return ITEMS.get(id);}
        public List<Item> needs() {
            return ingredients.stream().map(key -> BuiltInRegistries.ITEM.getValue(Identifier.parse(key))).toList();
        }
    }
    public record Choice(String key,String label,Item item) {}
    public record Layer(String label,List<Choice> options) {
        public Choice choice(String key) {
            for(var choice:options)if(choice.key.equals(key))return choice;
            return options.getFirst();
        }
    }
    private static Layer layer(String label,Choice... values) {return new Layer(label,List.of(values));}
    private static Choice c(String key,String label,Item item) {return new Choice(key,label,item);}
    private static Choice free(String key,String label) {return c(key,label,Items.AIR);}
    public static final List<Layer> DRINKS=List.of(
        layer("Flavor",c("berry","Strawberry",ModItems.STRAWBERRY),c("matcha","Matcha",Items.FERN),
            c("mocha","Mocha",Items.COCOA_BEANS),c("honey","Honey",Items.HONEY_BOTTLE),
            c("orchard","Apple",Items.APPLE),c("twilight","Twilight",Items.GLOW_BERRIES)),
        layer("Base",c("milk","Milk",Items.MILK_BUCKET),c("coffee","Coffee",Items.COCOA_BEANS),
            c("tea","Tea",Items.SUGAR_CANE),c("soda","Soda",Items.SUGAR)),
        layer("Topping",free("plain","Striped straw"),c("cream","Whipped cream",Items.MILK_BUCKET),
            c("pearls","Boba pearls",Items.COCOA_BEANS),c("fruit","Fresh berries",Items.SWEET_BERRIES),
            c("starlight","Star sugar",Items.GLOW_BERRIES)),
        layer("Cup",free("glass","Heart glass"),free("leaf","Matcha mug"),free("moon","Moon cup"),free("picnic","Picnic checks")));
    public static final List<Layer> CAKES=List.of(
        layer("Sponge",free("vanilla","Vanilla"),c("cocoa","Cocoa",Items.COCOA_BEANS),
            c("velvet","Red Velvet",Items.BEETROOT),c("matcha","Matcha",Items.FERN)),
        layer("Icing",c("cream","Cream",Items.SUGAR),c("berry","Strawberry",ModItems.STRAWBERRY),
            c("chocolate","Chocolate",Items.COCOA_BEANS),c("violet","Violet",Items.ALLIUM),c("lemon","Golden honey",Items.HONEY_BOTTLE)),
        layer("Topping",free("swirl","Soft swirls"),c("fruit","Berries",ModItems.STRAWBERRY),
            c("cherries","Cherries",Items.SWEET_BERRIES),c("petals","Blossoms",Items.PINK_PETALS)),
        layer("Decoration",free("heart","Sugar heart"),c("candles","Birthday candles",Items.CANDLE),
            c("flags","Bunting",Items.PAPER),c("stars","Star dust",Items.GLOW_BERRIES)));
    /** Keep the original four slots stable for saves, plates, sales and recipe swaps. */
    public record Design(boolean drink,List<String> keys) {
        public Design {
            List<Layer> layers=drink?DRINKS:CAKES;
            var normalized=new ArrayList<String>();
            for(int i=0;i<layers.size();i++)
                normalized.add(layers.get(i).choice(i<keys.size()?keys.get(i):"").key);
            if(drink && Blend.decode(keys)!=null)normalized.addAll(keys.subList(4,6));
            keys=List.copyOf(normalized);
        }
        public Design(boolean drink) {this(drink,List.of());}
        public String code() {return (drink?"d/":"c/")+String.join("/",keys);}
        public String icon() {return "item:recipe/"+code();}
        public String kind() {return drink?"brew":"cake";}
        public Item item() {return drink?DRINK:CAKE;}
        public List<Layer> layers() {return drink?DRINKS:CAKES;}
        public Blend blend() {return drink?Blend.decode(keys):null;}
        public Choice choice(int index) {return layers().get(index).choice(keys.get(index));}
        public Design change(int i,String k) {
            var values=new ArrayList<>(keys);
            values.set(i,k);
            return new Design(drink,values);
        }
        public List<Item> needs() {
            List<Item> list=new ArrayList<>();
            list.add(drink?Items.GLASS_BOTTLE:Items.CAKE);
            for(int i=0;i<4;i++)if(choice(i).item!=Items.AIR)list.add(choice(i).item);
            var mix=blend();
            if(mix!=null)list.add(mix.second().choice().item());
            return list;
        }
        public String name() {
            var mix=blend();
            return mix!=null?mix.pair().title:choice(0).label+" "+(drink?choice(1).label:"Cake");
        }
        public String detail() {
            var mix=blend();
            String line=mix==null?(drink?"":choice(1).label+" icing · "):
                mix.measures()+" · "+mix.finish().label+" "+choice(1).label+" · ";
            return line+choice(2).label+" · "+choice(3).label;
        }
        public String cardHint(){
            var mix=blend();
            return mix==null?detail():mix.parts()+" + "+mix.remaining()+" · "+mix.finish().label+" "+choice(1).label;
        }
        public ItemStack create(String words) {
            ItemStack result=new ItemStack(item());
            var mix=blend();
            result.set(DataComponents.CUSTOM_MODEL_DATA,new CustomModelData(List.of(),List.of(),keys,
                mix==null?List.of():mix.colors(keys.get(1))));
            result.set(DataComponents.ITEM_NAME,Component.literal(name()));
            List<Component> lore=new ArrayList<>();
            if(!drink)lore.add(Component.literal(choice(1).label+" icing").withColor(0xffd4b4));
            if(mix!=null){
                lore.add(Component.literal(mix.measures()).withColor(0xffd4b4));
                lore.add(Component.literal(mix.finish().label+" · "+choice(1).label).withColor(0xafe1ed));
                lore.add(Component.literal(mix.benefits()).withColor(0xbbe5ad));
            }
            lore.add(Component.literal(choice(2).label+" · "+choice(3).label).withColor(0xfcaac6));
            if(!words.isBlank())lore.add(Component.literal("“"+words+"”").withColor(0xffecb8));
            result.set(DataComponents.LORE,new ItemLore(lore));
            return result;
        }
        public static Design parse(String key) {
            if(key==null || key.length()>80)return null;
            String[] split=key.split("/");
            if((split.length!=5 && split.length!=7) || !(split[0].equals("d")||split[0].equals("c")))return null;
            Design design=new Design(split[0].equals("d"),Arrays.asList(split).subList(1,split.length));
            return design.code().equals(key)?design:null;
        }
        public static Design read(ItemStack stack) {
            if(!stack.is(DRINK) && !stack.is(CAKE))return null;
            var data=stack.get(DataComponents.CUSTOM_MODEL_DATA);
            return new Design(stack.is(DRINK),data==null?List.of():data.strings());
        }
    }
    private static <T extends Item> T put(String id,java.util.function.Function<Item.Properties,T> factory) {
        var key=ResourceKey.create(Registries.ITEM,Workshop.id(id));
        T item=factory.apply(new Item.Properties().setId(key));
        Registry.register(BuiltInRegistries.ITEM,key,item);
        ITEMS.put(id,item);
        return item;
    }
    public static void register() {
        DRINK=put("house_drink",p -> new Food(p.stacksTo(16).food(new FoodProperties(4,.45f,true),Consumables.DEFAULT_DRINK).usingConvertsTo(Items.GLASS_BOTTLE)));
        CAKE=put("iced_cake",p -> new Food(p.stacksTo(16).food(new FoodProperties(9,.8f,true))));
        BOX=put("bakery_box",p -> new BakeryBox(p.stacksTo(1)));
        try (var reader=new InputStreamReader(Objects.requireNonNull(Recipes.class.getResourceAsStream("/pastelpetal/cookbook.json")),StandardCharsets.UTF_8)) {
            for(Recipe recipe:new Gson().fromJson(reader,Recipe[].class)) {
                if(recipe.needs().contains(Items.AIR) || BOOK.putIfAbsent(recipe.id,recipe)!=null)
                    throw new IllegalStateException("Invalid café recipe "+recipe.id);
                put(recipe.id,p -> new Food(p.stacksTo(16).food(new FoodProperties(6,.55f,true),
                    recipe.id.equals("snowflake_cocoa")?Consumables.DEFAULT_DRINK:Consumables.DEFAULT_FOOD)));
            }
        } catch(IOException e) {throw new UncheckedIOException(e);}
    }
    public static Collection<Item> items(){return Collections.unmodifiableCollection(ITEMS.values());}
    public static boolean treat(ItemStack stack) {
        return stack.getItem() instanceof Food || stack.getItem() instanceof ca.defnotean.pastelpetal.item.CafeTreatBlockItem
            || stack.is(ModItems.STAR_COOKIE) || ca.defnotean.pastelpetal.petalborn.OriginItems.special(stack);
    }
    public static String icon(ItemStack stack) {
        Design design=Design.read(stack);
        return design==null?Desk.icon(stack.getItem()):design.icon();
    }
    public static ItemStack wrap(ItemStack contents,String label) {
        if(!treat(contents) || contents.isEmpty())return ItemStack.EMPTY;
        var box=new ItemStack(BOX);
        box.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(contents.copyWithCount(1))));
        box.set(DataComponents.LORE,new ItemLore(List.of(Component.literal(label.isBlank()?"Baked with love":label).withColor(0xf9c4dd))));
        return box;
    }
    static final class BakeryBox extends Item {
        BakeryBox(Properties p){super(p);}
        @Override public InteractionResult use(Level level,Player player,InteractionHand hand) {
            if(player instanceof ServerPlayer p) {
                var box=p.getItemInHand(hand);
                var data=box.get(DataComponents.CONTAINER);
                ItemStack contents=data==null?ItemStack.EMPTY:data.copyOne();
                if(contents.isEmpty() || !treat(contents)) {
                    p.sendOverlayMessage(Component.literal("Use paper at the Sugar Oven to wrap a treat."));
                    return InteractionResult.FAIL;
                }
                box.shrink(1);
                Desk.give(p,contents);
                p.getCooldowns().addCooldown(new ItemStack(this),6);
            }
            return InteractionResult.SUCCESS;
        }
    }
    static final class Food extends Item {
        Food(Properties p){super(p);}
        @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity eater) {
            var design=Design.read(stack);
            ItemStack result=super.finishUsingItem(stack,level,eater);
            if(eater instanceof ServerPlayer p) {
                ca.defnotean.pastelpetal.gameplay.CozyQuestManager.recordProgress(p,"treat",1);
                var diary=ca.defnotean.pastelpetal.gameplay.CozyProfileManager.get(p).diary;
                diary.increment("tasted");
                if(design!=null && design.blend()!=null) {
                    design.blend().drink(p);
                } else if(design!=null) {
                    var effect=switch(design.keys.getFirst()){
                        case "matcha" -> net.minecraft.world.effect.MobEffects.HASTE;
                        case "mocha","cocoa" -> net.minecraft.world.effect.MobEffects.SPEED;
                        case "twilight" -> net.minecraft.world.effect.MobEffects.NIGHT_VISION;
                        default -> net.minecraft.world.effect.MobEffects.LUCK;
                    };
                    p.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect,1200,0));
                }
            }
            return result;
        }
    }
}
