import numpy as np, wave
from pathlib import Path
r=44100; rng=np.random.default_rng(82)
out=Path(__file__).resolve().parent / 'app/src/main/assets'
for i in range(16):
 d=[.48,.24,.22,.15,.09,.48,.85,.2,.8,.55,.6,.7,.4,.65,.3,.4][i]; t=np.arange(int(r*d))/r; n=rng.uniform(-1,1,len(t)); hi=np.diff(n,prepend=0)/2
 def osc(f): return np.sin(2*np.pi*f*t)
 def sweep(f,g,k): return np.sin(2*np.pi*(g*t+(f-g)*(1-np.exp(-k*t))/k))
 if i==0: s=sweep(150,47,40)*np.exp(-t*8)+.15*hi*np.exp(-t*180)
 elif i==1: s=.7*n*np.exp(-t*19)+.5*osc(180)*np.exp(-t*25)
 elif i==2: s=hi*sum(np.exp(-np.maximum(t-a,0)*55)*(t>=a) for a in [0,.012,.025,.037])
 elif i==3: s=(osc(760)+osc(1280)*.5)*np.exp(-t*45)+hi*np.exp(-t*100)
 elif i in [4,5,6]: s=hi*np.exp(-t*[48,8,4][i-4])+.15*osc(6231)*np.exp(-t*12)
 elif i==7: s=sweep(580,190,35)*np.exp(-t*24)
 elif i==8: s=np.tanh(1.8*sweep(85,49,22))*np.exp(-t*4)
 elif i==9: s=(osc(65.406)+.35*osc(130.812)+.18*osc(196.218))*np.exp(-t*5)
 elif i==10: s=sum(osc(261.626*k)/k for k in range(1,7))*np.exp(-t*5)
 elif i==11: s=sum(osc(f) for f in [261.626,329.628,391.995])*np.exp(-t*4)
 elif i==12: s=(osc(523.251)+.3*osc(1046.502))*np.exp(-t*9)
 elif i==13: s=sweep(1200,100,6)*np.exp(-t*5)
 elif i==14: s=(osc(440)+.5*osc(880)+.25*osc(1320))*np.exp(-t*12)
 else: s=sweep(350,700,9)*np.exp(-t*9)
 s*=np.minimum(t/.003,1)*np.minimum((d-t)/.012,1); s=s/(max(abs(s))+1e-9)*.8
 with wave.open(str(out/f'pad{i}.wav'),'wb') as w: w.setparams((1,2,r,0,'NONE','not compressed'));w.writeframes((s*32767).astype('<i2').tobytes())
