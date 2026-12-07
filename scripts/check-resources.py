from pathlib import Path
import re, xml.etree.ElementTree as E
root=Path(__file__).resolve().parents[1]
xmls=list((root/'app/src').rglob('*.xml'))
for p in xmls:E.parse(p)
def res(n):return {e.get('name'):e.text for e in E.parse(root/f'app/src/main/res/{n}/strings.xml').getroot()}
en,ne=res('values'),res('values-ne')
assert en.keys()==ne.keys()
fmt=lambda s:sorted(re.findall(r'%\d+\$[ds]',s))
assert all(fmt(v)==fmt(ne[k]) for k,v in en.items())
refs=set(re.findall(r'R\.string\.(\w+)', ''.join(p.read_text() for p in (root/'app/src').rglob('*.kt'))))
assert refs<=en.keys(),refs-en.keys()
print(len(xmls),'XML files parsed;',len(en),'localized keys;',len(refs),'referenced Kotlin string IDs resolved.')
