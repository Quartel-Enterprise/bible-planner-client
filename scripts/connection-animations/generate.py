import re,math,json
# Connection illustration: 320x220, 30 fps, 10 s loop (cloud 5 s, dots 10/3 s, wrench 2.5 s all close on it)
FR,OP=30,300
def arc(x1,y1,rx,ry,phi,fa,fs,x2,y2):
    if (x1,y1)==(x2,y2): return []
    p=math.radians(phi);dx,dy=(x1-x2)/2,(y1-y2)/2
    a=math.cos(p)*dx+math.sin(p)*dy;b=-math.sin(p)*dx+math.cos(p)*dy
    l=a*a/rx/rx+b*b/ry/ry
    if l>1: rx*=math.sqrt(l);ry*=math.sqrt(l)
    q=max(0,(rx*rx*ry*ry-rx*rx*b*b-ry*ry*a*a)/(rx*rx*b*b+ry*ry*a*a));k=(-1 if fa==fs else 1)*math.sqrt(q)
    cx_,cy_=k*rx*b/ry,-k*ry*a/rx
    cx=math.cos(p)*cx_-math.sin(p)*cy_+(x1+x2)/2;cy=math.sin(p)*cx_+math.cos(p)*cy_+(y1+y2)/2
    t1=math.atan2((b-cy_)/ry,(a-cx_)/rx);t2=math.atan2((-b-cy_)/ry,(-a-cx_)/rx);d=t2-t1
    if fs and d<0:d+=2*math.pi
    if not fs and d>0:d-=2*math.pi
    n=max(1,math.ceil(abs(d)/(math.pi/2)-1e-9));s=d/n;h=4/3*math.tan(s/4);out=[]
    for i in range(n):
        u=t1+i*s;v=u+s;P=lambda c,e:(cx+rx*c*math.cos(p)-ry*e*math.sin(p),cy+rx*c*math.sin(p)+ry*e*math.cos(p))
        out.append((P(math.cos(u)-h*math.sin(u),math.sin(u)+h*math.cos(u)),P(math.cos(v)+h*math.sin(v),math.sin(v)-h*math.cos(v)),P(math.cos(v),math.sin(v))))
    return out
def paths(d):
    tk=re.findall(r'[A-Za-z]|-?(?:\d+\.\d+|\.\d+|\d+)',d);i=0;x=y=0;subs=[];cur=None;c=None
    def num():
        nonlocal i;v=float(tk[i]);i+=1;return v
    def add(c1,c2,e):
        nonlocal x,y;cur['o'][-1]=c1;cur['v'].append(e);cur['i'].append(c2);cur['o'].append(e);x,y=e
    while i<len(tk):
        if tk[i].isalpha(): c=tk[i];i+=1
        r=c.islower();C=c.upper();ox,oy=(x,y) if r else (0,0)
        if C=='M': x,y=ox+num(),oy+num();cur={'v':[(x,y)],'i':[(x,y)],'o':[(x,y)],'c':False};subs.append(cur);c='l' if r else 'L'
        elif C=='L': e=(ox+num(),oy+num());add((x,y),e,e)
        elif C=='H': e=(ox+num(),y);add((x,y),e,e)
        elif C=='V': e=(x,oy+num());add((x,y),e,e)
        elif C=='C': p=[(ox+num(),oy+num()) for _ in range(3)];add(*p)
        elif C=='S':
            l=cur['i'][-1];q=(2*x-l[0],2*y-l[1]);p=[(ox+num(),oy+num()) for _ in range(2)];add(q,*p)
        elif C=='Q':
            q,e=[(ox+num(),oy+num()) for _ in range(2)];add((x+2/3*(q[0]-x),y+2/3*(q[1]-y)),(e[0]+2/3*(q[0]-e[0]),e[1]+2/3*(q[1]-e[1])),e)
        elif C=='A':
            rx,ry,ph,fa,fs=[num() for _ in range(5)];e=(ox+num(),oy+num())
            for s in arc(x,y,rx,ry,ph,int(fa),int(fs),*e): add(*s)
        elif C=='Z': cur['c']=True;x,y=cur['v'][0]
        else: raise ValueError(c)
    return subs
R=lambda v:round(v,2)
def sh(d):
    out=[]
    for s in paths(d):
        k={'c':s['c'],'v':[[R(a),R(b)] for a,b in s['v']]}
        for n in 'io': k[n]=[[R(p[0]-v[0]),R(p[1]-v[1])] for p,v in zip(s[n],s['v'])]
        out.append({'ty':'sh','ks':{'a':0,'k':k}})
    return out
def col(h): return {'a':0,'k':[round(int(h[i:i+2],16)/255,4) for i in(1,3,5)]+[1]}
K=lambda v:{'a':0,'k':v}
fill=lambda h,o=100:{'ty':'fl','c':col(h),'o':K(o),'r':1}
def stroke(h,w,dash=None):
    s={'ty':'st','c':col(h),'o':K(100),'w':K(w),'lc':2,'lj':2}
    if dash: s['d']=[{'n':'d','nm':'dash','v':K(dash[0])},{'n':'g','nm':'gap','v':K(dash[1])},{'n':'o','nm':'offset','v':K(0)}]
    return s
def group(items): return {'ty':'gr','it':items+[{'ty':'tr','p':K([0,0]),'a':K([0,0]),'s':K([100,100]),'r':K(0),'o':K(100)}]}
def anim(kf,ease=True):
    e=(.42,.58) if ease else (.33,.67);out=[]
    for t,v in kf:
        v=v if isinstance(v,list) else [v];out.append({'t':t,'s':v,'i':{'x':[e[1]]*len(v),'y':[1 if ease else .67]*len(v)},'o':{'x':[e[0]]*len(v),'y':[0 if ease else .33]*len(v)}})
    return {'a':1,'k':out}
def cut(kf):
    def at(t):
        for (t0,v0),(t1,v1) in zip(kf,kf[1:]):
            if t0<=t<=t1: return v0 if t1==t0 else round(v0+(v1-v0)*(t-t0)/(t1-t0),2)
    return [(0,at(0))]+[k for k in kf if 0<k[0]<OP]+[(OP,at(OP))]
def layer(i,name,shapes,p=None,a=(0,0),r=None,o=None,parent=None):
    l={'ddd':0,'ind':i,'ty':4,'nm':name,'sr':1,'ks':{'o':o or K(100),'r':r or K(0),'p':p or K([0,0,0]),'a':K([a[0],a[1],0]),'s':K([100,100,100])},'ao':0,'shapes':shapes,'ip':0,'op':OP,'st':0,'bm':0}
    if parent: l['parent']=parent
    return l
def ell(cx,cy,w,h): return {'ty':'el','p':K([cx,cy]),'s':K([w,h])}
CLOUD='M104 84a25 25 0 0 1 5 -49 38 38 0 0 1 71 -8 30 30 0 0 1 36 57z';SHADE='M104 84a25 25 0 0 1 -20 -22c30 14 100 14 148 -8a30 30 0 0 1 -16 30z'
WR='M153 74V53a13 13 0 0 1 -5 -22v12h14V31a13 13 0 0 1 -5 22v21a2 2 0 0 1 -4 0z'
def make(kind,t):
    L=[];n=[0]
    def add(*a,**k): n[0]+=1;L.append(layer(n[0],*a,**k));return n[0]
    swing=lambda amp,per:[x for c in range(OP//per) for x in((c*per,-amp),(c*per+per//2,amp))]+[(OP,-amp)]
    CL=90
    if kind=='server':
        pv=(155,70);add('wrench',[group(sh(WR)+[stroke(t['p'],3),fill(t['p'])])],p=K([*pv,0]),a=pv,r=anim(swing(15,75)),parent=CL)
    if kind=='unconfirmed':
        add('question',[group(sh('M147 44a10 10 0 1 1 13 10q-4 2 -4 7')+[stroke(t['p'],5)]),group([ell(156,72,6.8,6.8),fill(t['p'])])],parent=CL)
    if kind=='captive_portal':
        add('lock',[group([ell(156,63,7,7),fill(t['cloud'])]),group([{'ty':'rc','p':K([156,63.5]),'s':K([34,25]),'r':K(6)},fill(t['p'])]),group(sh('M145 52v-9a11 11 0 0 1 22 0v9')+[stroke(t['p'],5)])],parent=CL)
    if kind=='slow_network':
        add('hourglass',[group(sh('M144 30h24M144 74h24M147 30c0 12 9 15 9 22s-9 10 -9 22M165 30c0 12 -9 15 -9 22s9 10 9 22')+[stroke(t['p'],4.5)])],p=K([156,52,0]),a=(156,52),r=anim([(0,0),(80,0),(130,180),(210,180),(260,360),(300,360)]),parent=CL)
    if kind=='wrong_clock':
        add('pin',[group([ell(160,60,8,8),fill(t['p'])])])
        add('hand',[group(sh('M160 60h17')+[stroke(t['gold'],5)])],p=K([160,60,0]),a=(160,60),r={'a':1,'k':[{'t':0,'s':[0],'i':{'x':[.67],'y':[.67]},'o':{'x':[.33],'y':[.33]}},{'t':OP,'s':[-360]}]})
        add('clock',[group(sh('M160 60v-20')+[stroke(t['p'],5)]),group(sh('M160 26v5M160 89v5M126 60h5M189 60h5')+[stroke(t['p'],4)]),group([ell(160,60,84,84),stroke(t['p'],5),fill(t['cloud'])])])
    if kind=='no_storage':
        add('full',[group([{'ty':'rc','p':K([160,44]),'s':K([76,16]),'r':K(4)},fill(t['gold'])])],p=anim([(c*75+d,[0,y,0]) for c in range(4) for d,y in((0,0),(37,-6))]+[(OP,[0,0,0])]))
        add('box',[group([{'ty':'rc','p':K([160,y]),'s':K([76,16]),'r':K(4)},fill(t['p'])]) for y in(64,84)]+[group([{'ty':'rc','p':K([160,63]),'s':K([96,78]),'r':K(12)},stroke(t['p'],5),fill(t['cloud'])])])
    if kind=='offline':
        for d,off in(('M140 126q20 -17 40 0',0),('M129 113q31 -27 62 0',10)):
            kf=[(0,100-0)]; kf=[x for c in range(4) for x in((c*75+off,25),(c*75+off+37,100))]
            kf=([(0,25)] if off else [])+kf+[(OP,25)];add('signal',[group(sh(d)+[stroke(t['p'],5)])],o=anim(kf))
    elif kind in('server','unconfirmed','captive_portal','slow_network'):
        N=1 if kind=='slow_network' else 3;M=3/N
        for j in range(3):
            pos=[];op=[];P=OP//N
            # One cycle before and one after the loop, cut at its ends, so a dot that is halfway there closes on itself.
            for c in range(-1,N+1):
                s=c*P+j*(10 if N==3 else 24)
                for a,y,o in((0,54,0),(18,38,100),(62,0,100),(82,0,100),(90,0,0)):
                    pos.append((round(s+a*M),y));op.append((round(s+a*M),o))
            pos=[(t,[0,y,0]) for t,y in cut(pos)];op=cut(op)
            add('dot',[group([ell(140+j*20,104,11,11),fill(t['p'])])],p=anim(pos,False),o=anim(op,False))
    c=([group(sh(SHADE)+[fill(t['shade'])]),group(sh(CLOUD)+[fill(t['cloud'])])] if kind!='offline' else [group(sh(CLOUD)+[stroke(t['off'],3,(7,8))])])
    if kind not in('wrong_clock','no_storage'): L.append(layer(CL,'cloud',c,p=anim([(0,[0,0,0]),(75,[0,5,0]),(150,[0,0,0]),(225,[0,5,0]),(300,[0,0,0])])))
    n[0]=CL
    add('book',[group(sh('M208 141l17 -2v37l-9 -7 -8 8z')+[fill(t['gold'])]),
      group(sh('M82 152q32 -4 62 9M82 165q32 -4 62 9M82 178q20 -3 38 2M176 161q30 -13 62 -9M176 174q30 -13 62 -9')+[stroke(t['ln'],3.5)]),
      group(sh('M254 139q-49 -12 -94 11v49q45 -21 94 -10z')+[fill(t['pg2'])]),group(sh('M66 139q49 -12 94 11v49q-45 -21 -94 -10z')+[fill(t['pg'])]),
      group(sh('M58 146q52 -14 102 9 50 -23 102 -9v50q-52 -12 -102 9 -50 -21 -102 -9z')+[fill(t['p'])]),group([ell(160,205,196,14),fill(t['p'],13)])])
    return {'v':'5.7.0','fr':FR,'ip':0,'op':OP,'w':320,'h':220,'nm':'connection_'+kind,'ddd':0,'assets':[],'layers':L,'markers':[{'tm':140,'cm':'still','dr':0}]}
# the app's own colours (Color.kt), not the canvas's
T={'light':dict(p='#264DD9',cloud='#DDE1FF',shade='#C9D1FF',off='#747686',pg='#FFFFFF',pg2='#F3F2FE',ln='#C4C5D7',gold='#DAA520'),
 'dark':dict(p='#B8C3FF',cloud='#3A4578',shade='#2A3463',off='#8E90A0',pg='#282932',pg2='#33343D',ln='#8E90A0',gold='#FFD700')}
for k in('server','offline','unconfirmed','slow_network','captive_portal','wrong_clock','no_storage'):
    for m in T: json.dump(make(k,T[m]),open(f'connection_{k}_{m}.json','w'),separators=(',',':'))
