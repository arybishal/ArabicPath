#!/usr/bin/env python3
"""Spec renders (sample data, not device capture) for Arabic Path v0.4.0 audio."""
from PIL import Image, ImageDraw, ImageFont
import os
W, H = 720, 1280
GREEN=(34,181,115); DARK=(23,138,86); SOFT=(220,245,232); INK=(35,45,40); MUT=(110,125,118); BORD=(232,238,235); WHT=(255,255,255)
F='/usr/share/fonts/truetype/noto/'
def font(name,size): return ImageFont.truetype(F+name,size)
def en(s,b=False): return font('NotoSans-Bold.ttf' if b else 'NotoSans-Regular.ttf',s)
def ar(s,b=True): return font('NotoSansArabic-Bold.ttf' if b else 'NotoSansArabic-Regular.ttf',s)
def ne(s): return font('NotoSansDevanagari-Regular.ttf',s)
def rr(d,box,r,fill,outline=None): d.rounded_rectangle(box,r,fill=fill,outline=outline,width=2 if outline else 1)
def btn(d,x,y,w,h,label,fill=GREEN,fg=WHT):
    rr(d,(x,y,x+w,y+h),h//2,fill)
    d.text((x+w/2,y+h/2),label,font=en(26,True),fill=fg,anchor='mm')
def base(title,sub):
    im=Image.new('RGB',(W,H),WHT); d=ImageDraw.Draw(im)
    d.text((40,36),title,font=en(46,True),fill=INK)
    d.text((40,96),sub,font=en(25),fill=MUT)
    d.text((40,H-44),'Spec render · sample data · not device capture',font=en(20),fill=MUT)
    return im,d

# 1 numbers audio
im,d=base('Audio Class','Arabic 3 times · short gap · then Nepali translation')
rr(d,(40,140,680,252),24,SOFT)
d.text((64,158),'Honest audio: Arabic offline in app',font=en(25,True),fill=DARK)
d.text((64,196),'Nepali translation: phone Nepali voice',font=en(24),fill=MUT)
d.text((40,286),'Arabic repeat:',font=en(28,True),fill=INK)
btn(d,330,272,150,58,'2 times',WHT,INK); d.rounded_rectangle((330,272,480,330),29,outline=BORD,width=2)
btn(d,500,272,180,58,'3 times')
d.text((W/2,386),'Numbers 101–200',font=en(36,True),fill=INK,anchor='mm')
d.text((W/2,470),'مائة وواحد',font=ar(64),fill=INK,anchor='mm',direction='rtl')
d.text((W/2,540),"Mi'a wa-wahid · 101",font=en(27),fill=MUT,anchor='mm')
d.text((W/2-150,582),'एक सय एक',font=ne(27),fill=MUT,anchor='mm')
d.text((W/2+110,582),'· One hundred one',font=en(27),fill=MUT,anchor='mm')
rr(d,(80,626,640,638),6,BORD); rr(d,(80,626,150,638),6,GREEN)
d.text((W/2,664),'1 of 100',font=en(23),fill=MUT,anchor='mm')
d.text((W/2,706),'Arabic 2 of 3',font=en(26,True),fill=DARK,anchor='mm')
btn(d,90,742,130,74,'Prev',WHT,INK); btn(d,250,742,220,74,'Pause'); btn(d,500,742,130,74,'Next',WHT,INK)
y=856
for label,sel,lab in [('Numbers 1–100',False,'Play'),('Numbers 101–200',True,'Pause'),
                      ('Numbers 201–300',False,'Play'),('Big · 1,000 & 10,000',False,'Play')]:
    rr(d,(40,y,680,y+76),20,SOFT if sel else WHT,BORD)
    d.text((64,y+38),label,font=en(27,sel),fill=INK,anchor='lm')
    btn(d,510,y+12,146,52,lab)
    y+=92
os.makedirs('/home/hatch/workspace/arabic-path/screenshots',exist_ok=True)
im.save('/home/hatch/workspace/arabic-path/screenshots/v040-audio-numbers-spec.png')

# 2 conversation rows
im,d=base('Conversation · At the Shop','Two speakers · Arabic 3 times · then Nepali translation')
rows=[('Shopkeeper','مرحبا، تفضل','Marhaba, tafaddal','नमस्ते, आउनुहोस्','Pause'),
      ('You','أريد ماء من فضلك',"Uridu ma' min fadlak",'मलाई पानी चाहियो कृपया','Play'),
      ('Shopkeeper','كم تريد؟','Kam turid?','कति चाहियो?','Play'),
      ('You','واحد فقط، كم السعر؟',"Wahid faqat, kam as-si'r?",'एउटा मात्र, मूल्य कति?','Play')]
y=160
for sp,a,roman,n,lab in rows:
    rr(d,(40,y,680,y+190),24,WHT,BORD)
    d.text((64,y+22),sp,font=en(23,True),fill=DARK)
    d.text((64,y+58),a,font=ar(42),fill=INK,direction='rtl')
    d.text((64,y+122),roman,font=en(24),fill=MUT)
    d.text((64,y+152),n,font=ne(24),fill=MUT)
    btn(d,510,y+62,146,58,lab)
    y+=210
rr(d,(40,y+6,680,y+118),24,SOFT)
d.text((64,y+28),'Then: Nepali translation of all lines',font=en(26,True),fill=DARK)
d.text((64,y+68),'Play/Pause on every row',font=en(24),fill=MUT)
im.save('/home/hatch/workspace/arabic-path/screenshots/v040-conversation-rows-spec.png')
print('renders done')
