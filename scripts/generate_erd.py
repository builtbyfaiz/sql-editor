from PIL import Image, ImageDraw, ImageFont
import os
ROOT=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT=os.path.join(ROOT,"resources","ERD.png")
W,H=1920,1080
C={"bg":"#0B1422","panel":"#142438","panel2":"#192E45","border":"#38536E","text":"#F2F5F8","muted":"#A9B9CA","teal":"#57D6C2","blue":"#89A7F5","gold":"#E5B56F","purple":"#B995D4","line":"#627E9A","grid":"#1B3047"}
FONTS=r"C:\Windows\Fonts"
def F(n,b=False): return ImageFont.truetype(os.path.join(FONTS,"segoeuib.ttf" if b else "segoeui.ttf"),n)
im=Image.new("RGB",(W,H),C["bg"]); d=ImageDraw.Draw(im)
for x in range(0,W,48): d.line((x,0,x,H),fill=C["grid"],width=1)
for y in range(0,H,48): d.line((0,y,W,y),fill=C["grid"],width=1)
d.text((62,30),"GAMES LIBRARY",font=F(46,True),fill=C["text"])
d.text((66,91),"SQLite schema     •     primary keys     •     foreign keys     •     many-to-many relationships",font=F(23),fill=C["muted"])
d.rounded_rectangle((65,140,1855,146),radius=2,fill=C["teal"])
def table(x,y,w,title,fields,head,row_h=44,ts=25,fs=21):
 hh=52; h=hh+row_h*len(fields)
 d.rounded_rectangle((x,y,x+w,y+h),radius=12,fill=C["panel"],outline=C["border"],width=2)
 d.rounded_rectangle((x,y,x+w,y+hh+8),radius=12,fill=head)
 d.rectangle((x,y+hh-8,x+w,y+hh),fill=head)
 d.text((x+20,y+7),title,font=F(ts,True),fill="#FFFFFF")
 for i,r in enumerate(fields):
  ry=y+hh+i*row_h
  if i: d.line((x+14,ry,x+w-14,ry),fill=C["border"],width=1)
  d.text((x+20,ry+7),r,font=F(fs),fill=C["text"])
 return (x,y,x+w,y+h)
def link(points,col,width=4):
 d.line(points,fill=col,width=width,joint="curve")
 for px,py in (points[0],points[-1]):
  r=6; d.ellipse((px-r,py-r,px+r,py+r),fill=col)
def pill(x,y,label):
 box=d.textbbox((0,0),label,font=F(17,True)); tw=box[2]-box[0]
 d.rounded_rectangle((x,y,x+tw+20,y+29),radius=8,fill=C["panel2"],outline=C["border"],width=1)
 d.text((x+10,y+3),label,font=F(17,True),fill=C["muted"])
# Main entity
gb=table(1280,300,545,"GAMES",[
"PK       game_id","UNIQUE   title","release_date        DATE","description         TEXT",
"cover_image_path   TEXT","cover_image_url    TEXT","rating              REAL (0–10)",
"FK       status_id","date_added          DATE"],"#294A7D",row_h=49,ts=31,fs=22)
# Status lookup
sb=table(1460,165,365,"STATUSES",["PK  status_id","UNIQUE  name"],"#74518A",row_h=43,ts=27,fs=22)
link([(1642,sb[3]),(1642,gb[1])],C["purple"],4); pill(1660,245,"1 : N")
# Four lookup-to-junction pairs
groups=[
 ("DEVELOPERS","GAME_DEVELOPERS","developer_id",190,C["blue"],"#355B7D"),
 ("PUBLISHERS","GAME_PUBLISHERS","publisher_id",375,C["teal"],"#355B7D"),
 ("GENRES","GAME_GENRES","genre_id",560,C["gold"],"#355B7D"),
 ("PLATFORMS","GAME_PLATFORMS","platform_id",745,C["purple"],"#355B7D")]
for lookup,junction,fk,y,col,head in groups:
 lb=table(65,y,235,lookup,["PK  "+fk,"UNIQUE  name"],head,row_h=43,ts=24,fs=21)
 jb=table(360,y,330,junction,["PK, FK  game_id","PK, FK  "+fk],"#28756F",row_h=43,ts=23,fs=21)
 cy=y+69
 link([(lb[2],cy),(jb[0],cy)],col,4); pill(306,y+11,"1 : N")
 rail=1015
 target=gb[1]+[70,165,260,355][groups.index((lookup,junction,fk,y,col,head))]
 link([(jb[2],cy),(rail,cy),(rail,target),(gb[0],target)],col,4)
 pill(827,cy-38,"N : 1")
# Legend/footer
d.rounded_rectangle((65,935,1855,1020),radius=12,fill=C["panel2"],outline=C["border"],width=1)
d.text((90,960),"PK",font=F(21,True),fill=C["teal"]); d.text((130,963),"Primary Key",font=F(19),fill=C["text"])
d.text((280,960),"FK",font=F(21,True),fill=C["blue"]); d.text((320,963),"Foreign Key",font=F(19),fill=C["text"])
d.text((475,961),"UNIQUE",font=F(19,True),fill=C["gold"]); d.text((570,963),"Unique value",font=F(19),fill=C["text"])
d.text((820,963),"Composite key in each junction table blocks duplicate links.",font=F(19),fill=C["muted"])
im.save(OUT,"PNG",optimize=True)
print("ERD",OUT,im.size,os.path.getsize(OUT))
