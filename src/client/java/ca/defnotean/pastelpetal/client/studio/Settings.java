package ca.defnotean.pastelpetal.client.studio;

import ca.defnotean.pastelpetal.journal.Comfort;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class Settings {
    private static final Comfort.Preferences DEFAULT=new Comfort.Preferences(0,0,0L);
    public static Comfort.Preferences preferences=DEFAULT;
    private Settings(){}
    public static float volume(Comfort.Option key){return key.strength(preferences.flags());}
    public static void register(){
        ClientPlayNetworking.registerGlobalReceiver(Comfort.Preferences.TYPE,(pkt,c)->{
            preferences=pkt;
            ca.defnotean.pastelpetal.gameplay.WorldEffects.localSettings(pkt);
            ca.defnotean.pastelpetal.client.journal.Camera.preferences(pkt);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h,mc)->{
            preferences=DEFAULT;
            ca.defnotean.pastelpetal.gameplay.WorldEffects.localSettings(DEFAULT);
        });
    }
}
