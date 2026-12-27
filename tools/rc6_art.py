from retro_brush import *
from retro_motifs import custom
import colorsys
def art(label,motif,badge,i):
 h=.73 if label=="Copypus" else (int(hashlib.sha256(label.encode()).hexdigest()[:8],16)%360)/360
 def col(s,v):return ''.join(f'{round(x*255):02X}' for x in colorsys.hsv_to_rgb(h,s,v))
 # Unique palette, luminous classic bezel, layered semantic artwork and small nameplate.
 im=tile(col(.48,.78),col(.64,.30))
 b=Brush()
 k=motif
 if k=='copypus':
  b.box((75,48,181,183),14,ivory,metal,4);b.box((101,39,155,63),9,ink,gold,3)
  for x in (71,109,147,185):
   b.arc((x-22,116,x+22,172),0,180,'#9954ca',14)
  b.ell((79,73,177,156),'#773db8',ink,3)
  for x in (110,146):
   b.ell((x-10,106,x+10,127),ivory);b.ell((x-4,112,x+5,124),ink)
  b.arc((119,122,137,136),0,180,ivory,3)
 elif k=='maglev':
  im=tile('14DAC6','05334B')
  b.line([(51,176),(204,176)],ivory,5);b.line([(76,187),(179,187)],blue,3)
  b.poly([(42,157),(85,65),(127,113),(170,65),(212,157),(181,157),(162,116),(127,154),(93,116),(74,157)],ivory)
  b.poly([(87,55),(128,97),(169,55),(128,76)],gold)
 elif k=='handheld':
  b.box((42,66,214,174),27,metal,ivory,4);b.box((84,80,172,160),8,ink);b.box((94,90,162,150),5,'#48899e')
  b.line([(50,119),(74,119)],ink,8);b.line([(62,107),(62,131)],ink,8);b.ell((183,101,197,115),gold);b.ell((195,121,207,133),blue)
 elif k=='cabinet':
  b.poly([(78,45),(178,45),(194,173),(62,173)],ink);b.box((84,58,172,124),5,metal);b.box((94,68,162,114),4,'#23627d');b.line([(51,180),(205,180)],ivory,11);b.ell((93,134,112,153),gold);b.ell((151,139,167,155),blue)
 elif k=='disc':
  b.ell((60,44,196,180),metal,ivory,5);b.ell((74,58,182,166),ink);b.arc((82,66,174,158),18,240,blue,8);b.ell((104,88,152,136),gold);b.ell((121,105,135,119),ink)
 elif k=='tower':
  b.box((79,70,177,177),5,metal);b.poly([(74,70),(74,48),(94,48),(94,60),(118,60),(118,48),(138,48),(138,60),(162,60),(162,48),(182,48),(182,70)],ivory);b.box((109,130,147,177),14,ink);b.box((119,92,137,111),3,ink)
 elif k=='monitor':
  b.box((45,54,211,154),12,metal,ivory,4);b.box((58,67,198,140),7,ink);b.line([(92,162),(164,162)],gold,6);b.line([(128,151),(128,180)],ivory,10);b.line([(82,180),(174,180)],ivory,9)
 elif k=='keyboard':
  b.box((42,70,214,164),12,metal,ivory,4)
  for y in range(84,131,18):
   for x in range(54,202,25):b.box((x,y,x+19,y+13),2,ink)
  b.box((80,139,176,154),4,ink)
 elif k=='board':
  b.box((46,54,210,167),11,ivory,metal,4);b.line([(68,142),(111,86),(147,134),(185,83)],blue,8);b.ell((63,135,78,150),gold)
 elif k=='headphones':
  b.arc((58,43,198,166),180,360,metal,14);b.box((58,103,88,170),11,ivory);b.box((168,103,198,170),11,ivory);b.line([(178,163),(163,180),(137,180)],gold,5)
 elif k=='lens':
  b.ell((55,47,201,193),metal,ivory,5);b.ell((69,61,187,179),ink);b.ell((86,78,170,162),'#315773',blue,5);b.ell((108,98,148,138),'#182c46');b.ell((111,99,126,113),ivory)
 elif k=='splice':
  b.box((52,58,204,176),10,ink,metal,4);b.line([(62,92),(194,92)],gold,8);b.line([(62,142),(194,142)],blue,8);b.poly([(99,108),(99,127),(126,117)],ivory);b.poly([(138,108),(138,127),(165,117)],ivory)
 elif k=='palette':
  b.ell((53,47,200,183),ivory);b.ell((145,118,184,158),ink)
  for x,y,c in [(88,83,'#d75c62'),(129,75,gold),(166,91,blue),(83,137,'#509b7c')]:b.ell((x-13,y-13,x+13,y+13),c)
 elif k=='pencil':
  b.poly([(65,155),(158,56),(184,82),(90,181),(58,188)],gold);b.poly([(58,188),(90,181),(65,155)],ivory);b.poly([(58,188),(70,185),(61,177)],ink);b.line([(152,60),(178,86)],metal,9)
 elif k=='pads':
  b.box((49,50,207,184),15,ink,metal,4)
  for j,y in enumerate((67,106,145)):
   for i,x in enumerate((66,113,160)):b.box((x,y,x+31,y+27),5,[gold,blue,ivory][(i+j)%3])
 elif k=='notes':
  b.line([(103,63),(103,155)],ivory,12);b.line([(103,63),(176,47),(176,138)],ivory,12);b.ell((69,142,108,170),gold);b.ell((142,125,181,153),blue)
 elif k=='microphone':
  b.box((103,48,153,139),22,metal,ivory,3);b.arc((87,72,169,159),0,180,gold,7);b.line([(128,158),(128,181)],ivory,7);b.line([(99,183),(157,183)],ivory,7)
 elif k=='galleryart':
  b.box((48,55,208,177),13,ivory);b.box((60,67,196,165),7,'#5b87ac');b.poly([(60,165),(113,105),(151,142),(176,115),(196,151),(196,165)],'#315f55');b.ell((153,78,176,101),gold)
 else:custom(b,k)
 layer=b.im
 # metallic embossed motif, crisp edges, offset shadow.
 sh=Image.new('RGBA',(W,W));sh.putalpha(layer.getchannel('A').filter(ImageFilter.GaussianBlur(2.5*K)).point(lambda a:int(a*.68)));im.alpha_composite(sh,(0,5*K))
 im.alpha_composite(layer)
 plate=Brush();plate.box((48,199,208,233),10,(8,13,24,164),(255,255,255,92),1)
 plate.text(128,216,badge,15 if len(badge)>6 else 19,ivory);im.alpha_composite(plate.im);im.putalpha(mask4)
 pixels=np.array(im.resize((N,N),Image.Resampling.LANCZOS));pixels[:,:,:3]=np.clip(np.rint(pixels[:,:,:3].astype(np.float32)/4)*4,0,255).astype(np.uint8)
 return Image.fromarray(pixels,'RGBA')
