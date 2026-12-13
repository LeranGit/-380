"""Only the end-wall LED moves across its texture, using a second render pass."""
def make_info(write):
    for head in [True,False]:
        typ='head' if head else 'coach'
        # Source +Z is Bedrock -Z. Inward surfaces face the centre aisle.
        panels=[]
        for d in ([-1] if head else [-1,1]):
            face='north' if d==-1 else 'south'
            panels.append({'origin':[-10.288,47.152,-d*131.808-.016],'size':[20.576,3.424,.032],
                           'uv':{face:{'uv':[0,2],'uv_size':[160,26]}}})
        name='info_'+typ
        write('models/entity/'+name+'.geo.json',{'format_version':'1.12.0','minecraft:geometry':[{
            'description':{'identifier':'geometry.h380.'+name,'texture_width':1024,'texture_height':2048,
                           'visible_bounds_width':32,'visible_bounds_height':20,'visible_bounds_offset':[0,0,0]},
            'bones':[{'name':'info_led','pivot':[0,0,0],'cubes':panels}]}]})
    q="query.property('h380:panel')"
    return {'geometry':'Geometry.info','textures':['Texture.info'],'materials':[{'*':'Material.default'}],
            'uv_anim':{'offset':[f'math.mod({q},1024.0)/1024.0',f'math.floor({q}/1024.0)*30.0/2048.0'],'scale':[1,1]}}
