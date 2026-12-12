import {timetable,trainLength} from './timetable.js';
export function length(mode){return timetable[mode].length;}
function table(mode,reverse){const t=timetable[mode];return reverse && t.back ? t.back:t.out;}
export function duration(mode,reverse){const a=table(mode,reverse);return a[a.length-3];}
function interval(a,n,t){
    let i=0,j=a.length/n-1;
    while(i+1<j){const m=(i+j)>>1;if(a[m*n]<=t)i=m;else j=m;}
    return i*n;
}
function interpolate(a,n,i,t,k,d){
    const h=a[i+n]-a[i],u=Math.min(1,Math.max(0,(t-a[i])/h));
    const x=a[i+k],v=a[i+d],w=a[i+n+d],s=(a[i+n+k]-x)/h;
    const b=3*s-2*v-w,c=v+w-2*s;
    return [x+h*u*(v+u*(b+u*c)),v+u*(2*b+3*u*c)];
}
export function sample(mode,reverse,tick){
    const a=table(mode,reverse),i=interval(a,3,tick);
    const [s,v]=interpolate(a,3,i,tick,1,2),run=length(mode)-trainLength;
    const m=Math.max(0,Math.min(run,s));
    return {nose:reverse?run-m:trainLength+m,kmh:Math.max(0,Math.min(v*72,timetable[mode].cap))};
}
export function pose(mode,s){
    const t=timetable[mode],a=t.track,i=interval(a,5,s);
    const [x,dx]=interpolate(a,5,i,s,1,3),[z,dz]=interpolate(a,5,i,s,2,4);
    return {x,y:t.y,z,yaw:Math.atan2(-dx,dz)*180/Math.PI,pitch:0};
}
