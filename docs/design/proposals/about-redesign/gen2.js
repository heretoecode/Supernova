const fs=require('fs');
const src=fs.readFileSync('gen.js','utf8');
eval(src.slice(src.indexOf('const css='),src.indexOf('const P={};')).replace(/const /g,'var '));
const css2=`.L{position:absolute;left:64px;top:300px;width:560px}
.R{position:absolute;left:690px;right:64px;top:300px;bottom:40px;overflow:hidden}
.div{position:absolute;left:656px;top:300px;bottom:60px;width:1px;background:#2c3038}
.row.p{box-shadow:inset 0 -3px 0 #fff;border-radius:0}
.vh{display:flex;align-items:center;gap:14px;font-size:28px;font-weight:600;margin:34px 0 4px}.vh:first-child{margin-top:0}
.vh .d{font-size:22px;font-weight:400;color:#C9D3E6}
.fade{position:absolute;left:0;right:0;bottom:0;height:120px;background:linear-gradient(transparent,#16181C);display:flex;justify-content:center;align-items:flex-end;padding-bottom:6px}
.svc{display:flex;align-items:center;gap:22px;height:74px;padding:0 22px;border-bottom:1px solid #2c3038;font-size:26px}
.svc .w{margin-left:auto;color:#C9D3E6;font-size:22px;width:460px}
.exp{border-radius:16px;background:#1f2228;box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.7);padding:0 0 26px;margin:6px 0}
.exp .svc{background:#fff;color:#000;border-radius:14px 14px 0 0;border:0}.exp .svc .w{color:#333}
.qr{width:150px;height:150px;background:#fff;border-radius:10px;padding:14px;flex:none}
`;
const head=`<div style="position:absolute;left:64px;right:64px;top:196px;height:80px;display:flex;align-items:center;gap:24px">${mark(72)}<div><div style="font-size:34px;font-weight:700">Supernova 0.158.24</div><div class="soft" style="font-size:21px;margin-top:2px">Built 10 Dec 2026 · based on NOVA 6.6.4 · Android TV 11</div></div></div>`;
const left=(f,p)=>{const r=(k,i,t,s)=>`<div class="row${f==k?' f':''}${p==k?' p':''}" style="height:88px">${ic(i,28)}<div><div class="t" style="font-size:26px">${t}</div><div class="s" style="font-size:20px">${s}</div></div><div class="v">${ic('chev')}</div></div>`;
return `<div class="L"><h2 style="font-size:30px">${ic('spark',28)}This version</h2><div style="margin-top:16px">${r('new','list',"What's New in 0.158.24",'Home, Files, Details, Settings')}${r('old','clock','Earlier versions','Back to 0.133')}</div>
<h2 style="font-size:30px;margin-top:56px">${ic('heart',28)}Credits</h2><div style="margin-top:16px">${r('svc','heartbeat','Services','11 services Supernova uses')}${r('lic','doc','Open-source licences','The software inside Supernova')}</div></div>`};
const pg=(body,h=1080)=>`<!DOCTYPE html><html><head><meta charset="utf-8"><style>${css}${css2}body{height:${h}px}</style></head><body>${chrome()}${head}<div class="div"></div>${body}</body></html>`;
const grp=(i,g,l)=>`<div class="grp" style="display:flex;align-items:center;gap:10px;margin-top:24px">${ic(i,22)}${g}</div>`+l.map(x=>`<div class="note">${x}</div>`).join('');
const P={};
P['05-whats-new']=pg(left('new')+`<div class="R"><div class="vh">${ic('branch',28)}0.158.24 <span class="d">· 10 Dec 2026</span></div><div class="soft" style="font-size:22px">Connections, NOVA updates, today's fixes and better diagnostics</div>
${grp('home','Home',['Home no longer runs out of memory while the hero changes by itself'])}
${grp('folder','Files',['Open on a connection with several folders shows its Top Folders, each Included or Excluded','Left at the start of a Connections row stays on that row','Copies on connections you no longer have leave the library'])}
${grp('film','Details and the player',['Play Which Copy: pick which copy plays, or always play the one you choose',"If the chosen copy can't be found, the other plays and a notice says so"])}
${grp('gear','Settings',['Stream buffer: Standard, Large or Extra large'])}<div class="fade">${ic('chev',30).replace('ic"','ic" style="transform:rotate(90deg)"')}</div></div>`);
const ver=(v,d,sub,items)=>`<div class="vh">${ic('branch',28)}${v} <span class="d">· ${d}</span></div><div class="soft" style="font-size:22px;margin-bottom:6px">${sub}</div>`+items.map(x=>`<div class="note">${x}</div>`).join('');
P['06-earlier-versions']=pg(left('old')+`<div class="R">
${ver('0.158.22','10 Dec 2026','Speed, and the rest of the 0.158.20 bugs',['Search shows your library at once, online results after','Posters load ahead as you scroll; one library read shared across the app','Seek preview never clipped; times without leading zeros'])}
${ver('0.158.21','9 Dec 2026','Settings to its mock-ups, scanning rules',['Settings: every tab redrawn, steppers and chips','Library › Finding Videos: skip folders by name, skip small files','No freeze after a local scan'])}
${ver('0.158.20','4 Dec 2026','Fixes from the 0.158.19 walkthrough',['Settings written less often while playing','Playback Settings panel with outline and shadow'])}
${ver('0.158.19','4 Dec 2026','Backup and streaming checks',['Back up now finishes even while settings change'])}
<div class="fade">${ic('chev',30).replace('ic"','ic" style="transform:rotate(90deg)"')}</div></div>`);
const svcs=[['TMDB','Details, pictures, cast','spark'],['Trakt','History, lists, trending','clock'],['OpenSubtitles','Subtitles','subs'],['JustWatch','Where to watch','tv'],['OMDb','Rotten Tomatoes, Metacritic','list'],['TheIntroDB','Skip times','play'],['IntroDB','Skip times','play'],['ChaptersDB','Chapter names','doc'],['YouTube','Trailers','film'],['Put.io','Cloud files','folder'],['Sentry','Crash reports, if on','heartbeat']];
const qr=`<div class="qr"><svg width="122" height="122" viewBox="0 0 21 21">${Array.from({length:441},(_,k)=>{const x=k%21,y=(k/21|0);const fin=(a,b)=>x>=a&&x<a+7&&y>=b&&y<b+7;const inF=fin(0,0)||fin(14,0)||fin(0,14);let on;if(inF){const a=x<7?0:14,b=y<7?0:14;const dx=x-a,dy=y-b;on=dx==0||dy==0||dx==6||dy==6||(dx>1&&dx<5&&dy>1&&dy<5)}else on=((x*7+y*13+x*y)%5)<2;return on?`<rect x="${x}" y="${y}" width="1" height="1"/>`:''}).join('')}</svg></div>`;
P['07-services']=pg(left(null,'svc')+`<div class="R"><div class="soft" style="font-size:22px;margin-bottom:10px">Supernova gets its information from these services. OK on one shows its site.</div>
${svcs.slice(0,1).map(([n,w,i])=>`<div class="exp"><div class="svc">${ic(i,26)}${n}<span class="w">${w}</span></div>
<div style="display:flex;gap:30px;align-items:center;padding:24px 26px 0"><div style="flex:1;font-size:23px;line-height:1.5">Film and TV details, pictures and cast come from TMDB.<br><span class="soft">This product uses the TMDB API but is not endorsed or certified by TMDB.</span><div style="margin-top:14px;font-weight:600">themoviedb.org</div><div class="soft" style="font-size:20px">Scan to visit · Back closes</div></div>${qr}</div></div>`).join('')}
${svcs.slice(1,8).map(([n,w,i])=>`<div class="svc">${ic(i,26)}${n}<span class="w">${w}</span></div>`).join('')}<div class="fade">${ic('chev',30).replace('ic"','ic" style="transform:rotate(90deg)"')}</div></div>`);
const lic=[['FFmpeg','Video and audio decoding','LGPL 2.1 or later'],['dav1d','AV1 video','BSD 2-clause'],['OpenSSL','Secure connections','Apache 2.0'],['HarfBuzz','Subtitle text shaping','MIT'],['FreeType','Subtitle fonts','FreeType licence'],['FriBidi','Right-to-left subtitles','LGPL 2.1'],['JSch','SFTP connections','BSD 3-clause'],['jUPnP','Finding media servers','CDDL 1.0']];
const lrow=([n,w,l],f)=>`<div class="svc" style="${f?'':''}">${ic('box',26)}<div style="width:240px">${n}</div><span class="soft" style="font-size:22px;flex:1">${w}</span><span style="font-size:22px;font-weight:600">${l}</span></div>`;
P['08-licences']=pg(left(null,'lic')+`<div class="R"><div class="soft" style="font-size:22px;margin-bottom:10px">Open-source software inside Supernova. OK on one opens its licence.</div>
<div class="exp"><div class="svc">${ic('box',26)}<div style="width:240px">FFmpeg</div><span style="font-size:22px;flex:1;color:#333">Video and audio decoding</span><span style="font-size:22px;font-weight:600">LGPL 2.1 or later</span></div>
<div style="padding:22px 26px 0;font-size:23px;line-height:1.5"><span class="soft">Source</span> ffmpeg.org<div style="margin-top:18px;display:flex;gap:16px"><div class="btn">${ic('doc',22)}Read the licence</div></div></div></div>
${lic.slice(1).map(x=>lrow(x)).join('')}<div class="fade">${ic('chev',30).replace('ic"','ic" style="transform:rotate(90deg)"')}</div></div>`);
P['09-licence-text']=pg(left(null,'lic')+`<div class="R"><div style="display:flex;align-items:center;gap:16px"><div class="btn f">${ic('chev',22).replace('ic"','ic" style="transform:rotate(180deg)"')}Back to the list</div><div style="font-size:28px;font-weight:600;margin-left:10px">FFmpeg · LGPL 2.1 or later</div></div>
<div style="margin-top:26px;font-size:23px;line-height:1.6;color:#e8ecf2;column-count:1">GNU LESSER GENERAL PUBLIC LICENSE<br>Version 2.1, February 1999<br><br>Copyright (C) 1991, 1999 Free Software Foundation, Inc.<br>Everyone is permitted to copy and distribute verbatim copies of this license document, but changing it is not allowed.<br><br>Preamble<br><br>The licenses for most software are designed to take away your freedom to share and change it. By contrast, the GNU General Public Licenses are intended to guarantee your freedom to share and change free software, to make sure the software is free for all its users.<br><br>This license, the Lesser General Public License, applies to some specially designated software packages, typically libraries, of the Free Software Foundation and other authors who decide to use it…</div>
<div class="fade">${ic('chev',30).replace('ic"','ic" style="transform:rotate(90deg)"')}</div></div>`);
for(const k in P)fs.writeFileSync(k+'.html',P[k]);
