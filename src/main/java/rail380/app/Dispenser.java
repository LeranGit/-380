package rail380.app;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiConsumer;

/** Train-local placement, and one exchange at a time for the life of a passenger's seat. */
public final class Dispenser {
    public enum Drink {
        SWIFTNESS("迅捷"), NIGHT_VISION("夜视"), WATER_BREATHING("水下呼吸"),
        HEALING("治疗"), LEAPING("跳跃"), FIRE_RESISTANCE("抗火");
        final String label;
        Drink(String label){this.label=label;}
    }
    private static final Drink[] MENU=Drink.values();
    private long ready;
    private String result;

    /** Each joint has a single water station on its lower-coordinate side. */
    public static boolean near(double walk){
        long joint=Math.round((walk+3.32)/Stations.PITCH);
        return joint>=1&&joint<=7&&Math.abs(walk-(joint*Stations.PITCH-3.32))<=.86+1e-8;
    }
    public String hint(long tick,double walk){
        if(walk<0)return null;
        if(result!=null&&tick<ready+10)return result;
        return near(walk)?"饮水机 · 主手拿空玻璃瓶，右键接水":null;
    }
    /** All checks precede the server's single-slot write. A stack of one frees its own slot. */
    public void fill(long tick,double walk,int bottles,int selected,int empty,BiConsumer<Integer,Drink> put){
        if(!near(walk))throw new IllegalArgumentException("请走到车厢连接处的饮水机旁");
        if(tick<ready)throw new IllegalArgumentException("请稍等片刻再接水");
        if(bottles<1)throw new IllegalArgumentException("请在主手拿空玻璃瓶");
        int slot=bottles==1?selected:empty;
        if(slot<0)throw new IllegalArgumentException("请为药水留一个背包空位，玻璃瓶已保留");
        Drink drink=MENU[ThreadLocalRandom.current().nextInt(MENU.length)];
        put.accept(slot,drink);
        ready=tick+20;
        result="饮水机 · 接到了"+drink.label+"药水";
    }
}
