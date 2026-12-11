const fs=require('fs');
const css=`*{box-sizing:border-box}body{margin:0;width:1920px;height:1080px;overflow:hidden;background:#16181C;color:#fff;font-family:Inter,sans-serif;position:relative}
.fr{position:absolute;inset:0;border:2px solid #bdbdbd;pointer-events:none;z-index:9}
.top{position:absolute;left:52px;right:52px;top:22px;display:flex;align-items:center;font-size:30px}
.top span{margin-right:44px}.top .r{margin-left:auto;display:flex;align-items:center}
.top .set{background:#2a2d33;border-radius:14px;padding:4px 20px;color:#d6d9df;margin-right:40px}
.tabs{position:absolute;left:64px;right:64px;top:104px;height:58px;display:flex;align-items:center;gap:56px;font-size:28px;border-bottom:1px solid #3a3e46}
.tabs div{display:flex;align-items:center;gap:12px;height:58px}
.tabs .on{box-shadow:inset 0 -3px 0 rgba(255,255,255,.55)}
.ic{width:26px;height:26px;stroke:currentColor;fill:none;stroke-width:1.8;stroke-linecap:round;stroke-linejoin:round;flex:none}
.soft{color:#C9D3E6}.dim{color:#8f98a8}
h2{font-size:32px;font-weight:500;margin:0;display:flex;align-items:center;gap:14px}
.mark{width:96px;height:96px;border-radius:22px;background:#0b0c0e;box-shadow:inset 0 0 0 2px #fff;display:grid;place-items:center;flex:none}
.btn{display:inline-flex;align-items:center;gap:10px;height:52px;padding:0 20px;border-radius:14px;font-size:24px;box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.55)}
.btn.f{background:#fff;color:#000;box-shadow:none}
.row{display:flex;align-items:center;gap:22px;padding:0 22px;height:92px;border-bottom:1px solid #2c3038;border-radius:12px}
.row:last-child{border-bottom:0}
.row .t{font-size:27px}.row .s{font-size:21px;color:#C9D3E6;margin-top:4px}
.row .v{margin-left:auto;font-size:24px;font-weight:600;display:flex;align-items:center;gap:10px}
.row.f{background:#fff;color:#000;border-bottom-color:transparent}.row.f .s{color:#333}
.grp{font-size:22px;color:#C9D3E6;font-weight:600;margin:22px 0 6px}
.note{font-size:24px;line-height:1.45}
.chip{font-size:19px;padding:3px 12px;border-radius:12px;background:#2c3038;color:#fff;font-weight:600}
`;
const I={
play:'<path d="M7 5l12 7-12 7z"/>',audio:'<path d="M4 10v4h4l5 4V6L8 10z"/><path d="M16 9a4 4 0 0 1 0 6"/>',subs:'<rect x="3" y="5" width="18" height="14" rx="2"/><path d="M7 12h4M13 12h4M7 15h10"/>',
lib:'<path d="M4 5v14M8 5v14M12 5v14M16 5l4 14"/>',svc:'<path d="M5 12a10 10 0 0 1 14 0M8 15a6 6 0 0 1 8 0"/><circle cx="12" cy="18" r="1"/>',
sys:'<circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M5 19l2-2M17 7l2-2"/>',info:'<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5v.5"/>',
heart:'<path d="M12 20s-7-4.5-7-10a4 4 0 0 1 7-2.5A4 4 0 0 1 19 10c0 5.5-7 10-7 10z"/>',doc:'<path d="M7 3h7l4 4v14H7z"/><path d="M14 3v4h4M10 12h5M10 16h5"/>',
spark:'<path d="M12 3l2 6 6 2-6 2-2 6-2-6-6-2 6-2z"/>',branch:'<circle cx="6" cy="6" r="2"/><circle cx="6" cy="18" r="2"/><circle cx="18" cy="8" r="2"/><path d="M6 8v8M18 10c0 4-6 3-10 7"/>',
tv:'<rect x="3" y="5" width="18" height="12" rx="2"/><path d="M8 20h8"/>',chev:'<path d="M9 6l6 6-6 6"/>',list:'<path d="M4 6h16M4 12h16M4 18h10"/>',
home:'<path d="M4 11l8-7 8 7v9H4z"/>',folder:'<path d="M3 7h6l2 2h10v10H3z"/>',film:'<rect x="4" y="4" width="16" height="16" rx="2"/><path d="M8 4v16M16 4v16"/>',gear:'<circle cx="12" cy="12" r="3"/><path d="M12 3v2M12 19v2M3 12h2M19 12h2"/>',
box:'<path d="M4 8l8-4 8 4v8l-8 4-8-4z"/><path d="M4 8l8 4 8-4M12 12v8"/>',clock:'<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',heartbeat:'<path d="M3 12h4l2-5 4 10 2-5h6"/>'};
const ic=(n,s=26)=>`<svg class="ic" style="width:${s}px;height:${s}px" viewBox="0 0 24 24">${I[n]}</svg>`;
const mark=(s=96)=>`<div class="mark" style="width:${s}px;height:${s}px;border-radius:${s*.23}px"><svg width="${s*.7}" height="${s*.7}" viewBox="-12 -12 24 24"><g fill="#fff">${[0,90,180,270].map(a=>`<path transform="rotate(${a})" d="M0 0 L11 -2 Q8 1 1 1.5 Z"/>`).join('')}</g><circle r="1.6" fill="#0b0c0e" stroke="#fff" stroke-width=".8"/></svg></div>`;
const chrome=()=>`<div class="fr"></div><div class="top"><span>Home</span><span>Movies</span><span>TV Shows</span><span>Documentaries</span><div class="r"><span>Files</span><span>Search</span><span class="set">Settings</span><span>01:42</span></div></div>
<div class="tabs"><div>${ic('play')}Playback</div><div>${ic('audio')}Audio</div><div>${ic('subs')}Subtitles</div><div>${ic('lib')}Library</div><div>${ic('svc')}Services</div><div>${ic('sys')}System</div><div class="on">${ic('info')}About</div></div>`;
const notes=[["home","Home",["Home no longer runs out of memory while the hero changes by itself"]],["folder","Files",["Open on a connection with several folders shows its Top Folders","Left at the start of a Connections row stays on that row"]],["film","Details",["Play Which Copy: pick which copy plays, or always play the one you choose"]],["gear","Settings",["Stream buffer: Standard, Large or Extra large"]]];
const notesHtml=(n=4)=>notes.slice(0,n).map(([i,g,l])=>`<div style="break-inside:avoid"><div class="grp" style="display:flex;align-items:center;gap:10px">${ic(i,22)}${g}</div>`+l.map(x=>`<div class="note">${x}</div>`).join('')+'</div>').join('');
const vers=[["0.158.24","10 Dec 2026"],["0.158.22","10 Dec 2026"],["0.158.21","9 Dec 2026"],["0.158.20","4 Dec 2026"],["0.158.19","4 Dec 2026"],["0.158.18","2 Dec 2026"]];
const page=(body)=>`<!DOCTYPE html><html><head><meta charset="utf-8"><style>${css}</style></head><body>${chrome()}${body}</body></html>`;
const P={};
// 1 Settings-style rows
P['01-rows']=page(`<div style="position:absolute;left:64px;right:64px;top:206px">
<div style="display:flex;align-items:center;gap:30px;margin-bottom:40px">${mark(104)}<div><div style="font-size:46px;font-weight:700">Supernova 0.158.24</div><div class="soft" style="font-size:24px;margin-top:6px">Built 10 Dec 2026 · based on NOVA 6.6.4 · Android TV 11</div></div></div>
<h2>${ic('spark',30)}This version</h2><div style="margin-top:18px">
<div class="row f">${ic('list',30)}<div><div class="t">What's New in 0.158.24</div><div class="s">Home, Files, Details and Settings · 6 changes</div></div><div class="v">${ic('chev')}</div></div>
<div class="row">${ic('clock',30)}<div><div class="t">Earlier versions</div><div class="s">Every version back to 0.133, with its notes</div></div><div class="v">${ic('chev')}</div></div></div>
<h2 style="margin-top:56px">${ic('heart',30)}Credits</h2><div style="margin-top:18px">
<div class="row">${ic('heartbeat',30)}<div><div class="t">Services</div><div class="s">TMDB, Trakt, OpenSubtitles and 8 more</div></div><div class="v">${ic('chev')}</div></div>
<div class="row">${ic('doc',30)}<div><div class="t">Open-source licences</div><div class="s">FFmpeg, dav1d, OpenSSL and the rest</div></div><div class="v">${ic('chev')}</div></div></div></div>`);
// 2 Hero + this version's notes
P['02-hero']=page(`<div style="position:absolute;left:64px;right:64px;top:200px;height:250px;border-radius:24px;background:radial-gradient(90% 160% at 0% 0%,#2b3a52 0%,#1b2029 55%,#16181C 100%);box-shadow:inset 0 0 0 1px rgba(255,255,255,.18);display:flex;align-items:center;gap:40px;padding:0 48px">
${mark(150)}<div><div style="font-size:60px;font-weight:800;letter-spacing:.5px">Supernova</div><div style="font-size:30px;margin-top:4px;font-weight:600">0.158.24 <span class="soft" style="font-weight:400">· 10 Dec 2026</span></div><div class="soft" style="font-size:22px;margin-top:6px">based on NOVA 6.6.4 · Android TV 11</div></div>
<div style="margin-left:auto;display:flex;gap:16px"><div class="btn f">${ic('heart',22)}Services ${ic('chev',20)}</div><div class="btn">${ic('doc',22)}Open-source licences ${ic('chev',20)}</div></div></div>
<div style="position:absolute;left:64px;right:64px;top:510px"><h2>${ic('spark',30)}New in this version</h2>
<div style="column-count:2;column-gap:80px;margin-top:10px">${notesHtml()}</div>
<div class="row" style="margin-top:34px;width:640px;border:0;box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.4);height:72px">${ic('clock',28)}<div class="t">Earlier versions</div><div class="v">${ic('chev')}</div></div></div>`);
// 3 Timeline
const tl=vers.map(([v,d],i)=>`<div style="display:flex;align-items:center;gap:22px;height:84px;position:relative">
<div style="width:22px;height:22px;border-radius:50%;flex:none;${i==0?'background:#fff':'box-shadow:inset 0 0 0 2px #8f98a8;background:#16181C'};z-index:1"></div>
<div style="${i==0?'background:#fff;color:#000;':''}border-radius:12px;padding:8px 18px;flex:1"><div style="font-size:26px;font-weight:600">${v}</div><div style="font-size:20px;${i==0?'color:#333':'color:#C9D3E6'}">${d}</div></div></div>`).join('');
P['03-timeline']=page(`<div style="position:absolute;left:64px;right:64px;top:196px;height:96px;display:flex;align-items:center;gap:24px">${mark(72)}<div style="font-size:34px;font-weight:700">Supernova 0.158.24</div><div class="soft" style="font-size:22px">Built 10 Dec 2026 · NOVA 6.6.4 · Android TV 11</div>
<div style="margin-left:auto;display:flex;gap:14px"><div class="btn">${ic('heart',22)}Services ${ic('chev',20)}</div><div class="btn">${ic('doc',22)}Open-source licences ${ic('chev',20)}</div></div></div>
<div style="position:absolute;left:64px;top:330px;width:520px"><h2>${ic('clock',30)}Versions</h2><div style="position:relative;margin-top:18px"><div style="position:absolute;left:10px;top:20px;bottom:20px;width:2px;background:#3a3e46"></div>${tl}</div></div>
<div style="position:absolute;left:660px;right:64px;top:330px;bottom:60px;border-radius:20px;background:#1c1f24;box-shadow:inset 0 0 0 1px rgba(255,255,255,.12);padding:34px 44px">
<div style="font-size:36px;font-weight:700">0.158.24</div><div class="soft" style="font-size:22px">10 Dec 2026 · connections, NOVA, today's fixes and better diagnostics</div>${notesHtml()}</div>`);
// 4 Card + stepper
P['04-stepper']=page(`<div style="position:absolute;left:64px;top:206px;width:560px;bottom:60px;border-radius:24px;background:#1c1f24;box-shadow:inset 0 0 0 1px rgba(255,255,255,.14);padding:44px 40px">
${mark(120)}<div style="font-size:44px;font-weight:800;margin-top:28px">Supernova</div><div style="font-size:30px;font-weight:600;margin-top:2px">0.158.24</div>
<div style="margin-top:22px;font-size:22px;line-height:1.7"><div><span class="soft">Built</span> &nbsp;10 Dec 2026</div><div><span class="soft">Based on</span> &nbsp;NOVA 6.6.4</div><div><span class="soft">Running on</span> &nbsp;Android TV 11</div></div>
<div style="margin-top:34px"><div class="row" style="height:76px;padding:0 16px">${ic('heart',26)}<div class="t" style="font-size:25px">Services</div><div class="v">${ic('chev')}</div></div><div class="row" style="height:76px;padding:0 16px">${ic('doc',26)}<div class="t" style="font-size:25px">Open-source licences</div><div class="v">${ic('chev')}</div></div></div></div>
<div style="position:absolute;left:680px;right:64px;top:206px"><h2>${ic('spark',30)}What's New</h2>
<div class="row f" style="margin-top:20px;height:84px">${ic('branch',28)}<div class="t" style="font-weight:600">Version</div><div class="v" style="font-size:26px"><span style="opacity:.45">‹</span>&nbsp; 0.158.24 · 10 Dec 2026 &nbsp;<span style="opacity:.45">›</span></div></div>
<div style="margin-top:6px">${notesHtml()}</div><div class="dim" style="font-size:20px;margin-top:30px">‹ › steps through every version back to 0.133</div></div>`);
for(const k in P)fs.writeFileSync(k+'.html',P[k]);
