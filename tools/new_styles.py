"""Produce independent Nexus style variants from existing artwork and optional user-supplied icon archive."""
from PIL import Image, ImageDraw, ImageOps, ImageEnhance, ImageFilter
from pathlib import Path
import numpy as np, json, zipfile, io, sys, concurrent.futures as cf
root=Path(__file__).resolve().parents[1]/'app/src/main'
d=root/'res/drawable-nodpi'
catalog=json.loads((root/'assets/catalog.json').read_text())
packages=json.loads((root/'assets/packages.json').read_text())
z=zipfile.ZipFile(sys.argv[1])
mapping={}
for p,id in packages.items():
    f='res/drawable-xxhdpi/'+p+'.png'
    if f in z.namelist(): mapping[id]=z.read(f)
# The archive has comprehensive static app art for core system apps, not all third-party apps.
for pkg,id in {
 'com.android.contacts':'ic_phone_contacts_uncropped',
 'com.android.phone':'ic_phone_phone_uncropped',
 'com.miui.compass':'ic_phone_compass_uncropped',
 'com.miui.notes':'ic_phone_notes_uncropped',
 'com.miui.calculator':'ic_phone_calculator_uncropped',
 'com.miui.gallery':'ic_phone_photos_uncropped',
 'com.miui.weather2':'ic_phone_weather_uncropped',
 'com.miui.cloudservice':'ic_archive_extras_icloud_drive_files',
}.items():
    f='res/drawable-xxhdpi/'+pkg+'.png'
    if f in z.namelist(): mapping[id]=z.read(f)
for id in list(mapping):
    base=id.removesuffix('_uncropped')
    if base!=id: mapping.setdefault(base,mapping[id])
def mask(shape):
    a=Image.new('L',(1024,1024)); draw=ImageDraw.Draw(a)
    if shape=='circle':draw.ellipse((32,32,991,991),fill=255)
    else:draw.rounded_rectangle((32,32,991,991),radius=222,fill=255)
    return a.resize((256,256),Image.Resampling.LANCZOS)
roundmask,circle=mask('rounded'),mask('circle')
def make(entry):
    id=entry['name']
    orig=Image.open(d/(id+'.webp')).convert('RGBA')
    bbox=orig.getchannel('A').point(lambda x:255 if x>85 else 0).getbbox()
    orig=orig.crop(bbox)
    supplied=id in mapping
    if supplied: src=Image.open(io.BytesIO(mapping[id])).convert('RGBA')
    else:src=orig
    # Keep the original identity, applying a consistent rounded silhouette and bright contemporary palette.
    src=ImageOps.fit(src,(240,240),method=Image.Resampling.LANCZOS)
    base=Image.new('RGBA',(256,256),(0,0,0,0))
    tile=Image.new('RGBA',(240,240),(223,229,236,255));tile.alpha_composite(src)
    if not supplied:
        tile=ImageEnhance.Color(tile).enhance(1.12)
        tile=ImageEnhance.Contrast(tile).enhance(.96)
    base.paste(tile,(8,8));base.putalpha(roundmask)
    base.save(d/('erahyper_'+id+'.webp'),quality=83,method=2)
    # Original grayscale circular treatment: a dark base, high-contrast luminous graphic.
    solid=Image.new('RGBA',orig.size,(127,127,127,255));solid.alpha_composite(orig)
    g=np.asarray(ImageOps.fit(solid.convert('L'),(218,218),method=Image.Resampling.LANCZOS)).astype('float32')
    # Determine whether the central glyph is darker than its surrounding tile.
    middle=g[55:163,55:163]
    ring=np.concatenate([g[26:42,55:163].ravel(),g[176:192,55:163].ravel(),g[55:163,26:42].ravel(),g[55:163,176:192].ravel()])
    if np.median(ring)>np.median(middle)+8:g=255-g
    low,high=np.percentile(g,[12,94])
    g=(np.clip((g-low)/max(38,high-low),0,1)**1.45)*220+24
    # Fade the source rectangle into the circular background without hiding central symbols.
    yy,xx=np.mgrid[-109:109,-109:109];r=np.sqrt(xx*xx+yy*yy)
    fade=np.clip((110-r)/27,0,1)
    g=(g*fade+21*(1-fade)).astype('uint8')
    mono=Image.new('RGBA',(256,256),(21,21,21,255))
    mono.paste(Image.fromarray(g).convert('RGBA'),(19,19))
    mono.putalpha(circle)
    mono.save(d/('eramono_'+id+'.webp'),quality=81,method=2)
    return id,supplied
if __name__=='__main__':
    with cf.ProcessPoolExecutor(max_workers=8) as pool: result=list(pool.map(make,catalog,chunksize=12))
    print('Supplied exact/cropped counterparts:',sum(s for _,s in result))
    with (root/'assets/margins.txt').open('a') as out:
        for prefix in ('erahyper_','eramono_'):
            for id,_ in result:out.write(f'{prefix}{id} 8 8 8 8\n')
    (root/'assets'/'new_styles.json').write_text(json.dumps({'hyper_supplied':[id for id,s in result if s],'per_style':len(result),'mono':'Nexus original monochrome derivative'},indent=2))
