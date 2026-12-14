#!/usr/bin/env python3
"""Reduce a Google Fonts catalogue to the variable families, grouped by type, for the Fonts board.

    python3 -I font_catalogue.py <source> fonts_sample.json

<source> is one of:
  - a saved copy of https://fonts.google.com/metadata/fonts (the launcher reads this on the device).
    This path is written from the documented shape of that file and has NOT been run against a real copy,
    because the build machine could not reach the host. Check its output the first time it is used.
  - the data folder of the npm package google-font-metadata (api-response.json and variable-response.json).
    This is the path the committed fonts_sample.json was made with.

The output keeps counts for every type and axis, and the families of one type with their axes, which is all
the board draws.
"""
import collections
import json
import os
import sys

TYPES = [('sans-serif', 'Sans serif'), ('serif', 'Serif'), ('handwriting', 'Handwriting'), ('display', 'Display'),
         ('monospace', 'Monospace')]


def num(v):
    f = float(v)
    return int(f) if f == int(f) else f


def from_package(folder):
    api = json.load(open(os.path.join(folder, 'api-response.json')))
    var = json.load(open(os.path.join(folder, 'variable-response.json')))
    info = dict((f['family'], f) for f in api)
    out = []
    for f in var:
        a = info.get(f['family'])
        if not a:
            continue
        axes = [[t, num(x['min']), num(x['max']), num(x['default'])] for t, x in f['axes'].items()]
        out.append({'family': f['family'], 'type': a['category'], 'axes': axes, 'updated': a.get('lastModified', ''),
                    'subsets': a.get('subsets', [])})
    return out, len(api), max(a.get('lastModified', '') for a in api)


def from_google(path):
    text = open(path, encoding='utf-8').read()
    if text.startswith(")]}'"):          # the file can start with an anti-hijacking prefix
        text = text.split('\n', 1)[1]
    rows = json.loads(text)['familyMetadataList']
    out = []
    for f in rows:
        if not f.get('axes'):
            continue
        axes = [[x['tag'], num(x['min']), num(x['max']), num(x['defaultValue'])] for x in f['axes']]
        out.append({'family': f['family'], 'type': f.get('category', '').lower().replace(' ', '-'), 'axes': axes,
                    'updated': f.get('lastModified', ''), 'subsets': f.get('subsets', [])})
    return out, len(rows), max(f.get('lastModified', '') for f in rows)


def main(source, target, shown='sans-serif', per_page=33):
    fams, total, latest = from_package(source) if os.path.isdir(source) else from_google(source)
    by = collections.Counter(f['type'] for f in fams)
    tags = collections.Counter(t[0] for f in fams for t in f['axes'])
    custom = sum(1 for f in fams if any(t[0].isupper() for t in f['axes']))
    page = sorted((f for f in fams if f['type'] == shown), key=lambda f: (-len(f['axes']), f['family']))
    data = {
        'source': 'https://fonts.google.com/metadata/fonts',
        'made_from': 'npm google-font-metadata' if os.path.isdir(source) else 'metadata/fonts',
        'catalogue_updated': latest,
        'families': total,
        'variable': len(fams),
        'types': [[key, label, by.get(key, 0)] for key, label in TYPES],
        'axis_counts': dict(tags.most_common()),
        'custom_axis_families': custom,
        'shown_type': shown,
        'pages': -(-len(page) // per_page),
        'page': [{'family': f['family'], 'axes': f['axes'], 'updated': f['updated'], 'subsets': f['subsets']} for f in page[:per_page]],
    }
    json.dump(data, open(target, 'w'), indent=1, ensure_ascii=False)
    print('%d variable of %d families, %s' % (len(fams), total, ', '.join('%s %d' % (label, by.get(key, 0)) for key, label in TYPES)))


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
