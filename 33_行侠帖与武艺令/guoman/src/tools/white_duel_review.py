"""Assemble the integrated-server fight as a local 20 fps reference.
The camera is in the actual client. The soundtrack is an event reconstruction,
not a system capture. Use WhiteProbe mode livefull5 and keep the associated log.
Usage: python src/tools/white_duel_review.py OUTPUT --take livefull5 --work ../vfx28
"""
import argparse
import csv
import json
from pathlib import Path
import re
import subprocess
import numpy as np
import soundfile as sf
from scipy.signal import resample_poly

ROOT=Path("src/main/resources/assets/guoman/sounds/qixia/huowu")
RATE=44100
LENGTH=198
def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("out",type=Path)
    p.add_argument("--work",type=Path,default=Path("../vfx28"))
    p.add_argument("--take",default="livefull5")
    p.add_argument("--log",type=Path)
    p.add_argument("--shots",type=Path,default=Path("run/screenshots"))
    a=p.parse_args()
    a.work.mkdir(exist_ok=True,parents=True)
    report=a.out/'验收'
    report.mkdir(exist_ok=True,parents=True)
    source=(a.log or Path("../white_"+a.take+".log")).read_text("utf-8",errors="replace")
    assert "[WhiteQA] PASS "+a.take+" " in source
    events=re.findall(r"\[WhiteQA\] mixer huowu\.(\w+) tick=(\d+) gain=([\d.]+) pitch=([\d.]+)",source)
    assert len(events)==14 and len({e[0] for e in events if e[0].startswith('live_')})==9
    data=np.zeros(LENGTH*RATE//20,dtype=np.float32)
    with (report/"实战触发.csv").open("w",encoding="utf-8-sig",newline="") as f:
        w=csv.writer(f)
        w.writerow(["声音","客户端响应刻","秒","增益","音高","源采样率","截到刻198的最后样点含"])
        for key,t,gain,pitch in events:
            raw,sr=sf.read(ROOT/(key+".ogg"),dtype="float32")
            assert raw.ndim==1 and float(pitch)==1
            x=raw if sr==RATE else resample_poly(raw,RATE,sr)
            start=int(t)*RATE//20
            end=min(len(data),start+len(x))
            data[start:end]+=x[:end-start]*float(gain)
            w.writerow([key,t,int(t)/20,gain,pitch,sr,end-1])
    # Preview like a spectator. Preserve the dynamic contrast of the impact.
    data*=min(1.25,.86/max(1e-5,np.max(np.abs(data))))
    data[:200]*=np.linspace(0,1,200)
    data[-4410:]*=np.linspace(1,0,4410)
    wav=a.work/("duel_"+a.take+".wav")
    sf.write(wav,data,RATE,subtype="PCM_24")
    prefix="white28_"+a.take+"_"
    files=[a.shots/(prefix+f'{i:04d}.png') for i in range(LENGTH)]
    missing=[i for i,path in enumerate(files) if not path.exists()]
    assert not missing,missing
    out=a.out/"白猫与黑心虎_实战演示.mp4"
    subprocess.run(["ffmpeg","-v","error","-nostdin","-y","-framerate","20","-i",str(a.shots/(prefix+"%04d.png")),
        "-i",str(wav),"-map","0:v","-map","1:a","-t","9.9","-map_metadata","-1",
        "-metadata","title=白猫与黑心虎 · 实战演示","-metadata","comment=独立测试存档内客户端实战逐刻采集，声音按客户端触发日志离线混合，非系统录音。",
        "-c:v","libx264","-preset","fast","-g","10","-crf","16","-threads","6","-pix_fmt","yuv420p",
        "-movflags","+faststart","-c:a","aac","-ar",str(RATE),"-b:a","192k",str(out)],check=True)
    v,s=json.loads(subprocess.check_output(["ffprobe","-v","error","-show_streams","-of","json",str(out)]))["streams"]
    assert int(v["nb_frames"])==LENGTH and v["avg_frame_rate"]=="20/1" and abs(float(s["duration"])-9.9)<.002
    decoded=np.frombuffer(subprocess.check_output(["ffmpeg","-v","error","-i",str(out),"-vn","-f","f32le","-"]),np.float32)
    r=np.corrcoef(data,decoded[:len(data)])[0,1]
    assert r>.995
    print(out,"frames",v["nb_frames"],"events",len(events),"AAC zero lag",r)

if __name__=="__main__":main()
