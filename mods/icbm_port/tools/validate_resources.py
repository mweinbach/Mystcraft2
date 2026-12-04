#!/usr/bin/env python3
"""Check JSON, model/texture references, recipe outputs and block loot coverage.
Pass the unmodified Minecraft 1.19.2 client jar as the first argument.
"""
import json,sys,zipfile
from pathlib import Path
from resource_tags import TagIndex
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources'
vanilla=zipfile.ZipFile(sys.argv[1]); errors=[]; refs=0
files={str(p.relative_to(ROOT)):json.loads(p.read_text()) for p in ROOT.rglob('*.json')}
tags=TagIndex(files,vanilla)
def exists(ref,kind,suffix='.json'):
 global refs
 refs+=1
 namespace,path=ref.split(':') if ':' in ref else ('minecraft',ref)
 key=f'assets/{namespace}/{kind}/{path}{suffix}'
 if not (key in vanilla.namelist() if namespace=='minecraft' else (ROOT/key).is_file()):errors.append('Missing '+key)
for shader in ('cloud','blast_scene'):
 program=files.get('assets/icbm_port/shaders/core/'+shader+'.json')
 if not program:raise SystemExit('Missing shader program '+shader)
 exists(program['vertex'],'shaders/core','.vsh')
 exists(program['fragment'],'shaders/core','.fsh')
for path,data in files.items():
 if '/models/' in path:
  if 'parent' in data:exists(data['parent'],'models')
  for texture in data.get('textures',{}).values():
   if not texture.startswith('#'):exists(texture,'textures','.png')
 if '/blockstates/' in path:
  def models(obj):
   if isinstance(obj,dict):
    for k,v in obj.items():
     if k=='model':exists(v,'models')
     else:models(v)
   elif isinstance(obj,list):
    for value in obj:models(value)
  models(data)
 if '/recipes/' in path and '/advancements/' not in path:
  def ingredients(obj):
   if isinstance(obj,dict):
    if 'item' in obj:yield obj['item']
    if 'tag' in obj:
     namespace,name=obj['tag'].split(':')
     key=f'data/{namespace}/tags/items/{name}.json'
     if not (key in vanilla.namelist() if namespace=='minecraft' else key in files):errors.append('Missing ingredient tag '+key)
    for value in obj.values():yield from ingredients(value)
   elif isinstance(obj,list):
    for value in obj:yield from ingredients(value)
  candidates=list(ingredients(data))
  if isinstance(data.get('result'),str):candidates.append(data['result'])
  for item in candidates:
   if item.startswith('icbm_port:'):exists(item.replace(':',':item/'),'models')
for state in (ROOT/'assets/icbm_port/blockstates').glob('*.json'):
 if f'data/icbm_port/loot_tables/blocks/{state.name}' not in files:errors.append('Missing block loot '+state.stem)
for path in files:
 if '/tags/items/' in path:
  namespace=path.split('/')[1]; name=path.split('/tags/items/',1)[1][:-5]
  try:tags.resolve(namespace+':'+name)
  except ValueError as error:errors.append(str(error))
print(f'Validated {len(files)} JSON files and {refs} resource references against local resources and Minecraft 1.19.2.')
if errors:
 print('\n'.join(sorted(set(errors))));sys.exit(1)
print('PASS: JSON, model parents, vanilla textures, recipe item models, and block loot coverage.')

# Survival progression closure. Sulfur is supplied by the runtime mob-loot hook.
all_recipes=[data for path,data in files.items() if '/recipes/' in path and '/advancements/' not in path and 'result' in data]
recipes=[data for data in all_recipes if tags.enabled(data)]
print(f'INFO: {len(all_recipes)-len(recipes)} optional recipes disabled without external materials.')
obtainable={'icbm_port:sulfur_dust','icbm_port:radioactive_stone','icbm_port:radioactive_dirt'}
def available(value):
 if isinstance(value,list):return any(available(v) for v in value)
 if 'tag' in value:return any(available({'item':member}) for member in tags.resolve(value['tag']))
 return not value['item'].startswith('icbm_port:') or value['item'] in obtainable
for _ in range(len(recipes)):
 for data in recipes:
  values=list(data.get('key',{}).values()) if 'key' in data else data.get('ingredients',[data['ingredient']] if 'ingredient' in data else [])
  if all(available(v) for v in values):
   result=data['result'];obtainable.add(result if isinstance(result,str) else result['item'])
blocked=sorted({(d['result'] if isinstance(d['result'],str) else d['result']['item']) for d in recipes}-obtainable)
if blocked:print('Unobtainable recipe outputs: '+', '.join(blocked));sys.exit(1)
print(f'PASS: all {len(recipes)} recipes have a survival ingredient path (sulfur via runtime loot hook).')

# Static catalog extraction for this module's registration conventions. This is
# deliberately explicit rather than claiming to execute arbitrary Java registries.
import re
java=ROOT.parent/'java/dev/icbm/port'
root=(java/'IcbmPort.java').read_text()
launcher=(java/'launcher/LauncherContent.java').read_text()
defense=(java/'defense/DefenseContent.java').read_text()
delivery=(java/'delivery/DeliveryContent.java').read_text()
materials=(java/'content/Materials.java').read_text()
exposure=(java/'exposure/ExposureContent.java').read_text()
enum=re.search(r'public\s+enum\s+PayloadType\s*\{(.*?);', (java/'payload/PayloadType.java').read_text(), re.S).group(1)
payloads=[]
for match in re.finditer(r'([A-Z][A-Z_]*)(?:\s*\(([^)]*)\))?',enum):
 name,args=match.groups()
 if args and 'false' in args:continue
 payloads.append(re.search(r'"([^" ]+)"',args).group(1) if args else name.lower())
tier_one=payloads[:8]+['colors','smoke']
blocks={p+'_explosive' for p in payloads}|{'launcher'}
for source in [launcher,defense,exposure]:blocks.update(re.findall(r'\bblock\s*\(\s*"([a-z0-9_]+)"',source))
items=set(blocks)|{p+'_missile' for p in payloads}|{p+'_bomb_cart' for p in payloads}|{p+suffix for p in tier_one for suffix in ['_grenade','_bomblet']}
for source in [root,launcher,defense,delivery,exposure]:
 items.update(re.findall(r'Registry\s*\.\s*register\s*\(\s*Registry\s*\.\s*ITEM\s*,\s*(?:IcbmPort\s*\.\s*)?id\s*\(\s*"([a-z0-9_]+)"',source))
items.update(re.findall(r'\bitem\s*\(\s*"([a-z0-9_]+)"',defense))
items.update(re.findall(r'"([a-z0-9_]+)"',re.search(r'new\s+String\s*\[\s*\]\s*\{([^}]*)\}', materials, re.S).group(1)))
entities=set()
for source in [root,launcher,defense,delivery,exposure]:entities.update(re.findall(r'Registry\s*\.\s*register\s*\(\s*Registry\s*\.\s*ENTITY_TYPE\s*,\s*(?:IcbmPort\s*\.\s*)?id\s*\(\s*"([a-z0-9_]+)"',source))
# Also inspect direct Identifier constructors used by simulation registration.
for source_file in java.rglob('*.java'):
 source_text=source_file.read_text()
 for registry,target in [('ITEM',items),('BLOCK',blocks),('ENTITY_TYPE',entities)]:
  target.update(re.findall(r'Registry\s*\.\s*register\s*\(\s*Registry\s*\.\s*'+registry+r'\s*,\s*new\s+Identifier\s*\(\s*"icbm_port"\s*,\s*"([a-z0-9_]+)"',source_text))
lang=files['assets/icbm_port/lang/en_us.json'];catalog_errors=[]
for item in items:
 if f'assets/icbm_port/models/item/{item}.json' not in files:catalog_errors.append('No model '+item)
 if f'{"block" if item in blocks else "item"}.icbm_port.{item}' not in lang:catalog_errors.append('No name '+item)
 if 'icbm_port:'+item not in obtainable:catalog_errors.append('No survival path '+item)
for block in blocks:
 if f'assets/icbm_port/blockstates/{block}.json' not in files:catalog_errors.append('No blockstate '+block)
for entity in entities:
 if 'entity.icbm_port.'+entity not in lang:catalog_errors.append('No entity name '+entity)
for recipe in recipes:
 for item in ingredients(recipe):
  if item.startswith('icbm_port:') and item.split(':')[1] not in items:catalog_errors.append('Recipe references unregistered item '+item)
for path in files:
 if path.startswith('assets/icbm_port/models/item/'):
  item=Path(path).stem
  if item not in items:catalog_errors.append('Item model without registration '+item)
if catalog_errors:print('\n'.join(sorted(set(catalog_errors))));sys.exit(1)
print(f'PASS: static Java catalog matches {len(items)} item models/names/survival paths, {len(blocks)} blockstates, and {len(entities)} entity names.')
translation_keys={key for source in java.rglob('*.java') for key in re.findall(r'Text\s*\.\s*translatable\s*\(\s*"([^"]+)"',source.read_text()) if key.startswith(('message.icbm_port.','tooltip.icbm_port.','container.icbm_port.'))}
# Payload tooltips use a dynamic key in the client callback; audit every catalog ID.
translation_keys={key for key in translation_keys if not key.endswith('.')}
translation_keys.update('tooltip.icbm_port.payload.'+payload for payload in payloads)
translation_keys.update({'tooltip.icbm_port.redmatter_counter','death.attack.icbm_port.redmatter','death.attack.icbm_port.redmatter.player','death.attack.icbm_port.chemical','death.attack.icbm_port.chemical.player','death.attack.icbm_port.contagious','death.attack.icbm_port.contagious.player'})
missing_keys=translation_keys-lang.keys()
if missing_keys:print('Missing translation keys: '+', '.join(sorted(missing_keys)));sys.exit(1)
print(f'PASS: all {len(translation_keys)} required message/tooltip/container/death translation keys are defined.')
serializers=set(re.findall(r'Registry\s*\.\s*register\s*\(\s*Registry\s*\.\s*RECIPE_SERIALIZER\s*,\s*(?:IcbmPort\s*\.\s*)?id\s*\(\s*"([a-z0-9_]+)"',delivery))
for serializer in serializers:
 path='data/icbm_port/recipes/'+serializer+'.json'
 if files.get(path,{}).get('type')!='icbm_port:'+serializer:
  print('Missing or mismatched special recipe: '+serializer);sys.exit(1)
print(f'PASS: all {len(serializers)} registered special recipe serializers have activating recipe JSON.')

# Every audited OreDictionary occurrence must still resolve through its material tag.
mapping=json.loads((ROOT.parents[2]/'tools/upstream_recipe_mapping.json').read_text())
materials=json.loads((ROOT.parents[2]/'tools/ore_dictionary_mapping.json').read_text())['materials']
ore_count=0
for name, entry in mapping.items():
 resource=files['data/icbm_port/recipes/'+name+'.json']
 if resource!=entry['recipe']:raise SystemExit('Generated recipe differs from audit: '+name)
 for occurrence in entry.get('ore_dictionary',[]):
  value=resource
  for part in occurrence['path'].split('/')[1:]:value=value[int(part)] if isinstance(value,list) else value[part]
  if value!={'tag':materials[occurrence['ore']]['tag']}:raise SystemExit('Flattened OreDictionary input: '+name+occurrence['path'])
  ore_count+=1
for ore, material in materials.items():
 for public in material['exports']:
  resolved=tags.resolve(public)
  for member in material['members']:
   expected=tags.resolve(member[1:]) if member.startswith('#') else {member}
   if not expected.issubset(resolved):raise SystemExit('Missing common-tag export: '+ore+' -> '+public)
 for member in tags.resolve(material['tag']):
  if member.startswith('icbm_port:') and member.split(':')[1] not in items:raise SystemExit('Unregistered material '+member)
print(f'PASS: {ore_count} OreDictionary inputs and {len(materials)} acyclic material groups with additive common exports.')

# The cloud shader reads a repeating, linearly filtered data texture. Its
# metadata describes sampling, while atlas strips require an animation block.
import struct
textures=list((ROOT/'assets/icbm_port/textures').rglob('*.png'))
noise=ROOT/'assets/icbm_port/textures/effect/cloud_noise.png'
if noise not in textures:raise SystemExit('Missing cloud noise texture '+str(noise))
for path in textures:
 raw=path.read_bytes()
 if raw[:8]!=b'\x89PNG\r\n\x1a\n':print('Invalid PNG '+str(path));sys.exit(1)
 width,height=struct.unpack('!II',raw[16:24])
 if width<=0 or height<=0:print('Invalid PNG dimensions '+str(path));sys.exit(1)
 metadata=path.with_suffix('.png.mcmeta')
 meta=json.loads(metadata.read_text()) if metadata.exists() else {}
 if path==noise:
  sampling=meta.get('texture',{})
  if ((width,height)!=(256,256) or raw[24:26]!=bytes((8,6)) or 'animation' in meta
      or sampling.get('blur') is not True or sampling.get('clamp') is not False):
   raise SystemExit('Cloud noise requires static 256x256 RGBA8, blur=true and clamp=false: '+str(path))
 elif metadata.exists() or (path.parent.name in ('block','item') and width!=height):
  animation=meta.get('animation')
  if not isinstance(animation,dict) or height%width:
   raise SystemExit('Missing or invalid animation strip metadata '+str(path))
  ticks=animation.get('frametime',1)
  if type(ticks) is not int or ticks<1:raise SystemExit('Invalid animation frame time '+str(path))
print(f'PASS: {len(textures)} original PNG textures, animation metadata and cloud sampling settings are valid.')

# Component icons require actual cutout silhouettes, not opaque square backgrounds.
import zlib
icons=list((ROOT/'assets/icbm_port/textures/item').glob('*.png'))
for path in icons:
 raw=path.read_bytes();width,height=struct.unpack('!II',raw[16:24]);offset=8;compressed=b''
 while offset<len(raw):
  length=struct.unpack('!I',raw[offset:offset+4])[0];kind=raw[offset+4:offset+8];body=raw[offset+8:offset+8+length]
  if kind==b'IDAT':compressed+=body
  offset+=length+12
 decoded=zlib.decompress(compressed);stride=1+width*4
 if raw[25]!=6 or len(decoded)!=stride*height or any(decoded[y*stride]!=0 for y in range(height)):
  print('Unexpected generated RGBA icon encoding '+str(path));sys.exit(1)
 alphas=[decoded[y*stride+1+x*4+3] for y in range(height) for x in range(width)]
 if 0 not in alphas or 255 not in alphas:print('Icon lacks cutout or visible pixels '+str(path));sys.exit(1)
vanilla_sprites=[path for path,data in files.items() if '/models/item/' in path and data.get('parent','').startswith('minecraft:item/') and any(v.startswith('minecraft:') for v in data.get('textures',{}).values())]
if vanilla_sprites:print('Unconverted vanilla item sprites: '+', '.join(vanilla_sprites));sys.exit(1)
print(f'PASS: {len(icons)} original component icons have transparent silhouettes; no vanilla item sprite substitutes remain.')
