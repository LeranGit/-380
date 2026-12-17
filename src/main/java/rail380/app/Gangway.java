package rail380.app;

import static rail380.app.Stations.PITCH;

/** Fourteen bidirectional saloon doors in physical train coordinates. Independent of station doors. */
public final class Gangway {
    public static final int COUNT=14;
    public static final double REACH=4.16, END=PITCH/2-2.60, STEP=5.612/20.0;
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
    public record Position(double along,double side){}
    private static double centre(double s){
        int car=coachAt(s);
        return lateral(car,s-Service.coachOffset(car));
    }
    /** Limits for the passenger's centre in the same local frame as the coach.
     * A side step through a footwell uses a slimmer longitudinal profile than
     * walking down the aisle. Keep the vestibule open at the boarding doors. */
    static double bound(double along,double side){return bound(along,side,false);}
    static double bound(double along,double side,boolean reverse){
        int coach=coachAt(along),face=Seating.face(coach);
        double z=(along-Service.coachOffset(coach))*face,d=Math.abs(z);
        if(d>=12.01)return Math.clamp(side,-.26,.26);
        if(d>=10.53)return Math.clamp(side,-1.26,1.26);
        if(d>=8.64)return Math.clamp(side,-.40,.40);
        if(d>=8.19)return Math.clamp(side,-.26,.26);
        if(Seating.footwell(coach,z,reverse))return Math.clamp(side,-1.30,1.30);
        if(coach==1||coach==8)return Math.clamp(side,-.28,.28);
        return face*Math.clamp(side*face,-.39,.0);
    }
    /** Keep a lateral offset while following the slight bends at either end of
     * the aisle. Moving abreast of a seat cannot snap the player through it. */
    public Position step(double from,double side,double dz,double dx){return step(from,side,dz,dx,false);}
    public Position step(double from,double side,double dz,double dx,boolean reverse){
        // Sprint speed in the moving coordinate frame, not the world. Keep
        // each trial shorter than a seat back or a glass partition.
        int n=Math.max(1,(int)Math.ceil(Math.hypot(dz,dx)/.10));
        Position p=new Position(from,side);
        for(int i=0;i<n;i++)p=substep(p.along(),p.side(),dz/n,dx/n,reverse);
        return p;
    }
    private Position substep(double from,double side,double dz,double dx,boolean reverse){
        int car=coachAt(from);
        double local=from-Service.coachOffset(car);
        // The doorway is wider than the connecting passage. A player who
        // deliberately walks parallel to the corridor while in that wide
        // vestibule should slide into its tapered shoulder, not get caught
        // on a 3 cm corner. Preserve the speed norm, never slide without
        // input and never pull a passenger out of a row or across shut doors.
        if(Math.abs(local)>10.50&&Math.abs(side)>.24&&Math.abs(dx)<.216*Math.abs(dz)){
            double speed=Math.hypot(dx,dz);
            dx=-Math.copySign(Math.min(Math.abs(side)-.24,.72*speed),side);
            dz=Math.copySign(Math.sqrt(Math.max(0,speed*speed-dx*dx)),dz);
        }
        double to=move(from,from+dz);
        double offset=side-centre(from),x=centre(to)+offset;
        // A mouse cannot stay exactly parallel to the aisle for 204 m.
        // Dampen small drift inside it without pulling a passenger out of a
        // footwell, or changing lateral and diagonal control.
        if(Math.abs(dx)<.216*Math.abs(dz)&&Math.abs(dz)>.02&&(Math.abs(offset)<=.26
                ||(Math.abs(offset)<=.405&&Math.abs(from-Service.coachOffset(coachAt(from)))>=8.64))){
            double desired=centre(to)+.88*(offset+dx);
            return new Position(to,bound(to,desired,reverse));
        }
        // Resolve each axis separately. The minimum solid seat depth and the
        // narrowest partition both exceed a complete 10 cm step.
        if(Math.abs(bound(to,x,reverse)-x)>.000001){
            to=from;x=side;
        }
        return new Position(to,bound(to,x+dx,reverse));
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
        if(car<0||car>7||!Double.isFinite(x+y+z)||y<.92||y>2.50||Math.abs(z)>12.75)return 0;
        if(Math.abs(x-lateral(8-car,z))>.32)return 0;
        int bits=0;
        for(int end=-1;end<=1;end+=2)if(Stations.gate(car,end)){
            int i=2*car-(end<0?1:0);
            if(Math.abs((car+.5)*PITCH+z-at(i))<=REACH)bits|=1<<i;
        }
        return bits;
    }
    public boolean tickPassenger(Service train,int occupied){
        double s=train.along();
        boolean inAisle=train.walking()&&Math.abs(train.side()-centre(s))<=.32;
        return tick(inAisle?s:-1,occupied);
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
