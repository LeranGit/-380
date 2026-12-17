package rail380.client;

import rail380.app.Seating;
import rail380.app.Service;

/** Intersect the crosshair with the actual cushion and backrest in the moving
 * coach. Resolving the ray locally avoids a whole tick of train displacement. */
final class SeatTarget {
    private SeatTarget(){}
    static int pick(Service.Sample rider,double carYaw,double carPitch,double yaw,double pitch){
        int coach=rider.coach();
        if(coach<=0 || rider.walk()<0 || !rider.onboard())return 0;
        int sign=Seating.face(coach), facing=Seating.facing(coach,rider.reverse());
        double x=rider.side()*sign,z=(rider.along()-Service.coachOffset(coach))*sign;
        if(z< -8.32 || z>8.32)return 0; // never select through an end partition
        double a=Math.toRadians(yaw-carYaw),b=Math.toRadians(pitch),c=Math.toRadians(carPitch);
        double forward=Math.cos(a)*Math.cos(b);
        double dx=-sign*Math.sin(a)*Math.cos(b);
        double dy=forward*Math.sin(c)-Math.sin(b)*Math.cos(c);
        double dz=sign*(forward*Math.cos(c)+Math.sin(b)*Math.sin(c));
        if(!Double.isFinite(dx+dy+dz)||dy>=0)return 0;
        double eye=rider.mount()<0?Service.sole(rider.side())+1.62:Seating.EYE;
        double best=3.25;
        int choice=0;
        boolean head=coach==1||coach==8;
        for(int i=1;i<=5*Seating.rows(coach);i++)if(Seating.valid(coach,i)){
            double ox=x-Seating.x(coach,i),oz=z-Seating.z(coach,i,facing);
            if(Math.abs(oz)>best+.4)continue;
            double r=head?.252:((i-1)%5<3?1.297/6:.226);
            double t=Math.min(hit(ox,oz*facing,dx,dy,dz*facing,eye,r,1.453,1.606,-.305,.305),
                    hit(ox,oz*facing,dx,dy,dz*facing,eye,r-.006,1.554,2.323,-.378,-.095));
            if(t<best){best=t;choice=i;}
        }
        return choice;
    }
    private static double hit(double x,double z,double dx,double dy,double dz,double eye,double r,
                              double y0,double y1,double z0,double z1){
        double lo=(y1-eye)/dy,hi=(y0-eye)/dy;
        if(Math.abs(dx)<1e-9){
            if(Math.abs(x)>r)return Double.POSITIVE_INFINITY;
        }else{
            double a=(-r-x)/dx,b=(r-x)/dx;
            lo=Math.max(lo,Math.min(a,b));hi=Math.min(hi,Math.max(a,b));
        }
        if(Math.abs(dz)<1e-9){
            if(z<z0||z>z1)return Double.POSITIVE_INFINITY;
        }else{
            double a=(z0-z)/dz,b=(z1-z)/dz;
            lo=Math.max(lo,Math.min(a,b));hi=Math.min(hi,Math.max(a,b));
        }
        return lo<=hi?lo:Double.POSITIVE_INFINITY;
    }
}
