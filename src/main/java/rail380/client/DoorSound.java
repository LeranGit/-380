package rail380.client;

import net.minecraft.class_1109;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_3414;

/** Local one-shots. A short range is enforced by the caller in carriage coordinates. */
final class DoorSound {
    private DoorSound() {}
    static void play(boolean opening) {
        var client=class_310.method_1551();
        if (client.field_1724==null || client.method_1493()) return;
        var key=class_2960.method_60655("harmony380",opening?"door_open":"door_close");
        var effect=class_3414.method_47908(key);
        client.method_1483().method_4873(class_1109.method_4757(effect,1f,.105f));
    }
}
