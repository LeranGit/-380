package rail380.server;

import net.minecraft.*;
import rail380.app.Dispenser;

/** Exercise the real game's potion components and inventory slots on both supported ABIs. */
public class TapInventory {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    private static void refused(Dispenser tap,class_1661 bag,long tick){
        try{
            Seat.exchange(tap,bag,98.68,tick);
            throw new AssertionError("invalid fill");
        }catch(IllegalArgumentException expected){}
    }
    public static void main(String[] args){
        class_155.method_36208();
        class_2966.method_12851();
        var allowed=java.util.Set.of("minecraft:night_vision","minecraft:leaping","minecraft:fire_resistance",
                "minecraft:swiftness","minecraft:water_breathing","minecraft:healing");
        var drinks=new java.util.HashSet<String>();
        var bag=new class_1661(null);
        for(int slot=0;slot<36;slot++)bag.method_5447(slot,new class_1799(class_1802.field_8687,10));
        bag.field_7545=3;
        var tap=new Dispenser();
        refused(tap,bag,0);
        for(int i=0;i<128;i++){
            long tick=i*40L;
            bag.method_5447(3,new class_1799(class_1802.field_8469,2));
            refused(tap,bag,tick);
            check(bag.method_7391().method_7947()==2);
            bag.method_5447(22,class_1799.field_8037);
            Seat.exchange(tap,bag,98.68,tick);
            check(bag.method_7391().method_7947()==1&&bag.method_7391().method_31574(class_1802.field_8469));
            refused(tap,bag,tick);
            refused(tap,bag,tick+19);
            Seat.exchange(tap,bag,98.68,tick+20);
            for(int s=0;s<36;s++){
                var stack=bag.method_5438(s);
                if(s!=3&&s!=22)check(stack.method_31574(class_1802.field_8687)&&stack.method_7947()==10);
                else {
                    check(stack.method_7947()==1&&stack.method_31574(class_1802.field_8574));
                    var key=stack.method_57824(class_9334.field_49651).comp_2378().orElseThrow().method_40230().orElseThrow().method_29177();
                    check(allowed.contains(key.toString()));
                    drinks.add(key.toString());
                }
            }
        }
        System.out.println("Native inventory PASS: "+drinks);
    }
}
