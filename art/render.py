"""Generate translucent sprites and launcher press states at build time."""
import io
import math
import sys
from pathlib import Path
from urllib.request import urlopen

import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy.ndimage import distance_transform_edt, gaussian_filter

root = Path(sys.argv[1])
images = root / 'drawable-nodpi'
xml = root / 'drawable'
images.mkdir(parents=True, exist_ok=True)
xml.mkdir(exist_ok=True)
# Fredoka Bold, distributed under the SIL Open Font License.
url = "https://fonts.gstatic.com/s/fredoka/v17/X7nP4b87HvSqjb_WIi2yDCRwoQ_k7367_B-i2yQag0-mac3OFiXMFg.ttf"
font = ImageFont.truetype(io.BytesIO(urlopen(url, timeout=40).read()), 640)
pink, blue, mint = (226, 0, 72), (4, 136, 255), (0, 179, 121)
bell = lambda x: np.exp(-x*x)


def shade(mask, color, radius, blur=8):
    inside = gaussian_filter(np.asarray(mask, dtype=float), blur) > 125
    d = gaussian_filter(distance_transform_edt(inside), radius * .13)
    z = radius * np.sqrt(1 - np.maximum(0, 1-d/radius)**2) + .17*d
    y, x = np.gradient(-z)
    nz = 1/np.sqrt(1+x*x+y*y)
    x *= nz
    y *= nz
    highlight = bell((np.hypot(x, y)-.814)/.042)*np.clip((-y-.54)*13, 0, 1)*np.clip((.18-x)*18, 0, 1)
    rim = bell((nz-.22)/.095)
    light = 1.04+.19*y-.22*bell((nz-.55)/.065)+.12*np.sin(x*9+y*3)*(1-nz)
    white = np.clip(2.6*highlight + 1.75*bell((x-.34)/.085)*bell((y+.743)/.042)
                    + .45*rim+.42*bell((x-.69)/.035)*bell((y+.08)/.61)
                    + .28*bell((x+.62+.08*y)/.024)*bell((y+.27)/.38), 0, 1)
    rgb = np.array(color)*(light*(1-white))[:,:,None]+255*white[:,:,None]
    return Image.fromarray(np.dstack((rgb, inside*255)).clip(0, 255).astype('uint8'))


def mask(points):
    m = Image.new('L', (560,560))
    ImageDraw.Draw(m).polygon(points, fill=255)
    return m


def face(img, y, spread):
    pen = ImageDraw.Draw(img)
    for x in [280-spread, 280+spread]:
        pen.ellipse((x-16,y-22,x+16,y+22), fill='#171418')
        pen.ellipse((x-10,y-14,x,y-2), fill='white')
        pen.ellipse((x+3,y+4,x+7,y+8), fill='white')
    return img


def save(name, img, size):
    base = img.resize(size, Image.Resampling.LANCZOS)
    base.save(images/(name+'.webp'), quality=96)
    frames = []
    for i in range(16):
        t = i/15
        stretch = .17*math.cos(t*13)*math.exp(-4*t)
        y = 0
        if name=='rocket':
            y = .07-1.15*(t/.43)**2 if t<.43 else 1.1*(1-(t-.43)/.57)**3-.09*math.sin(t*math.pi)
        elif name=='drop':
            y = stretch*.72
        w,h = size
        scaled = base.resize((int(w*(1+stretch)),int(h*(1-stretch))), Image.Resampling.LANCZOS)
        frame = Image.new('RGBA', size)
        frame.alpha_composite(scaled,((w-scaled.width)//2,round((h-scaled.height)/2+y*h)))
        if name=='rocket' and i<7:
            fire = ImageDraw.Draw(frame)
            b = round(h*(.87+y))
            fire.ellipse((w*.44,b,w*.56,b+52),fill='#ff9735')
            fire.ellipse((w*.465,b,w*.535,b+33),fill='#fffa97')
        key = name+'_f'+str(i)
        frame.save(images/(key+'.webp'),quality=91)
        frames.append('<item android:duration="37" android:drawable="@drawable/'+key+'"/>')
    (xml/('touch_'+name+'.xml')).write_text(f'''<animated-selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:id="@+id/pressed" android:state_pressed="true" android:drawable="@drawable/{name}_f0"/>
    <item android:id="@+id/rest" android:drawable="@drawable/{name}"/>
    <transition android:fromId="@id/pressed" android:toId="@id/rest">
        <animation-list android:oneshot="true">{''.join(frames)}
            <item android:duration="30" android:drawable="@drawable/{name}"/>
        </animation-list>
    </transition>
</animated-selector>''')


for i in range(10):
    m = Image.new('L',(750,750))
    ImageDraw.Draw(m).text((375,375),str(i),font=font,anchor='mm',fill=255)
    glyph = m.crop(m.getbbox()).resize((230 if i==1 else 350,450))
    m = Image.new('L',(440,560))
    m.paste(glyph,((440-glyph.width)//2,55))
    save('digit'+str(i), shade(m,pink,54,4),(220,280))

drop = mask([(280,29),(457,315),(452,409),(398,490),(280,532),(162,490),(108,409),(103,315)])
save('drop',face(shade(drop,blue,144,23),340,41),(280,280))
orb = Image.new('L',(560,560))
ImageDraw.Draw(orb).ellipse((85,72,475,488),fill=255)
face(shade(orb,pink,190),270,51).resize((192,192)).save(images/'orb.png')
rocket = shade(mask([(90,469),(91,395),(280,212),(469,395),(470,469),(280,410)]),mint,29,11)
body = Image.new('L',(560,560))
ImageDraw.Draw(body).ellipse((177,46,383,454),fill=255)
rocket.alpha_composite(shade(body,mint,93,6))
rocket.alpha_composite(shade(mask([(239,415),(321,415),(343,499),(217,499)]),mint,28,10))
save('rocket',face(rocket,234,32),(280,280))
