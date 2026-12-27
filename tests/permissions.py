from walking import flags,closed_node
def mask(**kwargs):return flags(dict(highway='service',**kwargs))
assert mask(access='private')&4
assert mask(access='private',foot='yes')==0
assert mask(foot='no')&4
assert mask(**{'foot:conditional':'yes @ (Mo-Fr)'})&4
assert mask(oneway='yes')==32 and mask(oneway='-1')==64
assert mask(**{'oneway:foot':'yes'})==8 and mask(**{'oneway:foot':'-1'})==16
assert mask(**{'foot:forward':'no'})==16 and mask(**{'foot:backward':'no'})==8
assert flags({'highway':'motorway'})&4
assert flags({'highway':'trunk'})&4
assert closed_node({'barrier':'gate'}) and not closed_node({'barrier':'gate','foot':'yes'})
print('Walking access, barriers, vehicle and foot direction flags OK')
