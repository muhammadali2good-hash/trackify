"""Conservative walking permissions for a partial OpenStreetMap graph."""
ALLOWED={'yes','designated','permissive','official','public'}
WALKABLE={'primary','secondary','tertiary','primary_link','secondary_link','tertiary_link',
          'residential','living_street','unclassified','service','road','track','path',
          'footway','pedestrian','steps','bridleway','corridor'}
def blocked(tags):
    if 'foot:conditional' in tags or 'access:conditional' in tags:return True
    if tags.get('foot') in ALLOWED:return False
    return tags.get('foot',tags.get('access','yes')) not in ALLOWED

def closed_node(tags):
    return blocked(tags) or (tags.get('barrier','no') not in ('no','bollard','cycle_barrier','kerb','entrance','stile','kissing_gate') and tags.get('foot') not in ALLOWED)

def flags(tags):
    h=tags.get('highway')
    auto=tags.get('oneway','yes' if tags.get('junction')=='roundabout' or h=='motorway' else 'no')
    bits=32 if auto in ('1','yes','true') else 64 if auto=='-1' else 0
    if blocked(tags) or tags.get('area')=='yes' or h.startswith('motorway') or (h not in WALKABLE and tags.get('foot') not in ALLOWED):
        return bits|4
    direction=tags.get('oneway:foot','no')
    if direction not in ('no','0','false','yes','1','true','-1') or 'oneway:foot:conditional' in tags:return bits|4
    if direction in ('yes','1','true') or tags.get('foot:backward','yes') not in ALLOWED:bits|=8
    if direction=='-1' or tags.get('foot:forward','yes') not in ALLOWED:bits|=16
    return bits
