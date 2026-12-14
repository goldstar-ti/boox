#!/usr/bin/env python3
"""Reduce a Google Fonts catalogue to the variable families, grouped by type, for the Fonts board.

    python3 -I font_catalogue.py <source> fonts_sample.json

<source> is one of:
  - a saved copy of https://fonts.google.com/metadata/fonts (the launcher reads this on the device).
    Checked against a copy dated 10 Dec 2026: 1,961 families, 567 of them with axes, and a registry of 56 axes.
    The committed fonts_sample.json was made from that copy.
  - the data folder of the npm package google-font-metadata (api-response.json and variable-response.json),
    for a machine that cannot reach fonts.google.com. It lags the catalogue and has no popularity or file size.

What the catalogue file holds, per family: family, displayName, category, stroke, classifications, size (bytes),
subsets, fonts (one key per static style, "400" or "400i"), axes (tag, min, max, defaultValue), designers,
lastModified, dateAdded, popularity, trending, defaultSort (ranks, 1 is first), colorCapabilities,
primaryScript, primaryLanguage, isNoto, isBrandFont, isOpenSource, androidFragment, languages.

Italic is NOT an axis in that file. A family has italics when a key of "fonts" ends in "i". The npm data lists
"ital" as an axis instead, so both readers move it into the same "italic" flag.

Which families are listed is set by RULES below, the same four settings as catalogue.min_axes, latin_only,
hide_colour and hide_symbols in yaml/type.yaml. With the owner's choices 96 of the 567 variable families stay.

The output keeps counts for every type and axis among the listed families, the registry entry of every axis in
use, and the families of one type with their axes, which is all the board draws.
"""
import collections
import json
import os
import sys

# min_axes 2 drops the 404 families that only have a weight axis. latin_only drops a family with no "latin" subset
# and one whose primaryScript is another script (the Noto and Anek families made for one script, which carry a
# basic Latin set as well).
RULES = {'min_axes': 2, 'latin_only': True, 'hide_colour': True, 'hide_symbols': True}

TYPES = [('sans-serif', 'Sans serif'), ('serif', 'Serif'), ('handwriting', 'Handwriting'), ('display', 'Display'),
         ('monospace', 'Monospace')]


def num(v):
    f = float(v)
    return int(f) if f == int(f) else f


LEAD = ['wght', 'wdth', 'opsz', 'slnt']


def ordered(axes):
    """The four common axes first, in the order people reach for them, then the rest by tag."""
    return sorted(axes, key=lambda a: (LEAD.index(a[0]) if a[0] in LEAD else len(LEAD), a[0]))


def from_package(folder):
    api = json.load(open(os.path.join(folder, 'api-response.json'), encoding='utf-8'))
    var = json.load(open(os.path.join(folder, 'variable-response.json'), encoding='utf-8'))
    info = dict((f['family'], f) for f in api)
    out = []
    for f in var:
        a = info.get(f['family'])
        if not a:
            continue
        axes = [[t, num(x['min']), num(x['max']), num(x['default'])] for t, x in f['axes'].items() if t != 'ital']
        if not axes:                       # italic was its only "axis"
            continue
        out.append({'family': f['family'], 'type': a['category'], 'axes': axes, 'italic': 'ital' in f['axes'],
                    'updated': a.get('lastModified', ''), 'subsets': a.get('subsets', []), 'rank': 0, 'bytes': 0,
                    'colour': False, 'symbols': False, 'script': ''})
    return out, len(api), max(a.get('lastModified', '') for a in api), {}


def from_google(path):
    text = open(path, encoding='utf-8').read()
    if text.startswith(")]}'"):          # some copies start with an anti-hijacking line
        text = text.split('\n', 1)[1]
    doc = json.loads(text)
    rows = doc['familyMetadataList']
    out = []
    for f in rows:
        if not f.get('axes'):
            continue
        axes = [[x['tag'], num(x['min']), num(x['max']), num(x['defaultValue'])] for x in f['axes']]
        out.append({'family': f['family'], 'type': f.get('category', '').lower().replace(' ', '-'), 'axes': axes,
                    'italic': any(k.endswith('i') for k in f.get('fonts', {})),
                    'updated': f.get('lastModified', ''), 'subsets': [s for s in f.get('subsets', []) if s != 'menu'],
                    'rank': f.get('popularity', 0), 'bytes': f.get('size', 0),
                    'colour': bool(f.get('colorCapabilities')), 'symbols': 'Symbols' in f.get('classifications', []),
                    'script': f.get('primaryScript') or ''})
    # precision is a power of ten: 0 moves in ones, -1 in tenths, -2 in hundredths
    registry = dict((a['tag'], [a['displayName'], num(a['min']), num(a['max']), num(a['defaultValue']), a.get('precision', 0)])
                    for a in doc.get('axisRegistry', []))
    return out, len(rows), max(f.get('lastModified', '') for f in rows), registry


def listed(f, rules):
    if len(f['axes']) < rules['min_axes']:
        return False
    if rules['latin_only'] and ('latin' not in f['subsets'] or f['script'] not in ('', 'Latn')):
        return False
    if rules['hide_colour'] and f['colour']:
        return False
    return not (rules['hide_symbols'] and f['symbols'])


def main(source, target, shown='sans-serif', per_page=33, rules=RULES):
    every, total, latest, registry = from_package(source) if os.path.isdir(source) else from_google(source)
    fams = [f for f in every if listed(f, rules)]
    by = collections.Counter(f['type'] for f in fams)
    tags = collections.Counter(t[0] for f in fams for t in f['axes'])
    # most axes first, then the catalogue's own popularity rank, then the name
    page = sorted((f for f in fams if f['type'] == shown), key=lambda f: (-len(f['axes']), f['rank'] or 9999, f['family']))
    data = {
        'source': 'https://fonts.google.com/metadata/fonts',
        'made_from': 'npm google-font-metadata' if os.path.isdir(source) else 'metadata/fonts',
        'catalogue_updated': latest,
        'rules': rules,
        'families': total,
        'variable': len(every),
        'weight_only_families': sum(1 for f in every if [t[0] for t in f['axes']] == ['wght']),
        'two_or_more_axes': sum(1 for f in every if len(f['axes']) > 1),
        'listed': len(fams),
        # everything below counts the listed families only
        'types': [[key, label, by.get(key, 0)] for key, label in TYPES],
        'axis_counts': dict(tags.most_common()),
        'three_or_more_axes': sum(1 for f in fams if len(f['axes']) > 2),
        'custom_axis_families': sum(1 for f in fams if any(t[0].isupper() for t in f['axes'])),
        'axis_registry': dict((t, registry[t]) for t in tags if t in registry),
        'shown_type': shown,
        'pages': -(-len(page) // per_page),
        'page': [{'family': f['family'], 'axes': ordered(f['axes']), 'updated': f['updated'],
                  'subsets': f['subsets'], 'rank': f['rank'], 'bytes': f['bytes']} for f in page[:per_page]],
        'by_type': dict((key, sorted(f['family'] for f in fams if f['type'] == key)) for key, label in TYPES),
    }
    json.dump(data, open(target, 'w', encoding='utf-8'), indent=1, ensure_ascii=False)
    print('%d listed of %d variable of %d families, %s' % (len(fams), len(every), total,
                                                           ', '.join('%s %d' % (label, by.get(key, 0)) for key, label in TYPES)))


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
