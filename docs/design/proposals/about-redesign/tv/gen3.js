const fs=require('fs');const NM='../npm/node_modules/';
const QR=require(NM+'qrcode');
let s2=fs.readFileSync('gen2.js','utf8');
s2=s2.slice(0,s2.indexOf("const svcs=")).replace("const fs=require('fs');","");
eval(s2.replace(/^const /gm,'var '));
const brand=(slug,sz=30)=>{const svg=fs.readFileSync(NM+'simple-icons/icons/'+slug+'.svg','utf8');return svg.replace('<svg ',`<svg style="width:${sz}px;height:${sz}px;flex:none;fill:currentColor" `)};
const mono=(t,sz=30)=>`<span style="width:${sz}px;height:${sz}px;flex:none;border:2px solid currentColor;border-radius:7px;display:inline-flex;align-items:center;justify-content:center;font-size:${sz*0.5}px;font-weight:700">${t}</span>`;
(async()=>{
const qrcss=`<style>.qr{width:128px;height:128px;padding:12px}</style>`;
const qr=async u=>`<div class="qr">${(await QR.toString('https://'+u,{type:'svg',margin:0,color:{dark:'#000',light:'#fff'}})).replace('<svg ','<svg style="width:104px;height:104px" ')}</div>`;
const svcs=[['TMDB','Details, pictures, cast',brand('themoviedatabase')],['Trakt','History, lists, trending',brand('trakt')],['OpenSubtitles','Subtitles',mono('OS')],['JustWatch','Where to watch',mono('JW')],['OMDb','Rotten Tomatoes, Metacritic',mono('OM')],['TheIntroDB','Skip times',mono('TI')],['IntroDB','Skip times',mono('ID')],['ChaptersDB','Chapter names',mono('CD')],['YouTube','Trailers',brand('youtube')]];
const fade=`<div class="fade">${ic('chev',30).replace('ic"','ic" style="transform:rotate(90deg)"')}</div>`;
const row=([n,w,i])=>`<div class="svc">${i}${n}<span class="w">${w}</span></div>`;
const P={};
P['10-services-v2']=pg(left(null,'svc')+`<div class="R"><div class="soft" style="font-size:22px;margin-bottom:10px">Supernova gets its information from these services.</div>
${row(svcs[0])}
<div class="exp"><div class="svc">${svcs[1][2]}${svcs[1][0]}<span class="w">${svcs[1][1]}</span></div>
<div style="display:flex;gap:30px;align-items:center;padding:24px 26px 0"><div style="flex:1;font-size:23px;line-height:1.5">Your watch history, lists and what's trending come from Trakt, once you sign in under Settings › Services.<div style="margin-top:14px;font-weight:600">trakt.tv</div><div class="soft" style="font-size:20px">Scan to visit</div></div>${await qr('trakt.tv')}</div></div>
${svcs.slice(2,8).map(row).join('')}${fade}</div>`);
const lic=[['dav1d','AV1 video','BSD 2-clause'],['OpenSSL','Secure connections','Apache 2.0'],['HarfBuzz','Subtitle text shaping','MIT'],['FreeType','Subtitle fonts','FreeType licence'],['FriBidi','Right-to-left subtitles','LGPL 2.1'],['JSch','SFTP connections','BSD 3-clause']];
const lrow=([n,w,l])=>`<div class="svc">${ic('box',26)}<div style="width:240px">${n}</div><span class="soft" style="font-size:22px;flex:1">${w}</span><span style="font-size:22px;font-weight:600">${l}</span></div>`;
P['11-licences-v2']=pg(left(null,'lic')+`<div class="R"><div class="soft" style="font-size:22px;margin-bottom:10px">Open-source software inside Supernova.</div>
<div class="exp"><div class="svc">${ic('box',26)}<div style="width:240px">FFmpeg</div><span style="font-size:22px;flex:1;color:#333">Video and audio decoding</span><span style="font-size:22px;font-weight:600">LGPL 2.1 or later</span></div>
<div style="display:flex;gap:30px;align-items:center;padding:22px 26px 0"><div style="flex:1;font-size:23px"><div class="btn">${ic('doc',22)}Read the licence</div><div style="margin-top:16px"><span class="soft">Source</span> <b style="font-weight:600">ffmpeg.org</b></div></div>${await qr('ffmpeg.org')}</div></div>
${lic.map(lrow).join('')}${fade}</div>`);
for(const k in P)fs.writeFileSync(k+'.html',P[k].replace('</head>',qrcss+'</head>'));
})();
