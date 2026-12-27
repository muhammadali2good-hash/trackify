"""Reconstruct dual flags from identical geometry imports during v1 migration."""
import gzip,struct,sys
old,new=[gzip.open(path).read() for path in sys.argv[1:3]]
n,m,k=struct.unpack('>iii',old[:12])
start=12+n*8
end=start+9*m
assert old[:start]==new[:start] and old[end:]==new[end:]
merged=bytearray(new)
for i in range(start,end,9):
    assert old[i:i+8]==new[i:i+8] and old[i+8]%4==new[i+8]%4
    if old[i+8]&4:merged[i+8]|=128
with gzip.open(sys.argv[3],'wb',compresslevel=5) as f:f.write(merged)
