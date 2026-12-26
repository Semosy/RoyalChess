P,N,B,R,Q,K=1,2,3,4,5,6
KN=[1,2,2,1,2,-1,1,-2,-1,-2,-2,-1,-2,1,-1,2]
KG=[1,0,1,1,0,1,-1,1,-1,0,-1,-1,0,-1,1,-1]
DG=[1,1,1,-1,-1,1,-1,-1]
OR=[1,0,-1,0,0,1,0,-1]
MASK=[15]*64
MASK[4]=12;MASK[0]=13;MASK[7]=14;MASK[60]=3;MASK[56]=7;MASK[63]=11

class Pos:
    def __init__(s,b,w,c,ep,hm,fm):
        s.b=b;s.w=w;s.c=c;s.ep=ep;s.hm=hm;s.fm=fm
    @staticmethod
    def fen(f):
        parts=f.split()
        b=[0]*64;r=7;fl=0
        for ch in parts[0]:
            if ch=='/': r-=1;fl=0
            elif ch.isdigit(): fl+=int(ch)
            else:
                t="pnbrqk".index(ch.lower())+1
                b[r*8+fl]=t if ch.isupper() else -t;fl+=1
        c=0
        for ch in parts[2]:
            c|={'K':1,'Q':2,'k':4,'q':8}.get(ch,0)
        ep=-1
        if parts[3]!='-': ep=(ord(parts[3][1])-49)*8+ord(parts[3][0])-97
        return Pos(b,parts[1]=='w',c,ep,int(parts[4]) if len(parts)>4 else 0,int(parts[5]) if len(parts)>5 else 1)
    def attacked(s,sq,byw):
        f=sq&7;r=sq>>3;sg=1 if byw else -1;b=s.b
        pr=r-sg
        if 0<=pr<=7:
            for df in(-1,1):
                pf=f+df
                if 0<=pf<=7 and b[pr*8+pf]==sg*P: return True
        for i in range(0,16,2):
            nf=f+KN[i];nr=r+KN[i+1]
            if 0<=nf<=7 and 0<=nr<=7 and b[nr*8+nf]==sg*N: return True
        for i in range(0,16,2):
            nf=f+KG[i];nr=r+KG[i+1]
            if 0<=nf<=7 and 0<=nr<=7 and b[nr*8+nf]==sg*K: return True
        for dirs,t1 in((DG,B),(OR,R)):
            for i in range(0,len(dirs),2):
                nf=f+dirs[i];nr=r+dirs[i+1]
                while 0<=nf<=7 and 0<=nr<=7:
                    p=b[nr*8+nf]
                    if p!=0:
                        if p==sg*t1 or p==sg*Q: return True
                        break
                    nf+=dirs[i];nr+=dirs[i+1]
        return False
    def in_check(s,white):
        ks=s.b.index(K if white else -K)
        return s.attacked(ks,not white)
    def addpawn(s,out,fr,to,promo):
        if promo:
            for t in(Q,R,B,N): out.append((fr,to,t))
        else: out.append((fr,to,0))
    def pseudo(s):
        out=[];b=s.b;w=s.w;us=1 if w else -1
        for sq in range(64):
            p=b[sq]
            if p==0 or (p>0)!=w: continue
            t=abs(p);f=sq&7;r=sq>>3
            if t==P:
                nr=r+us
                if 0<=nr<=7:
                    promo=nr==0 or nr==7
                    one=nr*8+f
                    if b[one]==0:
                        s.addpawn(out,sq,one,promo)
                        if r==(1 if w else 6) and b[one+us*8]==0: out.append((sq,one+us*8,0))
                    for df in(-1,1):
                        nf=f+df
                        if nf<0 or nf>7: continue
                        to=nr*8+nf;tp=b[to]
                        if tp!=0 and (tp>0)!=w: s.addpawn(out,sq,to,promo)
                        elif to==s.ep and tp==0: out.append((sq,to,0))
            elif t==N or t==K:
                tb=KN if t==N else KG
                for i in range(0,16,2):
                    nf=f+tb[i];nr=r+tb[i+1]
                    if nf<0 or nf>7 or nr<0 or nr>7: continue
                    to=nr*8+nf;tp=b[to]
                    if tp==0 or (tp>0)!=w: out.append((sq,to,0))
            else:
                dl=[]
                if t in(B,Q): dl.append(DG)
                if t in(R,Q): dl.append(OR)
                for dirs in dl:
                    for i in range(0,8,2):
                        nf=f+dirs[i];nr=r+dirs[i+1]
                        while 0<=nf<=7 and 0<=nr<=7:
                            to=nr*8+nf;tp=b[to]
                            if tp==0: out.append((sq,to,0))
                            else:
                                if (tp>0)!=w: out.append((sq,to,0))
                                break
                            nf+=dirs[i];nr+=dirs[i+1]
        if w:
            if s.c&1 and b[4]==K and b[5]==0 and b[6]==0 and b[7]==R and not s.attacked(4,False) and not s.attacked(5,False) and not s.attacked(6,False): out.append((4,6,0))
            if s.c&2 and b[4]==K and b[1]==0 and b[2]==0 and b[3]==0 and b[0]==R and not s.attacked(4,False) and not s.attacked(3,False) and not s.attacked(2,False): out.append((4,2,0))
        else:
            if s.c&4 and b[60]==-K and b[61]==0 and b[62]==0 and b[63]==-R and not s.attacked(60,True) and not s.attacked(61,True) and not s.attacked(62,True): out.append((60,62,0))
            if s.c&8 and b[60]==-K and b[57]==0 and b[58]==0 and b[59]==0 and b[56]==-R and not s.attacked(60,True) and not s.attacked(59,True) and not s.attacked(58,True): out.append((60,58,0))
        return out
    def make(s,m):
        fr,to,pr=m
        nb=s.b[:]
        p=nb[fr];t=abs(p);cap=nb[to];newep=-1
        nb[to]=p;nb[fr]=0
        if t==P:
            if to==s.ep and cap==0 and (fr&7)!=(to&7):
                nb[(fr>>3)*8+(to&7)]=0
            if abs((to>>3)-(fr>>3))==2: newep=(fr+to)//2
            if pr: nb[to]=pr if p>0 else -pr
        elif t==K and abs((to&7)-(fr&7))==2:
            if to>fr: nb[to-1]=nb[to+1];nb[to+1]=0
            else: nb[to+1]=nb[to-2];nb[to-2]=0
        c=s.c&MASK[fr]&MASK[to]
        hm=0 if (t==P or cap!=0) else s.hm+1
        return Pos(nb,not s.w,c,newep,hm,s.fm+(0 if s.w else 1))
    def legal(s):
        return [m for m in s.pseudo() if not s.make(m).in_check(s.w)]
def perft(p,d):
    if d==0: return 1
    n=0
    for m in p.legal(): n+=perft(p.make(m),d-1)
    return n
if __name__=="__main__":
    tests=[("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",[20,400,8902]),
     ("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",[48,2039,97862]),
     ("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1",[14,191,2812]),
     ("r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1",[6,264,9467]),
     ("rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8",[44,1486,62379])]
    for f,exp in tests:
        p=Pos.fen(f)
        got=[perft(p,d+1) for d in range(len(exp))]
        print("OK " if got==exp else "BAD",got,exp)
