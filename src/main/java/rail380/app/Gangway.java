package rail380.app;

import static rail380.app.Stations.PITCH;

/** Fourteen bidirectional saloon doors in physical train coordinates. Independent of station doors. */
public final class Gangway {
    public static final int COUNT=14;
    public static final double REACH=2.2, END=PITCH/2-2, STEP=.10;
    public static final int FULL=36;
    // Quantize the stroke for the existing wire format only. Retain exact
    // tick position so reversing midway never restarts a full animation.
    private static final int STROKE=13;
    private static final int HOLD=24;
    private final int[] progress=new int[COUNT],hold=new int[COUNT];
    public static double at(int index){
        return (index/2+1)*PITCH+((index&1)==0?-4.38:4.38);
    }
    public static int coachAt(double along){return 8-(int)(along/PITCH);}
    public static double seated(int coach){
        if(coach==0)return -1;
        return Service.coachOffset(coach)+(coach==1||coach==8?-.45:.47)*(coach<=4?1:-1);
    }
    public static double lateral(int coach,double z){
        if(coach==1||coach==8)return 0;
        // Stay inside the offset 2+3 aisle through the last armrest, then centre up in the vestibule.
        double d=Math.abs(z);
        return -(coach<=4?1:-1)*(.149+.0475*Math.clamp((7.96-d)/.56,0,1))*Math.clamp((9.45-d)/.89,0,1);
    }
    public static double opening(int progress){
        double u=progress/(double)FULL;
        return u*u*(3-2*u);
    }
    public int progress(int index){return (progress[index]*FULL+STROKE/2)/STROKE;}
    public boolean active(){
        for(int p:progress)if(p!=0)return true;
        return false;
    }
    /** A stationary person still occupies the light curtain. Re-entry reverses a closing door. */
    public static int sensors(int car,double x,double y,double z){
        if(car<0||car>7||Math.abs(x)>1.22||y<.92||y>2.50||Math.abs(z)>12.75)return 0;
        int bits=0;
        for(int end=-1;end<=1;end+=2)if(Stations.gate(car,end)){
            int i=2*car-(end<0?1:0);
            if(Math.abs((car+.5)*PITCH+z-at(i))<=REACH)bits|=1<<i;
        }
        return bits;
    }
    public boolean tick(double along){return tick(along,0);}
    public boolean tick(double along,int occupied){
        boolean changed=false;
        for(int i=0;i<COUNT;i++){
            int prev=progress[i];
            boolean near=(occupied&(1<<i))!=0||Math.abs(along-at(i))<=REACH+1e-9;
            progress[i]=near||hold[i]>0?Math.min(STROKE,prev+1):Math.max(0,prev-1);
            if(near)hold[i]=HOLD;
            else if(hold[i]>0)hold[i]--;
            changed|=progress[i]!=prev;
        }
        return changed;
    }
    /** Never move through a narrower gap than the rider, even if sensors are still opening. */
    public double move(double from,double target){
        target=Math.clamp(target,END,Line.LENGTH-END);
        for(int i=0;i<COUNT;i++)if(opening(progress(i))<.99){
            double s=at(i);
            if(from<s&&target>s-.38)target=Math.min(target,Math.max(from,s-.38));
            if(from>s&&target<s+.38)target=Math.max(target,Math.min(from,s+.38));
        }
        return target;
    }
}
