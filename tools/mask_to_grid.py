"""Convert an authorized, prepared obstacle mask into HUNTER JSON; NOT a server_attr decoder.
Black pixels are blocked; white pixels are traversable. Requires Pillow.
"""
import argparse,json
from PIL import Image
p=argparse.ArgumentParser(description=__doc__);p.add_argument('mask');p.add_argument('out');p.add_argument('--cell',type=int,default=8);a=p.parse_args()
if a.cell<1:p.error('cell must be positive')
im=Image.open(a.mask).convert('L');w,h=im.size
if (w+a.cell-1)//a.cell>512 or (h+a.cell-1)//a.cell>512:p.error('grid too large; increase --cell')
rows=[]
for y in range(0,h,a.cell):
    row=''
    for x in range(0,w,a.cell):
        tile=im.crop((x,y,min(x+a.cell,w),min(y+a.cell,h)))
        row+='#' if tile.getextrema()[0]<128 else '.'
    rows.append(row)
with open(a.out,'w',encoding='utf8') as f:json.dump({'format':'hunter-grid-v1','cell_pixels':a.cell,'rows':rows},f,indent=2)
