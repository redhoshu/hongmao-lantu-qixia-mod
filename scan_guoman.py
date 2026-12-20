#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""虹猫蓝兔七侠传 Mod | 16.81.0 本地只读审计，Python 3.10+。用 --help 查看用法。
不解压到磁盘、不运行目标代码、不联网。Pillow 用于像素比对与扩展图片格式。
"""
from __future__ import annotations
import argparse, base64, collections, csv, hashlib, io, json, os, re, struct, sys, wave, zipfile
from pathlib import Path
from datetime import datetime

try:
    from PIL import Image
except ImportError:
    Image = None

VER = "16.81.0"
ROOT = Path(r"E:\deepseek-workspace\doubao")
MOD = "虹猫蓝兔七侠传-mod"
SRC = "src/main/resources/"
GEN = "src/generated/resources/"
AS = "assets/guoman/"
SK = AS + "textures/skill/"
ENT = AS + "textures/entity/qixia/"
GPT = "角色模型_GPT版/gpt版建模/"
IMG = set("png jpg jpeg bmp webp tga tiff tif gif psd kra svg avif".split())
AUD = set("ogg oga wav mp3 flac aiff opus m4a aac mid".split())
MOD3 = set("bbmodel obj mtl fbx glb gltf blend dae qmsh vox pmx".split())
WLD = set("nbt schematic schem litematic".split())
FONT = set("ttf otf woff woff2".split())
MEDIA = IMG | AUD | MOD3 | WLD | FONT | {"mcmeta","mp4","webm","mov"}
TEXT = set("json java kt mcfunction toml yml yaml cfg properties txt md csv tsv xlsx pdf docx gradle bak v14bak v15bak".split())
HEAD = "路径,类型,尺寸/时长,格式,来源,授权状态,建议处理,优先级,分区,字节,SHA256,同内容首选路径,判断依据,核查备注".split(",")
SKIP = set(""".git .gradle .gradle-home .cache .agents .claude .cursor .github .idea .vscode .tmp .tools
node_modules __pycache__ build logs crash-reports saves world_backups run_logs _mcsrc
vanilla_ref net_ref 参考图_refs libs decomp gradle .venv""".split())
MIB=1024**2
sha=lambda data:hashlib.sha256(data).hexdigest()

def safe(x):
    if isinstance(x,str) and x.lstrip().startswith(("=","+","-","@")):
        return "'"+x
    return x

def table(path,head,rows):
    with path.open("x",encoding="utf-8-sig",newline="") as f:
        w=csv.writer(f)
        w.writerow(head.split(",") if isinstance(head,str) else head)
        for row in rows:
            w.writerow([safe(v) for v in row])

def fmt(k):
    return Path(k).suffix.lstrip(".").lower()

def kind(k,ext):
    s=k.lower()
    if ext in AUD: return "音频"
    if ext in FONT: return "字体"
    if ext in WLD: return "建筑结构"
    if ext in {"mov","webm","mp4"}: return "视频"
    if ext in {"zip","7z","rar","jar"}: return "归档容器"
    if ext=="bbmodel": return "Blockbench源模型"
    if ext=="qmsh": return "特效网格"
    if ext=="mtl": return "材质描述"
    if ext in MOD3: return "三维模型"
    if ext in IMG:
        if "典藏高清图/" in k: return "地图原照" if Path(k).stem.upper() in {"IMG_0085","IMG_0086"} else "典藏照片"
        if "动漫截图" in k or "抠图输出" in k: return "图像参考"
        if "/textures/skill/" in s or "攻击特效" in k: return "技能图像"
        if "七剑_" in k: return "道具图像"
        if "/textures/entity/" in s or "角色模型" in k or "单体模型" in k: return "角色图像"
        if "/gui/" in s or "/hud/" in s: return "界面图像"
        if "/textures/" in s: return "其他贴图"
        return "图像或预览"
    if ext in ("java","kt"): return "源码"
    if ext in ("bak","v14bak","v15bak"): return "备份"
    if ext in ("md","txt","xlsx","docx","pdf","csv","tsv"): return "文档或表格"
    if s.endswith(".animation.json") or "/animations/" in s: return "动画"
    if "/rig/" in s: return "骨骼模型"
    if "/models/item/" in s: return "物品模型"
    if "/models/" in s or s.endswith(".geo.json"): return "模型定义"
    if "/worldgen/" in s or "/dimension/" in s: return "世界配置"
    if "/lang/" in s: return "语言文件"
    return "数据或配置"

def dimensions(b,ext):
    if ext=="png" and b.startswith(b"\x89PNG\r\n\x1a\n"):
        return struct.unpack(">II",b[16:24])
    if ext=="gif" and b[:3]==b"GIF": return struct.unpack("<HH",b[6:10])
    if ext=="psd" and b[:4]==b"8BPS": return struct.unpack(">II",b[14:22])[::-1]
    if ext in ("jpg","jpeg") and b[:2]==b"\xff\xd8":
        at=2
        while at+9<len(b) and b[at]==255:
            marker=b[at+1]
            if marker==255:
                at+=1
                continue
            if marker in (192,193,194,195,197,198,199,201,202,203,205,206,207):
                return struct.unpack(">HH",b[at+5:at+9])[::-1]
            if marker==218: break
            at+=2+int.from_bytes(b[at+2:at+4],"big")
    if Image:
        with Image.open(io.BytesIO(b)) as im: return im.size
    raise ValueError("需 Pillow 或核验文件头")

def duration(b,ext):
    if ext=="wav":
        with wave.open(io.BytesIO(b),"rb") as f: return f.getnframes()/f.getframerate()
    if ext in ("ogg","oga","opus") and b.startswith(b"OggS"):
        p=b.rfind(b"OggS")
        frames=int.from_bytes(b[p+6:p+14],"little",signed=True)
        h=b.find(b"\x01vorbis",0,512)
        if h>=0 and frames>=0: return frames/int.from_bytes(b[h+12:h+16],"little")
        h=b.find(b"OpusHead",0,512)
        if h>=0 and frames>=0: return (frames-int.from_bytes(b[h+10:h+12],"little"))/48000
    try:
        import mutagen
        return mutagen.File(io.BytesIO(b)).info.length
    except Exception as exc:
        raise ValueError("时长待核，可选装 mutagen 后复扫") from exc

def metadata(b,ext,typ):
    try:
        if ext in IMG: return "%d×%d px"%dimensions(b,ext),""
        if ext in AUD: return f"{duration(b,ext):.3f} s",""
        if ext=="bbmodel":
            o=json.loads(b)
            r=o.get("resolution") or {}
            return f"{r.get('width','?')}×{r.get('height','?')} UV，{len(o.get('elements',[]))} 元素，{len(o.get('animations',[]))} 动画",""
        if ext=="qmsh" and b.startswith(b"QMSH2"):
            n=struct.unpack_from("<I",b,5)[0]
            return f"{n} 顶点","" if len(b)==10+n*14 else "QMSH2 长度异常"
        if typ=="骨骼模型": return f"{len(json.loads(b)['bones'])} 骨骼",""
        if typ=="动画":
            clips=json.loads(b).get("animations",{})
            return f"{len(clips)} 段",""
        if ext in ("webm","mp4","mov"):return "待核","未探测视频时长"
    except Exception as ex: return "待核",str(ex)[:100]
    return "—",""

def archived_name(name):
    # 某些 Windows ZIP 的 GBK 路径使用了传统 ZIP 标记
    if not name.isascii():
        try: name=name.encode("cp437").decode("gbk")
        except UnicodeError: pass
    return name.replace("\\","/").removeprefix("./")

def load_release(path):
    d={}
    with zipfile.ZipFile(path) as z:
        if sum(i.file_size for i in z.infolist())>1024*MIB: raise ValueError("发布包解压总量超过 1 GiB")
        for i in z.infolist():
            if i.is_dir(): continue
            name=archived_name(i.filename)
            if name in d or ".." in name.split("/") or name.startswith("/") or ":" in name or i.file_size>128*MIB:
                raise ValueError("压缩条目重复或异常："+name)
            if name.startswith(("src/","assets/","data/","META-INF/")) or name in ("libs","build.gradle","gradle.properties","settings.gradle","pack.mcmeta","guoman.mixins.json"):
                d[name]=z.read(i)
    return d

def pixelhash(data):
    with Image.open(io.BytesIO(data)) as im:
        if im.width*im.height>16_000_000: raise ValueError("像素量过大")
        return (im.size,sha(im.convert("RGBA").tobytes()))

def owner(k,zone,typ):
    if "典藏高清图" in k: return "用户提供的典藏书照片","IP授权进行中，限内部参考"
    if "动漫截图" in k: return "动画截图目录，出处待核","第三方授权待核"
    if "抠图输出" in k: return "抠图目录，原图待核","衍生来源待核"
    if GPT in k: return "用户指定GPT版目录，制作记录待核","IP授权进行中，逐件待核"
    if "tlm_" in k.lower() or "vanilla_icons" in k: return "兼容或比对素材，出处待核","第三方授权待核"
    if typ in ("源码","文档或表格","数据或配置","语言文件","备份","世界配置","归档容器"): return zone+"，作者待核","权属或许可待核"
    return zone+"，创作来源待核","IP授权进行中，逐件待核"

def action(k,zone,t,dupe,display):
    if t=="地图原照":return "保留","P0","典藏全景图，保留原件与页号"
    if GPT in k and t=="Blockbench源模型":
        if "/" not in k.split(GPT,1)[1]:return "保留","P0","指定角色母版，禁止自动覆盖"
        return "保留","P1","指定目录中的子模型，分开核验"
    if GPT in k and t=="三维模型":return "保留","P1","指定目录的道具母版，保留原件"
    if zone in ("历史库","中间件","交付存档","旧快照","工具参考","本地副本"):
        if dupe and zone!="本地副本":return "废弃","P3","哈希相同的次级副本，仅移出候选池，保留原档"
        if zone=="本地副本" and (k.endswith("/_white.png") or k.endswith("/gradle.properties") or k in display):
            return "保留","P0","与基线有差异，供重建对照"
        return "复用","P2" if not dupe else "P3","对照或找回候选，不直接覆盖基线"
    if t=="备份":return "废弃","P3","备份不进入新发布包，保留原件"
    if t=="归档容器":return "保留","P2","保留归档，内部条目不重复计数"
    if zone=="16.81源码":
        if k in display:return "重绘","P0","显示配置有差异，优先调整表现并验证，再决定是否换模"
        if t=="骨骼模型":return "保留","P0","保留运行基准，需与源件逐一比对"
        if re.search(r"/hero_(lantu|doudou|dada)\.png$",k):return "重绘","P0","非指定母版，手写模型路线待更新"
        if t=="三维模型" and "/models/item/" in k and "alchemy_furnace" not in k:return "重绘","P1","运行道具外观待评审，保留指定母版"
        if t in ("特效网格","技能图像"):return "复用","P1","先检查触发时点和绑定"
        if t=="建筑结构" or t=="世界配置":return "保留","P1","地图与地形复核基准"
        if t=="界面图像":return "重绘","P1","按武侠界面规范评审"
        return "保留","P1" if t=="源码" else "P2","基线材料，保留引用关系"
    if zone=="生成资源":return "保留","P1","按构建优先级核对，避免覆盖手写文件"
    if t in ("典藏照片","图像参考"):return "保留","P2","只作内部参考"
    if t=="Blockbench源模型" and ("角色模型" in k or "单体模型" in k):
        return "重绘","P1","非指定角色母版，先提取可复用骨架或贴图"
    if t=="三维模型" and "七剑" in k:return "重绘","P1","列入美术更新候选，原文件保留"
    if t=="文档或表格":return "保留","P2","来源与设计参考"
    return "复用","P2","候选材料，需复核用途与来源"

def compare(src,jar,m,out):
    changes=set()
    delta=[]
    equality=collections.Counter()
    mapped={}
    for prefix in (SRC,GEN):
        for key in sorted(src):
            if not key.startswith(prefix) or "/.cache/" in key:continue
            name=re.sub(r"(\d{3}[a-z]?)_.+_(charge|hit|dissipate)\.png$",r"\1_\2.png",key[len(prefix):])
            mapped.setdefault(name,key)
    for name,k in sorted(mapped.items()):
        if k==SRC+"META-INF/neoforge.mods.toml":
            status="元数据模板另核"
        elif name not in jar:status="JAR缺项"
        elif src[k]==jar[name]:status="一致"
        else:status="内容不同"
        equality[status]+=1
        if status!="一致":delta.append(["源码到JAR",k,name,status,""])
    for k in sorted(jar):
        if k.startswith(("assets/","data/")) and k not in mapped:
            local=m/SRC/k
            delta.append(["源码到JAR","",k,"相对ZIP为JAR独有","主工程有同内容文件" if local.is_file() and local.read_bytes()==jar[k] else "另查来源"])
    local_keys=set()
    for d in ["src/main","src/generated","src/test"]:
        for f in (m/d).rglob("*"):
            if f.is_file() and ".cache" not in f.parts and not f.is_symlink():
                local_keys.add(f.relative_to(m).as_posix())
    for k in ("gradle.properties","build.gradle","settings.gradle"):
        if (m/k).is_file(): local_keys.add(k)
    for k in sorted(local_keys|{k for k in src if k!="libs" and "/.cache/" not in k}):
        if k not in src:
            delta.append(["源码到主工程","",k,"主工程独有",""])
            continue
        if k not in local_keys:
            delta.append(["源码到主工程",k,"","主工程缺项",""])
            continue
        b=(m/k).read_bytes()
        if b==src[k]: continue
        why="内容不同"
        info=""
        if k.endswith(".json"):
            try:
                x,y=json.loads(src[k]),json.loads(b)
                fields=sorted(f for f in set(x)|set(y) if x.get(f)!=y.get(f))
                if x==y:why="JSON语义相同"
                elif fields==["display"]:
                    why="仅display不同"
                    changes.update((k,"01_主工程/guoman/"+k))
                    u,v=x["display"],y["display"]
                    info="、".join(sorted(f for f in set(u)|set(v) if u.get(f)!=v.get(f)))
                else:info="、".join(fields)
            except (TypeError,ValueError,AttributeError):pass
        delta.append(["源码到主工程",k,k,why,info])
    if "libs" in src:
        matches=[f.name for f in sorted((m/"libs").glob("*.jar")) if f.read_bytes()==src["libs"]]
        delta.append(["依赖","libs","libs/","ZIP存成单文件","同内容 "+"、".join(matches)])
    for f in sorted((m/"libs").glob("*.jar")):
        if ("libs/"+f.name) not in src and "libs/"+f.name in src["build.gradle"].decode("utf-8-sig"):
            delta.append(["依赖","",f"libs/{f.name}","源码包缺少构建引用路径","本地主工程有文件"])
    table(out/"版本差异.csv","对照,16.81源码条目,对照路径,差异,备注",delta)
    return changes,equality,delta

def fx_check(src,jar,out):
    book=json.loads(src[SRC+"data/guoman/qixia/arts.json"])
    text=next(v.decode("utf-8-sig") for k,v in src.items() if k.endswith("/QixiaArtFx.java"))
    look=dict(re.findall(r'MAP\.put\("([^"]+)",\s*"([^"]+)"',text))
    ref=collections.Counter(look.values())
    rows=[]
    for f in book["skills"]:
        code=look.get(f["id"],"")
        base=re.sub("[a-z]+$","",code)
        phases=[SK+code+"_"+s+".png" for s in ("charge","hit","dissipate")]
        cards=[("有" if k in jar else "缺") if code else "—" for k in phases]
        mesh=AS+"meshes/skill/"+base+".qmsh"
        data=jar.get(mesh,b"")
        okay=len(data)>=10 and data[:5]==b"QMSH2" and len(data)==10+14*struct.unpack_from("<I",data,5)[0]
        state=("被动项，未配置该演出" if f.get("cast")=="passive" else "核查未配置项") if not code else ("缺资源" if "缺" in cards or not okay else ("共享编号" if ref[code]>1 else "文件齐备"))
        rows.append([f["id"],f.get("name",""),f.get("category",""),f.get("cast",""),code or "—",*cards,mesh if code else "—",("通过" if okay else "待核") if code else "—",state])
    table(out/"技能映射.csv","技能ID,名称,类别,触发方式,特效编号,蓄能PNG,命中PNG,消散PNG,网格路径,QMSH2头与长度,静态结果",rows)

def model_check(src,jar,art,out):
    tex=collections.defaultdict(list)
    rig={}
    prof=next(v.decode("utf-8-sig") for k,v in src.items() if k.endswith("/RigProfiles.java"))
    registered=set(re.findall(r'new RigProfile\("([^"]+)"',prof))
    for k,b in jar.items():
        if k.startswith(AS+"rig/") and k.endswith(".json"):rig[Path(k).stem]=json.loads(b)
        if Image and k.startswith(ENT) and k.endswith(".png"):tex[pixelhash(b)].append(Path(k).stem)
    rows=[]
    for f in sorted((art/GPT).glob("*.bbmodel")):
        match=set()
        try:
            o=json.loads(f.read_bytes())
            embedded=0
            for t in o.get("textures",[]):
                b=t.get("source","") or ""
                if b.startswith("data:") and "," in b:
                    embedded+=1
                    if Image:match.update(tex.get(pixelhash(base64.b64decode(b.split(",",1)[1])),[]))
            n=len(o.get("elements",[]))
            animations=o.get("animations",[])
            rows.append([f.name,sha(f.read_bytes()),n,len(animations),embedded,"、".join(sorted(match)) or "—",("贴图像素相同，几何待核" if match else "未匹配，检查导出版本") if Image else "缺Pillow，未比对"])
        except Exception as e:rows.append([f.name,"","","","","",str(e)[:120]])
    table(out/"指定母版.csv","母版文件,SHA256,元素数,内置动画数,内嵌贴图数,同尺寸同像素运行贴图名,备注",rows)
    rows=[]
    for rid in sorted(registered|set(rig)):
        obj=rig.get(rid,{})
        bones=obj.get("bones",[])
        names={b.get("name") for b in bones}
        missing={b.get("parent") for b in bones if b.get("parent") and b.get("parent") not in names}
        texkey=ENT+rid+".png"
        dim=dimensions(jar[texkey],"png") if texkey in jar else ()
        rows.append([rid,"有" if rid in registered else "缺",len(bones),sum(len(b.get("cubes",[])) for b in bones),sum(len(b.get("tris",[])) for b in bones),len(missing),"×".join(map(str,obj.get("texture",[]))),"×".join(map(str,dim)) or "缺","核查" if missing or not bones or not dim or rid not in registered or list(dim)!=obj.get("texture") else "基础检查通过"])
    table(out/"骨骼检查.csv","运行ID,存在配置,骨骼数,方块数,三角面记录数,悬空父名数,声明UV,实际PNG,静态结果",rows)

def map_check(src,jar,art,out):
    text=next(v.decode("utf-8-sig") for k,v in src.items() if k.endswith("/QixiaScenery.java"))
    fields=re.search(r"Scene\[\]\s+ALL\s*=\s*\{([^}]+)\}",text)
    if not fields:raise ValueError("落位表格式变化，请复核 QixiaScenery")
    names=[v.strip() for v in fields[1].split(",") if v.strip()]
    scenes={}
    for token in names:
        line=re.search(r"final Scene\s+"+re.escape(token)+r"\s*=\s*([^;]+);",text)
        if not line:continue
        strings=re.findall(r'"([^"]+)"',line[1])
        if len(strings)>=2:
            scenes[strings[0]]=(strings[1],token,text.count("\n",0,line.start())+1)
    resources={Path(k).stem:v for k,v in jar.items() if k.startswith("data/guoman/structure/") and k.endswith(".nbt")}
    origins={sha(f.read_bytes()):f.name for f in (art/"建筑包"/"01_结构NBT").rglob("*.nbt")}
    rows=[]
    for rid in sorted(set(resources)|set(scenes)):
        title,token,ln=scenes.get(rid,("十里画廊" if rid=="qixia_shili_gallery" else "待核","—","—"))
        fingerprint=sha(resources[rid]) if rid in resources else ""
        note="落位表和结构均存在，游戏内待验" if rid in scenes and fingerprint else "需核查"
        if rid=="qixia_shili_gallery" and rid not in scenes:note="另有 ShiliGalleryRuntime，勿重复落位，NBT用途待核"
        rows.append([rid,title,token,ln,fingerprint,origins.get(fingerprint,"—"),note])
    table(out/"地图结构.csv","结构ID,工程地名,ALL常量,源码定义行号,SHA256,建筑包中完全相同的文件,核查说明",rows)

def audit(p,out,history):
    m=p/"01_主工程"/"guoman"
    art=p/"06_美术资产"/"03_美术_模型_场景"
    pub=p/"03_发布包"
    zpath=pub/f"guoman-{VER}-src.zip"
    jpath=pub/f"guoman-{VER}.jar"
    if not (m/"src/main").is_dir() or not art.is_dir(): raise FileNotFoundError("请指定包含 01_主工程 与 06_美术资产 的项目目录")
    src,jar=load_release(zpath),load_release(jpath)
    changes,equality,delta=compare(src,jar,m,out)
    fx_check(src,jar,out)
    model_check(src,jar,art,out)
    map_check(src,jar,art,out)
    rows=[]
    skips=[]
    issues=[]
    first={}
    meta={}
    def add(k,zone,path,b=None):
        ext=fmt(k)
        typ=kind(k,ext)
        try:
            size=len(b) if b is not None else path.stat().st_size
            need=ext in IMG|AUD|{"bbmodel","qmsh","webm","mp4","mov"} or typ in {"骨骼模型","动画"}
            if b is None and need and size<=128*MIB:b=path.read_bytes()
            if b is not None:h=sha(b)
            else:
                digest=hashlib.sha256()
                with path.open("rb") as f:
                    for chunk in iter(lambda:f.read(MIB),b""): digest.update(chunk)
                h=digest.hexdigest()
            key=(h,typ,ext)
            if key not in meta:
                meta[key]=metadata(b,ext,typ) if b is not None and need else (("待核","超过128 MiB，仅计算哈希") if need else ("—",""))
            dim,note=meta[key]
            if not size:note="空文件，待核"
        except OSError as e:
            issues.append([str(path),str(e)])
            return
        display=str(path) if zone not in ("16.81源码","生成资源") else str(zpath)+"!/"+k
        ref=first.get(h,"")
        first.setdefault(h,display)
        how,prio,why=action(k,zone,typ,ref,changes)
        source,rights=owner(k,zone,typ)
        if note:issues.append([display,note])
        rows.append([display,typ,dim,ext or "无扩展",source,rights,how,prio,zone,size,h,ref,why,note])

    for k,b in sorted(src.items()):
        if k=="libs" or "/.cache/" in k:continue
        add(k,"生成资源" if k.startswith(GEN) else "16.81源码",None,b)
    def walk(folder,zone,mode):
        if not folder.is_dir():return
        def error(e):issues.append([str(e.filename),str(e)])
        for here,dirs,files in os.walk(folder,onerror=error,followlinks=False):
            h=Path(here)
            for d in list(dirs):
                sub=h/d
                if d in SKIP or (d=="run" and zone!="工具参考") or d.startswith(".") or sub.is_symlink() or (hasattr(sub,"is_junction") and sub.is_junction()):
                    dirs.remove(d)
                    skips.append([str(sub),"缓存、依赖、参考、运行目录或链接"])
            dirs.sort()
            for name in sorted(files):
                f=h/name
                if f.is_symlink() or name.startswith("."):continue
                if zone=="美术库" and f.is_relative_to(art/GPT):continue
                k=f.relative_to(p).as_posix()
                ext=fmt(k)
                if mode=="all" and ext not in MEDIA|TEXT|{"zip","rar","7z","jar"}:continue
                if mode=="assets" and ext not in MEDIA|{"json"}:continue
                if mode=="source" and ("/.cache/" in k or ext not in MEDIA|TEXT):continue
                if mode=="old" and ext not in MEDIA and not (ext in {"json","java","mcfunction","toml"} and ("/src/" in k or "/assets/guoman/" in k or "/data/guoman/" in k)):continue
                if ext in {"zip","jar","7z","rar"} and name.startswith("guoman-"):continue
                add(k,zone,f)
    walk(art/"角色模型_GPT版"/"gpt版建模","指定模型","all")
    walk(p/"06_美术资产","美术库","all")
    walk(p/"07_设计文档","设计库","all")
    walk(m/"src","本地副本","source")
    for f in ("build.gradle","gradle.properties","settings.gradle"):
        if (m/f).is_file():add((m/f).relative_to(p).as_posix(),"本地副本",m/f)
    walk(m/"docs","主工程文档","all")
    walk(m/"tools","工具参考","assets")
    walk(p/"08_验证与工具","工具参考","assets")
    if history:
        for n,zone in (("02_历史工程","历史库"),("04_打包中间件","中间件"),("05_交付存档","交付存档"),("09_旧快照","旧快照")):
            walk(p/n,zone,"old")
        for sub in ("_archive","models_bak_ignore"):walk(m/sub,"历史库","assets")
    else:skips.append(["02 / 04 / 05 / 09 / _archive / models_bak_ignore","按 --no-history 跳过历史库"])
    checks=[]
    for f in sorted(pub.iterdir()):
        if not f.is_file() or f.suffix.lower() not in (".jar",".zip"):continue
        try:
            with zipfile.ZipFile(f) as zipf:
                version=""
                if f.name.endswith(".jar"):
                    spec=zipf.read("META-INF/neoforge.mods.toml").decode("utf-8-sig")
                    vs=re.search(r'(?m)^\s*version\s*=\s*"([^"]+)"',spec)
                else:
                    name=next(t for t in zipf.namelist() if t.removeprefix("./") in ("gradle.properties","guoman/gradle.properties"))
                    vs=re.search(r"(?m)^mod_version\s*=\s*([^\s]+)",zipf.read(name).decode("utf-8-sig"))
                version=vs[1] if vs else "待核"
                checks.append([f.name,version,f.stat().st_size,sha(f.read_bytes()),"对应" if ("-"+version+".jar" in f.name or "-"+version+"-src.zip" in f.name) else "文件名与内部版本不同"])
        except Exception as ex:issues.append([str(f),type(ex).__name__+" "+str(ex)[:150]])
    table(out/"发布包指纹.csv","文件,内部声明,字节,SHA256,检查",checks)
    table(out/"资产清单.csv",HEAD,rows)
    table(out/"优先复核.csv",HEAD,(row for row in rows if row[7]=="P0" and (row[8]!="本地副本" or row[1]!="物品模型")))
    table(out/"盘点模板.csv",HEAD,[])
    table(out/"扫描异常.csv","路径,情况",issues)
    table(out/"排除目录.csv","路径,原因",skips)
    table(out/"资产汇总.csv","分区,类型,记录数,组内不同哈希数,保留,重绘,复用,废弃,字节",summarize(rows))
    print("记录数",len(rows),"独立哈希",len(first),"异常",len(issues))
    print("分区",dict(collections.Counter(r[8] for r in rows)))
    print("处理",dict(collections.Counter(r[6] for r in rows)))
    print("源码和生成资源与JAR对照",dict(equality))
    print("版本差异",dict(collections.Counter(x[3] for x in delta)))
    print("结果",out)
    if issues:print("请查阅扫描异常.csv")

def summarize(rows):
    groups=collections.defaultdict(list)
    for row in rows:groups[row[8],row[1]].append(row)
    for (z,t),group in sorted(groups.items()):
        counts=collections.Counter(r[6] for r in group)
        yield [z,t,len(group),len({r[10] for r in group}),*(counts[a] for a in ("保留","重绘","复用","废弃")),sum(r[9] for r in group)]

def main():
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--root",type=Path,default=ROOT,help="doubao 或其下的虹猫蓝兔七侠传-mod")
    ap.add_argument("--out",type=Path,help="项目之外的新目录，拒绝覆盖已有清单")
    ap.add_argument("--no-history",action="store_true",help="跳过历史候选库")
    opt=ap.parse_args()
    root=opt.root.resolve(strict=True)
    project=(root/MOD if (root/MOD).is_dir() else root).resolve(strict=True)
    out=(opt.out or (Path(__file__).parent/("复扫_"+datetime.now().strftime("%Y%m%d_%H%M%S")))).resolve()
    if out==root or out.is_relative_to(root) or out.is_relative_to(project):
        ap.error("输出应放在被扫描范围之外")
    if out.exists():ap.error("输出目录已存在，请指定新目录或省略 --out")
    out.mkdir(parents=True)
    audit(project,out,not opt.no_history)

if __name__=="__main__":
    main()
