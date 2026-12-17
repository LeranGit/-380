package rail380.app;

import java.util.function.IntPredicate;
import static rail380.app.LiftMotion.*;

/** Two stops, shared by all visitors. Hall calls never pull a waiting player
 * into the cabin. Only a wholly enclosed visitor can choose another floor. */
public final class LiftCycle {
    private final int car;
    private int floor,mm,time,state,stroke,calls,selection=-1;
    private int wait;
    public LiftCycle(int id){
        if(id<0||id>=CAR_COUNT)throw new IllegalArgumentException("car");
        car=id;mm=bottom(id);
    }
    public Frame frame(){return new Frame(car,mm,stroke,state,false);}
    public int destination(){return selection;}
    public int calls(){return calls;}
    public boolean request(int target,boolean inside){
        if(target<0||target>1||inside&&state>=UP)return false;
        if(inside){
            if(target==floor){selection=-1;open();}
            else{selection=target;wait=Math.min(wait,14);}
        }else{
            calls|=1<<target;
            if(target==floor&&state<UP)open();
        }
        return true;
    }
    private void open(){
        calls&=~(1<<floor);
        if(stroke<OPEN_STEPS)state=OPENING;
        else{state=OPEN;wait=50;}
    }
    private void start(){
        time=0;wait=0;state=floor==0?UP:DOWN;selection=-1;
    }
    /** Obstruction in the door footprint reopens the leaves. Real shaft
     * obstruction freezes the clock: retry the same step, not the whole trip. */
    public void tick(boolean occupied,boolean threshold,IntPredicate canMove){
        if(state>=UP){
            int next=heightAt(car,floor,time+1);
            if(threshold||!canMove.test(next)){
                state=floor==0?STOP_UP:STOP_DOWN;
                return;
            }
            mm=next;
            if(++time>=ticks(car)){
                floor=1-floor;
                time=0;
                open();
            }else state=floor==0?UP:DOWN;
            return;
        }
        if(!occupied)selection=-1;
        switch(state){
            case IDLE -> {
                if((calls&(1<<floor))!=0||occupied)open();
                else if(!threshold&&(calls&(1<<(1-floor)))!=0)start();
            }
            case OPENING -> {
                if(++stroke==OPEN_STEPS){state=OPEN;wait=selection<0?50:14;}
            }
            case OPEN -> {
                if(wait>0)wait--;
                if(wait==0&&!threshold&&(!occupied||selection>=0)){
                    state=CLOSING;
                }
            }
            case CLOSING -> {
                if(threshold||occupied&&selection<0){open();return;}
                if(--stroke==0){
                    if(selection>=0||(!occupied&&(calls&(1<<(1-floor)))!=0))start();
                    else state=IDLE;
                }
            }
            default -> throw new IllegalStateException("lift phase");
        }
    }
}
