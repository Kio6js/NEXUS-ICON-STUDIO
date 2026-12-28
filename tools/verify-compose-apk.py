import sys,json,zipfile,xml.etree.ElementTree as ET
from pathlib import Path
with zipfile.ZipFile(sys.argv[1]) as z:
    assert z.testzip() is None
    data=b"".join(z.read(n) for n in z.namelist() if n.startswith("classes") and n.endswith(".dex"))
    assert b"Lio/nexus/retroicons/RenaissanceActivity;" in data, "Kotlin activity missing"
    assert b"Landroidx/compose/runtime/Composer;" in data, "Compose runtime missing"
    assert len(json.loads(z.read("assets/catalog.json")))==7505
    assert len(json.loads(z.read("assets/packages.json")))==10762
    assert len(list(ET.fromstring(z.read("assets/appfilter.xml")).iter("item")))==21256
    print("PASS: actual Compose runtime and RenaissanceActivity DEX markers, 7505 graphics and 21256 mappings.")
    for marker in [b'DampedDragAnimation;',b'DragGestureInspectorKt;',b'PrismStyle;',b'iconFlight']:
        assert marker in data,marker
    project=Path(__file__).resolve().parents[1]
    assert z.read('assets/GPL-3.0.txt')==(project/'COPYING').read_bytes()
    assert z.read('assets/NOTICE.txt')==(project/'NOTICE').read_bytes()
    for doc in ['Apache-2.0.txt','ASSET_CREDITS.md','LAWNICONS-NOTICE.txt','fonts/GoogleSans-OFL.txt','fonts/Shabnam-LICENSE.txt','fonts/Liberation-COPYRIGHT.txt']:
        assert z.read('assets/'+doc)
    print('PASS: dock integration and packaged license documents')
    items={x.get('component'):x.get('drawable') for x in ET.fromstring(z.read("assets/appfilter.xml")).iter("item")}
    packages=json.loads(z.read('assets/packages.json'))
    for pkg,act,name in [('com.emilioaugust.copypus','com.emilioaugust.copypus.MainActivity','ic_rc6_copypus'),('com.maglev','com.maglev.MaglevIcon_teal','ic_rc6_maglev')]:
        assert items['ComponentInfo{'+pkg+'/'+act+'}']==packages[pkg]==name
    catalog={x['name'] for x in json.loads(z.read('assets/catalog.json'))}
    hyper={i["name"] for i in json.loads(z.read("assets/hyper_catalog.json"))}
    assert len(hyper)==73
    extra={k for k in catalog if k.startswith(('ic_aurora_','ic_borealis_'))}
    shared=catalog-extra
    assert len(catalog)==7505 and len(extra)==6000 and len(shared)==1505
    assert extra<=set(items.values()) and extra<=set(packages.values())
    assert len({k for k,v in packages.items() if v in extra})==9553
    assert set(items.values())<=catalog
    assert {x.get('drawable') for x in ET.fromstring(z.read('assets/drawable.xml')).iter('item')}==catalog|{'era'+k+'_'+n for k in ['2007','2010','2012','2026','mono'] for n in shared}|{'erahyper_'+n for n in hyper}
    for name in ['appfilter.xml','drawable.xml']:
        assert z.read('assets/'+name)==(project/'app/src/main/res/xml'/name).read_bytes()
    from hashlib import sha256
    additions={n for n in catalog if n.startswith('ic_rc6_')}
    assert len(additions)==300
    art={sha256(z.read(n)).digest() for n in z.namelist() if n.endswith('.webp')}
    new={sha256((project/'app/src/main/res/drawable-nodpi'/(n+'.webp')).read_bytes()).digest() for n in additions}
    fresh={sha256((project/'app/src/main/res/drawable-nodpi'/(n+'.webp')).read_bytes()).digest() for n in extra}
    assert len(fresh)==6000 and fresh<=art
    print('PASS 6000 unique Aurora and Borealis icons and 9553 additional package identifiers')
    assert len(new)==300 and new<=art
    print('PASS: Copypus and Maglev exact activities, 300 distinct WebP resources, matching XML indexes')
    for year in ("2007","2010","2012","2026","hyper","mono"):
        expected={sha256((project/'app/src/main/res/drawable-nodpi'/('era%s_%s.webp'%(year,n))).read_bytes()).digest() for n in (hyper if year=="hyper" else shared)}
        assert expected<=art
    assert len(z.read('assets/margins.txt').splitlines())==15103
    assert sum(n.endswith('.webp') for n in z.namelist())>=15103
    for method in (b'TimeMachine', b'Welcome', b'Editor', b'History', b'previewLayer',b'Installed'):
        assert method in data,method
    print('PASS: all 7598 companion variants packaged, all 15103 margin checks, new Compose screens')
