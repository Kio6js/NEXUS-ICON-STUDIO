"""Encode gallery resources as lossless WebP only when smaller and pixel-identical."""
from pathlib import Path
from PIL import Image
from concurrent.futures import ThreadPoolExecutor
import io
root=Path(__file__).resolve().parents[1]/'app/src/main/res/drawable-nodpi'
files=list(root.glob('ic_*.png'))
def optimize(p):
    before=p.stat().st_size
    with Image.open(p) as original:
        im=original.convert('RGBA')
    out=io.BytesIO()
    im.save(out,format='WEBP',lossless=True,method=4,exact=True)
    data=out.getvalue()
    if len(data)>=before:return before,before,0
    with Image.open(io.BytesIO(data)) as check:
        decoded=check.convert('RGBA')
    if decoded.size!=im.size:return before,before,0
    # Compare exact visible RGB and alpha, ignoring RGB in completely transparent pixels.
    if decoded.tobytes()!=im.tobytes():
        import numpy as np
        a,b=np.asarray(im),np.asarray(decoded)
        if not np.array_equal(a[:,:,3],b[:,:,3]) or not np.array_equal(a[a[:,:,3]>0],b[b[:,:,3]>0]):return before,before,0
    p.with_suffix('.webp').write_bytes(data)
    p.unlink()
    return before,len(data),1
with ThreadPoolExecutor(max_workers=6) as pool:
    results=list(pool.map(optimize,files))
before,after,count=map(sum,zip(*results)) if results else (0,0,0)
print(f'{count}/{len(files)} lossless WebP conversions; {before:,} -> {after:,} bytes; saved {before-after:,} bytes')
