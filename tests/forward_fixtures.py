from pathlib import Path
import tempfile,zipfile,struct,io,sys
def copy(src,dst,index,kind='metadata',code=280172,baseline=280171):
    with zipfile.ZipFile(src) as old, zipfile.ZipFile(dst,'w') as new:
        for info in old.infolist():
            n=info.filename; data=old.read(n)
            if n=='AndroidManifest.xml':
                a=bytearray(data)
                pos=[52528,704,704][index]
                assert int.from_bytes(a[pos:pos+4],'little')==baseline
                struct.pack_into('<I',a,pos,code)
                if index==0:
                    assert a[7258:7272]==('4.10.37' if baseline==280179 else '4.10.36').encode('utf-16le')
                    a[7258:7272]=('4.10.38' if baseline==280179 else '4.10.37').encode('utf-16le')
                if kind=='manifest':a[-13]^=1
                data=a
            elif kind=='dex' and n=='classes2.dex':
                data=data[:100]+bytes([data[100]^1])+data[101:]
            elif kind=='omitted' and n=='resources.arsc':continue
            if kind=='storage' and n=='resources.arsc':
                info.compress_type=zipfile.ZIP_DEFLATED if info.compress_type==zipfile.ZIP_STORED else zipfile.ZIP_STORED
            new.writestr(info,data,compresslevel=1)
        if kind=='extra':new.writestr('assets/new-rule', b'test')
if __name__=='__main__':
    baseline,work=map(Path,sys.argv[1:]); work.mkdir(exist_ok=True,parents=True)
    for i,name in enumerate(('com.chess','config.arm64_v8a','config.xxhdpi')):
        copy(baseline/(name+'.apk'),work/('match'+str(i)+'.apk'),i)
    for mode in ('dex','manifest','storage','omitted','extra'):
        i=0 if mode=='dex' else 2
        name=['com.chess','config.arm64_v8a','config.xxhdpi'][i]
        copy(baseline/(name+'.apk'),work/(mode+'.apk'),i,mode)
