import pathlib, struct, sys

def inspect(path):
    p=pathlib.Path(path)
    with p.open('rb') as f:
        h=f.read(28)
        if len(h)<28: raise ValueError('Truncated image')
        if h[:4]==b'\x3a\xff\x26\xed':
            magic,major,minor,fh,ch,block,blocks,chunks,crc=struct.unpack('<I4H4I',h)
            if major!=1 or fh<28 or ch<12 or not block or block%4 or not blocks or not chunks: raise ValueError('Invalid sparse header')
            f.seek(fh); count=0
            for _ in range(chunks):
                raw=f.read(ch)
                if len(raw)!=ch: raise ValueError('Truncated chunk header')
                kind,_,n,total=struct.unpack('<2H2I',raw[:12])
                sizes={0xcac1:n*block,0xcac2:4,0xcac3:0,0xcac4:4}
                if kind not in sizes or total!=ch+sizes[kind] or (kind==0xcac4 and n!=0): raise ValueError('Invalid chunk')
                f.seek(sizes[kind],1); count+=n
                if f.tell()>p.stat().st_size: raise ValueError('Truncated chunk data')
            if count!=blocks or f.tell()!=p.stat().st_size: raise ValueError('Sparse size mismatch')
            return 'Android sparse structure valid; filesystem and boot not verified'
        f.seek(1080)
        if f.read(2)==b'\x53\xef': return 'ext filesystem magic present; integrity and boot not verified'
        f.seek(1024)
        if f.read(4)==b'\xe2\xe1\xf5\xe0': return 'EROFS magic present; integrity and boot not verified'
        raise ValueError('Unrecognized image format')
if __name__=='__main__':
    try: print(inspect(sys.argv[1]))
    except (OSError,ValueError,IndexError) as e: sys.exit(str(e))
