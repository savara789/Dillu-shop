"""Static source validation only; not an Android build or emulator test."""
from pathlib import Path
import json
from urllib.parse import urlparse
import xml.etree.ElementTree as ET
root = Path(__file__).resolve().parent
catalog = json.loads((root/'app/src/main/assets/catalog.json').read_text())
allowed = {'Flipkart': {'www.flipkart.com','1.www.flipkart.com'}, 'Meesho': {'www.meesho.com'}}
assert len(catalog) == 8
assert len({p['id'] for p in catalog}) == 8
assert len({p['url'] for p in catalog}) == 8
for p in catalog:
    assert set(p) == {'id','name','store','category','icon','description','url'}
    u = urlparse(p['url'])
    assert u.scheme == 'https' and u.hostname in allowed[p['store']] and '/p/' in u.path
    assert not u.username and not u.password and u.port in (None,443)
    assert p['category'] in {'Electronics','Bags','Home','Study'}
for xml in (root/'app/src/main').rglob('*.xml'):
    ET.parse(xml)
manifest = ET.parse(root/'app/src/main/AndroidManifest.xml').getroot()
assert not manifest.findall('uses-permission')
assert len(catalog) == 8 and {p['store'] for p in catalog} == set(allowed)
print('PASS: 8 distinct records, approved link structure, XML syntax, no requested Android permissions.')
print('Android compilation, packaging and device testing NOT performed.')
