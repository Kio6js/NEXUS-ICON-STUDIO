"""One-time lossless WebP re-encode after high-quality canvas geometry normalization.
The underlying retro illustrations are not replaced. Alpha >= 128 defines the
visible tile bounds; both fallback art and mapped icons use the same canvas scale.
"""
from pathlib import Path
from PIL import Image
import json,numpy as np,sys,shutil
from concurrent.futures import ThreadPoolExecutor
root=Path(__file__).resolve().parents[1]/'app/src/main'
previous=Path(sys.argv[1])/'app/src/main'
target=246
def bounds(im):return im.getchannel('A').point(lambda a:255 if a>=128 else 0).getbbox()
def normalize(item):
 name=item['name']+'.webp'
 path=previous/'res/drawable-nodpi'/name
 im=Image.open(path).convert('RGBA')
 box=bounds(im); assert box
 w,h=box[2]-box[0],box[3]-box[1]
 # Slight width/height differences from historic masks are corrected independently;
 # preserve the aspect of genuinely non-square artwork.
 nw,nh=(target,target) if min(w,h)/max(w,h)>.95 else (round(w*target/max(w,h)),round(h*target/max(w,h)))
 output=root/'res/drawable-nodpi'/name
 if abs(w-target)<=1 and abs(h-target)<=1 and abs((box[0]+box[2])/2-128)<=1 and abs((box[1]+box[3])/2-128)<=1:
  shutil.copyfile(path,output)
  return dict(name=item['name'],old=list(box),new=list(box),before=path.stat().st_size,after=output.stat().st_size)
 edge=im.getchannel('A').getbbox()
 crop=im.crop(edge)
 tile=crop.resize((round(crop.width*nw/w),round(crop.height*nh/h)),Image.Resampling.LANCZOS)
 b=bounds(tile)
 result=Image.new('RGBA',(256,256))
 result.paste(tile,(round((256-b[2]+b[0])/2)-b[0],round((256-b[3]+b[1])/2)-b[1]))
 output=root/'res/drawable-nodpi'/name
 result.save(output,'WEBP',lossless=True,method=4,exact=True)
 check=Image.open(output).convert('RGBA'); b=bounds(check)
 assert check.size==(256,256) and abs((b[0]+b[2])/2-128)<=1 and abs((b[1]+b[3])/2-128)<=1
 assert abs(max(b[2]-b[0],b[3]-b[1])-target)<=1
 return dict(name=item['name'],old=list(box),new=list(b),before=path.stat().st_size,after=output.stat().st_size)
items=json.loads((root/'assets/catalog.json').read_text())
with ThreadPoolExecutor(max_workers=6) as pool:info=list(pool.map(normalize,items))
# Fallback uses a transparent back, a cutout mask (opaque outside), and a gloss rim.
# Scale all three around the same center, respecting the inverse mask semantics.
back=Image.open(previous/'res/drawable-nodpi/fallback_retro_back.png').convert('RGBA')
b=bounds(back);scale=target/max(b[2]-b[0],b[3]-b[1])
for filename in ('fallback_retro_back.png','fallback_retro_mask.png','fallback_retro_rim.png'):
 im=Image.open(previous/'res/drawable-nodpi'/filename).convert('RGBA')
 fill=(0,0,0,255) if 'mask' in filename else (0,0,0,0)
 transform=(1/scale,0,128-128/scale,0,1/scale,128-128/scale)
 if abs(scale-1)<.00001:shutil.copyfile(previous/'res/drawable-nodpi'/filename,root/'res/drawable-nodpi'/filename)
 else:
  im=im.transform((256,256),Image.Transform.AFFINE,transform,Image.Resampling.BICUBIC,fillcolor=fill)
  im.save(root/'res/drawable-nodpi'/filename)
for path in (root/'assets/appfilter.xml',root/'res/xml/appfilter.xml'):
 text=path.read_text().replace('<scale factor="0.76" />','<scale factor="0.82" />')
 path.write_text(text)
(root.parent.parent.parent/'docs/icon-geometry-audit.json').write_text(json.dumps(info,indent=2))
print(f'Normalized {len(info)} images. Core major axis 246±1; all centered. {sum(i["before"] for i in info):,} -> {sum(i["after"] for i in info):,} bytes.')
