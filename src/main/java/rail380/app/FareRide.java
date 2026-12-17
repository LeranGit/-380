package rail380.app;

/** Persistent ride progress, independent of the player entity, vehicle and whether someone
 * happens to be mounted. A stop is not a fare-processing gate. */
public record FareRide(int station,int call,int remaining) {
    public static FareRide issue(int from,int to,boolean loop){
        if(!loop)return new FareRide(from,-1,1);
        int lane=from==to?(from==Circuit.STOPS-1?1:0):to<from?0:1;
        int start=Circuit.call(from,lane);
        // For an end-station origin, a same-station ticket takes the signed
        // balloon to the other platform. Otherwise it is a whole circuit.
        int target=to==from?(Circuit.main(from)&&(from==0||from==Circuit.STOPS-1)
            ?Circuit.call(from,1-lane):start):Circuit.call(to,lane);
        int n=Math.floorMod(target-start,Circuit.CALLS);
        return new FareRide(from,start,n==0?Circuit.CALLS:n);
    }
    public boolean arrived(){return remaining==0;}
    public int lane(){return call<0?-1:Circuit.lane(call);}
    public FareRide reach(int at,int nextCall,boolean isDestination){
        if(arrived())return this;
        if(call<0)return new FareRide(at,-1,isDestination?0:1);
        if(nextCall<0||nextCall>=Circuit.CALLS||Circuit.station(nextCall)!=at||nextCall==call)return this;
        int distance=Math.floorMod(nextCall-call,Circuit.CALLS);
        if(distance>remaining||(distance==remaining&&!isDestination))return this;
        return new FareRide(at,nextCall,remaining-distance);
    }
}