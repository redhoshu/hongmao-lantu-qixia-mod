"""Build a strictly local frame inspector next to both review MP4s. No server required."""
from pathlib import Path
import base64, csv, io, json, sys
from PIL import Image
out=Path(sys.argv[1])
here=Path(__file__).resolve().parent
cuts=[[int(i),label] for i,label in csv.reader((here/'scroll_cuts.csv').read_text('utf-8-sig').splitlines())]
assert len(cuts)==206 and cuts[0][0]==0
img=Image.open(here.parent/'main/resources/assets/guoman/textures/gui/desk/anthology.png')
buf=io.BytesIO()
img.convert('RGB').save(buf,format='JPEG',quality=93,subsampling=0,optimize=True)
html=r"""<!doctype html><html lang="zh-CN"><head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="color-scheme" content="dark">
<title>合璧全卷 · 分镜台</title>
<style>
*{box-sizing:border-box}
:root{--bg:#081a20;--shade:#10282e;--line:#264046;--ink:#f3edda;--jade:#67d5bb;--gold:#f2c37b;--dim:#9cb7b6;--tile:url(data:image/jpeg;base64,__TILE__)}
body{margin:0;background:radial-gradient(ellipse 80% 65% at 22% 2%,#18373a,transparent),var(--bg);color:var(--ink);font:15px "Microsoft YaHei",sans-serif}
h1,h2,section,nav,p{margin:0}button,input,select{color:inherit;background:var(--shade);border:1px solid var(--line);border-radius:6px;font:inherit;padding:.5em .85em}
input::placeholder{color:var(--dim)}button,select,input[type=range]{cursor:pointer}button:hover,button.active{background:#214649;border-color:#467473}
:focus-visible{outline:2px solid var(--gold);outline-offset:2px}
button:disabled{opacity:.37;cursor:default}b,strong{font-weight:600}
main{max-width:1984px;margin:auto;padding:18px clamp(16px,2.3vw,54px) 20px}
header,.row,.tool,.clock,.group,.head{display:flex;align-items:center;gap:10px}
header{justify-content:space-between;padding:0 0 16px}
.brand{display:flex;gap:13px;align-items:center}
.stamp{font:22px STXingkai,KaiTi,serif;color:#ffe6b9;background:#a44129;border-radius:3px;border:1px solid #ce7652;box-shadow:inset 0 0 0 3px #932922;padding:6px 7px;line-height:1}
h1{font:normal 32px STXingkai,KaiTi,serif;letter-spacing:3px}
small,.hint{color:var(--dim);font-size:13px}.gold,h2{color:var(--gold)}
.subtle{font:14px Consolas,monospace;color:var(--dim)}
.group{gap:1px;padding:3px;background:#08191e;border:1px solid var(--line);border-radius:9px}
.group button{border:0;background:none;padding:.53em 1.24em}
.group button[aria-pressed=true],.go{color:#09262a;background:var(--jade);font-weight:bold}
.go:hover{background:#8de6d6}
#stage{min-height:300px;height:calc(100dvh - 193px);display:grid;grid-template-columns:minmax(0,1fr) clamp(270px,20.7vw,366px);gap:20px}
#left{min-width:0;display:flex;flex-direction:column;gap:12px}
#viewer{position:relative;background:#020a0d;border:1px solid #345358;border-radius:7px;overflow:hidden;flex:1;min-height:180px}
video{position:absolute;inset:0;width:100%;height:100%;object-fit:contain;cursor:pointer}
#err{position:absolute;inset:0;background:#112a32;padding:40px;color:var(--gold);line-height:2}
#film{display:grid;grid-template-columns:repeat(7,1fr);gap:7px;padding:0 0 16px}
.tile{position:relative;isolation:isolate;overflow:hidden;text-align:left;height:76px;padding:10px 12px;background:#163136;display:flex;flex-direction:column;justify-content:flex-end}
.cell{background-image:var(--tile);background-size:1200% 1800%;display:block}
.tile .cell,.tile:after{position:absolute;inset:0;z-index:-1;opacity:.86}
.tile:after{content:"";background:linear-gradient(85deg,#04141be8 1%,#051a1eee 12%,transparent 121%),linear-gradient(0deg,#031d25ab,transparent)}
.tile span{display:block;font-size:17px;letter-spacing:2px}
.tile small{font:13px Consolas,monospace;margin-top:3px;color:#d1dbd4}
.tile.active{outline:2px solid var(--gold);outline-offset:-2px;color:var(--gold)}
.tile:hover{outline:2px solid #65b9b6;outline-offset:-2px}
aside{display:flex;flex-direction:column;min-height:0;background:#0b2026;border:1px solid var(--line);border-radius:7px}
.head{padding:13px 14px;justify-content:space-between}
h2{font:normal 22px KaiTi,serif}#find{margin:0 12px 11px;min-width:0;max-width:100%;flex-shrink:0}
#list{min-height:0;overflow:auto;scrollbar-color:#436164 transparent;flex:1;border-top:1px solid var(--line)}
.shot{display:flex;align-items:center;gap:11px;color:var(--ink);padding:10px;width:100%;text-align:left;border:0;border-radius:0;background:none;border-bottom:1px solid var(--line)}
.shot .cell{width:90px;height:36px;flex-shrink:0;border-radius:3px}
.shot.active{box-shadow:inset 3px 0 var(--jade);color:var(--jade);background:#17393e}.shot small{display:block;letter-spacing:.25px;margin-top:2px;font-size:12px}
.tool{flex-wrap:wrap;gap:7px}.tool>button,.tool select,.tool input{min-height:36px;padding:5px 10px}
.between,.clock{justify-content:space-between;flex-wrap:wrap}code{font:14px Consolas,monospace;color:var(--jade);user-select:all}
#range{display:block;width:100%;margin:0;padding:0;accent-color:var(--gold);height:15px}
#seek{font:16px Consolas,monospace;width:84px;color:var(--gold)}
#current{font-size:18px}#count,#time{font-family:Consolas,monospace}
#counter{font:bold 19px Consolas,monospace;color:var(--gold)}
#bottom{padding-top:8px;border-top:1px solid var(--line);gap:7px}.hint{line-height:1.75}
.ghost{background:none;color:var(--dim);border:none;padding:.41em .46em}
#note{color:var(--jade)}
@media(max-width:1220px){#stage{gap:12px}.tool{font-size:14px;gap:4px}#left{gap:9px}.tile{height:62px}.hide{display:none}.brand .subtle{display:none}}
@media(max-height:760px){#stage{height:calc(100dvh - 159px)}main{padding-top:10px}header,#film{padding-bottom:10px}.tile{height:58px}#left{gap:7px}.hint{display:none}}
@media(max-width:920px),(max-height:510px){#stage{display:block;height:auto}#viewer{flex:auto;aspect-ratio:16/9;min-height:0}#stage.pair #viewer{aspect-ratio:3/1}aside{margin-top:14px;height:400px}#film{overflow:auto;grid-template-columns:repeat(7,minmax(104px,1fr))}.hint{display:block}h1{font-size:25px}.group button{font-size:13px;padding:.51em .67em}.stamp{display:none}#current{font-size:15px}}
</style></head><body>
<main>
<header><div class="brand"><span class="stamp">剑</span><h1>合璧全卷</h1><span class="subtle">STAGE 31　 /　 30 FPS</span></div>
<div class="group"><button id="pair" aria-pressed="true">原片对照</button><button id="single" aria-pressed="false">实机全屏幅</button></div></header>
<nav id="film" aria-label="章节"></nav>
<section id="stage" class="pair"><div id="left">
<div id="viewer"><video preload="auto" playsinline title="单击播放或暂停，双击全屏"></video>
<div id="err" hidden>找不到演出。请把两份 MP4 与本页面放在同一个目录下，并保留原文件名。也可以直接用播放器打开 MP4。</div></div>
<div class="clock"><span><span class="gold" id="where"></span>　<b id="current"></b></span><div class="row"><span id="time" class="subtle"></span><span id="counter"></span><span class="subtle"> / 7249</span></div></div>
<input type="range" id="range" min="0" max="7249" value="0" aria-label="逐帧定位">
<div class="row between"><div class="tool"><button class="go" id="play">播放</button><button id="prev" title="上一镜，逗号">上一镜</button><button id="back" title="上一帧，左箭头">−1 帧</button><button id="next" title="下一帧，右箭头">+1 帧</button><button id="skip" title="下一镜，句号">下一镜</button>
<select id="speed" aria-label="播放速度"><option>0.25</option><option>0.5</option><option>0.75</option><option selected>1</option><option>1.25</option><option>1.5</option><option>2</option></select>
<button id="mute">静音</button><button id="full">全屏</button></div>
<form id="jump" class="tool"><label class="hide" for="seek">帧号</label><input id="seek" aria-label="帧号" type="number" min="0" max="7249" required value="0"><button>定位</button></form></div>
<div id="bottom" class="row between"><div class="row"><code id="cmd"></code><button id="copy" class="ghost">复制指令</button><small id="note" role="status"></small></div><span class="hint">空格 播放　← → 逐帧　, . 切镜</span></div>
</div>
<aside><div class="head"><h2>分镜索引</h2><small id="count"></small></div><input id="find" type="search" aria-label="检索分镜" placeholder="输入招式、人物或帧号"><div id="list"></div></aside>
</section></main>
<script>
"use strict";
const $=id=>document.getElementById(id), v=document.querySelector('video');
const cuts=__CUTS__, parts=[0,95,1318,2504,4290,5726,6249,7250];
const names=['序章','双剑','三剑','四剑','五剑','六剑','七剑'];
let frame=0, cut=-1, section=-1, pair=true, resume=false, pending=null, noteTimer;
const pad=(n,k=2)=>String(n).padStart(k,'0');
const ts=n=>pad(Math.floor(n/1800))+":"+pad(Math.floor(n/30)%60)+":"+pad(n%30);
const chapter=f=>parts.findIndex(i=>i>f)-1;
function tile(i){
 const el=document.createElement('span');el.className='cell';
 el.style.backgroundPosition=(100*(i%12)/11)+'% '+(100*Math.floor(i/12)/17)+'%';return el
}
function shotAt(n){
 let l=0,r=cuts.length;
 while(l+1<r){let m=(l+r)>>1;if(cuts[m][0]>n)r=m;else l=m}
 return l
}
function button(target,k,cls,text,go){
 let x=document.createElement('button');x.className=cls;
 x.innerHTML=text;x.prepend(tile(k));x.onclick=go;$(target).append(x);return x
}
function browse(n){$('find').value="";filter();seek(n)}
const tabs=names.map((s,k)=>button('film',k,'tile','<span>'+s+'</span><small>'+ts(parts[k]).slice(0,5)+'</small>',()=>browse(parts[k])));
const rows=cuts.map(([start,name],k)=>{
 const end=(cuts[k+1]?.[0]||7250)-1;
 return button('list',7+k,'shot','<div>'+name+'<small>'+names[chapter(start)]+'　'+start+' – '+end+'</small></div>',()=>seek(start));
});
function focusRow(k){
 const list=$('list'),row=rows[k];
 if(row.hidden)return;
 const rel=row.getBoundingClientRect().top-list.getBoundingClientRect().top;
 if(rel<0||rel+row.offsetHeight>list.clientHeight)list.scrollTop+=rel-(list.clientHeight-row.offsetHeight)/2;
}
function filter(){
 let q=$('find').value.trim(), num=/^\d+$/.test(q),count=0;
 rows.forEach((el,i)=>{el.hidden=num?Number(q)>7249||shotAt(Number(q))!==i:!el.textContent.includes(q);if(!el.hidden)count++});
 $('count').textContent=count+' / '+cuts.length;
 if(!q&&cut>=0)focusRow(cut)
}
$('find').oninput=filter;
$('find').onkeydown=e=>{
 if(e.key==="Enter"){
  const q=$('find').value.trim(),i=rows.findIndex(r=>!r.hidden);
  if(i>=0)seek(/^\d+$/.test(q)?Number(q):cuts[i][0])
 }
};
function position(n){
 frame=Math.max(0,Math.min(7249,Math.round(n)));
 $('range').value=frame;$('counter').textContent=pad(frame,4);$('time').textContent=ts(frame);
 if(document.activeElement!==$('seek'))$('seek').value=frame;
 $('cmd').textContent='/qijian scroll frame '+frame;
 const h=chapter(frame),k=shotAt(frame);
 if(h!==section){tabs[section]?.classList.remove('active');tabs[h].classList.add('active');section=h}
 if(cut!==k){
  rows[cut]?.classList.remove('active');rows[k].classList.add('active');cut=k;
  $('where').textContent=names[h]+'  /  '+pad(k+1,3);$('current').textContent=cuts[k][1];focusRow(k)
 }
 $('prev').disabled=k===0;$('skip').disabled=k===cuts.length-1;
 $('back').disabled=frame===0;$('next').disabled=frame===7249
}
function display(n){
 if(v.seeking||v.paused||pending!==null)return;
 position(n);
}
if(v.requestVideoFrameCallback){
 const tick=(t,info)=>{display(info.mediaTime*30);v.requestVideoFrameCallback(tick)};
 v.requestVideoFrameCallback(tick)
}else v.ontimeupdate=()=>display(Math.floor(v.currentTime*30+.001));
function notice(msg){$('note').textContent=msg;clearTimeout(noteTimer);noteTimer=setTimeout(()=>$('note').textContent="",3100)}
function at(n){return (n+.42)/30}
function play(){v.play().catch(e=>{if(e.name!=='AbortError')notice("请点击播放")})}
function seek(n,run=false){
 v.pause();position(n);pending=frame;resume=run;
 if(v.readyState>0)v.currentTime=at(frame)
}
function toggle(){if(!v.paused){v.pause();return}if(frame>=7249){seek(0,true);return}if(pending!==null){resume=!resume;return}play()}
function mode(two){
 pair=two;resume=!v.paused||resume;pending=frame;v.pause();
 $('stage').classList.toggle('pair',pair);
 $('pair').setAttribute('aria-pressed',pair);$('single').setAttribute('aria-pressed',!pair);$('err').hidden=true;
 v.src=two?'合璧全卷_逐帧对照.mp4':'合璧全卷_实机演出.mp4'
}
v.onloadedmetadata=()=>{v.playbackRate=Number($('speed').value);v.currentTime=at(pending??frame)};
v.onseeked=()=>{
 if(v.seeking||pending===null||Math.abs(v.currentTime-at(pending))>.021)return;
 position(pending);pending=null;mark();if(resume){resume=false;play()}
};
v.onplay=()=>$('play').textContent="暂停";
v.onpause=()=>{$('play').textContent="播放";if(!v.seeking&&pending===null)mark()};
v.onended=()=>{position(7249);mark()};
v.onerror=()=>{$('err').hidden=false;pending=null;resume=false};
$('jump').onsubmit=e=>{e.preventDefault();$('seek').blur();seek(Number($('seek').value))};
$('range').oninput=e=>seek(Number(e.target.value));
$('play').onclick=toggle;
$('prev').onclick=()=>seek(cuts[Math.max(0,cut-1)][0]);
$('skip').onclick=()=>seek(cuts[Math.min(cuts.length-1,cut+1)][0]);
$('back').onclick=()=>seek(frame-1);$('next').onclick=()=>seek(frame+1);
$('mute').onclick=()=>{v.muted=!v.muted;$('mute').textContent=v.muted?'开声':'静音'};
$('speed').onchange=e=>v.playbackRate=Number(e.target.value);
Array.from($('speed').options).forEach(o=>{o.value=o.text;o.text+="×"});
$('pair').onclick=()=>{if(!pair)mode(true)};$('single').onclick=()=>{if(pair)mode(false)};
$('copy').onclick=async()=>{
 const cmd=$('cmd');try{await navigator.clipboard.writeText(cmd.textContent);notice("已复制")}catch{
 const sel=getSelection();sel.removeAllRanges();const r=document.createRange();r.selectNodeContents(cmd);sel.addRange(r);notice("已选中，请按 Ctrl+C")}
};
function full(){if(document.fullscreenElement)document.exitFullscreen();else $('viewer').requestFullscreen().catch(()=>notice("请按 F11"))}
$('full').onclick=full;v.onclick=toggle;v.ondblclick=full;
document.addEventListener('keydown',e=>{
 if(e.altKey||e.ctrlKey||e.metaKey||e.target.matches('select,input:not([type=range])'))return;
 const k={' ':toggle,ArrowLeft:()=>seek(frame-1),ArrowRight:()=>seek(frame+1),',':$('prev').onclick,'.':$('skip').onclick,
   PageDown:()=>browse(parts[Math.min(6,section+1)]),PageUp:()=>browse(parts[Math.max(0,section-1)]),Home:()=>seek(0),End:()=>seek(7249)}[e.key];
 if(k){e.preventDefault();k()}
});
function linkedFrame(){
 const s=location.hash.match(/^#(?:frame=|f=)?([0-9]{1,4})$/);
 return s&&Number(s[1])<=7249 ? Number(s[1]) : 0;
}
function mark(){
 const ref='#frame='+frame;
 if(location.hash!==ref)try{history.replaceState(null,"",ref)}catch{}
}
addEventListener('hashchange',()=>browse(linkedFrame()));
position(linkedFrame());filter();mode(true);
</script></body></html>"""
html=html.replace('__TILE__',base64.b64encode(buf.getvalue()).decode('ascii')).replace('__CUTS__',json.dumps(cuts,ensure_ascii=False))
html=html.replace('*{box-sizing:border-box}', '*{box-sizing:border-box}[hidden]{display:none!important}').replace('实机全屏幅','只看实机')
(out/'合璧全卷_逐帧查看.html').write_text(html,encoding='utf-8')
