"""Bake three colour projections of the Java shell onto mobile-friendly stepped geometry."""
from PIL import ImageDraw
from nose import Skin, CAB, profile, flank, normal, seq, pairs

def mobile(k,base,RP):
    img=base.copy()
    paint=ImageDraw.Draw(img)
    # Each projection is made entirely from the same coloured areas used for the Java mesh.
    def uv(face,x,y,z):
        if face=='up':return 599+44*x,12+(12.55-z)*44
        if face=='north':return 783+44*x,194-y*44
        return 511+44*(z-2.93),504-44*y
    # Use the side portrait horizontally in a separate area of the atlas.
    def uv_at(face,x,y,z):
        if face in ['east','west']:return 4+44*(z-2.92),502-44*y
        return uv(face,x,y,z)
    mesh=Skin(k).faces
    for face,index in [('up',1),('east',0),('north',2)]:
        paint.rectangle({'up':(517,3,681,442),'east':(0,325,441,508),'north':(699,8,866,199)}[face],fill='#b4c2cb')
        for points,colors,mode in mesh:
            if normal(points)[index]<=0:continue
            # The front map is only needed for the small steps above the main carriage.
            poly=[tuple(round(t) for t in uv_at(face,*v)) for v in points]
            c=colors[0]
            paint.polygon(poly,fill=(c>>16,c>>8&255,c&255,159 if mode==3 else 255))
    img.save(RP/('textures/entity/cab_'+k.lower()+'.png'))
    def box(x,y,z,X,Y,Z):
        faces={}
        for face in ['up','north','east','west']:
            u,v=uv_at(face,x,Y,Z if face!='east' else z)
            U,V=uv_at(face,X,y,z if face!='east' else Z)
            faces[face]={'uv':[round(u,3),round(v,3)],'uv_size':[round(U-u,3),round(V-v,3)]}
        faces['south']=faces['north']
        faces['down']={'uv':[522,23],'uv_size':[1,1]}
        return {'origin':[round(t*16,4) for t in (x,y,-Z)],
                'size':[round(t*16,4) for t in (X-x,Y-y,Z-z)],'uv':faces}
    cubes=[]
    stops=seq(3,11.55,32)+seq(11.55,12.55,9)[1:]
    top,foot=CAB[k]
    for z,Z in pairs(stops):
        t=(z+Z)/2
        w,h,c,b,n=profile(k,t)
        yc=min(2.372,h)
        levels=sorted(set([b,b+.36*(c-b),c,c+(yc-c)*.74,yc]))
        for y,Y in pairs(levels):
            r=flank(k,t,(y+Y)/2)[0]
            cubes.append(box(-r,y,z,r,Y,Z))
        if h<=yc:continue
        for i,(y,Y) in enumerate(pairs(seq(yc,h,4))):
            r=flank(k,t,(y+Y)/2)[0]
            if z<=foot+.25 and i<3:
                if r>.97:
                    cubes.append(box(.95,y,z,r,Y,Z))
                    cubes.append(box(-r,y,z,-.95,Y,Z))
            elif h>2.89 or z>=foot+.25 or i==3:
                cubes.append(box(-r,y if z>=foot+.25 else max(y,Y-.052),z,r,Y,Z))
    return cubes
