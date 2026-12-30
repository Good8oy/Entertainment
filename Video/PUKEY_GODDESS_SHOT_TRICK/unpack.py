"""Restore the 973 frame contours from the numbered archives."""
from pathlib import Path
from zipfile import ZipFile

root = Path(__file__).resolve().parent
paths = root / 'paths'
paths.mkdir(exist_ok=True)
missing = {f'{i:04d}.opv' for i in range(973)}
for archive in sorted((root / 'frames').glob('*.zip')):
    with ZipFile(archive) as z:
        for entry in z.infolist():
            if entry.filename not in missing:
                raise ValueError(f'Unexpected or duplicate frame: {entry.filename}')
            data = z.read(entry)
            dest = paths / entry.filename
            if dest.exists():
                if dest.read_bytes() != data:
                    raise FileExistsError(f'Local changes in {dest}')
            else:
                with dest.open('xb') as file:
                    file.write(data)
            missing.remove(entry.filename)
if missing:
    raise FileNotFoundError(f'Missing {len(missing)} frames, starting with {min(missing)}')
print('Verified 973 frames.')
