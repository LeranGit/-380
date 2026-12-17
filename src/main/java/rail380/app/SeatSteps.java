package rail380.app;

/** Enter a row via its real footwell. Keep both longitudinal and transverse
 * speed below an ordinary walking step; a seat number never teleports you
 * from one end of the saloon to the other. */
public final class SeatSteps {
    private SeatSteps(){}
    public static final double BEAT=.185,REACH=1.65;
    public static double gap(int car,int code,boolean reverse){
        if(car<=0||!Seating.valid(car,code))throw new IllegalArgumentException("seat");
        double row=Seating.z(car,code)-Seating.CUSHION;
        double offset=Seating.facing(car,reverse)>0?.90:
            2*Seating.CUSHION+Seating.swivelShift(car)-.90;
        return Service.coachOffset(car)+Seating.face(car)*(row+offset);
    }
    public static double aisle(int car,double along){
        return Gangway.lateral(car,along-Service.coachOffset(car));
    }
    private static boolean close(double a,double b){return Math.abs(a-b)<1e-6;}
    public static boolean allowed(int car,int code,boolean reverse,double s){
        return s>=Gangway.END&&s<=Line.LENGTH-Gangway.END&&Math.abs(gap(car,code,reverse)-s)<=REACH
            && Math.abs(s-Service.coachOffset(car))<8.19;
    }
    public static boolean inPlace(int car,int code,boolean reverse,double s,double side){
        return close(s,gap(car,code,reverse))&&close(side,Seating.side(car,code));
    }
    public static Gangway.Position next(Gangway doors,int car,int code,boolean reverse,
                                        double s,double side,boolean standingUp){
        double centre=aisle(car,s);
        double goal=gap(car,code,reverse);
        boolean inRow=close(s,goal);
        if(!inRow&&Math.abs(side-centre)>.095||standingUp)
            return doors.step(s,side,0,Math.clamp(centre-side,-BEAT,BEAT),reverse);
        if(!inRow)return doors.step(s,side,Math.clamp(goal-s,-BEAT,BEAT),0,reverse);
        return doors.step(s,side,0,Math.clamp(Seating.side(car,code)-side,-BEAT,BEAT),reverse);
    }
}

