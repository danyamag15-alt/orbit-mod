import json, random, struct, zlib
A='src/main/resources/assets/petrik'
def P(g,c,r,col,rot=(0,0)): return dict(g=g,c=list(c),r=list(r),color=col,rot=list(rot))
def G(name,parent,pivot): return dict(name=name,parent=parent,pivot=list(pivot))

FUR,DARK,CREAM,PINK,EYE,WHITE="#a8825c","#7d5c40","#f1e4cc","#e89a9e","#1d1410","#ffffff"
parts=[P('body',(0,5,-1.2),(3.5,3.5,4.6),FUR,(-8,0)),
 P('body',(0,4.2,0.6),(2.9,2.8,3.3),CREAM),
 P('body',(0,6.3,-2),(2.7,2.5,3.4),DARK,(-8,0)),
 P('tail',(0,6,-5.9),(1.6,1.6,1.4),WHITE),
 P('head',(0,9,3.6),(3.0,2.8,2.9),FUR),
 P('head',(-1.1,7.9,5.5),(1.5,1.2,1.2),CREAM),
 P('head',(1.1,7.9,5.5),(1.5,1.2,1.2),CREAM),
 P('nose',(0,8.5,6.55),(0.6,0.45,0.35),PINK),
 P('head',(0,7.0,5.7),(0.45,0.5,0.3),WHITE)]
for s in (-1,1):
    ear='earL' if s<0 else 'earR'; k='L' if s<0 else 'R'
    parts+=[P(ear,(s*1.55,14.2,2.7),(1.05,3.7,0.7),FUR,(0,-s*9)),
            P(ear,(s*1.55,14.1,3.2),(0.62,3.0,0.35),PINK,(0,-s*9)),
            P(ear,(s*2.08,17.4,2.7),(0.62,0.8,0.75),DARK,(0,-s*9)),
            P('eyes',(s*2.42,9.7,5.0),(0.72,0.9,0.6),EYE),
            P('eyes',(s*2.68,10.05,5.45),(0.24,0.27,0.2),WHITE),
            P('closed',(s*2.55,9.45,5.2),(0.85,0.18,0.45),EYE,(0,s*12)),
            P('head',(s*2.3,8.2,4.7),(0.75,0.5,0.6),PINK),
            P('hind'+k,(s*2.8,3.6,-2.4),(1.5,2.6,2.8),FUR,(20,0)),
            P('hind'+k,(s*2.8,0.8,-0.6),(1.15,0.8,3.0),CREAM),
            P('front'+k,(s*1.6,2.6,2.6),(0.95,2.4,1.0),FUR,(-8,0)),
            P('front'+k,(s*1.6,0.65,3.2),(1.05,0.65,1.45),CREAM)]
for x,y,z,rz,c in [(0,1.3,8.2,0,"#8fce5a"),(-1.3,1.1,8.1,35,"#74b844"),(1.3,1.1,8.1,-35,"#a9dd74")]:
    parts.append(P('cabbage',(x,y,z),(1.5,1.3,0.55),c,(25,rz)))
groups=[G('root',None,(0,0,0)),G('body','root',(0,4,-1)),G('tail','body',(0,6,-5)),
 G('head','body',(0,8,2.4)),G('nose','head',(0,8.5,6.5)),G('eyes','head',(0,9.7,5)),G('closed','head',(0,9.5,5)),
 G('earL','head',(-1.3,11,2.9)),G('earR','head',(1.3,11,2.9)),
 G('hindL','root',(-2.8,4,-2.6)),G('hindR','root',(2.8,4,-2.6)),
 G('frontL','root',(-1.6,4.6,2.4)),G('frontR','root',(1.6,4.6,2.4)),G('cabbage','root',(0,0,8))]
json.dump(dict(groups=groups,parts=parts),open(A+'/models/bunny.json','w'),indent=1)

Y,Y2,OR,OR2="#ffd83d","#ffe98a","#f58a1f","#d96d12"
parts=[P('body',(0,6,-0.3),(4.0,3.8,4.2),Y),
 P('body',(0,5.2,1.2),(3.1,2.9,3.1),Y2),
 P('body',(0,7.2,-4.2),(1.4,0.9,1.8),Y,(35,0)),
 P('head',(0,11.2,1.4),(3.0,2.9,2.8),Y),
 P('head',(0,10.6,4.4),(1.1,0.55,1.2),OR),
 P('head',(0,9.95,4.15),(0.85,0.4,0.85),OR2),
 P('head',(0,14.3,1.2),(0.35,1.3,0.35),Y,(-15,0)),
 P('head',(-0.7,14.0,1.2),(0.3,1.0,0.3),Y,(-10,35)),
 P('head',(0.7,14.0,1.2),(0.3,1.0,0.3),Y,(-10,-35))]
for s in (-1,1):
    k='L' if s<0 else 'R'
    parts+=[P('eyes',(s*1.45,11.8,3.75),(0.55,0.75,0.45),EYE),
            P('eyes',(s*1.58,12.08,4.14),(0.2,0.22,0.15),WHITE),
            P('closed',(s*1.45,11.6,3.85),(0.75,0.17,0.4),EYE),
            P('head',(s*2.25,10.6,3.15),(0.65,0.45,0.45),"#ff9d6b"),
            P('wing'+k,(s*4.15,6.2,-0.5),(0.75,2.2,2.8),"#f8c62c",(-20,s*8)),
            P('leg'+k,(s*1.5,1.6,0),(0.4,1.7,0.4),OR),
            P('leg'+k,(s*1.5,0.3,1.0),(1.1,0.35,1.6),OR)]
groups=[G('root',None,(0,0,0)),G('body','root',(0,4,0)),G('head','body',(0,9,1)),
 G('eyes','head',(0,11.8,3.7)),G('closed','head',(0,11.6,3.8)),
 G('wingL','body',(-3.7,7.8,0)),G('wingR','body',(3.7,7.8,0)),G('legL','root',(-1.5,3,0)),G('legR','root',(1.5,3,0))]
json.dump(dict(groups=groups,parts=parts),open(A+'/models/chick.json','w'),indent=1)

# мягкая "меховая" текстура 64x64
random.seed(7); W=64
px=[[238]*W for _ in range(W)]
for y in range(W):
    for x in range(W): px[y][x]=random.randint(226,250)
for _ in range(520):
    x,y,v=random.randrange(W),random.randrange(W),random.choice([208,216,255,255])
    for i in range(random.randint(2,4)): px[(y+i)%W][x]=v
raw=b''.join(b'\0'+bytes(c for v in row for c in (v,v,v,255)) for row in px)
def chunk(t,d): return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d))
open(A+'/textures/fur.png','wb').write(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',W,W,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b''))
