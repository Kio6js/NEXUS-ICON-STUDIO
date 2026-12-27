const fs=require('fs'),sharp=require('sharp'),path=require('path')
const root=path.resolve(__dirname,'../app/src/main'),d=root+'/res/drawable-nodpi/',cat=require(root+'/assets/catalog.json'),mdi=require(process.argv[2]||__dirname+"/glyphs.json"),used={},stats={}
const normalize=s=>s.toLowerCase().replace(/[^a-z0-9]/g,'')
const names=Object.fromEntries(Object.keys(mdi).map(n=>[normalize(n),n]))
const table={
phone:'phone',messages:'message-processing',contacts:'account',camera:'camera',settings:'cog',facetime:'video',weather:'weather-partly-cloudy',weathercelsius:'weather-partly-cloudy',mail:'email',calendar:'calendar-month',calculator:'calculator',clock:'clock',maps:'map-marker',safari:'web',music:'music-note',appstore:'google-play',applestore:'shopping',photos:'image-multiple',googlephotos:'flower',gallery:'image',notes:'note-text',reminders:'checkbox-marked-circle',passbook:'wallet',voicememos:'microphone',findiphone:'crosshairs-gps',videos:'play-circle',ibooks:'book-open-page-variant',gamecenter:'controller-classic',newsstand:'newspaper',itunes:'music-circle',airportutility:'wifi',stocks:'chart-line',itunesu:'school',remote:'remote',cards:'card-account-details',compass:'compass',icloud:'cloud',icloudrive:'cloud',recorder:'microphone',files:'folder',playgames:'google-controller',googlemaps:'google-maps',googledocs:'file-document',googletv:'television-play',googletasks:'check-circle',googlelens:'line-scan',googlecalendar:'calendar-month',telegram:'send',googlechrome:'google-chrome',chromium:'google-chrome',chrome:'google-chrome',gmail:'gmail',youtube:'youtube',youtubecreatorstudio:'youtube-studio',youtubestudio:'youtube-studio',firefox:'firefox',twitter:'twitter',x:'alpha-x',whatsapp:'whatsapp',instagram:'instagram',instagramlite:'instagram',google:'google',systemui:'android',googledrive:'google-drive',googleplaystore:'google-play',googleplaymusic:'music-circle',googletranslate:'translate',googleearth:'earth',googlekeep:'lightbulb',googlemeet:'video',filemanager:'folder',soundrecorder:'microphone',fmradio:'radio',themestore:'palette',security:'shield-check',browser:'web',irremote:'remote',gameassistant:'gamepad-variant',games:'gamepad-variant',gamespace:'controller',glyph:'led-on',qrscanner:'qrcode-scan',voicerecorder:'microphone',chatgpt:'creation',cpuz:'chip',zarchiverpro:'folder-zip',zarchiver:'folder-zip',googlecontacts:'account',googlemessages:'message-processing',googlecamera:'camera',calculatorhd:'calculator',phonemanager:'shield-check',podcasts:'podcast',imovie:'movie',numbers:'chart-bar',pages:'file-document',iphoto:'image',keynote:'presentation',findfriends:'account-group',youtubemusic:'music-circle',onedrive:'microsoft-onedrive',steam:'steam',opera:'opera',zoom:'video',spotify:'spotify',signal:'message-outline',signalprivatemessenger:'message-outline',snapchat:'snapchat',discord:'gamepad-variant',googlemail:'gmail',samsunggallery:'flower',androidauto:'car',aosp:'android',vanced:'youtube',revanced:'youtube',playstore:'google-play',samsunginternet:'web',tiktok:'music-note',linkedin:'linkedin',threads:'at',netflix:'netflix',bluesky:'butterfly',magisk:'drama-masks',kernelsu:'console',shizuku:'water',rootexplorer:'folder-key',apktoolm:'android',github:'github',googleone:'numeric-1',googlesheets:'table',gallerygo:'image',googlehome:'home',home:'home',shortcuts:'layers',health:'heart-pulse',wallet:'wallet',vpn:'shield-lock',youtubekids:'youtube',calculatorplus:'calculator'}
const colors={phone:'14ca68',contacts:'2384fa',messages:'2683ff',camera:'222631',cog:'64758b',settings:'74849a',weather:'338aff',photos:'8053fc',mail:'1665ee',calculator:'fc8621',clock:'152036',maps:'18b976',music:'fa345b',appstore:'ffffff',notes:'ffa620',files:'ff9b15',telegram:'009ee9',instagram:'e23077',youtube:'f21826',gmail:'ffffff',google:'ffffff',googlechrome:'ffffff',whatsapp:'04c174',spotify:'0dba61',chatgpt:'109479',googlemaps:'2ab36d',googledrive:'ffffff',googlephotos:'ffffff',calendar:'ffffff',safari:'1374fa',voicememos:'ff5449',tiktok:'151520',youtubemusic:'ff2448',facebook:'146dec',twitter:'199cee',netflix:'191922',discord:'5c61f6'}
const hex=x=>Math.max(0,Math.min(255,Math.round(x))).toString(16).padStart(2,'0')
const shift=(c,v)=>c.match(/../g).map(i=>hex(parseInt(i,16)+v)).join('')
const circle=(x,y,r,c)=>'<circle cx="'+x+'" cy="'+y+'" r="'+r+'" fill="'+c+'"/>'
const pathD=(d,c)=>'<path d="'+d+'" fill="'+c+'"/>'
const text=(s,y,size,c)=>'<text x="128" text-anchor="middle" y="'+y+'" font-family="DejaVu Sans" font-weight="bold" font-size="'+size+'" fill="'+c+'">'+s+'</text>'
function glyph(n,c,size=164,y=128){return '<g transform="translate(128 '+y+') scale('+size/512+' '+(-size/512)+') translate(-256 -192)">'+pathD(mdi[n],c)+'</g>'}
const primary=['#4082ff','#00b877','#ffba17','#f34843']
function special(k,mono){
 const white='#f4f4f4',black='#171719',ink=mono?white:'#fff'
 if(k=='telegram')return pathD('M47 123 L202 62 Q211 58 208 73 L182 191 Q180 204 168 196 L118 159 Q110 154 121 144 L177 92 Q181 87 174 91 L99 139 Q90 145 80 141 L47 131 Q40 127 47 123',ink)
 if(k=='camera')return mono?glyph('camera-outline',white,184)+circle(175,111,5,'#ff443b'):('<rect x="43" y="65" width="170" height="128" rx="34" fill="#f2f3fa"/>'+circle(117,129,52,'#192133')+circle(117,129,39,'#536a99')+circle(117,129,30,'#15172c')+circle(105,117,10,'#a9dffa')+circle(183,93,8,'#fa594d'))
 if(k=='calendar')return text('24',164,99,mono?white:'#202431')+['0','1','2'].map((_,i)=>circle(102+26*i,71,7,mono?'#ef4140':'#ff4935')).join('')
 if(k=='clock')return circle(128,128,85,mono?'#303034':'#fff')+'<path d="M128 71V128L169 150" stroke="'+(mono?white:black)+'" stroke-width="12" stroke-linecap="round" fill="none"/><path d="M128 128L91 170" stroke="#ff443d" stroke-width="5"/>'+circle(128,128,8,'#ff433f')
 if(k=='messages')return '<rect x="49" y="60" width="158" height="123" rx="42" fill="'+ink+'"/>'+pathD('M80 164L78 203L133 173Z',ink)+[92,128,164].map(x=>circle(x,121,9,mono?black:'#2788fb')).join('')
 if(k=='chatgpt')return '<g fill="none" stroke="'+ink+'" stroke-width="9">'+Array.from({length:6},(_,i)=>'<path transform="rotate('+60*i+' 128 128)" d="M107 132V82Q108 45 144 51Q171 54 174 85L173 111L128 137"/>').join('')+'</g>'
 if(k=='googlephotos')return primary.map((c,i)=>'<g transform="rotate('+i*90+' 128 128)">'+pathD('M130 126V44A41 41 0 0 1 130 126',mono?white:c)+'</g>').join('')
 if(mono)return ''
 if(k=='instagram')return '<circle cx="114" cy="165" r="92" fill="url(#ig)"/>'+glyph('instagram','#fff',188)
 if(k=='googlechrome')return ['#ee4433','#f7c12a','#0fb266'].map((c,i)=>'<g transform="rotate('+i*120+' 128 128)">'+pathD('M128 128 L53 84 A87 87 0 0 1 203 84 L153 84 Z',c)+pathD('M53 84H203L128 128Z',c)+'</g>').join('')+circle(128,128,44,'white')+circle(128,128,37,'#3480ea')
 if(k=='google')return '<g fill="none" stroke-width="32">'+primary.map((c,i)=>'<path transform="rotate('+[0,56,141,211][i]+' 128 128)" stroke="'+c+'" d="M197 128 A69 69 0 0 1 '+['166 186','74 171','77 81','179 81'][i]+'"/>').join('')+'</g><rect x="126" y="112" width="87" height="32" fill="#4082ff"/>'
 if(k=='appstore'||k=='googleplaystore')return pathD('M64 45V211L149 128Z',primary[0])+pathD('M64 45L149 128L179 98Z',primary[1])+pathD('M64 211L149 128L179 158Z',primary[3])+pathD('M149 128L179 98L224 124Q230 128 224 132L179 158Z',primary[2])
 if(k=='gmail')return '<path d="M56 194V79L128 132L200 79V194" stroke="#ed4335" fill="none" stroke-width="33" stroke-linejoin="round"/><path d="M56 194V108" stroke="#4082ff" stroke-width="33"/><path d="M200 194V108" stroke="#0cb269" stroke-width="33"/>'
 if(k=='googledrive')return pathD('M40 153L105 49H151L86 153Z','#11ae64')+pathD('M105 49H151L216 153H170Z','#ffba17')+pathD('M40 153H216L193 194H63Z','#4082ff')
 return ''
}
async function make(e){
 let k=normalize(e.label.replace(/ · uncropped| iPhone| iPad| 2x| \(Settings\)/gi,'')).replace(/^(oppo|oneplus|xiaomi|redmi|miui|vivo|samsung)(?=gallery|weather|calculator|calendar|browser|clock|music|notes|compass|filemanager|camera|contacts)/,'')
 if(e.name=='ic_retro_chat')k='chatgpt'
 let n=table[k]||names[k]
 if(!mdi[n])n=names[k]
 let {data,info}=await sharp(d+e.name+'.webp').resize(128,128).removeAlpha().raw().toBuffer({resolveWithObject:true})
 let col=[0,0,0],count=0
 for(let y=19;y<108;y++)for(let x=19;x<108;x++){let j=(128*y+x)*3,a=data[j],b=data[j+1],c=data[j+2],w=1+Math.max(a,b,c)-Math.min(a,b,c);for(let i=0;i<3;i++)col[i]+=data[j+i]*w;count+=w}
 let c=colors[k]||col.map(v=>hex(v/count*.92)).join('')
 if(c!='ffffff'&&parseInt(c.slice(0,2),16)+parseInt(c.slice(2,4),16)+parseInt(c.slice(4),16)>554)c=shift(c,-55)
 let photo=/(Games|ports|emulators|Emulators)/.test(e.category)
 let custom=!!special(k,false),known=!!n||custom
 if(n)used[n]=mdi[n]
 stats[e.name]=custom?'custom':n?'symbol:'+n:'derived'
 for(let m=1;m<2;m++){
 let art=special(k,m)
 if(!art&&n){let sym=m&&mdi[n+'-outline']?n+'-outline':n;used[sym]=mdi[sym];art=glyph(sym,m?'#f4f4f4':c=='ffffff'?'#25344a':'#fff',m?165:183)}
 if(!art){
 let w=photo?102:87,h=photo?102:79,sy=photo?13:17,sx=(128-w)>>1
 let mask=Buffer.alloc(w*h*4),ring=[]
 for(let y=0;y<h;y++){
 let i=((sy+y)*128+sx)*3
 for(let j=0;j<3;j++)ring[j]=(data[i+j]+data[i+(w-1)*3+j])*.5
 for(let x=0;x<w;x++){
 let q=i+x*3,v=(y*w+x)*4,dist=Math.sqrt([0,1,2].reduce((s,j)=>s+(data[q+j]-ring[j])**2,0))
 let light=(data[q]*.3+data[q+1]*.6+data[q+2]*.1)
 for(let j=0;j<3;j++)mask[v+j]=m?(photo?(light>154?244:light>91?151:48):Math.round(72+light*.71)):Math.min(255,Math.max(0,(data[q+j]-100)*1.17+114))
 mask[v+3]=photo?255:Math.min(255,Math.max(0,(dist-30)*5))*Math.min(1,x/5,(w-x)/5,y/5,(h-y)/5)
 }}
 let icon=await sharp(mask,{raw:{width:w,height:h,channels:4}}).png().toBuffer()
 let initials=(e.label.match(/[A-Za-z0-9]+/g)||['NX']);let tag=(initials.length>1?initials.slice(0,3).map(x=>x[0]).join(''):initials[0].slice(0,3)).toUpperCase()
 art='<image x="'+(photo?42:46)+'" y="'+(photo?42:31)+'" width="'+(photo?172:164)+'" height="'+(photo?172:149)+'" clip-path="url(#inside)" href="data:image/png;base64,'+icon.toString('base64')+'"/>'+(!photo?text(tag,205,28,'#fff'):'')
 }
 let svg='<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 256 256"><defs><linearGradient id="tile" x2=".35" y2="1"><stop stop-color="#'+shift(c,c=='ffffff'?0:36)+'"/><stop offset="1" stop-color="#'+shift(c,c=='ffffff'?-10:-19)+'"/></linearGradient><radialGradient id="ig"><stop stop-color="#ffca32"/><stop offset="1" stop-color="#ff5011" stop-opacity="0"/></radialGradient><clipPath id="inside"><rect x="42" y="30" width="172" height="184" rx="45"/></clipPath></defs>'+(m?circle(128,128,120,'#19191b'):'<rect x="8" y="8" width="240" height="240" rx="66" fill="url(#tile)"/>')+art+'</svg>'
 await sharp(Buffer.from(svg)).resize(256).webp({quality:91,effort:2}).toFile(d+(m?'eramono_':'erahyper_')+e.name+'.webp')
 }
}
;(async()=>{for(let i=0;i<cat.length;i+=8)await Promise.all(cat.slice(i,i+8).map(make));fs.writeFileSync(__dirname+'/glyphs.json',JSON.stringify(used));fs.writeFileSync(root+'/assets/new_styles.json',JSON.stringify({per_style:1500,methods:stats}));console.log(Object.values(stats).filter(s=>s!='derived').length)})()
