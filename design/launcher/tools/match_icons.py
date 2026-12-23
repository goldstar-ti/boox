"""Matches apps to Tabler and Phosphor icons and writes icons.json for build_boards.py.

Usage:
  python3 -I match_icons.py <tabler package dir> <phosphor package dir> <out icons.json>

The package dirs are the unpacked npm packages @tabler/icons and @phosphor-icons/core
(`npm pack <name>` then untar). Both sets are MIT licensed.

Matching order, first hit wins. The launcher is meant to follow the same order on the device.
  1. override    a per-app choice from ../yaml/config.yaml (icons.overrides)
  2. role        the label maps to a role, and the role names an icon (ROLES below).
                 On the device the role also comes from the package name and the
                 standard launcher intent categories an app declares.
  3. brand       the label is a brand the set draws (Tabler brand-*, Phosphor *-logo)
  4. name        the label, or its singular, is an icon name in the set
  5. tag         the label is one of an icon's search tags. The icon that lists the
                 tag earliest wins, then the shortest name.
  6. none        no match, so the launcher falls back to a monogram
"""
import json
import re
import sys

TABLER, PHOSPHOR, OUT = sys.argv[1:4]

# Sample apps drawn on the artboards. Generic names only.
APPS = ['Notes', 'Reader', 'Library', 'Browser', 'Mail', 'Calendar', 'Files', 'Terminal', 'Code', 'Docs',
        'Music', 'Maps', 'Calculator', 'Camera', 'Clock', 'Settings', 'Gallery', 'Recorder', 'Dictionary', 'Store']

# role -> (Tabler name, Phosphor name). A role covers apps whose label is not an icon name.
ROLES = {
    'notes': ('notebook', 'notebook'),
    'reader': ('book', 'book-open'),
    'library': (None, 'books'),
    'docs': ('file-text', 'file-text'),
    'gallery': ('photo', 'image'),
    'recorder': ('microphone', 'microphone'),
    'dictionary': (None, 'translate'),
    'store': (None, 'storefront'),
    'music': (None, 'music-notes'),
    'settings': (None, 'gear'),
}

# Launcher chrome. These are fixed by the design, not matched.
CHROME = {
    'tune': ('adjustments-horizontal', 'sliders-horizontal'),
    'light': ('sun', 'sun'),
    'regal': ('contrast-2', 'circle-half'),
    'clean': ('refresh', 'arrows-clockwise'),
    'files': ('folder', 'folder'),
    'mux': ('checklist', 'list-checks'),
    'apps': ('apps', 'squares-four'),
    'split': ('layout-columns', 'columns'),
    'splitrows': ('layout-rows', 'rows'),
    'back': ('chevron-up', 'caret-up'),
    'next': ('chevron-down', 'caret-down'),
    'new': ('plus', 'plus'),
    'home': ('home', 'house'),
    'today': ('calendar-event', 'calendar-dot'),
    'plan': ('list-check', 'list-checks'),
    'diary': ('notebook', 'notebook'),
    'review': ('chart-line', 'chart-line-up'),
    'prev': ('chevron-left', 'caret-left'),
    'fwd': ('chevron-right', 'caret-right'),
    'keyboard': ('keyboard', 'keyboard'),
    'launcher': ('layout-grid', 'squares-four'),
    'search': ('search', 'magnifying-glass'),
    'battery': ('battery-3', 'battery-high'),
    'clock': ('clock', 'clock'),
    # Header items drawn as icons (15 Dec 2026): Wi-Fi connected, on but not connected, off;
    # Bluetooth on, off.
    'wifi': ('wifi', 'wifi-high'),
    'wifinone': ('wifi-0', 'wifi-none'),
    'wifioff': ('wifi-off', 'wifi-slash'),
    'bluetooth': ('bluetooth', 'bluetooth'),
    'bluetoothoff': ('bluetooth-off', 'bluetooth-slash'),
    # Indicators (23 Dec 2026): the icons the header and status widgets draw.
    'alarm': ('alarm', 'alarm'),
    'inbox': ('inbox', 'tray'),
    'charging': ('battery-charging', 'battery-charging'),
    'current': ('activity', 'pulse'),
    'temperature': ('temperature', 'thermometer'),
    'voltage': ('bolt', 'lightning'),
    'health': ('heart-rate-monitor', 'heartbeat'),
    'cycles': ('repeat', 'repeat'),
    'saver': ('battery-eco', 'leaf'),
    'wifi1': ('wifi-1', 'wifi-low'),
    'wifi2': ('wifi-2', 'wifi-medium'),
    'speed': ('gauge', 'gauge'),
    'vpn': ('shield-lock', 'lock-key'),
    'metered': ('coin', 'coins'),
    'datasaver': ('cloud-down', 'cloud-arrow-down'),
    'airplane': ('plane', 'airplane'),
    'network': ('network', 'network'),
    'btconnected': ('bluetooth-connected', 'bluetooth-connected'),
    'dnd': ('moon', 'moon'),
    'ringer': ('bell-ringing', 'bell-ringing'),
    'ringeroff': ('bell-off', 'bell-slash'),
    'vibrate': ('device-mobile-vibration', 'vibrate'),
    'volume': ('volume', 'speaker-high'),
    'volumeoff': ('volume-off', 'speaker-x'),
    'headphones': ('headphones', 'headphones'),
    'rotationlock': ('rotate-clockwise', 'arrow-clockwise'),
    'timeout': ('hourglass', 'hourglass'),
    'storage': ('database', 'database'),
    'memory': ('cpu', 'cpu'),
    'uptime': ('stopwatch', 'timer'),
    'location': ('map-pin', 'map-pin'),
    # Phosphor has no map-pin-simple-slash; gps-slash is the closest location-off shape.
    'locationoff': ('map-pin-off', 'gps-slash'),
    'debug': ('bug', 'bug'),
    'system': ('info-circle', 'info'),
    'bell': ('bell', 'bell'),
}

# A sample of the per-app override a user writes in ../yaml/config.yaml.
OVERRIDES = {'Terminal': ('terminal-2', 'terminal-window')}


def tabler_catalogue():
    data = json.load(open(TABLER + '/icons.json', encoding='utf-8'))
    return {n: [str(t).lower() for t in e.get('tags', [])] for n, e in data.items() if 'outline' in e.get('styles', {})}


def phosphor_catalogue():
    src = open(PHOSPHOR + '/dist/index.mjs', encoding='utf-8').read()
    out = {}
    for m in re.finditer(r'name:\s*"([a-z0-9-]+)",.*?tags:\s*\[(.*?)\]', src, re.S):
        out[m.group(1)] = [t.lower() for t in re.findall(r'"([^"]*)"', m.group(2)) if not t.startswith('*')]
    return out


def tabler_path(name):
    svg = open('%s/icons/outline/%s.svg' % (TABLER, name), encoding='utf-8').read()
    assert not re.search(r'<(circle|rect|line|polyline|polygon|ellipse)\b', svg), name
    ds = [d for d in re.findall(r'<path[^>]*?\sd="([^"]+)"', svg) if d != 'M0 0h24v24H0z']
    return ' '.join(ds)


def phosphor_path(name, weight):
    suffix = '' if weight == 'regular' else '-' + weight
    svg = open('%s/assets/%s/%s%s.svg' % (PHOSPHOR, weight, name, suffix), encoding='utf-8').read()
    assert not re.search(r'<(circle|rect|line|polyline|polygon|ellipse)\b', svg), (name, weight)
    assert 'opacity' not in svg, (name, weight)
    return ' '.join(re.findall(r'<path[^>]*?\sd="([^"]+)"', svg))


def match(label, cat, col):
    """Returns (icon name, how it was matched)."""
    key = label.lower()
    keys = [key] + ([key[:-1]] if key.endswith('s') else [])
    if label in OVERRIDES:
        return OVERRIDES[label][col], 'override'
    if ROLES.get(key, (None, None))[col]:
        return ROLES[key][col], 'role'
    for brand in ('brand-' + key, key + '-logo'):
        if brand in cat:
            return brand, 'brand'
    for k in keys:
        if k in cat:
            return k, 'name'
    ranked = []
    for name, tags in cat.items():
        if name.startswith('brand-') or name.endswith('-logo'):
            continue
        hits = [tags.index(k) for k in keys if k in tags]
        if hits:
            ranked.append((min(hits), name.count('-'), len(name), name))
    if ranked:
        return min(ranked)[3], 'tag'
    return None, 'none'


def entry(tname, pname):
    return {
        'tabler': tname, 'phosphor': pname,
        'd': {
            'tabler': tabler_path(tname),
            'phosphor': phosphor_path(pname, 'regular'),
            'phosphor-bold': phosphor_path(pname, 'bold'),
            'phosphor-fill': phosphor_path(pname, 'fill'),
        },
    }


tc, pc = tabler_catalogue(), phosphor_catalogue()
apps = []
for label in APPS:
    tname, tby = match(label, tc, 0)
    pname, pby = match(label, pc, 1)
    e = entry(tname, pname)
    e.update({'label': label, 'tablerBy': tby, 'phosphorBy': pby})
    apps.append(e)
    print('%-11s tabler %-22s %-8s phosphor %-18s %s' % (label, tname, tby, pname, pby))
chrome = {k: entry(*v) for k, v in CHROME.items()}
json.dump({
    'sources': {'tabler': '@tabler/icons ' + json.load(open(TABLER + '/package.json'))['version'] + ', MIT',
                'phosphor': '@phosphor-icons/core ' + json.load(open(PHOSPHOR + '/package.json'))['version'] + ', MIT'},
    'counts': {'tabler': len(tc), 'phosphor': len(pc)},
    'apps': apps, 'chrome': chrome,
}, open(OUT, 'w', encoding='utf-8'), indent=1)
print('tabler', len(tc), 'phosphor', len(pc))
