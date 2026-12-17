import zipfile
from pathlib import Path

OUTPUT = Path('Jewnior-1.3.10.jar')
CLASSES = Path('build/classes')
PRECOMPILED = Path('precompiled')
ASSETS = Path('assets')
FABRIC_MOD_JSON = Path('fabric.mod.json')
MIXINS = Path('jewnior.mixins.json')
MANIFEST = b'Manifest-Version: 1.0\r\n\r\n'

compiled = sorted(CLASSES.rglob('*.class'))
precompiled = sorted(PRECOMPILED.rglob('*.class')) if PRECOMPILED.exists() else []
asset_files = sorted(p for p in ASSETS.rglob('*') if p.is_file()) if ASSETS.exists() else []

with zipfile.ZipFile(OUTPUT, 'w', zipfile.ZIP_DEFLATED) as target:
    target.writestr('META-INF/MANIFEST.MF', MANIFEST)
    target.writestr('fabric.mod.json', FABRIC_MOD_JSON.read_bytes())
    target.writestr('jewnior.mixins.json', MIXINS.read_bytes())
    for path in asset_files:
        target.writestr(path.as_posix(), path.read_bytes())
    seen = set()
    for path in compiled:
        rel = path.relative_to(CLASSES).as_posix()
        seen.add(rel)
        target.writestr(rel, path.read_bytes())
    for path in precompiled:
        rel = path.relative_to(PRECOMPILED).as_posix()
        if rel not in seen:
            target.writestr(rel, path.read_bytes())

with zipfile.ZipFile(OUTPUT) as jar:
    bad = jar.testzip()
    assert bad is None, bad

print(f'Created {OUTPUT} ({OUTPUT.stat().st_size} bytes, {len(compiled)} compiled classes)')
