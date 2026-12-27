"""Derived database © OpenStreetMap contributors, ODbL 1.0."""
import sys,osmium,struct,gzip,collections
from walking import closed_node,flags
closed=set()
nodes={}
edges=[]
places=set()
areas=[('Rawalpindi',33.598,73.047),('Islamabad',33.694,73.064),('Taxila',33.741621,72.819073),('Wah',33.798202,72.695330),('Wah Cantt',33.772,72.751)]
def inside(y,x):
    return 33.43<=y<=33.91 and 72.57<=x<=73.29
def label(o,y,x):
    n=o.tags.get('name:en') or o.tags.get('name')
    if n and len(n)<150: places.add((int(y*1e6),int(x*1e6),n))
class Map(osmium.SimpleHandler):
    def node(self,o):
        if not inside(o.lat,o.lon):return
        if closed_node(o.tags):closed.add(o.id)
        if any(k in o.tags for k in ('place','amenity','tourism','shop','railway')):
            label(o,o.lat,o.lon)
    def way(self,o):
        h=o.tags.get('highway')
        if not h or h in ('construction','proposed','abandoned','raceway','platform'): return
        kind=2 if h.startswith(('primary','secondary','trunk','motorway')) else 1 if h in ('tertiary','residential','unclassified') else 0
        if h.startswith('motorway') or o.tags.get('access') in ('private','no') or o.tags.get('foot') in ('no','private'):
            kind|=128
        kind|=flags(o.tags)
        last=None
        labeled=False
        for n in o.nodes:
            if not n.location.valid() or not inside(n.lat,n.lon):
                last=None
                continue
            p=(int(n.lat*1e6),int(n.lon*1e6))
            i=nodes.setdefault(n.ref,(len(nodes),*p))[0]
            if last!=None and last!=i:
                edges.append((last,i,kind|(4 if prev in closed or n.ref in closed else 0)))
                if not labeled:
                    label(o,n.lat,n.lon)
                    labeled=True
            prev=n.ref
            last=i
Map().apply_file(sys.argv[1],locations=True,idx='sparse_mem_array')
for name,y,x in areas:
    def near(p):return abs(p[0]/1e6-y)<.025 and abs(p[1]/1e6-x)<.03
    print(name,sum(near(p[1:]) for p in nodes.values()),sum(near(p) for p in places))
with gzip.open('assets/region.gz','wb',compresslevel=5) as f:
    def emit(fmt,*vals): f.write(struct.pack('>'+fmt,*vals))
    emit('iii',len(nodes),len(edges),len(places))
    for i,y,x in nodes.values():emit('ii',y,x)
    for e in edges:emit('iiB',*e)
    for y,x,n in sorted(places):
        b=n.encode()
        emit('iiH',y,x,len(b))
        f.write(b)
