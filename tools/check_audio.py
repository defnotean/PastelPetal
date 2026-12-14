"""Read back the actual packaged source audio. Do not open a playback device."""
from pathlib import Path
import numpy as np
import soundfile as sf
import json

a=Path(__file__).resolve().parents[1]/'src/main/resources/assets/pastelpetal'
sounds=json.loads((a/'sounds.json').read_text(encoding='utf8'))
lang=json.loads((a/'lang/en_us.json').read_text(encoding='utf8'))
verified=set()
for name,event in sounds.items():
    assert event['subtitle'] in lang
    for sound in event['sounds']:
        key=(sound if isinstance(sound,str) else sound['name']).split(':')[-1]
        with sf.SoundFile(a/'sounds'/(key+'.ogg')) as src:
            w=np.concatenate(list(src.blocks(blocksize=8192)))
            sr=src.samplerate
            assert src.channels==1 and sr==32000 and src.subtype=='VORBIS'
        peak=abs(w).max()
        print('%-18s %6.2fs  peak %.3f  RMS %.3f'%(key,len(w)/sr,peak,np.std(w)))
        assert .001<np.std(w) and peak<1 and abs(np.mean(w))<.015, key
        if key.startswith('overture_'):
            assert len(w)==24*sr
            for i in range(24):assert np.std(w[i*sr:(i+1)*sr])>.003
        verified.add(key)
assert verified=={x.stem for x in (a/'sounds').glob('*.ogg')}
print('All',len(verified),'decoded')
