"""Orthographic workbench for checking the rig's geometry, atlas and individual facial poses."""
import json
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
from math import cos,sin,radians

RES=Path('src/main/resources/assets/guoman')
WORK=Path('../vfx29')
MODELS=['tiaotiao','dada','shali']
def rot(p,r):
    a,b,c=map(radians,r)
    ca,cb,cc=cos(a),cos(b),cos(c)
    sa,sb,sc=sin(a),sin(b),sin(c)
    t=np.eye(4)
    t[:3,:3]=np.array([[cc,-sc,0],[sc,cc,0],[0,0,1]]) @ np.array([[cb,0,sb],[0,1,0],[-sb,0,cb]]) @ np.array([[1,0,0],[0,ca,-sa],[0,sa,ca]])
    t[:3,3]=np.array(p)-t[:3,:3]@np.array(p)
    return t

# Each face is specified by the corner at u0,v0 and two adjacent corners (x*4+y*2+z).
QUADS={'north':(6,2,4),'east':(7,6,5),'south':(3,7,1),'west':(2,3,0),'up':(7,3,6),'down':(4,0,5)}
def paths(key,before):
    if before:return WORK/'original'/(key+'.json'),WORK/'original'/(key+'.png')
    return RES/'rig'/(key+'.json'),RES/'textures/entity/qixia'/(key+'.png')
def render(key,angle=10,mood='idle',before=False,h=400,width=None,pitch=7,background=(189,210,205,255),arms=0):
    file,texture=paths(key,before)
    rig=json.loads(file.read_text('utf-8-sig'))
    tex=np.array(Image.open(texture).convert('RGBA'))
    w=width or round(h*.75)
    scale=.866*h/rig['height']
    arr=np.empty((h,w,4),np.uint8);arr[:]=background
    zbuf=np.full((h,w),np.inf)
    ox=rig['bones'][0]['pivot'][0]
    mat={None:rot([0,0,0],[-pitch,0,0])@rot([0,0,0],[0,angle,0])}
    mat[None][:3,3]=-mat[None][:3,:3]@np.array([ox,rig['height']/2,0])
    l=np.array([.27,.57,-.59])
    for b in rig['bones']:
        name=b['name'];r=b['rotation'][:]
        if arms and name.endswith(('arm_l','arm_r')):r[2]+=arms*np.sign(b['pivot'][0]-ox)
        bone=mat[b['parent']]@rot(b['pivot'],r);mat[name]=bone
        if ('face_' in name and name!='face_normal') or name.startswith(('eyes_','mouth_')):continue
        for cube in b['cubes']:
            m=bone@rot(cube['pivot'],cube['rot'])
            v=np.array([[x,y,z,1]for x in (cube['min'][0],cube['max'][0]) for y in (cube['min'][1],cube['max'][1]) for z in (cube['min'][2],cube['max'][2])])@m.T
            pts=v[:,:3]*np.array([-scale,-scale,1])+np.array([w/2,h/2,0])
            for face,idx in QUADS.items():
                if face not in cube['faces']:continue
                a,bx,by=v[list(idx),:3]
                normal=np.cross(by-a,bx-a);normal/=max(1.e-8,np.linalg.norm(normal))
                if normal[2]>=-.00001:continue
                a,bx,by=pts[list(idx)]
                corners=np.array([a,bx,by,bx+by-a])
                x0,y0=np.maximum(np.floor(corners[:,:2].min(axis=0)).astype(int),[0,0])
                x1,y1=np.minimum(np.ceil(corners[:,:2].max(axis=0)).astype(int),[w,h])
                if x0>=x1 or y0>=y1:continue
                y,x=np.mgrid[y0:y1,x0:x1]
                inv=np.linalg.inv(np.stack((bx[:2]-a[:2],by[:2]-a[:2])).T)
                u=inv[0,0]*(x+.5-a[0])+inv[0,1]*(y+.5-a[1])
                v0=inv[1,0]*(x+.5-a[0])+inv[1,1]*(y+.5-a[1])
                z=a[2]+(bx[2]-a[2])*u+(by[2]-a[2])*v0
                ok=(u>=0)&(u<1)&(v0>=0)&(v0<1)&(z<zbuf[y,x])
                if not ok.any():continue
                f=cube['faces'][face]
                if face=='north':f=cube.get('moods',{}).get(mood,f)
                rgb=tex[np.clip((f[1]+(f[3]-f[1])*v0[ok]).astype(int),0,len(tex)-1),
                        np.clip((f[0]+(f[2]-f[0])*u[ok]).astype(int),0,tex.shape[1]-1)]
                good=rgb[:,3]>0
                xx=x[ok][good];yy=y[ok][good]
                zbuf[yy,xx]=z[ok][good]
                arr[yy,xx,:3]=np.clip(rgb[good,:3].astype(float)*(.73+.36*max(0,normal@l)),0,255)
                arr[yy,xx,3]=255
    return Image.fromarray(arr)
def sheet(before=False,h=370):
    out=Image.new('RGB',(round(h*.75)*3,h*2))
    for i,key in enumerate(MODELS):
        for j,(ang,mood) in enumerate([(15,'fight'),(-126,'idle')]):
            row=render(key,ang,mood,before,h,arms=8)
            out.paste(row,(i*row.width,h*j))
    out.save(WORK/('oldrig.png' if before else 'rig.png'))
if __name__=='__main__':
    import sys
    sheet('--before' in sys.argv)
