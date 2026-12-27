#!/bin/bash
# Raster fallback generated directly from the Universal vector geometry for bitmap-only pickers.
set -eu
cd "$(dirname "$0")/../app/src/main/res"
for xml in drawable/universal_*.xml; do
 style=${xml#drawable/universal_}; style=${style%.xml}
 mapfile -t colors < <(grep -o '#[0-9A-F]\{6\}' "$xml")
 for prefix in '' era2007_ era2010_ era2012_ era2026_ erahyper_ eramono_; do
  base=${colors[0]};front=${colors[1]};fold=${colors[2]};dot=${colors[3]};radius=53
  case "$prefix" in
   era2007_) base='#174784'; radius=36;;
   era2010_) base='#604232';front='#FFE1AA';fold='#D59462';dot='#FFECCA';radius=42;;
   era2012_) base='#444E60';front='#FFFFFF';fold='#B7C6D9';dot='#F5C153';radius=48;;
   era2026_) base='#392476';front='#CAFEFF';fold='#B4A9FF';dot='#FF91C5';;
   erahyper_) base='#2769EB';front='#FFFFFF';fold='#A4E5FF';dot='#FFEC92';;
   eramono_) base='#141414';front='#FFFFFF';fold='#BBBBBB';dot='#FFFFFF';radius=120;;
  esac
  magick -size 1024x1024 xc:none -draw "scale 4,4 fill '$base' roundrectangle 8,8 247,247 $radius,$radius fill '$front' roundrectangle 64,65 99,191 10,10 fill '$fold' path 'M64,82 Q64,65 81,65 L98,65 L192,169 L192,177 Q192,191 177,191 L158,191 L64,87 Z' fill '$front' roundrectangle 157,105 192,191 9,9 fill '$dot' circle 174.5,81 192,81" -resize 256x256 -define webp:lossless=true "drawable-nodpi/${prefix}ic_r193_nexus_${style}.webp"
 done
done
