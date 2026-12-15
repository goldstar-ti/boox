"""Builds every artboard of the Boox launcher canvas. Each output file is self-contained.

Usage:
  python3 build_boards.py <project dir>

Reads icons.json (written by match_icons.py) from this folder and writes the ten
.dc.html artboards into <project dir>. Edit the markup here, not in the output.
"""
import json
import os
import re
import sys

OUT = sys.argv[1]
HERE = os.path.dirname(os.path.abspath(__file__))
ICONS = json.load(open(os.path.join(HERE, 'icons.json'), encoding='utf-8'))
SETS = ['tabler', 'phosphor', 'phosphor-bold', 'phosphor-fill']
SET_NAMES = ['Tabler', 'Phosphor', 'Phosphor bold', 'Phosphor fill']

FAMILIES = ['Oswald', 'Inter Tight', 'Bebas Neue', 'Roboto Flex', 'Bricolage Grotesque', 'Antonio', 'League Gothic',
            'Big Shoulders', 'Anybody', 'Sofia Sans Condensed', 'Instrument Sans', 'Hanken Grotesk', 'Schibsted Grotesk',
            'Public Sans', 'Work Sans', 'Atkinson Hyperlegible Next', 'Geist', 'JetBrains Mono', 'Recursive', 'Literata',
            'Roboto Serif']
FONT = ('<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Inter+Tight:wght@100..900'
        '&amp;family=Oswald:wght@200..700&amp;family=Bebas+Neue'
        '&amp;family=Roboto+Flex:opsz,wdth,wght,GRAD@8..144,25..151,100..1000,-200..150'
        '&amp;family=Bricolage+Grotesque:opsz,wdth,wght@12..96,75..100,200..800&amp;family=Antonio:wght@100..700'
        '&amp;family=League+Gothic:wdth@75..100&amp;family=Big+Shoulders:opsz,wght@10..72,100..900'
        '&amp;family=Anybody:wdth,wght@50..150,100..900&amp;family=Sofia+Sans+Condensed:wght@1..1000'
        '&amp;family=Instrument+Sans:wdth,wght@75..100,400..700&amp;family=Hanken+Grotesk:wght@100..900'
        '&amp;family=Schibsted+Grotesk:wght@400..900&amp;family=Public+Sans:wght@100..900&amp;family=Work+Sans:wght@100..900'
        '&amp;family=Atkinson+Hyperlegible+Next:wght@200..800&amp;family=Geist:wght@100..900'
        '&amp;family=JetBrains+Mono:wght@100..800&amp;family=Recursive:slnt,wght,CASL,CRSV,MONO@-15..0,300..1000,0..1,0..1,0..1'
        '&amp;family=Literata:opsz,wght@7..72,200..900&amp;family=Roboto+Serif:opsz,wdth,wght,GRAD@8..144,50..150,100..900,-50..100'
        '&amp;display=swap">')

P_DISPLAY = {'editor': 'enum', 'default': 'Oswald', 'section': 'Type', 'options': FAMILIES}
P_TEXT = {'editor': 'enum', 'default': 'Inter Tight', 'section': 'Type', 'options': ['Inter Tight', 'Oswald'] + FAMILIES[2:]}
P_TSCALE = {'editor': 'range', 'default': 1, 'min': 0.8, 'max': 1.5, 'step': 0.05, 'section': 'Size'}
P_RULE = {'editor': 'int', 'default': 2, 'min': 2, 'max': 6, 'unit': 'px', 'section': 'Size'}
P_STROKE = {'editor': 'range', 'default': 2, 'min': 1, 'max': 2.5, 'step': 0.25, 'section': 'Icons'}
PROPS = {
    'display': P_DISPLAY, 'text': P_TEXT,
    'textScale': P_TSCALE,
    'chromeScale': {'editor': 'range', 'default': 1, 'min': 0.8, 'max': 1.5, 'step': 0.05, 'section': 'Size'},
    'rule': P_RULE,
    'icons': {'editor': 'enum', 'default': 'Icon and word', 'options': ['Icon and word', 'Icon', 'Word', 'Monogram and word'], 'section': 'Icons'},
    'iconSet': {'editor': 'enum', 'default': 'Tabler', 'options': SET_NAMES, 'section': 'Icons'},
    'iconStroke': P_STROKE,
    'accent': {'editor': 'color', 'default': '#000000', 'options': ['#000000', '#B3261E', '#1F4E9C'], 'section': 'Look'},
    'hand': {'editor': 'enum', 'default': 'Right', 'options': ['Right', 'Left'], 'section': 'Look'},
    'status': {'editor': 'boolean', 'default': True, 'section': 'Look'},
}

CSS = '''body{margin:0}
[data-lx]{--t:1;--c:1;--rule:2px;--accent:#000;--display:Oswald,sans-serif;--text:Inter Tight,sans-serif;--ifill:none;--istroke:currentColor;--isw:2;--isc:1}
[data-lx],[data-lx] *{box-sizing:border-box}
[data-lx] button,[data-lx] input{font:inherit;color:inherit;background:none;border:0;border-radius:0;margin:0;padding:0}
[data-lx] button{cursor:pointer;text-align:left}
[data-lx] input{outline:0}
[data-lx] input::placeholder{color:#000;opacity:1}
[data-lx] svg{display:block;flex:none;fill:none;stroke:currentColor;stroke-width:2;stroke-linecap:square}
[data-lx] svg.ic{fill:var(--ifill);stroke:var(--istroke);stroke-width:var(--isw);stroke-linecap:round;stroke-linejoin:round}
[data-lx] svg.ic path{transform:scale(var(--isc));transform-origin:0 0}
[data-lx] ul{list-style:none;margin:0;padding:0}
[data-lx] .lbl{margin:0;font:600 calc(13px*var(--t))/1 var(--display);letter-spacing:.08em;text-transform:uppercase}
[data-lx] .rb{height:calc(60px*var(--c));display:flex;flex-direction:column;align-items:center;justify-content:center;gap:5px;border-bottom:var(--rule) solid #000;font:600 calc(10px*var(--t))/1 var(--display);letter-spacing:.06em;text-transform:uppercase}
[data-lx] .rb svg{width:calc(22px*var(--c));height:calc(22px*var(--c))}
[data-lx] .seg{height:calc(28px*var(--c));padding:0 10px;border:var(--rule) solid #000;font:600 calc(12px*var(--t))/1 var(--text)}
[data-lx] .tab{height:calc(24px*var(--c));padding:0 8px;border:var(--rule) solid #fff;font:600 calc(11px*var(--t))/1 var(--text);letter-spacing:0;text-transform:none}
[data-lx] .wg{display:flex;flex-direction:column;min-height:0;border:var(--rule) solid #000}
[data-lx] .wh{margin:0;flex:none;height:calc(24px*var(--c));padding:0 8px;display:flex;align-items:center;justify-content:space-between;gap:8px;background:#000;color:#fff;font:600 calc(12px*var(--t))/1 var(--display);letter-spacing:.08em;text-transform:uppercase}
[data-lx] .row{flex:1;min-height:calc(30px*var(--c));display:flex;align-items:center;gap:9px;padding:0 8px;border-top:var(--rule) solid #000}
[data-lx] .arow{flex:1;min-height:calc(30px*var(--c));display:flex;align-items:center;gap:10px;padding:0 6px;border-bottom:var(--rule) solid #000}
[data-lx] .noend .arow:last-child{border-bottom:0}
[data-lx] .cut{min-width:0;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
[data-lx] .vh{position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}
[data-lx] a{color:#000}'''


def ic(key, size=None):
    """A chrome icon. Its path comes from the set chosen in Tweaks."""
    style = '' if size is None else ' style="width: %dpx; height: %dpx"' % (size, size)
    return '<svg class="ic" viewBox="0 0 24 24" aria-hidden="true"%s><path d="{{ g.%s }}"></path></svg>' % (style, key)


def rb(label, glyph, extra=''):
    return '<button class="rb"%s>%s%s</button>' % (extra, ic(glyph), label)


def rail(middle, pages, w=62, note='New note'):
    # w is the rail width. note is the word under the plus on the accent button.
    return '\n'.join([
        '<nav aria-label="Launcher" style="flex: none; width: calc(%dpx * var(--c)); display: flex; flex-direction: column; border-left: {{ railL }}; border-right: {{ railR }}">' % w,
        rb('Tune', 'tune'), rb('Light', 'light'), rb('Regal', 'regal'), rb('Clean', 'clean'),
        '<div style="flex: 1; border-bottom: var(--rule) solid #000"></div>',
        middle,
        rb('Back', 'back', ' aria-label="Previous page"'),
        '<p style="margin: 0; padding: 8px 0; text-align: center; border-bottom: var(--rule) solid #000; font: 600 calc(13px * var(--t))/1 var(--display); letter-spacing: .06em">%s</p>' % pages,
        rb('Next', 'next', ' aria-label="Next page"'),
        rb(note, 'new', ('' if note == 'New note' else ' aria-label="New note"') + ' style="height: calc(84px * var(--c)); border-bottom: 0; background: var(--accent); color: #fff"'),
        '</nav>'])


ON = ' aria-pressed="true" style="background: #000; color: #fff"'
RAIL_A = '\n'.join([rb('Files', 'files'), rb('Mux', 'mux'), rb('Apps', 'apps')])
RAIL_B = '\n'.join([rb('Files', 'files'), rb('Split', 'split', ON), rb('Apps', 'apps')])
RAIL_B_ROWS = '\n'.join([rb('Files', 'files'), rb('Split', 'splitrows', ON), rb('Apps', 'apps')])
RAIL_C = '\n'.join([rb('Home', 'home', ON), rb('Today', 'today'), rb('Plan', 'plan'), rb('Diary', 'diary'), rb('Review', 'review')])

# Time and battery, drawn by the launcher in its own header. Hidden by the Status tweak.
# Concept C: the two-line block (page name and date) and the status block share one height, PAIR,
# which matches the x-height of the lowercase wordmark beside them.
# Digits are sized so their ink runs from the cap top of line one to the baseline of line two
# (Oswald cap height 0.83em, Inter Tight 0.74em), and both blocks drop 3 px to sit on the heading's baseline.
PAIR = 'height: calc(32px * var(--t)); margin-bottom: calc(-3px * var(--t))'
TWO_LINE = '<p style="margin: 0; ' + PAIR + '; white-space: nowrap; font: 500 calc(13px * var(--t))/calc(16px * var(--t)) var(--text)">%s<br>%s</p>'
BATT_IC = ic('battery').replace('aria-hidden="true"', 'aria-hidden="true" style="width: calc(22px * var(--t)); height: calc(22px * var(--t))"')
STATUS = '''<sc-if value="{{ showStatus }}" hint-placeholder-val="{{ true }}">
<div style="display: flex; align-items: baseline; gap: 10px; ''' + PAIR + '''; padding-left: 14px; border-left: var(--rule) solid #000; white-space: nowrap">
<time datetime="08:14" style="font: 600 calc(31px * var(--t))/0.95 var(--display); font-variant-numeric: tabular-nums">08:14</time>
<p style="margin: 0; display: flex; align-items: center; gap: 6px; font: 600 calc(13px * var(--t))/1 var(--display); letter-spacing: .04em">''' + BATT_IC + '''<span class="vh">Battery</span>82%</p>
</div>
</sc-if>'''

# The date header of A and B. Every part is as tall as the date: the three-line block (week, day of year, year)
# and the status stack, which has the time on its first row and the battery on its second.
# Ink runs from the date's cap top to its baseline, 42.25 px at scale 1 (Oswald capitals are 0.8125em, of 52 px).
# Three lines of 16.35 px with Inter Tight's 0.735em capitals cover the same span, and so do 31 px digits
# over a 13 px battery row. TALL is the box both blocks share. It drops 2.55 px so the last line sits on the
# date's baseline. All of these were measured in the render with Oswald and Inter Tight, the default pair.
TALL = 'height: calc(49.05px * var(--t)); margin-bottom: calc(-2.55px * var(--t))'
THREE_LINE = '<p style="margin: 0; ' + TALL + '; white-space: nowrap; font: 500 calc(13px * var(--t))/calc(16.35px * var(--t)) var(--text)">%s<br>%s<br>%s</p>'
STATUS_STACK = '''<sc-if value="{{ showStatus }}" hint-placeholder-val="{{ true }}">
<div style="display: flex; flex-direction: column; justify-content: space-between; ''' + TALL + '''; padding-left: 14px; border-left: var(--rule) solid #000; white-space: nowrap">
<time datetime="08:14" style="font: 600 calc(31px * var(--t))/0.98 var(--display); font-variant-numeric: tabular-nums">08:14</time>
<p style="margin: 0 0 calc(2.35px * var(--t)); height: calc(13px * var(--t)); display: flex; align-items: center; gap: 6px; font: 600 calc(13px * var(--t))/1 var(--display); letter-spacing: .04em">''' + BATT_IC + '''<span class="vh">Battery</span>82%</p>
</div>
</sc-if>'''

HEAD_BASE = 'padding-bottom: calc(8px * var(--c)); border-bottom: calc(var(--rule) * 2) solid #000'


def date_head(ph, grid=None):
    # grid = (columns, column gap, inset): the body's grid, and the left padding plus border of its right-hand panel.
    if grid:
        cols, gap, inset = grid
        head = '<header style="display: grid; grid-template-columns: %s; gap: 0 %s; align-items: end; %s">' % (cols, gap, HEAD_BASE)
        field = 'margin-left: %s; min-width: 0' % inset
    else:
        head = '<header style="display: flex; align-items: flex-end; justify-content: space-between; gap: 16px; %s">' % HEAD_BASE
        # Width is set with `width`, not flex-basis, so resizing the field in the canvas editor takes effect.
        field = 'flex: 0 1 auto; width: 330px; min-width: 0'
    return '\n'.join([
        head,
        '<div style="display: flex; align-items: flex-end; gap: 14px; min-width: 0">',
        '<h1 style="margin: 0; white-space: nowrap; font: 600 calc(52px * var(--t))/0.9 var(--display); text-transform: uppercase">Sun 13 Dec</h1>',
        THREE_LINE % ('Week 50', 'Day 347', '2026'),
        STATUS_STACK,
        '</div>',
        '<label style="%s; display: flex; align-items: center; gap: 8px; height: calc(36px * var(--c)); padding: 0 10px; border: var(--rule) solid #000">' % field,
        ic('search', 18),
        '<span class="vh">Search</span>',
        '<input type="search" placeholder="%s" style="flex: 1; min-width: 0">' % ph,
        '</label>',
        '</header>'])


# Concept C header. Mux is the home screen, so the header carries two fields side by side:
# a search over notebooks and apps (the device side) and the Mux quick add (the GTD capture).
HEAD_OPEN = ('<header style="display: flex; @DIR@; gap: @GAP@; padding-bottom: calc(8px * var(--c)); '
             'border-bottom: calc(var(--rule) * 2) solid #000">')
MUX_ID = '''<div style="display: flex; align-items: flex-end; gap: 14px">
<h1 style="margin: 0; font: 700 calc(52px * var(--t))/0.9 var(--display)">mu<span style="color: var(--accent)">x</span></h1>
''' + (TWO_LINE % ('Home canvas', 'Sun 13 Dec, week 50')) + '''
''' + STATUS + '''
</div>'''
FIELD = ('<label style="flex: @FLEX@; min-width: 0; display: flex; align-items: center; gap: 8px; '
         'height: calc(36px * var(--c)); padding: 0 10px; border: var(--rule) solid #000">')
MUX_SEARCH = FIELD + '''
''' + ic('search', 18) + '''
<span class="vh">Search</span>
<input type="search" placeholder="Search notebooks and apps" style="flex: 1; min-width: 0">
</label>'''
MUX_QUICK_FIELD = FIELD + '''
''' + ic('new', 18) + '''
<span class="vh">Quick add</span>
<input type="text" placeholder="Add a task, note or event" style="flex: 1; min-width: 0">
</label>'''
# @GROW@ is empty where a button keeps its own width, and a flex rule where the group fills a column.
MUX_ADD = '<button class="seg" style="@GROW@height: calc(36px * var(--c)); background: #000; color: #fff">Add</button>'
MUX_QUICK = MUX_QUICK_FIELD + '\n' + MUX_ADD.replace('@GROW@', '')
MUX_TOOLS_RAW = '''<button class="seg" style="@GROW@height: calc(36px * var(--c)); white-space: nowrap; font-variant-numeric: tabular-nums">Timer 00:42</button>
<button class="seg" style="@GROW@height: calc(36px * var(--c)); white-space: nowrap">Edit canvas</button>'''
MUX_TOOLS = MUX_TOOLS_RAW.replace('@GROW@', '')


def mux_head(rows, grid=None):
    if rows == 1:
        # Landscape. One line, laid on the body's three columns (grid = columns, column gap), so each part
        # lines up with what sits under it: the search ends on the right edge of Notebooks, the add field
        # is as wide as the Day column, and the buttons together are as wide as the Tasks column.
        cols, gap = grid
        grow = 'flex: 1 1 auto; min-width: 0; padding: 0 4px; text-align: center; '
        return '\n'.join([
            '<header style="display: grid; grid-template-columns: %s; gap: 0 %s; align-items: end; %s">' % (cols, gap, HEAD_BASE),
            '<div style="display: flex; align-items: flex-end; justify-content: space-between; gap: 16px; min-width: 0">',
            MUX_ID,
            MUX_SEARCH.replace('@FLEX@', '1 1 0; max-width: 260px'),
            '</div>',
            MUX_QUICK_FIELD.replace('@FLEX@', '0 1 auto'),
            '<div style="display: flex; align-items: center; gap: 6px; min-width: 0">',
            MUX_ADD.replace('@GROW@', grow),
            MUX_TOOLS_RAW.replace('@GROW@', grow),
            '</div>', '</header>'])
    # Portrait. The two fields take a line of their own under the title line. That line sits on the body's
    # columns: the search is as wide as the Notebooks column, and the add field with its button spans the
    # Mux columns.
    cols, gap = grid
    return '\n'.join([
        HEAD_OPEN.replace('@DIR@', 'flex-direction: column').replace('@GAP@', 'calc(8px * var(--c))'),
        '<div style="display: flex; align-items: flex-end; justify-content: space-between; gap: 16px">',
        MUX_ID,
        '<div style="display: flex; align-items: center; gap: 6px">', MUX_TOOLS, '</div>',
        '</div>',
        '<div style="display: grid; grid-template-columns: %s; gap: 0 %s; align-items: center">' % (cols, gap),
        MUX_SEARCH.replace('@FLEX@', '0 1 auto'),
        '<div style="grid-column: 2 / -1; display: flex; align-items: center; gap: 6px; min-width: 0">',
        MUX_QUICK.replace('@FLEX@', '1 1 0'),
        '</div>',
        '</div>', '</header>'])


THUMB = '''<sc-for list="{{ books }}" as="b" hint-placeholder-count="@N@">
<button aria-label="{{ b.title }}" style="display: flex; flex-direction: column; gap: 4px; min-width: 0">
<span style="position: relative; flex: 1; min-height: @MIN@px; width: 100%; border: var(--rule) solid #000"><svg viewBox="0 0 60 80" preserveAspectRatio="none" aria-hidden="true" style="position: absolute; inset: 0; width: 100%; height: 100%; stroke-width: 1.4"><path d="{{ b.ink }}" vector-effect="non-scaling-stroke"></path></svg></span>
<span class="cut" style="width: 100%; font: 600 calc(12px * var(--t))/1.2 var(--text)">{{ b.title }}</span>
<span class="cut" style="width: 100%; font: 400 calc(11px * var(--t))/1.2 var(--text)">{{ b.meta }}</span>
</button>
</sc-for>'''

APP = '''<sc-for list="{{ apps }}" as="a" hint-placeholder-count="@N@">
<button aria-label="{{ a.label }}" style="display: flex; align-items: center; gap: 7px; min-width: 0; padding: 0 2px; @EDGE@: var(--rule) solid #000">
<sc-if value="{{ showGlyph }}" hint-placeholder-val="{{ true }}"><svg class="ic" viewBox="0 0 24 24" aria-hidden="true" style="width: calc(20px * var(--c)); height: calc(20px * var(--c))"><path d="{{ a.d }}"></path></svg></sc-if>
<sc-if value="{{ showMono }}" hint-placeholder-val="{{ false }}"><span style="flex: none; width: calc(22px * var(--c)); background: #000; color: #fff; font: 700 calc(11px * var(--t))/calc(22px * var(--c)) var(--display); text-align: center">{{ a.mono }}</span></sc-if>
<sc-if value="{{ showWord }}" hint-placeholder-val="{{ true }}"><span class="cut" style="font: 500 calc(13px * var(--t))/1.1 var(--text)">{{ a.label }}</span></sc-if>
</button>
</sc-for>'''


def thumbs(n, min_h):
    return THUMB.replace('@N@', str(n)).replace('@MIN@', str(min_h))


def app_cells(n, edge):
    return APP.replace('@N@', str(n)).replace('@EDGE@', edge)


NB_PAGER = '''<div style="display: flex; align-items: center; gap: 8px">
<button class="seg" aria-label="Previous notebooks" style="padding: 0 6px">%s</button>
<span style="font: 600 calc(13px * var(--t))/1 var(--display); letter-spacing: .06em">%s</span>
<button class="seg" aria-label="Next notebooks" style="padding: 0 6px">%s</button>
</div>'''


def notebooks_narrow(cols, n, min_h, flex='10 1 auto', pages='1 / 3'):
    """The open notebooks section for a narrow column: title and pager on one line, the tabs on the next."""
    grow = 'flex: 1 1 0; min-width: 0; padding: 0 4px; text-align: center'
    return '''<section style="flex: %s; min-height: 0; display: flex; flex-direction: column; gap: calc(8px * var(--c))">
<div style="display: flex; align-items: center; justify-content: space-between; gap: 12px">
<h2 class="lbl" style="font-size: calc(16px * var(--t))">Notebooks</h2>
%s
</div>
<div style="display: flex; gap: 6px">
<button class="seg" aria-pressed="true" style="%s; background: #000; color: #fff">Recent</button>
<button class="seg" style="%s">Pinned</button>
<button class="seg" style="%s">Folders</button>
</div>
<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: repeat(%d, minmax(0, 1fr)); grid-auto-rows: minmax(0, 1fr); gap: calc(10px * var(--c)) 12px">
%s
</div>
</section>''' % (flex, NB_PAGER % (ic('prev', 16), pages, ic('fwd', 16)), grow, grow, grow, cols, thumbs(n, min_h))


def notebooks_open(cols, n, min_h, flex='10 1 auto'):
    """The open (unboxed) notebooks section of concepts A and B."""
    return '''<section style="flex: %s; min-height: 0; display: flex; flex-direction: column; gap: calc(8px * var(--c))">
<div style="display: flex; align-items: center; justify-content: space-between; gap: 12px">
<h2 class="lbl" style="font-size: calc(16px * var(--t))">Notebooks</h2>
<div style="display: flex; gap: 6px">
<button class="seg" aria-pressed="true" style="background: #000; color: #fff">Recent</button>
<button class="seg">Pinned</button>
<button class="seg">Folders</button>
</div>
<div style="display: flex; align-items: center; gap: 8px">
<button class="seg" aria-label="Previous notebooks" style="padding: 0 6px">%s</button>
<span style="font: 600 calc(13px * var(--t))/1 var(--display); letter-spacing: .06em">1 / 3</span>
<button class="seg" aria-label="Next notebooks" style="padding: 0 6px">%s</button>
</div>
</div>
<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: repeat(%d, minmax(0, 1fr)); grid-auto-rows: minmax(0, 1fr); gap: calc(10px * var(--c)) 12px">
%s
</div>
</section>''' % (flex, ic('prev', 16), ic('fwd', 16), cols, thumbs(n, min_h))


def apps_open(cols, n, ruled):
    """The open pinned-apps band of concepts A and B."""
    top = ' padding-top: calc(10px * var(--c)); border-top: calc(var(--rule) * 2) solid #000' if ruled else ''
    return '''<section style="flex: 0.5 1 auto; min-height: 0; display: flex; flex-direction: column; gap: calc(6px * var(--c));%s">
<div style="display: flex; align-items: baseline; justify-content: space-between">
<h2 class="lbl" style="font-size: calc(16px * var(--t))">Pinned apps</h2>
<a href="#all-apps" style="font: 600 calc(12px * var(--t))/1 var(--text)">All apps</a>
</div>
<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: repeat(%d, minmax(0, 1fr)); grid-auto-rows: minmax(calc(32px * var(--c)), 1fr); gap: 0 10px; border-top: var(--rule) solid #000">
%s
</div>
</section>''' % (top, cols, app_cells(n, 'border-bottom'))


def apps_column(n, pad=0):
    """Pinned apps as a column of their own. The list needs no title, so the All apps button heads the column,
    level with the Notebooks title line. pad: px of clear space on each side."""
    return '''<section aria-label="Pinned apps" style="min-width: 0; min-height: 0; padding: 0 %dpx; display: flex; flex-direction: column; gap: calc(8px * var(--c))">
<button class="seg" style="padding: 0 4px; text-align: center">All apps</button>
<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: minmax(0, 1fr); grid-auto-rows: minmax(calc(32px * var(--c)), 1fr); border-top: var(--rule) solid #000">
%s
</div>
</section>''' % (pad, app_cells(n, 'border-bottom'))


def mux_head_wide(grid, span):
    """One-line Mux header on a body of span + 3 columns. The wordmark block spans the first `span` columns
    (the device columns). Search, the add field and the buttons each sit over one Mux column."""
    cols, gap = grid
    grow = 'flex: 1 1 auto; min-width: 0; padding: 0 4px; text-align: center; '
    return '\n'.join([
        '<header style="display: grid; grid-template-columns: %s; gap: 0 %s; align-items: end; %s">' % (cols, gap, HEAD_BASE),
        '<div style="grid-column: 1 / %d; display: flex; min-width: 0">' % (span + 1),
        MUX_ID,
        '</div>',
        MUX_SEARCH.replace('@FLEX@', '0 1 auto'),
        MUX_QUICK_FIELD.replace('@FLEX@', '0 1 auto'),
        '<div style="display: flex; align-items: center; gap: 6px; min-width: 0">',
        MUX_ADD.replace('@GROW@', grow),
        MUX_TOOLS_RAW.replace('@GROW@', grow),
        '</div>', '</header>'])


# Widgets, as Mux draws them: a boxed panel under an inverted title strip.
def w_day(n, h):
    return '''<section class="wg" style="flex: %d 1 auto">
<%s class="wh">Day <span>Sun 13 Dec</span></%s>
<sc-for list="{{ day }}" as="d" hint-placeholder-count="%d">
<div class="row" style="background: {{ d.bg }}; color: {{ d.fg }}; border-top-color: {{ d.edge }}"><span style="width: 40px; font: 600 calc(14px * var(--t))/1 var(--display); font-variant-numeric: tabular-nums">{{ d.time }}</span><span class="cut" style="flex: 1">{{ d.title }}</span><span style="font-size: calc(11px * var(--t))">{{ d.note }}</span></div>
</sc-for>
</section>''' % (n, h, h, n)


def w_tasks(n, h):
    return '''<section class="wg" style="flex: %d 1 auto">
<%s class="wh">Tasks <span>{{ tasksCount }}</span></%s>
<sc-for list="{{ tasks }}" as="k" hint-placeholder-count="%d">
<div class="row"><button aria-label="Mark done" style="flex: none; width: calc(16px * var(--c)); height: calc(16px * var(--c)); border: var(--rule) solid #000"></button><span class="cut" style="flex: 1">{{ k.title }}</span><span style="font: 600 calc(10px * var(--t))/1 var(--display); letter-spacing: .08em; text-transform: uppercase">{{ k.tag }}</span></div>
</sc-for>
</section>''' % (n, h, h, n)


def w_inbox(n, h):
    return '''<section class="wg" style="flex: %d 1 auto">
<%s class="wh">Inbox <span>6</span></%s>
<div class="row" style="gap: 6px; padding: 0 0 0 8px"><label style="flex: 1; min-width: 0; display: flex"><span class="vh">Capture to Inbox</span><input type="text" placeholder="Capture" style="flex: 1; min-width: 0"></label><button style="align-self: stretch; padding: 0 10px; background: #000; color: #fff; font: 600 calc(12px * var(--t))/1 var(--text)">Send</button></div>
<sc-for list="{{ inbox }}" as="n" hint-placeholder-count="%d">
<div class="row"><span class="cut" style="flex: 1">{{ n.title }}</span></div>
</sc-for>
</section>''' % (n, h, h, n - 1)


def w_pair(title, key, n, h):
    return '''<section class="wg" style="flex: %d 1 auto">
<%s class="wh">%s</%s>
<sc-for list="{{ %s }}" as="r" hint-placeholder-count="%d">
<div class="row"><span class="cut" style="flex: 1">{{ r.title }}</span><span style="font-size: calc(11px * var(--t))">{{ r.note }}</span></div>
</sc-for>
</section>''' % (n, h, title, h, key, n)


COL = '<div style="display: flex; flex-direction: column; gap: calc(10px * var(--c)); min-width: 0; min-height: 0">\n%s\n</div>'

MONO = {'Notes': 'No', 'Reader': 'Re', 'Library': 'Li', 'Browser': 'Br', 'Mail': 'Ml', 'Calendar': 'Ca', 'Files': 'Fi',
        'Terminal': 'Te', 'Code': 'Co', 'Docs': 'Do', 'Music': 'Mu', 'Maps': 'Mp', 'Calculator': 'Cc', 'Camera': 'Cm',
        'Clock': 'Ck', 'Settings': 'Se', 'Gallery': 'Ga', 'Recorder': 'Rc', 'Dictionary': 'Di', 'Store': 'St'}


def icon_data(body):
    """The icon paths one board needs: [Tabler, Phosphor, Phosphor bold, Phosphor fill] per icon."""
    keys = sorted(set(re.findall(r'\{\{ g\.(\w+) \}\}', body)))
    return {
        'chrome': {k: [ICONS['chrome'][k]['d'][s] for s in SETS] for k in keys},
        'apps': [[a['label'], MONO[a['label']], [a['d'][s] for s in SETS]] for a in ICONS['apps']],
    }


LOGIC = r'''class Component extends DCLogic {
  icons() {
    // Paths from Tabler Icons and Phosphor Icons, both MIT. Order: Tabler, Phosphor, Phosphor bold, Phosphor fill.
    if (!this.icData) this.icData = @IC@;
    return this.icData;
  }
  setIndex() {
    return Math.max(0, ['Tabler', 'Phosphor', 'Phosphor bold', 'Phosphor fill'].indexOf(this.props.iconSet ?? 'Tabler'));
  }
  vars() {
    const p = this.props;
    const stroked = this.setIndex() === 0;
    return {
      '--t': String(p.textScale ?? 1),
      '--c': String(p.chromeScale ?? 1),
      '--rule': (p.rule ?? 2) + 'px',
      '--accent': p.accent ?? '#000000',
      '--display': (p.display ?? 'Oswald') + ', sans-serif',
      '--text': (p.text ?? 'Inter Tight') + ', sans-serif',
      '--ifill': stroked ? 'none' : 'currentColor',
      '--istroke': stroked ? 'currentColor' : 'none',
      '--isw': String(p.iconStroke ?? 2),
      '--isc': stroked ? '1' : '0.09375'
    };
  }
  apply() {
    const el = this.root || document.querySelector('[data-lx="@ID@"]');
    if (!el) return;
    const v = this.vars();
    Object.keys(v).forEach((k) => el.style.setProperty(k, v[k]));
  }
  componentDidMount() { this.apply(); }
  componentDidUpdate() { this.apply(); }
  renderVals() {
    if (!this.setRoot) this.setRoot = (el) => { this.root = el; this.apply(); };
    const v = this.vars();
    const si = this.setIndex();
    const data = this.icons();
    const g = {};
    Object.keys(data.chrome).forEach((k) => { g[k] = data.chrome[k][si]; });
    const c = Math.max(1, Number(this.props.chromeScale ?? 1));
    const fit = (n) => Math.max(2, Math.floor(n / c));
    const icons = this.props.icons ?? 'Icon and word';
    const left = (this.props.hand ?? 'Right') === 'Left';
    const line = 'var(--rule) solid #000';
    const inks = [
      'M8 14h30M8 22h44M8 30h38M8 38h42M8 46h24M8 58h40M8 66h28',
      'M8 12h44v20H8zM8 40h20v28H8zM34 40h18M34 48h18M34 56h12',
      'M14 16a6 6 0 1 0 .1 0M40 12h12v10H40zM20 20l20-3M30 44l-12 20h24zM30 26v18',
      'M8 16c6-8 8 8 14 0s8 8 14 0s8 8 14 0M8 30c6-8 8 8 14 0s8 8 14 0M8 44c6-8 8 8 14 0s8 8 14 0s8 8 14 0M8 58c6-8 8 8 14 0'
    ];
    const dated = [
      ['Launcher', '14 pages, 08:10'], ['Kotlin notes', '31 pages, Sat'], ['Daily page', '2 pages, Sat'],
      ['Meeting notes', '9 pages, Fri'], ['Reading notes', '22 pages, Thu'], ['Scratch', '5 pages, Thu'], ['Ideas', '12 pages, Wed'],
      ['Project plan', '7 pages, 8 Dec'], ['Sums', '3 pages, 7 Dec'], ['Diagrams', '18 pages, 5 Dec'], ['Lists', '4 pages, 2 Dec'],
      ['Journal', '40 pages, 30 Nov'], ['Course notes', '26 pages, 28 Nov'], ['Recipes', '6 pages, 25 Nov'],
      ['Garden plan', '3 pages, 21 Nov'], ['Book outline', '11 pages, 19 Nov'], ['Travel', '8 pages, 14 Nov'], ['Budget', '2 pages, 9 Nov'],
      ['Letters', '5 pages, 3 Nov'], ['Maps', '4 pages, 30 Oct'], ['Drafts', '9 pages, 28 Oct'], ['Workshop', '13 pages, 24 Oct'],
      ['Quotes', '6 pages, 19 Oct'], ['Templates', '10 pages, 11 Oct'], ['Fitness log', '21 pages, 6 Oct'], ['Shopping', '2 pages, 2 Oct'],
      ['Loose pages', '17 pages, 27 Sep']
    ];
    const pick = (n) => dated.slice(0, n - 1).concat([['Archive 2025', '64 pages, 12 Jan']])
      .map((b, i) => ({ title: b[0], meta: b[1], ink: inks[(i * 3 + (i >> 2)) % 4] }));
    const appList = data.apps.map((a) => ({ label: a[0], mono: a[1], d: a[2][si] }));
    const dayList = [
      ['09:30', 'Weekly review', 'Next'], ['11:00', 'Call', '30 min'], ['12:30', 'Lunch', ''], ['14:30', 'Appointment', '1 h'],
      ['16:00', 'Study block', '1 h'], ['17:30', 'Day end', ''], ['18:30', 'Check-in', '10 min'], ['19:30', 'Dinner', ''], ['21:00', 'Reading', '45 min']
    ].map((d, i) => ({ time: d[0], title: d[1], note: d[2], bg: i === 0 ? 'var(--accent)' : 'transparent', fg: i === 0 ? '#fff' : '#000', edge: i === 0 ? '#fff' : '#000' }));
    const taskList = [
      ['Sketch the launcher grid', 'Launcher'], ['Read Kotlin chapter 4', 'Study'], ['Back up notebooks', 'Admin'],
      ['Order pen nibs', 'Admin'], ['Plan next week', 'Review'], ['Try Regal on the home page', 'Launcher'],
      ['File loose pages', 'Notes'], ['Renew library card', 'Admin'], ['Clean the screen', 'Home'],
      ['Export the course notes', 'Study'], ['List the apps to pin', 'Launcher'], ['Charge the pen case', 'Home'],
      ['Pick two fonts', 'Launcher'], ['Reply to the supplier', 'Admin']
    ].map((k) => ({ title: k[0], tag: k[1] }));
    const pairs = (rows) => rows.map((r) => ({ title: r[0], note: r[1] }));
    const inboxList = pairs([['Photo of the whiteboard'], ['Pen strip on the home page?'], ['Variable font list'], ['Return library books'], ['Quote for shelves'], ['Page from Scratch']]);
    const waitingList = pairs([['Reply from supplier', '3 days'], ['Parcel: pen nibs', 'Tue'], ['Refund', '1 week'], ['Library hold', 'Fri'], ['Quote for shelves', '2 days'], ['Call back', 'Mon']]);
    const dutyList = pairs([['Bins out', 'Mon'], ['Water the plants', 'Wed'], ['Laundry', 'Thu'], ['Shopping', 'Sat']]);
    const projectList = pairs([['Launcher', '6 open'], ['Kotlin course', '3 open'], ['Garden', '2 open'], ['Reading list', '5 open']]);
    const tasks = taskList.slice(0, fit(@TASKS@));
    return {
      setRoot: this.setRoot,
      vT: v['--t'], vC: v['--c'], vRule: v['--rule'], vDisplay: v['--display'], vText: v['--text'],
      vIfill: v['--ifill'], vIstroke: v['--istroke'], vIsw: v['--isw'], vIsc: v['--isc'],
      accent: v['--accent'],
      g,
      dir: left ? 'row-reverse' : 'row',
      railL: left ? '0' : line,
      railR: left ? line : '0',
      showStatus: this.props.status ?? true,
      showGlyph: icons === 'Icon and word' || icons === 'Icon' || icons === 'Glyph and word' || icons === 'Glyph',
      showMono: icons === 'Monogram and word',
      showWord: icons !== 'Icon' && icons !== 'Glyph',
      books: pick(@BOOKS@),
      apps: appList.slice(0, fit(@APPROWS@) * @APPCOLS@),
      day: dayList.slice(0, fit(@DAY@)),
      tasks,
      tasksCount: tasks.length + ' of ' + taskList.length,
      inbox: inboxList.slice(0, Math.max(1, fit(@INBOX@) - 1)),
      waiting: waitingList.slice(0, fit(@WAITING@)),
      duties: dutyList.slice(0, fit(@DUTIES@)),
      projects: projectList.slice(0, fit(@PROJECTS@))@EXTRA@
    };
  }
}'''


def page(title, helmet, root, body, props, logic, head=''):
    assert "'" not in json.dumps(props), 'a quote in data-props would end the attribute'
    return '\n'.join([
        '<!doctype html>', '<html lang="en">', '<head>', '<meta charset="utf-8">', '<title>%s</title>' % title,
        '<script src="./support.js"></script>'] + ([head] if head else []) + [
        '</head>', '<body>', '<x-dc>', '<helmet>', helmet, '</helmet>',
        root, '', body, '', '</div>', '</x-dc>',
        "<script type=\"text/x-dc\" data-dc-script data-props='%s'>" % json.dumps(props, separators=(',', ':')),
        logic, '</script>', '</body>', '</html>', ''])


def write(name, html):
    open(os.path.join(OUT, name), 'w', encoding='utf-8').write(html)
    print('%-24s %6d bytes' % (name, len(html.encode('utf-8'))))


def board(name, ident, title, w, h, body, nums, extra=''):
    # extra: more render values for this board alone, written as JavaScript object entries.
    props = dict(PROPS)
    props['$preview'] = {'width': w, 'height': h}
    logic = LOGIC.replace('@ID@', ident).replace('@EXTRA@', extra)
    for key, val in nums.items():
        logic = logic.replace('@%s@' % key, str(val))
    logic = logic.replace('@IC@', json.dumps(icon_data(body), separators=(',', ':')))
    assert not re.findall(r'@[A-Z]+@', logic), re.findall(r'@[A-Z]+@', logic)
    root = ('<div data-lx="%s" ref="{{ setRoot }}" style="width: %dpx; height: %dpx; overflow: hidden; background: #fff; color: #000; '
            'font-family: var(--text); font-size: calc(13px * var(--t)); line-height: 1.25; padding-top: 36px; display: flex; flex-direction: {{ dir }}; '
            '--t: {{ vT }}; --c: {{ vC }}; --rule: {{ vRule }}; --accent: {{ accent }}; --display: {{ vDisplay }}; --text: {{ vText }}; '
            '--ifill: {{ vIfill }}; --istroke: {{ vIstroke }}; --isw: {{ vIsw }}; --isc: {{ vIsc }}">' % (ident, w, h))
    write(name, page(title, FONT + '\n<style>\n' + CSS + '\n</style>', root, body, props, logic))


MAIN_OPEN = '<main style="flex: 1; min-width: 0; padding: 0 16px 12px; display: flex; flex-direction: column; gap: calc(12px * var(--c))">'
BASE = {'TASKS': 8, 'BOOKS': 21, 'APPROWS': 3, 'APPCOLS': 5, 'DAY': 6, 'INBOX': 6, 'WAITING': 2, 'DUTIES': 2, 'PROJECTS': 2}

MUX_TITLE = '''<div style="display: flex; align-items: baseline; justify-content: space-between; gap: 12px">
<h2 style="margin: 0; display: flex; align-items: baseline; gap: 10px"><span style="font: 700 calc(24px * var(--t))/0.9 var(--display)">mu<span style="color: var(--accent)">x</span></span><span class="lbl" style="font-size: calc(16px * var(--t))">Today</span></h2>
<p style="margin: 0; font-size: calc(11px * var(--t))">@SYNC@</p>
<a href="#mux" style="font: 600 calc(12px * var(--t))/1 var(--text)">Open Mux</a>
</div>'''


def day_list(n, flex):
    return '''<h3 class="lbl">Day</h3>
<ul class="noend" style="flex: %s; display: flex; flex-direction: column; border-top: var(--rule) solid #000">
<sc-for list="{{ day }}" as="d" hint-placeholder-count="%d">
<li class="arow" style="background: {{ d.bg }}; color: {{ d.fg }}">
<span style="width: 44px; font: 600 calc(15px * var(--t))/1 var(--display); font-variant-numeric: tabular-nums">{{ d.time }}</span>
<span class="cut" style="flex: 1">{{ d.title }}</span>
<span style="font-size: calc(11px * var(--t))">{{ d.note }}</span>
</li>
</sc-for>
</ul>''' % (flex, n)


CAPTURE = '''<div style="display: flex; gap: 6px">
<label style="flex: 1; min-width: 0; display: flex; align-items: center; height: calc(34px * var(--c)); padding: 0 10px; border: var(--rule) solid #000">
<span class="vh">Capture to Inbox</span>
<input type="text" placeholder="Capture to Inbox" style="flex: 1; min-width: 0">
</label>
<button class="seg" style="height: calc(34px * var(--c)); background: #000; color: #fff">Send</button>
<button class="seg" style="height: calc(34px * var(--c)); white-space: nowrap">Inbox 2</button>
</div>'''


# The same row with room under it, for where a heading follows in the same column.
CAPTURE_SPACED = CAPTURE.replace('<div style="display: flex; gap: 6px">',
                                 '<div style="display: flex; gap: 6px; margin-bottom: calc(10px * var(--c))">', 1)
assert CAPTURE_SPACED != CAPTURE


def task_list(n, flex):
    return '''<div style="display: flex; align-items: baseline; justify-content: space-between">
<h3 class="lbl">Tasks due</h3>
<p style="margin: 0; font-size: calc(11px * var(--t))">Page 1 of 2</p>
</div>
<ul style="flex: %s; display: flex; flex-direction: column; border-top: var(--rule) solid #000">
<sc-for list="{{ tasks }}" as="k" hint-placeholder-count="%d">
<li class="arow">
<button aria-label="Mark done" style="flex: none; width: calc(18px * var(--c)); height: calc(18px * var(--c)); border: var(--rule) solid #000"></button>
<span class="cut" style="flex: 1">{{ k.title }}</span>
<span style="padding: 3px 5px; border: var(--rule) solid #000; font: 600 calc(10px * var(--t))/1 var(--display); letter-spacing: .08em; text-transform: uppercase">{{ k.tag }}</span>
</li>
</sc-for>
</ul>''' % (flex, n)


SUB = '<div style="display: flex; flex-direction: column; gap: calc(8px * var(--c)); min-height: 0">\n%s\n</div>'

# ---------------------------------------------------------------- A portrait (the entry artboard)
a_portrait = '\n'.join([
    MAIN_OPEN,
    date_head('Search notebooks, apps and Mux'),
    notebooks_open(7, 21, 110), apps_open(5, 15, True),
    '<section style="flex: 2 1 auto; min-height: 0; display: flex; flex-direction: column; gap: calc(8px * var(--c)); padding-top: calc(10px * var(--c)); border-top: calc(var(--rule) * 2) solid #000">',
    MUX_TITLE.replace('@SYNC@', 'Synced 08:12. Showing the saved copy.'),
    '<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1.25fr); gap: 0 18px">',
    SUB % '\n'.join([day_list(6, '1'), CAPTURE]),
    SUB % task_list(8, '1'),
    '</div>', '</section>', '</main>', '',
    rail(RAIL_A, '1 / 3')])
board('Main.dc.html', 'a-portrait', 'A Mux panels, portrait', 992, 1323, a_portrait,
      dict(BASE, TASKS=8, BOOKS=21, APPROWS=3, APPCOLS=5, DAY=6))

# ---------------------------------------------------------------- B portrait
tab = lambda label, on=False: ('<button class="tab"%s>%s</button>' % (' aria-pressed="true" style="background: #fff; color: #000"' if on else '', label))


def mux_bar(live):
    return '\n'.join([
        '<div style="display: flex; flex-wrap: wrap; align-items: center; gap: 4px 10px; min-height: calc(34px * var(--c)); padding: 4px 8px; background: #000; color: #fff">',
        '<h2 style="margin: 0; font: 700 calc(20px * var(--t))/1 var(--display)">mux</h2>',
        '<div style="display: flex; gap: 4px">', tab('Home', True), tab('Today'), tab('Inbox'), tab('Plan'), tab('Diary'), '</div>',
        '<p style="margin: 0 0 0 auto; font: 600 calc(12px * var(--t))/1 var(--display); letter-spacing: .06em; font-variant-numeric: tabular-nums">LIVE &middot; TIMER 00:42</p>' if live else '',
        '<div style="display: flex; gap: 4px%s">' % ('' if live else '; margin-left: auto'), tab('Desk'), tab('Split', True), tab('Mux'),
        '<button class="tab" aria-label="Reload Mux" style="padding: 0 4px">%s</button>' % ic('clean', 16), '</div>',
        '</div>'])


b_portrait = '\n'.join([
    MAIN_OPEN,
    date_head('Search notebooks and apps'),
    notebooks_open(7, 21, 110), apps_open(8, 16, False),
    '<section aria-label="Mux, live" style="flex: 3.5 1 auto; min-height: 0; display: flex; flex-direction: column; gap: calc(10px * var(--c))">',
    mux_bar(True),
    '<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); grid-template-rows: minmax(0, 1fr) auto; gap: calc(10px * var(--c)) 10px">',
    w_day(7, 'h3'), w_tasks(7, 'h3'), w_inbox(7, 'h3'),
    w_pair('Waiting', 'waiting', 2, 'h3'), w_pair('Duties', 'duties', 2, 'h3'), w_pair('Projects', 'projects', 2, 'h3'),
    '</div>', '</section>', '</main>', '',
    rail(RAIL_B_ROWS, '1 / 3')])
board('B-portrait.dc.html', 'b-portrait', 'B Split desk, portrait', 992, 1323, b_portrait,
      dict(BASE, TASKS=7, BOOKS=21, APPROWS=2, APPCOLS=8, DAY=7, INBOX=7))

# ---------------------------------------------------------------- C portrait
# Three columns. Left: a notebooks widget of 3 columns by 4 rows with the pinned apps under it.
# Right: two columns of Mux widgets, 26 rows each, so their rows line up across the two columns.
# The header's second line uses the same columns and gap.
C_PORT_GRID = ('minmax(0, 1.15fr) minmax(0, 1fr) minmax(0, 1fr)', '10px')
# Sample rows for the two extra Mux widgets this board shows.
C_PORT_EXTRA = ''',
      plan: pairs([['Mon 14 Dec', '4 tasks'], ['Tue 15 Dec', '2 tasks'], ['Wed 16 Dec', '5 tasks'], ['Thu 17 Dec', '3 tasks']]).slice(0, fit(4)),
      diary: pairs([['Sat 12 Dec', '2 pages'], ['Fri 11 Dec', '1 page'], ['Thu 10 Dec', '3 pages'], ['Wed 9 Dec', '1 page']]).slice(0, fit(4))'''
c_portrait = '\n'.join([
    MAIN_OPEN,
    mux_head(2, C_PORT_GRID),
    '<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: %s; gap: 0 %s">' % C_PORT_GRID,
    # Device content uses the open header of A and B, which sets it apart from the Mux widgets beside it.
    COL % '\n'.join([notebooks_narrow(3, 12, 120), apps_open(2, 20, True)]),
    COL % '\n'.join([w_day(9, 'h2'), w_inbox(7, 'h2'), w_pair('Waiting', 'waiting', 6, 'h2'), w_pair('Duties', 'duties', 4, 'h2')]),
    COL % '\n'.join([w_tasks(14, 'h2'), w_pair('Projects', 'projects', 4, 'h2'), w_pair('Plan', 'plan', 4, 'h2'),
                      w_pair('Diary', 'diary', 4, 'h2')]),
    '</div>', '</main>', '',
    rail(RAIL_C, '1 / 2')])
board('C-portrait.dc.html', 'c-portrait', 'C Mux as launcher, portrait', 992, 1323, c_portrait,
      dict(BASE, TASKS=14, BOOKS=12, APPROWS=10, APPCOLS=2, DAY=9, INBOX=7, WAITING=6, DUTIES=4, PROJECTS=4),
      extra=C_PORT_EXTRA)

# ---------------------------------------------------------------- A landscape
MUX_PANEL = '\n'.join([
    '<section style="min-width: 0; min-height: 0; display: flex; flex-direction: column; gap: calc(8px * var(--c)); padding-left: 16px; border-left: calc(var(--rule) * 2) solid #000">',
    MUX_TITLE.replace('@SYNC@', 'Synced 08:12. Saved copy.'),
    day_list(7, '7 1 auto'), CAPTURE_SPACED, task_list(12, '12 1 auto'),
    '</section>'])

# Columns, column gap, and the Mux panel's left padding plus border. The header uses the same three values,
# so the search field is exactly as wide as the Mux panel under it.
A_LAND_GRID = ('minmax(0, 1.6fr) minmax(0, 1fr)', '16px', 'calc(16px + var(--rule) * 2)')
a_land = '\n'.join([
    MAIN_OPEN,
    date_head('Search notebooks, apps and Mux', A_LAND_GRID),
    '<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: %s; gap: 0 %s">' % A_LAND_GRID[:2],
    '<div style="display: flex; flex-direction: column; gap: calc(12px * var(--c)); min-width: 0; min-height: 0">',
    notebooks_open(7, 28, 90), apps_open(7, 14, True),
    '</div>',
    MUX_PANEL,
    '</div>', '</main>', '',
    rail(RAIL_A, '1 / 3')])
board('A-landscape.dc.html', 'a-landscape', 'A Mux panels, landscape', 1323, 992, a_land,
      dict(BASE, TASKS=12, BOOKS=28, APPROWS=2, APPCOLS=7, DAY=7))

# ---------------------------------------------------------------- B landscape
b_land = '\n'.join([
    MAIN_OPEN,
    date_head('Search notebooks and apps'),
    '<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: minmax(0, 55fr) minmax(0, 45fr); gap: 0 12px">',
    '<div style="display: flex; flex-direction: column; gap: calc(12px * var(--c)); min-width: 0; min-height: 0">',
    notebooks_open(6, 24, 90), apps_open(6, 18, False),
    '</div>',
    '<section aria-label="Mux, live" style="min-width: 0; min-height: 0; display: flex; flex-direction: column; gap: calc(10px * var(--c)); padding-left: 12px; border-left: calc(var(--rule) * 2) solid #000">',
    mux_bar(False),
    '<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 10px">',
    COL % '\n'.join([w_day(9, 'h3'), w_inbox(6, 'h3'), w_pair('Duties', 'duties', 4, 'h3')]),
    COL % '\n'.join([w_tasks(9, 'h3'), w_pair('Waiting', 'waiting', 6, 'h3'), w_pair('Projects', 'projects', 4, 'h3')]),
    '</div>', '</section>',
    '</div>', '</main>', '',
    rail(RAIL_B, '1 / 3')])
board('B-landscape.dc.html', 'b-landscape', 'B Split desk, landscape', 1323, 992, b_land,
      dict(BASE, TASKS=9, BOOKS=24, APPROWS=3, APPCOLS=6, DAY=9, INBOX=6, WAITING=6, DUTIES=4, PROJECTS=4))

# ---------------------------------------------------------------- C landscape
# Columns and column gap. The header uses the same two values, so its parts line up with the columns below.
C_LAND_GRID = ('minmax(0, 2.2fr) minmax(0, 1fr) minmax(0, 1fr)', '10px')
c_land = '\n'.join([
    MAIN_OPEN,
    mux_head(1, C_LAND_GRID),
    '<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: %s; gap: 0 %s">' % C_LAND_GRID,
    COL % '\n'.join([notebooks_open(6, 24, 90), apps_open(6, 18, True)]),
    COL % '\n'.join([w_day(9, 'h2'), w_inbox(7, 'h2'), w_pair('Duties', 'duties', 4, 'h2')]),
    COL % '\n'.join([w_tasks(13, 'h2'), w_pair('Waiting', 'waiting', 4, 'h2'), w_pair('Projects', 'projects', 3, 'h2')]),
    '</div>', '</main>', '',
    rail(RAIL_C, '1 / 2')])
board('C-landscape.dc.html', 'c-landscape', 'C Mux as launcher, landscape', 1323, 992, c_land,
      dict(BASE, TASKS=13, BOOKS=24, APPROWS=3, APPCOLS=6, DAY=9, INBOX=7, WAITING=4, DUTIES=4, PROJECTS=3))


# ================================================================ C2: the Mux home taken forward, on its own page
# Portrait is C portrait as it stands: three columns.
# The C2 rail is 50 px wide, and its accent button reads "Note" under the plus.
C2_RAIL_W = 50


def rail_c2(middle, pages):
    return rail(middle, pages, C2_RAIL_W, 'Note')


def rail_set(on):
    """Today and Plan share a screen, and so do Diary and Review, so the C2 rail has three places."""
    return '\n'.join(rb(word, key, ON if word == on else '') for word, key in [('Home', 'home'), ('Today', 'today'), ('Diary', 'diary')])


c2_portrait = c_portrait.replace(rail(RAIL_C, '1 / 2'), rail_c2(rail_set('Home'), '1 / 2'))
assert c2_portrait != c_portrait
board('C2-portrait.dc.html', 'c2-portrait', 'C2 Mux home, portrait, 3 columns', 992, 1323, c2_portrait,
      dict(BASE, TASKS=14, BOOKS=12, APPROWS=10, APPCOLS=2, DAY=9, INBOX=7, WAITING=6, DUTIES=4, PROJECTS=4),
      extra=C_PORT_EXTRA)

# Landscape has five columns: Notebooks (3 across, 5 down), Pinned apps in a column of their own, and three
# columns of Mux widgets. Each Mux column holds three widgets and 20 rows, so rows line up across all three.
# The apps column has C2_APPS_PAD of clear space on each side of its list. The ratios below keep Notebooks at
# 280 px and the app list at 123 px, and give what is left to the three Mux columns (251 px each).
C2_APPS_PAD = 16
C2_LAND_GRID = ('minmax(0, 1.115fr) minmax(0, 0.617fr) repeat(3, minmax(0, 1fr))', '10px')
C2_LAND_EXTRA = ''',
      plan: pairs([['Mon 14 Dec', '4 tasks'], ['Tue 15 Dec', '2 tasks'], ['Wed 16 Dec', '5 tasks'], ['Thu 17 Dec', '3 tasks'],
        ['Fri 18 Dec', '2 tasks'], ['Sat 19 Dec', '1 task'], ['Sun 20 Dec', 'Review']]).slice(0, fit(7)),
      diary: pairs([['Sat 12 Dec', '2 pages'], ['Fri 11 Dec', '1 page'], ['Thu 10 Dec', '3 pages'], ['Wed 9 Dec', '1 page'],
        ['Tue 8 Dec', '2 pages'], ['Mon 7 Dec', '1 page'], ['Sun 6 Dec', '4 pages']]).slice(0, fit(7)),
      review: pairs([['Weekly review', 'Today'], ['Clear the inbox', '6 left'], ['Check waiting', '6 items'], ['Plan next week', 'Open']]).slice(0, fit(4))'''
c2_land = '\n'.join([
    MAIN_OPEN,
    mux_head_wide(C2_LAND_GRID, 2),
    '<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: %s; gap: 0 %s">' % C2_LAND_GRID,
    COL % notebooks_narrow(3, 15, 90, pages='1 / 2'),
    apps_column(20, C2_APPS_PAD),
    COL % '\n'.join([w_day(9, 'h2'), w_inbox(7, 'h2'), w_pair('Review', 'review', 4, 'h2')]),
    COL % '\n'.join([w_tasks(12, 'h2'), w_pair('Projects', 'projects', 4, 'h2'), w_pair('Duties', 'duties', 4, 'h2')]),
    COL % '\n'.join([w_pair('Waiting', 'waiting', 6, 'h2'), w_pair('Plan', 'plan', 7, 'h2'), w_pair('Diary', 'diary', 7, 'h2')]),
    '</div>', '</main>', '',
    rail_c2(rail_set('Home'), '1 / 2')])
board('C2-landscape.dc.html', 'c2-landscape', 'C2 Mux home, landscape, 5 columns', 1323, 992, c2_land,
      dict(BASE, TASKS=12, BOOKS=15, APPROWS=20, APPCOLS=1, DAY=9, INBOX=7, WAITING=6, DUTIES=4, PROJECTS=4),
      extra=C2_LAND_EXTRA)


# ================================================================ C2 screens: two Mux views side by side
# Every screen is cut into equal column units: three in portrait, five in landscape. A screen holds two
# views split by one vertical rule, and each view takes a whole number of units. A widget is one unit wide
# unless it says otherwise, so the same widget drops into any view at 1, 2 or 3 units.
def split_grid(a, b):
    return ('repeat(%d, minmax(0, 1fr)) var(--rule) repeat(%d, minmax(0, 1fr))' % (a, b), '10px')


def unit_line(i, a):
    """Grid line of unit i when the rule sits after unit a."""
    return i if i <= a else i + 1


def screen_head_wide(name, a, b):
    """One-line header on the split grid: wordmark over units 1 and 2, then search, add field and buttons."""
    cols, gap = split_grid(a, b)
    grow = 'flex: 1 1 auto; min-width: 0; padding: 0 4px; text-align: center; '
    at = 'grid-column: %d; '
    return '\n'.join([
        '<header style="display: grid; grid-template-columns: %s; gap: 0 %s; align-items: end; %s">' % (cols, gap, HEAD_BASE),
        '<div style="grid-column: 1 / span 2; display: flex; min-width: 0">',
        MUX_ID.replace('Home canvas', name),
        '</div>',
        MUX_SEARCH.replace('@FLEX@', '0 1 auto').replace('<label style="', '<label style="' + at % unit_line(3, a), 1),
        MUX_QUICK_FIELD.replace('@FLEX@', '0 1 auto').replace('<label style="', '<label style="' + at % unit_line(4, a), 1),
        '<div style="%sdisplay: flex; align-items: center; gap: 6px; min-width: 0">' % (at % unit_line(5, a)),
        MUX_ADD.replace('@GROW@', grow),
        MUX_TOOLS_RAW.replace('@GROW@', grow),
        '</div>', '</header>'])


def view_pager(prev, word, nxt):
    return '''<div style="display: flex; align-items: center; gap: 8px">
<button class="seg" aria-label="%s" style="padding: 0 6px">%s</button>
<span style="font: 600 calc(13px * var(--t))/1 var(--display); letter-spacing: .06em; white-space: nowrap">%s</span>
<button class="seg" aria-label="%s" style="padding: 0 6px">%s</button>
</div>''' % (prev, ic('prev', 16), word, nxt, ic('fwd', 16))


def view(title, right, units, inner):
    """One view of a split screen: an open title line, then its widgets on `units` equal columns."""
    return '''<section aria-label="%s" style="grid-column: span %d; min-width: 0; min-height: 0; display: flex; flex-direction: column; gap: calc(8px * var(--c))">
<div style="flex: none; height: calc(28px * var(--c)); display: flex; align-items: center; justify-content: space-between; gap: 12px">
<h2 class="lbl" style="font-size: calc(16px * var(--t))">%s</h2>
%s
</div>
<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: repeat(%d, minmax(0, 1fr)); gap: 0 10px">
%s
</div>
</section>''' % (title, units, title, right, units, inner)


RULE_V = '<div aria-hidden="true" style="background: #000"></div>'
WIDE = '<div style="grid-column: span %d; display: flex; flex-direction: column; gap: calc(10px * var(--c)); min-width: 0; min-height: 0">\n%s\n</div>'


def w_check(title, right, key, n, note='tag'):
    """A checklist widget. Rows carry title, tag and box (the fill of the tick box)."""
    side = ('font: 600 calc(10px * var(--t))/1 var(--display); letter-spacing: .08em; text-transform: uppercase'
            if note == 'tag' else 'font-size: calc(11px * var(--t))')
    return '''<section class="wg" style="flex: %d 1 auto">
<h3 class="wh">%s <span>%s</span></h3>
<sc-for list="{{ %s }}" as="k" hint-placeholder-count="%d">
<div class="row"><button aria-label="Mark done" style="flex: none; width: calc(16px * var(--c)); height: calc(16px * var(--c)); border: var(--rule) solid #000; background: {{ k.box }}"></button><span class="cut" style="flex: 1">{{ k.title }}</span><span style="%s">{{ k.tag }}</span></div>
</sc-for>
</section>''' % (n, title, right, key, n, side)


def w_list(title, right, key, n):
    return w_pair('%s <span>%s</span>' % (title, right) if right else title, key, n, 'h3')


def w_entries(n):
    """Diary entries at two units: date, first line, page count."""
    return '''<section class="wg" style="flex: %d 1 auto">
<h3 class="wh">Entries <span>December</span></h3>
<sc-for list="{{ entries }}" as="e" hint-placeholder-count="%d">
<div class="row"><span style="flex: none; width: calc(78px * var(--t)); font: 600 calc(14px * var(--t))/1 var(--display)">{{ e.title }}</span><span class="cut" style="flex: 1">{{ e.line }}</span><span style="font-size: calc(11px * var(--t))">{{ e.note }}</span></div>
</sc-for>
</section>''' % (n, n)


def ink_page():
    """Stand-in handwriting for the diary page: wavy words on 15 lines, a heading, a list and a small sketch."""
    import random
    rnd = random.Random(13)
    out = []

    def line(x, y, end, amp):
        while x < end - 40:
            humps = rnd.randint(2, 7)
            step = rnd.choice([6, 7, 8])
            if x + step * humps > end:
                break
            out.append('M%d %d q%.1f %d %d 0' % (x, y, step / 2, -amp, step) + (' t%d 0' % step) * (humps - 1))
            x += step * humps + rnd.randint(12, 18)

    line(36, 62, 330, 22)
    out.append('M36 78 h270')
    y = 128
    for i in range(14):
        if i in (5, 6, 7):
            out.append('M48 %d h12 v-12 h-12 z' % y)
            line(76, y, 360, 12)
        else:
            line(36, y, 564 - (rnd.randint(120, 300) if i in (3, 10, 13) else rnd.randint(0, 40)) - (190 if 4 < i < 10 else 0), 12)
        y += 44
    out.append('M420 330 h130 v150 h-130 z M440 440 l30 -50 l26 30 l20 -44 l22 64')
    return ('<svg viewBox="0 0 600 780" preserveAspectRatio="xMinYMin meet" aria-hidden="true" '
            'style="position: absolute; inset: 0; width: 100%%; height: 100%%"><path d="%s"></path></svg>' % ' '.join(out))


def w_page(rows, fewer):
    """The diary page of the day. It stands as tall as `rows` list rows plus the strips and gaps of the
    `fewer` widgets its column lacks next to the columns beside it, so rows keep one height across the screen."""
    return '''<section class="wg" style="flex: %d 1 auto">
<h3 class="wh">Today&#39;s page <span>Sun 13 Dec, page 1 of 2</span></h3>
<div style="flex: 1 1 auto; min-height: calc(%dpx * var(--c) + var(--rule) * %d + 30px * var(--c) * %d); position: relative; overflow: hidden">
%s
<div style="position: absolute; right: 8px; bottom: 8px; display: flex; gap: 6px">
<button class="seg" style="background: #fff">Pages</button>
<button class="seg" style="background: var(--accent); border-color: var(--accent); color: #fff">Write</button>
</div>
</div>
</section>''' % (rows, 34 * fewer, 2 * fewer, rows, ink_page())


def w_calendar(n):
    """December 2026, Monday first. Days with an entry carry a bar, today is filled. n rows: 6 for the month, the rest counts."""
    cell = '<span style="flex: 1; align-self: stretch; display: flex; align-items: center; justify-content: center%s">%s</span>'
    num = 'font: 600 calc(14px * var(--t))/1 var(--display); font-variant-numeric: tabular-nums'
    rows = ['<div class="row" style="padding: 0; gap: 0; font: 600 calc(10px * var(--t))/1 var(--display); letter-spacing: .08em">%s</div>'
            % ''.join(cell % ('', d) for d in 'MTWTFSS')]
    written = {1, 2, 3, 5, 6, 7, 8, 9, 10, 11, 12}
    for week in range(5):
        cells = []
        for col in range(7):
            day = week * 7 + col
            if day < 1 or day > 31:
                cells.append(cell % ('', ''))
            elif day == 13:
                cells.append(cell % ('; background: var(--accent); color: #fff; ' + num, '<span aria-label="Today, 13 December">13</span>'))
            elif day in written:
                cells.append(cell % ('; ' + num, '<span style="padding: 0 2px 2px; border-bottom: var(--rule) solid #000">%d</span>' % day))
            else:
                cells.append(cell % ('; ' + num, day))
        rows.append('<div class="row" style="padding: 0; gap: 0">%s</div>' % ''.join(cells))
    return '''<section class="wg" style="flex: %d 1 auto">
<h3 class="wh">December 2026 <span>Week 50</span></h3>
%s
<sc-for list="{{ month }}" as="r" hint-placeholder-count="%d">
<div class="row"><span class="cut" style="flex: 1">{{ r.title }}</span><span style="font-size: calc(11px * var(--t))">{{ r.note }}</span></div>
</sc-for>
</section>''' % (n, '\n'.join(rows), n - 6)


# Sample rows for the screens. Every list is generic stand-in content.
SCREEN_EXTRA = r''',
      ...(() => {
        const pool = [['Draft the widget list', 'Launcher'], ['Read Kotlin chapter 5', 'Study'], ['Pay the invoice', 'Admin'],
          ['Tidy the desk', 'Home'], ['Outline the settings page', 'Launcher'], ['Book the service', 'Admin'],
          ['Revise chapter 4 notes', 'Study'], ['Sort the notebook folders', 'Notes'], ['Test paging on device', 'Launcher'],
          ['Water the seedlings', 'Home'], ['Write the weekly summary', 'Review'], ['Check the YAML keys', 'Launcher'],
          ['Return the parcel', 'Admin'], ['Practice exercises 5.1', 'Study'], ['Label the templates', 'Notes'],
          ['Draw the icon grid', 'Launcher'], ['Call the library', 'Admin'], ['Plan the weekend', 'Home'],
          ['Merge loose pages', 'Notes'], ['Try the rows split', 'Launcher'], ['Renew the domain', 'Admin'],
          ['Summarise chapter 5', 'Study'], ['Clear the downloads', 'Admin'], ['Measure the shelf', 'Home']];
        const run = (from, n) => Array.from({ length: fit(n) }, (_, i) => pool[(from + i) % pool.length])
          .map((k) => ({ title: k[0], tag: k[1], box: 'transparent' }));
        const steps = (rows) => rows.map((r) => ({ title: r[0], tag: r[1], box: r[2] ? '#000' : 'transparent' }));
        const week = [['Mon 14 Dec', '4 tasks'], ['Tue 15 Dec', '2 tasks'], ['Wed 16 Dec', '5 tasks'], ['Thu 17 Dec', '3 tasks'],
          ['Fri 18 Dec', '2 tasks'], ['Sat 19 Dec', '1 task'], ['Sun 20 Dec', 'Review']];
        return {
          planWeek: pairs(week).slice(0, fit(7)),
          planNext: pairs(week.concat([['Unscheduled', '9 tasks']])).slice(0, fit(8)),
          planMon: run(0, @PA@), planTue: run(6, 7), planWed: run(13, 7), planThu: run(20, 6), planFri: run(2, 7),
          planSat: run(9, 7), planSun: run(16, 6), planLoose: run(11, @PB@),
          someday: pairs([['Learn bookbinding', ''], ['Stylus shortcut sheet', ''], ['Scan the old notebooks', ''], ['Second pen profile', ''],
            ['A reading stand', ''], ['Colour test pages', ''], ['Template for letters', '']]).slice(0, fit(@PC@)),
          overdue: steps([['Send the form', '3 days'], ['Book the check-up', '2 days'], ['Reply to the quote', '1 day'], ['Update the backup', '1 day']]).slice(0, fit(4)),
          habits: steps([['Read 20 pages', '9 days', 1], ['Walk', '4 days', 1], ['Write the diary page', '12 days', 0], ['Stretch', '2 days', 0]]).slice(0, fit(4)),
          reviewSteps: steps([['Clear the inbox', '6 left', 1], ['Empty loose pages', 'Done', 1], ['Review the calendar', 'Done', 1],
            ['Check waiting', '6 items', 0], ['Review projects', '6', 0], ['Review someday', '7', 0], ['Pick three goals', 'Open', 0],
            ['Plan next week', 'Open', 0], ['Write the summary', 'Open', 0]]).slice(0, fit(9)),
          thisWeek: pairs([['Tasks done', '23'], ['Tasks added', '31'], ['Inbox cleared', '14'], ['Diary pages', '12'],
            ['Focus time', '9 h 20'], ['Notebook pages', '41'], ['Carried over', '6']]).slice(0, fit(7)),
          reviewProjects: pairs([['Launcher', '6 open'], ['Kotlin course', '3 open'], ['Garden', '2 open'], ['Reading list', '5 open'],
            ['Home office', '1 open'], ['Archive 2025', 'Stalled']]).slice(0, fit(6)),
          carried: steps([['Order pen nibs', '2 weeks'], ['Renew library card', '1 week'], ['Export the course notes', '1 week'], ['File loose pages', '1 week']]).slice(0, fit(4)),
          entries: [['Sat 12 Dec', 'Walked early. Finished the grid sketch and tried two fonts.', '2 pages'],
            ['Fri 11 Dec', 'Short day. Notes from the call, one idea for paging.', '1 page'],
            ['Thu 10 Dec', 'Long study block, chapter 4 done. Garden plan redrawn.', '3 pages'],
            ['Wed 9 Dec', 'Quiet. Sorted the folders.', '1 page'],
            ['Tue 8 Dec', 'First pass at the widget sizes. Rain all afternoon.', '2 pages'],
            ['Mon 7 Dec', 'Week plan, three goals.', '1 page'],
            ['Sun 6 Dec', 'Weekly review, long entry.', '4 pages'],
            ['Sat 5 Dec', 'Diagrams for the launcher.', '2 pages']].map((e) => ({ title: e[0], line: e[1], note: e[2] })).slice(0, fit(@EN@)),
          diary: pairs([['Sat 12 Dec', '2 pages'], ['Fri 11 Dec', '1 page'], ['Thu 10 Dec', '3 pages'], ['Wed 9 Dec', '1 page'],
            ['Tue 8 Dec', '2 pages'], ['Mon 7 Dec', '1 page'], ['Sun 6 Dec', '4 pages'], ['Sat 5 Dec', '2 pages']]).slice(0, fit(8)),
          month: pairs([['Entries this month', '11'], ['Pages this month', '21']]),
          onThisDay: pairs([['13 Dec 2025', '2 pages'], ['13 Nov 2026', '1 page'], ['13 Oct 2026', '3 pages'], ['13 Sep 2026', '1 page'], ['13 Aug 2026', '2 pages']]).slice(0, fit(5)),
          prompts: steps([['Three good things', 'Done', 1], ['What moved today', 'Done', 1], ['What is stuck', 'Open', 0], ['First step tomorrow', 'Open', 0],
            ['Sleep', '7 h', 1], ['Energy', 'Open', 0], ['One line for the week', 'Open', 0]]).slice(0, fit(7))
        };
      })()'''


def screen(name, ident, title, w, h, head, a, b, left, right, on, nums, fills):
    body = '\n'.join([
        MAIN_OPEN, head,
        '<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: %s; gap: 0 %s">' % split_grid(a, b),
        left, RULE_V, right,
        '</div>', '</main>', '',
        rail_c2(rail_set(on), '1 / 1')])
    extra = SCREEN_EXTRA
    for key, val in fills.items():
        extra = extra.replace('@%s@' % key, str(val))
    board(name, ident, title, w, h, body, dict(BASE, **nums), extra=extra)


TODAY_R = '<span style="font: 600 calc(13px * var(--t))/1 var(--display); letter-spacing: .06em; white-space: nowrap">Sun 13 Dec</span>'
PLAN_R = view_pager('Previous week', 'Week 51', 'Next week')
DIARY_R = view_pager('Previous day', 'Sun 13 Dec', 'Next day')
REVIEW_R = view_pager('Previous week', 'Week 50', 'Next week')
FILLS = {'PA': 9, 'PB': 6, 'PC': 4, 'EN': 5}

# Today and plan, portrait. Today 2 units, Plan 1 unit. Four widgets and 26 rows in every column.
screen('C2-today-portrait.dc.html', 'c2-today-portrait', 'C2 Today and plan, portrait, 2 + 1', 992, 1323,
       mux_head(2, split_grid(2, 1)).replace('Home canvas', 'Today and plan'), 2, 1,
       view('Today', TODAY_R, 2, '\n'.join([
           COL % '\n'.join([w_day(9, 'h3'), w_inbox(7, 'h3'), w_list('Waiting', '', 'waiting', 6), w_list('Duties', '', 'duties', 4)]),
           COL % '\n'.join([w_tasks(14, 'h3'), w_check('Overdue', '4', 'overdue', 4, 'note'), w_check('Habits', '2 of 4', 'habits', 4, 'note'),
                             w_list('Projects', '', 'projects', 4)])])),
       view('Plan', PLAN_R, 1, COL % '\n'.join([
           w_list('Week 51', '17 tasks', 'planWeek', 7), w_check('Mon 14 Dec', 'Tomorrow', 'planMon', 9),
           w_check('Unscheduled', '9', 'planLoose', 6), w_list('Someday', '', 'someday', 4)])),
       'Today', dict(TASKS=14, DAY=9, INBOX=7, WAITING=6, DUTIES=4, PROJECTS=4), FILLS)

# Today and plan, landscape. Today 2 units, Plan 3 units. Three widgets and 20 rows in every column.
screen('C2-today-landscape.dc.html', 'c2-today-landscape', 'C2 Today and plan, landscape, 2 + 3', 1323, 992,
       screen_head_wide('Today and plan', 2, 3), 2, 3,
       view('Today', TODAY_R, 2, '\n'.join([
           COL % '\n'.join([w_day(9, 'h3'), w_inbox(7, 'h3'), w_list('Duties', '', 'duties', 4)]),
           COL % '\n'.join([w_tasks(12, 'h3'), w_list('Waiting', '', 'waiting', 4), w_list('Projects', '', 'projects', 4)])])),
       view('Plan', PLAN_R, 3, '\n'.join([
           COL % '\n'.join([w_check('Mon 14 Dec', '6', 'planMon', 6), w_check('Tue 15 Dec', '7', 'planTue', 7), w_check('Wed 16 Dec', '7', 'planWed', 7)]),
           COL % '\n'.join([w_check('Thu 17 Dec', '6', 'planThu', 6), w_check('Fri 18 Dec', '7', 'planFri', 7), w_check('Sat 19 Dec', '7', 'planSat', 7)]),
           COL % '\n'.join([w_check('Sun 20 Dec', '6', 'planSun', 6), w_check('Unscheduled', '9', 'planLoose', 7), w_list('Someday', '', 'someday', 7)])])),
       'Today', dict(TASKS=12, DAY=9, INBOX=7, WAITING=4, DUTIES=4, PROJECTS=4), dict(FILLS, PA=6, PB=7, PC=7))

# Diary and review, portrait. Diary 2 units, Review 1 unit. The page is 2 units wide and 18 rows tall, over
# a calendar and the entry list at 1 unit each. Review holds four widgets and 26 rows.
screen('C2-diary-portrait.dc.html', 'c2-diary-portrait', 'C2 Diary and review, portrait, 2 + 1', 992, 1323,
       mux_head(2, split_grid(2, 1)).replace('Home canvas', 'Diary and review'), 2, 1,
       view('Diary', DIARY_R, 2, WIDE % (2, '\n'.join([
           w_page(18, 2),
           '<div style="flex: 8 1 auto; min-height: 0; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 10px">',
           w_calendar(8), w_list('Entries', 'December', 'diary', 8),
           '</div>']))),
       view('Review', REVIEW_R, 1, COL % '\n'.join([
           w_check('Weekly review', '3 of 9', 'reviewSteps', 9, 'note'), w_list('This week', '', 'thisWeek', 7),
           w_list('Projects', '6', 'reviewProjects', 6), w_check('Carried over', '4', 'carried', 4, 'note')])),
       'Diary', {}, FILLS)

# Diary and review, landscape. Diary 3 units, Review 2 units. The page is 2 units wide and 15 rows tall over
# the entry list at 2 units. Three widgets and 20 rows in every other column.
screen('C2-diary-landscape.dc.html', 'c2-diary-landscape', 'C2 Diary and review, landscape, 3 + 2', 1323, 992,
       screen_head_wide('Diary and review', 3, 2), 3, 2,
       view('Diary', DIARY_R, 3, '\n'.join([
           WIDE % (2, '\n'.join([w_page(15, 1), w_entries(5)])),
           COL % '\n'.join([w_calendar(8), w_list('On this day', '', 'onThisDay', 5), w_check('Prompts', '3 of 7', 'prompts', 7, 'note')])])),
       view('Review', REVIEW_R, 2, '\n'.join([
           COL % '\n'.join([w_check('Weekly review', '3 of 9', 'reviewSteps', 9, 'note'), w_list('This week', '', 'thisWeek', 7),
                             w_check('Carried over', '4', 'carried', 4, 'note')]),
           COL % '\n'.join([w_list('Projects', '6', 'reviewProjects', 6), w_list('Waiting', '6', 'waiting', 6),
                             w_list('Next week', '17 tasks', 'planNext', 8)])])),
       'Diary', dict(WAITING=6), FILLS)


# ================================================================ Type and Icons sheets
# Both hold plain <table>s with every row written out, so rows and columns stay editable on the canvas.
TABLE_CSS = '''[data-lx] table{width:100%;border-collapse:separate;border-spacing:0;overflow:clip;table-layout:fixed}
[data-lx] th,[data-lx] td{padding:0 18px 0 0;text-align:left;vertical-align:middle;font-weight:400;border-bottom:var(--rule) solid #000}
[data-lx] thead th{padding-bottom:6px;vertical-align:bottom;font:600 calc(11px*var(--t))/1 var(--display);letter-spacing:.08em;text-transform:uppercase}
[data-lx] tr>:last-child{padding-right:0}
[data-lx] .sm{margin:0;font-size:calc(12px*var(--t));line-height:1.3}'''


def sheet(name, ident, title, w, h, props, css, extra_vars, body, logic):
    root = ('<div data-lx="%s" ref="{{ setRoot }}" style="width: %dpx; height: %dpx; overflow: hidden; background: #fff; color: #000; '
            'font-family: var(--text); font-size: calc(13px * var(--t)); line-height: 1.3; padding: 36px 32px 28px; display: flex; flex-direction: column; gap: 14px; '
            '--t: {{ vT }}; --rule: {{ vRule }}; --display: {{ vDisplay }}; --text: {{ vText }}; %s">' % (ident, w, h, extra_vars))
    props = dict(props)
    props['$preview'] = {'width': w, 'height': h}
    write(name, page(title, FONT + '\n<style>\n' + CSS + '\n' + TABLE_CSS + '\n' + css + '\n</style>', root, body, props, logic.replace('@ID@', ident)))


SHEET_LOGIC = r'''class Component extends DCLogic {
  vars() {
    const p = this.props;
    return Object.assign({
      '--t': String(p.textScale ?? 1),
      '--rule': (p.rule ?? 2) + 'px',
      '--display': (p.display ?? 'Oswald') + ', sans-serif',
      '--text': (p.text ?? 'Inter Tight') + ', sans-serif'
    }, @VARS@);
  }
  apply() {
    const el = this.root || document.querySelector('[data-lx="@ID@"]');
    if (!el) return;
    const v = this.vars();
    Object.keys(v).forEach((k) => el.style.setProperty(k, v[k]));
  }
  componentDidMount() { this.apply(); }
  componentDidUpdate() { this.apply(); }
  renderVals() {
    if (!this.setRoot) this.setRoot = (el) => { this.root = el; this.apply(); };
    const v = this.vars();
    return { setRoot: this.setRoot, vT: v['--t'], vRule: v['--rule'], vDisplay: v['--display'], vText: v['--text'], @VALS@ };
  }
}'''

SHEET_HEAD = '''<header style="display: flex; align-items: flex-end; justify-content: space-between; gap: 32px; padding-bottom: 10px; border-bottom: calc(var(--rule) * 2) solid #000">
<h1 style="margin: 0; white-space: nowrap; font: 600 calc(52px * var(--t))/0.9 var(--display); text-transform: uppercase">@H1@</h1>
<p style="margin: 0; max-width: 800px; font-size: calc(14px * var(--t)); line-height: 1.35">@P@</p>
</header>'''


def sheet_head(h1, p):
    return SHEET_HEAD.replace('@H1@', h1).replace('@P@', p)


def th(label, width):
    return '<th scope="col" style="width: %s%%">%s</th>' % (width, label)


# ---------------------------------------------------------------- Type
FAM = [
    ('Oswald', 'wght 200 to 700', 'Display default. Your pick', 'Condensed and heavy. Fits a long date in a narrow header.'),
    ('Inter Tight', 'wght 100 to 900', 'Text default. Your pick', 'Tight spacing for dense rows. Clear numerals.'),
    ('Bebas Neue', 'None. One weight, capitals only', 'Your pick', 'Display only. Not variable, so it ignores the weight tweak.'),
    ('Roboto Flex', 'wght 100 to 1000, wdth 25 to 151, opsz 8 to 144, GRAD -200 to 150', 'Your pick', 'GRAD darkens strokes on e-ink without moving the layout. Works in both roles.'),
    ('Bricolage Grotesque', 'wght 200 to 800, wdth 75 to 100, opsz 12 to 96', 'Your pick', 'Display with character. Has an optical size axis for small labels.'),
    ('Antonio', 'wght 100 to 700', '', 'Narrow display. An alternative to Oswald.'),
    ('League Gothic', 'wdth 75 to 100. One weight', '', 'Very narrow display. Width is its only axis.'),
    ('Big Shoulders', 'wght 100 to 900, opsz 10 to 72', '', 'Signage display. Tall and square.'),
    ('Anybody', 'wght 100 to 900, wdth 50 to 150', '', 'Widest width range here. One family can do heading and label.'),
    ('Sofia Sans Condensed', 'wght 1 to 1000', '', 'Condensed text. More characters per row than Inter Tight.'),
    ('Instrument Sans', 'wght 400 to 700, wdth 75 to 100', '', 'Text with a width axis for tight columns.'),
    ('Hanken Grotesk', 'wght 100 to 900', '', 'Neutral text. Quiet at small sizes.'),
    ('Schibsted Grotesk', 'wght 400 to 900', '', 'Sturdy text. Nothing lighter than regular, which suits e-ink.'),
    ('Public Sans', 'wght 100 to 900', '', 'Plain text with open numerals.'),
    ('Work Sans', 'wght 100 to 900', '', 'The body face of the GLM Android app.'),
    ('Atkinson Hyperlegible Next', 'wght 200 to 800', '', 'Letterforms drawn to be told apart. Good for small meta text.'),
    ('Geist', 'wght 100 to 900', '', 'Even rhythm. Reads like an interface face.'),
    ('JetBrains Mono', 'wght 100 to 800', '', 'Monospace. Times and counts line up in columns.'),
    ('Recursive', 'wght 300 to 1000, MONO 0 to 1, CASL 0 to 1, slnt -15 to 0', '', 'One family from sans to mono.'),
    ('Literata', 'wght 200 to 900, opsz 7 to 72', '', 'Serif made for long reading on screens.'),
    ('Roboto Serif', 'wght 100 to 900, wdth 50 to 150, opsz 8 to 144, GRAD -50 to 100', '', 'Serif with GRAD, the same e-ink advantage as Roboto Flex.'),
]
assert [f[0] for f in FAM] == FAMILIES


def type_row(f):
    face = 'font-family: %s, sans-serif' % f[0]
    tag = '<div class="tag">%s</div>' % f[2] if f[2] else ''
    return '\n'.join([
        '<tr>',
        '<th scope="row"><div class="cut fam" style="%s">%s</div>%s</th>' % (face, f[0], tag),
        '<td><div class="hs" style="%s">Sun 13 Dec</div></td>' % face,
        '<td><div class="cut ts" style="%s">09:30 Weekly review, 14 pages</div></td>' % face,
        '<td><p class="sm" style="font-size: calc(11px * var(--t))">%s</p></td>' % f[1],
        '<td><p class="sm">%s</p></td>' % f[3],
        '</tr>'])


TYPE_CSS = '''[data-lx] tbody th,[data-lx] tbody td{height:63px}
[data-lx] .fam{font-weight:600;font-synthesis:none;font-size:calc(17px*var(--t));line-height:1.15}
[data-lx] .tag{font:600 calc(10px*var(--t))/1.3 var(--display);letter-spacing:.08em;text-transform:uppercase}
[data-lx] .hs{white-space:nowrap;overflow:hidden;font-weight:var(--hw);font-synthesis:none;font-size:calc(var(--hs)*var(--t));line-height:1;text-transform:var(--tt)}
[data-lx] .ts{font-size:calc(var(--ts)*var(--t));line-height:1.3}'''

type_body = '\n'.join([
    sheet_head('Type', 'Twenty variable families and Bebas Neue, each set as a launcher heading and as row text. Every one can be chosen as Display or Text in the Tweaks of any artboard.'),
    '<table style="width: 100%">', '<thead>', '<tr>',
    th('Family', 20), th('As a heading', 19), th('As row text', 21), th('Axes', 16), th('Note', 24),
    '</tr>', '</thead>', '<tbody>',
    '\n'.join(type_row(f) for f in FAM),
    '</tbody>', '</table>'])

type_logic = (SHEET_LOGIC
              .replace('@VARS@', "{ '--hw': String(p.weight ?? 600), '--hs': (p.size ?? 30) + 'px', '--ts': (p.textSize ?? 13) + 'px', '--tt': (p.caps ?? 'Upper') === 'Upper' ? 'uppercase' : 'none' }")
              .replace('@VALS@', "vHw: v['--hw'], vHs: v['--hs'], vTs: v['--ts'], vTt: v['--tt']"))
type_props = {
    'display': P_DISPLAY, 'text': P_TEXT,
    'weight': {'editor': 'range', 'default': 600, 'min': 300, 'max': 900, 'step': 50, 'section': 'Heading sample'},
    'size': {'editor': 'int', 'default': 30, 'min': 20, 'max': 40, 'unit': 'px', 'section': 'Heading sample'},
    'caps': {'editor': 'enum', 'default': 'Upper', 'options': ['Upper', 'As typed'], 'section': 'Heading sample'},
    'textSize': {'editor': 'int', 'default': 13, 'min': 11, 'max': 18, 'unit': 'px', 'section': 'Row text sample'},
    'textScale': P_TSCALE, 'rule': P_RULE,
}
sheet('Type.dc.html', 'type', 'Type: 20 variable fonts and Bebas Neue', 1323, 1500, type_props,
      '[data-lx]{--hw:600;--hs:30px;--ts:13px;--tt:uppercase}\n' + TYPE_CSS,
      '--hw: {{ vHw }}; --hs: {{ vHs }}; --ts: {{ vTs }}; --tt: {{ vTt }}', type_body, type_logic)

# ---------------------------------------------------------------- Icons
BY_APP = {a['label']: a for a in ICONS['apps']}
EIGHT = [
    # label, shipped colour, ink on it, its grey, ships a themed layer
    ('Notes', '#F08C00', '#000', '#9A9A9A', True), ('Reader', '#2F9E44', '#fff', '#737373', False),
    ('Browser', '#1971C2', '#fff', '#606060', True), ('Mail', '#C92A2A', '#fff', '#5A5A5A', True),
    ('Calendar', '#7048E8', '#fff', '#666666', True), ('Files', '#FFD43B', '#000', '#CFCFCF', True),
    ('Music', '#E64980', '#fff', '#7E7E7E', True), ('Maps', '#0C8599', '#fff', '#636363', False),
]
ICON_CSS = '''[data-lx]{--i:48px;--isw:2}
[data-lx] .it tbody th,[data-lx] .it tbody td{height:88px}
[data-lx] .mt tbody th,[data-lx] .mt tbody td{height:36px;font-size:calc(12px*var(--t))}
[data-lx] svg.art{fill:none;stroke:currentColor;stroke-width:2;stroke-linecap:round;stroke-linejoin:round;width:calc(var(--i)*.55);height:calc(var(--i)*.55)}
[data-lx] svg.tb{fill:none;stroke:currentColor;stroke-width:var(--isw);stroke-linecap:round;stroke-linejoin:round}
[data-lx] svg.ph{fill:currentColor;stroke:none}
[data-lx] .tiles{display:grid;grid-template-columns:repeat(8,minmax(0,1fr));column-gap:8px}
[data-lx] .cell{min-width:0;display:flex;flex-direction:column;align-items:center;gap:4px}
[data-lx] .tile{flex:none;width:var(--i);height:var(--i);display:grid;place-items:center}
[data-lx] .tile svg.tb,[data-lx] .tile svg.ph{width:calc(var(--i)*.7);height:calc(var(--i)*.7)}
[data-lx] .nm{max-width:100%;font-size:calc(11px*var(--t))}
[data-lx] .num{flex:none;width:30px;font:600 calc(30px*var(--t))/0.9 var(--display)}
[data-lx] .pick{display:flex;align-items:center;gap:8px;min-width:0}
[data-lx] .pick svg{width:20px;height:20px}
[data-lx] .by{display:inline-block;padding:3px 6px;border:var(--rule) solid #000;font:600 calc(10px*var(--t))/1 var(--display);letter-spacing:.08em;text-transform:uppercase;white-space:nowrap}
[data-lx] .by.yours{background:#000;color:#fff}'''


def svg(cls, d, view=24):
    return '<svg class="%s" viewBox="0 0 %d %d" aria-hidden="true"><path d="%s"></path></svg>' % (cls, view, view, d)


def tiles(make):
    cells = []
    for e in EIGHT:
        cells.append('<div class="cell">%s</div>' % make(e, BY_APP[e[0]]))
    return '<div class="tiles">\n%s\n</div>' % '\n'.join(cells)


def name(e):
    return '<span class="cut nm">%s</span>' % e[0]


def art(style, e, a):
    return '<span class="tile" style="%s">%s</span>%s' % (style, svg('art', a['d']['tabler']), name(e))


def one_bit(e):
    return ('#fff', '#000') if e[2] == '#000' else ('#000', '#fff')


def themed(e):
    return ('#fff', '#000') if e[4] else one_bit(e)


def icon_row(num, title, how, gain, cost, make):
    return '\n'.join([
        '<tr>',
        '<th scope="row"><div style="display: flex; gap: 10px; align-items: flex-start"><span class="num">%d</span><div style="min-width: 0"><div class="lbl" style="font-size: calc(15px * var(--t)); line-height: 1.1">%s</div><p class="sm" style="margin-top: 4px">%s</p></div></div></th>' % (num, title, how),
        '<td>%s</td>' % tiles(make),
        '<td><p class="sm"><b>Gain.</b> %s</p><p class="sm" style="margin-top: 3px"><b>Cost.</b> %s</p></td>' % (gain, cost),
        '</tr>'])


BY_WORD = {'override': 'Your override', 'role': 'Role table', 'brand': 'Brand', 'name': 'Name', 'tag': 'Tag', 'none': 'None'}


def by_chip(how):
    return '<span class="by%s">%s</span>' % (' yours' if how == 'override' else '', BY_WORD[how])


def match_row(a):
    return '\n'.join([
        '<tr>',
        '<th scope="row"><b>%s</b></th>' % a['label'],
        '<td><div class="pick">%s<span class="cut">%s</span></div></td>' % (svg('tb', a['d']['tabler']), a['tabler']),
        '<td>%s</td>' % by_chip(a['tablerBy']),
        '<td><div class="pick">%s<span class="cut">%s</span></div></td>' % (svg('ph', a['d']['phosphor'], 256), a['phosphor']),
        '<td>%s</td>' % by_chip(a['phosphorBy']),
        '</tr>'])


def match_table(apps):
    return '\n'.join([
        '<table class="mt" style="width: 100%">', '<thead>', '<tr>',
        th('App', 15), th('Tabler', 26), th('Matched by', 17), th('Phosphor', 25), th('Matched by', 17),
        '</tr>', '</thead>', '<tbody>',
        '\n'.join(match_row(a) for a in apps),
        '</tbody>', '</table>'])


N_T = format(ICONS['counts']['tabler'], ',')
N_P = format(ICONS['counts']['phosphor'], ',')
icons_body = '\n'.join([
    sheet_head('App icons', 'A launcher draws every icon itself, so each of these is a setting. Tabler and Phosphor are both bundled. '
               'The launcher matches each app to an icon in either set, and any match can be overridden per app.'),
    '<table class="it" style="width: 100%">', '<thead>', '<tr>',
    th('Treatment', 21), th('Eight apps', 57), th('Tradeoff', 22),
    '</tr>', '</thead>', '<tbody>',
    icon_row(1, 'Colour, as shipped', 'The app&#39;s own adaptive icon, untouched.',
             'Instant recognition.', 'Kaleido colour is 150 ppi and muted, so icons look soft beside 300 ppi text.',
             lambda e, a: art('background: %s; color: %s' % (e[1], e[2]), e, a)),
    icon_row(2, 'Greyscale', 'Saturation set to zero when the icon is drawn.',
             'Keeps each icon&#39;s shape and shading.', 'Mid greys dither on e-ink, and similar icons get hard to tell apart.',
             lambda e, a: art('background: %s; color: %s' % (e[3], e[2]), e, a)),
    icon_row(3, 'One-bit', 'Luminance cut to black or white, with an outline so light tiles keep an edge.',
             'Crisp at 300 ppi with no dither.', 'Fine detail and gradients drop out.',
             lambda e, a: art('background: %s; color: %s; border: var(--rule) solid #000' % one_bit(e), e, a)),
    icon_row(4, 'Themed layer', 'The single-colour layer some apps ship for Android 13 themed icons.',
             'Drawn by the app&#39;s own designer for one colour.', 'Optional for apps. Reader and Maps here ship none and fall back to one-bit.',
             lambda e, a: art('background: %s; color: %s; border: var(--rule) solid #000' % themed(e), e, a)),
    icon_row(5, 'Tabler', '%s outline icons on a 24 px grid. Stroke weight is a setting.' % N_T,
             'One stroke weight across the screen, set to match the rules.', 'Fine detail closes up below about 18 px.',
             lambda e, a: '<span class="tile">%s</span>%s' % (svg('tb', a['d']['tabler']), name(e))),
    icon_row(6, 'Phosphor regular', '%s icons, each in six weights. Regular shown.' % N_P,
             'Rounder, friendlier drawing.', 'Lighter than the 2 px rules beside it.',
             lambda e, a: '<span class="tile">%s</span>%s' % (svg('ph', a['d']['phosphor'], 256), name(e))),
    icon_row(7, 'Phosphor bold', 'The same icons at the bold weight.',
             'Holds its shape at small sizes on e-ink.', 'Busy icons start to fill in.',
             lambda e, a: '<span class="tile">%s</span>%s' % (svg('ph', a['d']['phosphor-bold'], 256), name(e))),
    icon_row(8, 'Phosphor fill', 'The same icons as solid shapes.',
             'Strongest contrast. No thin strokes to break up.', 'Similar silhouettes are harder to tell apart.',
             lambda e, a: '<span class="tile">%s</span>%s' % (svg('ph', a['d']['phosphor-fill'], 256), name(e))),
    icon_row(9, 'Wordmark', 'No icon. The label alone, in the display font.',
             'Densest and fastest to read. Fully monochrome.', 'Long names need a short label.',
             lambda e, a: '<span class="cut" style="max-width: 100%%; font: 600 calc(15px * var(--t))/var(--i) var(--display); letter-spacing: .04em; text-transform: uppercase">%s</span>' % e[0]),
    icon_row(10, 'Monogram or your label', 'Two letters in a block, or any text set per app in the YAML file.',
             'Works for every app with no artwork.', 'You learn the codes.',
             lambda e, a: '<span class="tile" style="background: #000; color: #fff; font: 700 calc(var(--i) * 0.4)/1 var(--display)">%s</span>%s' % (MONO[e[0]], name(e))),
    '</tbody>', '</table>',
    '<section style="display: flex; flex-direction: column; gap: 8px">',
    '<div style="display: flex; align-items: baseline; gap: 24px">',
    '<h2 class="lbl" style="font-size: calc(16px * var(--t)); white-space: nowrap">Default matches</h2>',
    '<p class="sm">For each app the launcher tries, in order: your override, the role table, a brand icon, an icon named like the app, an icon tagged with its name, then a monogram. Overrides and the role table are YAML you edit.</p>',
    '</div>',
    '<div style="display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 28px; align-items: start">',
    match_table(ICONS['apps'][:10]), match_table(ICONS['apps'][10:]),
    '</div>', '</section>'])

icons_logic = (SHEET_LOGIC
               .replace('@VARS@', "{ '--i': (p.iconSize ?? 48) + 'px', '--isw': String(p.iconStroke ?? 2) }")
               .replace('@VALS@', "vI: v['--i'], vIsw: v['--isw']"))
icons_props = {
    'display': P_DISPLAY, 'text': P_TEXT,
    'iconSize': {'editor': 'int', 'default': 48, 'min': 32, 'max': 56, 'unit': 'px', 'section': 'Icons'},
    'iconStroke': P_STROKE,
    'textScale': P_TSCALE, 'rule': P_RULE,
}
sheet('Icons.dc.html', 'icons', 'Icons: Tabler, Phosphor and eight other treatments', 1323, 1500, icons_props, ICON_CSS,
      '--i: {{ vI }}; --isw: {{ vIsw }}', icons_body, icons_logic)


# ================================================================ GLM Android app look
# Concept A redrawn in the GLM Android app design system, following its rules as written:
# six tints of black, square 1dp boxes, 48dp targets, Poppins and Work Sans, words in place of icons.
GLM_FONT = ('<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Poppins:wght@400;500;600;700'
            '&amp;family=Work+Sans:ital,wght@0,100..900;1,100..900&amp;display=swap">')
GLM_HEAD = '<link rel="stylesheet" href="ds/glm-android-app/components/bundle.css">'
GLM_CSS = '''body{margin:0}
.app{box-sizing:border-box;--ink:#000000;--second:#4d4d4d;--rule:#a6a6a6;--band:#dbdbdb;--fill:#f0f0f0;--paper:#ffffff;--font-display:"Poppins",system-ui,sans-serif;--font-body:"Work Sans",system-ui,sans-serif;--font-serif:"Noto Serif",Georgia,serif;--touch-min:48px;--screen-pad:16px;--bar-pad:8px;--gap:8px;--gap-lg:12px;--row-gap:4px;--row-pad-y:8px;--panel-margin:6px;--aside-indent:12px;--chip-x:6px;--chip-y:2px;--button-x:16px;--button-y:8px;--circle-x:8px;--circle-y:12px;--rating-gap:2px;--marker-w:28px;--drawing-h:120px;--stroke-1:1px;--stroke-2:2px;--stroke-dash:1.5px;--stroke-rule:3px}
.app button,.app input{border-radius:0;margin:0}
.app h1,.app h2,.app h3{margin:0}
.app .heading{font:400 13px/17px var(--font-display)}
.app .section{font:600 16.9px/19.5px var(--font-display)}
.app .nb{display:flex;flex-direction:column;gap:4px;min-width:0;padding:0;border:0;background:none;color:inherit;font:inherit;text-align:left;cursor:pointer}
.app .nb .pg{position:relative;flex:1;min-height:72px;width:100%;border:var(--stroke-1) solid var(--ink)}
.app .nb svg{position:absolute;inset:0;width:100%;height:100%;fill:none;stroke:var(--ink);stroke-width:1.2}
.app .nb .ti{font:500 13px/17px var(--font-display)}
.app .cut{display:block;min-width:0;max-width:100%;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.app .inp{flex:1;min-width:0;min-height:var(--touch-min);padding:0 var(--gap-lg);border:var(--stroke-1) solid var(--ink);background:var(--paper);color:var(--ink);font:14px/18px var(--font-body);outline:0}
.app .inp::placeholder{color:var(--second);opacity:1}
.app .wide{width:100%}
.app .check input{width:20px;height:20px;margin:0;appearance:none;border:var(--stroke-1) solid var(--ink);background:var(--paper)}
.app .vh{position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}'''

GLM_TOP = '''<header class="topbar">
<h1 class="heading">Home</h1>
<p class="detail">Sun 13 Dec, week 50</p>
<sc-if value="{{ showStatus }}" hint-placeholder-val="{{ true }}">
<p style="display: flex; align-items: center; gap: var(--gap)"><time datetime="08:14" class="chip">08:14</time><span class="detail">Battery 82%</span></p>
</sc-if>
<label style="flex: 1; min-width: 0; display: flex; margin-left: var(--gap-lg)"><span class="vh">Search</span><input class="inp" type="search" placeholder="Search notebooks, apps and Mux"></label>
</header>
<div class="divider-h"></div>'''


def glm_notebooks(cols, n):
    return '''<section style="flex: 1; min-height: 0; display: flex; flex-direction: column; gap: var(--gap)">
<div style="display: flex; align-items: center; justify-content: space-between; gap: var(--gap-lg)">
<h2 class="section">Notebooks</h2>
<div class="btns"><button class="btn selected" aria-pressed="true">Recent</button><button class="btn">Pinned</button><button class="btn">Folders</button></div>
<div class="btns" style="align-items: center"><button class="btn">Previous</button><p class="detail">Page 1 of 3</p><button class="btn">Next</button></div>
</div>
<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: repeat(%d, minmax(0, 1fr)); grid-auto-rows: minmax(0, 1fr); gap: var(--gap-lg)">
<sc-for list="{{ books }}" as="b" hint-placeholder-count="%d">
<button class="nb" aria-label="{{ b.title }}"><span class="pg"><svg viewBox="0 0 60 80" preserveAspectRatio="none" aria-hidden="true"><path d="{{ b.ink }}" vector-effect="non-scaling-stroke"></path></svg></span><span class="ti cut">{{ b.title }}</span><span class="detail cut">{{ b.meta }}</span></button>
</sc-for>
</div>
</section>''' % (cols, n)


def glm_apps(cols, n):
    return '''<section style="flex: none; display: flex; flex-direction: column; gap: var(--gap)">
<div style="display: flex; align-items: center; justify-content: space-between">
<h2 class="section">Pinned apps</h2>
<button class="btn">All apps</button>
</div>
<div style="display: grid; grid-template-columns: repeat(%d, minmax(0, 1fr)); gap: var(--gap)">
<sc-for list="{{ apps }}" as="a" hint-placeholder-count="%d">
<button class="btn wide">{{ a.label }}</button>
</sc-for>
</div>
</section>''' % (cols, n)


GLM_MUX_HEAD = '''<div style="display: flex; align-items: center; justify-content: space-between; gap: var(--gap-lg)">
<h2 class="section">Mux today</h2>
<p class="detail">Synced 08:12. Saved copy.</p>
<button class="btn">Open Mux</button>
</div>'''


def glm_day(n):
    return '''<div>
<h3 class="heading group-h" style="margin-top: 0">Day</h3>
<div style="margin-top: var(--row-gap)">
<sc-for list="{{ day }}" as="d" hint-placeholder-count="%d">
<button class="entry wide" style="background: var(--paper); color: var(--ink); font: inherit; text-align: left"><span class="chip" style="margin-right: var(--gap-lg)">{{ d.time }}</span><span class="t title">{{ d.title }}</span><span class="detail note">{{ d.note }}</span></button>
</sc-for>
</div>
</div>''' % n


def glm_tasks(n):
    return '''<div>
<h3 class="heading group-h" style="margin-top: 0">Tasks due</h3>
<div class="panel box" style="margin-top: var(--row-gap); padding-top: 0; padding-bottom: 0">
<sc-for list="{{ tasks }}" as="k" hint-placeholder-count="%d">
<label class="check"><span class="m"><input type="checkbox"></span><span class="cut" style="flex: 1">{{ k.title }}</span><span class="label" style="margin-left: var(--gap)">{{ k.tag }}</span></label>
</sc-for>
</div>
</div>''' % n


GLM_CAPTURE = '''<div style="display: flex; gap: var(--gap)">
<label style="flex: 1; min-width: 0; display: flex"><span class="vh">Capture to Inbox</span><input class="inp" type="text" placeholder="Capture to Inbox"></label>
<button class="btn selected">Send</button>
<button class="btn">Inbox 2</button>
</div>'''

GLM_RAIL = '''<div class="divider-v"></div>
<nav aria-label="Launcher" style="flex: none; width: 132px; padding: var(--bar-pad); display: flex; flex-direction: column; gap: var(--gap)">
<button class="btn wide">Tune</button>
<button class="btn wide">Light</button>
<button class="btn wide">Regal</button>
<button class="btn wide">Clean</button>
<div style="flex: 1"></div>
<button class="btn wide">Files</button>
<button class="btn wide">Mux</button>
<button class="btn wide">All apps</button>
<button class="btn wide">Previous</button>
<p class="detail" style="text-align: center">Page 1 of 3</p>
<button class="btn wide">Next</button>
<button class="btn selected wide" style="min-height: calc(var(--touch-min) * 2)">New note</button>
</nav>'''

GLM_LOGIC = r'''class Component extends DCLogic {
  renderVals() {
    const left = (this.props.hand ?? 'Right') === 'Left';
    const inks = [
      'M8 14h30M8 22h44M8 30h38M8 38h42M8 46h24M8 58h40M8 66h28',
      'M8 12h44v20H8zM8 40h20v28H8zM34 40h18M34 48h18M34 56h12',
      'M14 16a6 6 0 1 0 .1 0M40 12h12v10H40zM20 20l20-3M30 44l-12 20h24zM30 26v18',
      'M8 16c6-8 8 8 14 0s8 8 14 0s8 8 14 0M8 30c6-8 8 8 14 0s8 8 14 0M8 44c6-8 8 8 14 0s8 8 14 0s8 8 14 0M8 58c6-8 8 8 14 0'
    ];
    const dated = [
      ['Launcher', '14 pages, 08:10'], ['Kotlin notes', '31 pages, Sat'], ['Daily page', '2 pages, Sat'],
      ['Meeting notes', '9 pages, Fri'], ['Reading notes', '22 pages, Thu'], ['Scratch', '5 pages, Thu'], ['Ideas', '12 pages, Wed'],
      ['Project plan', '7 pages, 8 Dec'], ['Sums', '3 pages, 7 Dec'], ['Diagrams', '18 pages, 5 Dec'], ['Lists', '4 pages, 2 Dec'],
      ['Journal', '40 pages, 30 Nov'], ['Course notes', '26 pages, 28 Nov'], ['Recipes', '6 pages, 25 Nov'],
      ['Garden plan', '3 pages, 21 Nov'], ['Book outline', '11 pages, 19 Nov'], ['Travel', '8 pages, 14 Nov'], ['Budget', '2 pages, 9 Nov'],
      ['Letters', '5 pages, 3 Nov'], ['Maps', '4 pages, 30 Oct']
    ];
    const books = dated.slice(0, @BOOKS@ - 1).concat([['Archive 2025', '64 pages, 12 Jan']])
      .map((b, i) => ({ title: b[0], meta: b[1], ink: inks[(i * 3 + (i >> 2)) % 4] }));
    const apps = @APPS@.slice(0, @APPN@).map((label) => ({ label }));
    const day = [
      ['09:30', 'Weekly review', 'Next'], ['11:00', 'Call', '30 min'], ['12:30', 'Lunch', ''], ['14:30', 'Appointment', '1 h'],
      ['16:00', 'Study block', '1 h'], ['17:30', 'Day end', '']
    ].slice(0, @DAY@).map((d) => ({ time: d[0], title: d[1], note: d[2] }));
    const tasks = [
      ['Sketch the launcher grid', 'Launcher'], ['Read Kotlin chapter 4', 'Study'], ['Back up notebooks', 'Admin'],
      ['Order pen nibs', 'Admin'], ['Plan next week', 'Review'], ['Try Regal on the home page', 'Launcher'],
      ['File loose pages', 'Notes'], ['Renew library card', 'Admin']
    ].slice(0, @TASKS@).map((k) => ({ title: k[0], tag: k[1] }));
    return {
      dir: left ? 'row-reverse' : 'row',
      touch: (this.props.target ?? 48) + 'px',
      showStatus: this.props.status ?? true,
      books, apps, day, tasks
    };
  }
}'''
GLM_PROPS = {
    'hand': {'editor': 'enum', 'default': 'Right', 'options': ['Right', 'Left'], 'section': 'Look'},
    'target': {'editor': 'int', 'default': 48, 'min': 48, 'max': 64, 'unit': 'px', 'section': 'Size'},
    'status': {'editor': 'boolean', 'default': True, 'section': 'Look'},
}


def glm(name, title, w, h, main, nums):
    props = dict(GLM_PROPS)
    props['$preview'] = {'width': w, 'height': h}
    logic = GLM_LOGIC.replace('@APPS@', json.dumps([a['label'] for a in ICONS['apps']]))
    for key, val in nums.items():
        logic = logic.replace('@%s@' % key, str(val))
    assert not re.findall(r'@[A-Z]+@', logic), re.findall(r'@[A-Z]+@', logic)
    root = ('<div class="app" style="width: %dpx; height: %dpx; overflow: hidden; padding-top: 36px; display: flex; flex-direction: {{ dir }}; --touch-min: {{ touch }}">' % (w, h))
    body = '\n'.join([
        '<main style="flex: 1; min-width: 0; display: flex; flex-direction: column">',
        GLM_TOP,
        main,
        '</main>',
        GLM_RAIL])
    write(name, page(title, GLM_FONT + '\n<style>\n' + GLM_CSS + '\n</style>', root, body, props, logic, head=GLM_HEAD))


GLM_PAD = 'padding: var(--gap-lg) var(--screen-pad) var(--screen-pad)'
glm('GLM-portrait.dc.html', 'A in GLM look, portrait', 992, 1323, '\n'.join([
    '<div style="flex: 1; min-height: 0; display: flex; flex-direction: column; gap: var(--gap-lg); %s">' % GLM_PAD,
    glm_notebooks(6, 18), glm_apps(5, 10),
    '<section style="flex: none; display: flex; flex-direction: column; gap: var(--gap)">',
    GLM_MUX_HEAD,
    '<div style="display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); gap: var(--gap-lg)">',
    glm_day(4), glm_tasks(4),
    '</div>',
    GLM_CAPTURE,
    '</section>', '</div>']), {'BOOKS': 18, 'APPN': 10, 'DAY': 4, 'TASKS': 4})

glm('GLM-landscape.dc.html', 'A in GLM look, landscape', 1323, 992, '\n'.join([
    '<div style="flex: 1; min-height: 0; display: grid; grid-template-columns: minmax(0, 1.7fr) minmax(0, 1fr); gap: var(--screen-pad); %s">' % GLM_PAD,
    '<div style="min-width: 0; min-height: 0; display: flex; flex-direction: column; gap: var(--gap-lg)">',
    glm_notebooks(5, 15), glm_apps(5, 10),
    '</div>',
    '<section style="min-width: 0; min-height: 0; display: flex; flex-direction: column; gap: var(--gap)">',
    GLM_MUX_HEAD, glm_day(6), glm_tasks(8),
    '<div style="flex: 1"></div>',
    GLM_CAPTURE,
    '</section>', '</div>']), {'BOOKS': 15, 'APPN': 10, 'DAY': 6, 'TASKS': 8})


# ================================================================ C3: every component on one cell grid
# The screen is a grid of square cells of U dp. 1860 x 2480 device pixels divide into 62 px cells with
# nothing left over, which is 16.53 dp, so the grid is 60 x 80 cells in portrait and 80 x 60 in landscape,
# and a component keeps its size in cells when the tablet turns. The artboards draw the cell at 16.5 px
# (990 x 1320) and leave the spare 2 x 3 px as padding.
# Every component is placed by column, row, width and height in cells, and its strokes are drawn inside
# those cells. A list row and a widget strip are 2 cells tall, so rows meet the same lines in every widget.
U = 16.5
C3_CSS = '''[data-lx]{--u:16.5px}
[data-lx] > *{direction:ltr;min-width:0;min-height:0}
[data-lx] .w3{display:flex;flex-direction:column;overflow:hidden;border:solid #000;border-width:0 var(--rule) var(--rule)}
[data-lx] .h3{margin:0;flex:none;height:calc(var(--u)*2);padding:0 8px;display:flex;align-items:center;justify-content:space-between;gap:8px;background:#000;color:#fff;font:600 calc(12px*var(--t))/1 var(--display);letter-spacing:.08em;text-transform:uppercase;white-space:nowrap}
[data-lx] .r3{flex:none;height:calc(var(--u)*2);display:flex;align-items:center;gap:8px;padding:0 8px;border-top:var(--rule) solid #000;min-width:0}
[data-lx] .o3{overflow:hidden;border-bottom:var(--rule) solid #000}
[data-lx] .o3 .r3{padding:0 4px}
[data-lx] .b3{height:calc(var(--u)*2);padding:0 6px;display:flex;align-items:center;justify-content:center;gap:6px;border:var(--rule) solid #000;font:600 calc(12px*var(--t))/1 var(--text);white-space:nowrap}
[data-lx] .f3{display:flex;align-items:center;gap:8px;padding:0 8px;border:var(--rule) solid #000}
[data-lx] .f3 input{flex:1;min-width:0;-webkit-appearance:none;appearance:none}
[data-lx] .f3 input::-webkit-search-cancel-button,[data-lx] .f3 input::-webkit-search-decoration{display:none}
[data-lx] .i3{flex:none;width:calc(var(--u)*2);height:calc(var(--u)*2);display:flex;align-items:center;justify-content:center}
[data-lx] .t3{flex:none;width:var(--u);height:var(--u);border:var(--rule) solid #000}
[data-lx] .n3{flex:none;font-size:calc(11px*var(--t));white-space:nowrap}
[data-lx] .g3{flex:none;font:600 calc(10px*var(--t))/1 var(--display);letter-spacing:.08em;text-transform:uppercase;white-space:nowrap}
[data-lx] .rb3{flex:none;height:calc(var(--u)*3);display:flex;flex-direction:column;align-items:center;justify-content:center;gap:3px;border-bottom:var(--rule) solid #000;font:600 calc(10px*var(--t))/1 var(--display);letter-spacing:.06em;text-transform:uppercase}
[data-lx] .rb3 svg{width:calc(var(--u)*1.5);height:calc(var(--u)*1.5)}
[data-lx] .r3 svg,[data-lx] .b3 svg,[data-lx] .f3 svg,[data-lx] .i3 svg{width:var(--u);height:var(--u)}
[data-lx] .r3 svg.app{width:calc(var(--u)*1.5);height:calc(var(--u)*1.5)}
[data-lx] .cap{margin:0;font:500 calc(11px*var(--t))/var(--u) var(--text);white-space:nowrap}'''
# ---------------------------------------------------------------- C3 type: one family, ten roles
# Roboto Flex carries every role. A role is a set of axis values. Weight is set through font-weight, optical
# size follows the font size, and the other eleven axes go through font-variation-settings, which reads one
# custom property per axis. An element takes the role of the nearest ancestor that sets those properties.
FONT3 = ('<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Roboto+Flex:'
         'opsz,slnt,wdth,wght,GRAD,XOPQ,XTRA,YOPQ,YTAS,YTDE,YTFI,YTLC,YTUC@'
         '8..144,-10..0,25..151,100..1000,-200..150,27..175,323..603,25..135,649..854,-305..-98,560..788,416..570,528..760'
         '&amp;display=swap">')

# The thirteen axes: tag, name, lowest, highest, the font's own default.
AXES = [('wght', 'Weight', 100, 1000, 400), ('wdth', 'Width', 25, 151, 100), ('opsz', 'Optical size', 8, 144, 14),
        ('GRAD', 'Grade', -200, 150, 0), ('slnt', 'Slant', -10, 0, 0), ('XTRA', 'Counter width', 323, 603, 468),
        ('XOPQ', 'Thick stroke', 27, 175, 96), ('YOPQ', 'Thin stroke', 25, 135, 79), ('YTLC', 'Lowercase height', 416, 570, 514),
        ('YTUC', 'Uppercase height', 528, 760, 712), ('YTAS', 'Ascender height', 649, 854, 750),
        ('YTDE', 'Descender depth', -305, -98, -203), ('YTFI', 'Figure height', 560, 788, 738)]

# key, name, group (d: display tweaks apply, t: text tweaks apply), size px, wght, wdth, tracking em, caps,
# extra axes, classes that already carry this role, sample for the preview. Markup that sets its font inline
# gets a ty- class from tag_roles() when a board is written.
ROLES = [
    ('body', 'Body', 't', 13, 420, 88, 0, False, {}, [], 'Walked early. Finished the grid sketch before breakfast.'),
    ('title', 'Title', 't', 13, 520, 88, 0, False, {}, ['.cut'], 'Sketch the launcher grid'),
    ('meta', 'Meta', 't', 11, 420, 90, 0, False, {'YTLC': 'calc(var(--xh) + 16)'}, ['.n3', '.cap'], '14 pages, 08:10'),
    ('button', 'Button', 't', 12, 620, 88, 0, False, {}, ['.b3'], 'Edit canvas'),
    ('label', 'Label', 'd', 10, 650, 78, .08, True, {'YTLC': '514'}, ['.g3', '.rb3'], 'Launcher &nbsp; Study &nbsp; Admin'),
    ('numeral', 'Numeral', 'd', 14, 650, 66, 0, False, {}, [], '09:30 &nbsp; 11:00 &nbsp; 12:30'),
    ('subheading', 'Subheading', 'd', 12, 650, 74, .08, True, {}, ['.h3'], 'Tasks &nbsp; 16 of 16'),
    ('heading', 'Heading', 'd', 16, 700, 66, .08, True, {}, ['.lbl'], 'Notebooks'),
    ('clock', 'Clock', 'd', 31, 700, 100, 0, False, {}, [], '08:14'),
    ('logo', 'Logo', 'd', 0, 0, 0, 0, False, {}, [], ''),   # a drawing: listed on the Type screen, set by no axis
]


def role_css():
    out = ['[data-lx]{--display:"Roboto Flex",sans-serif !important;--text:"Roboto Flex",sans-serif !important;'
           '--g:0;--dw:0;--dx:0;--tw:0;--tx:0;--xh:514;'
           '--GRAD:var(--g);--slnt:0;--XTRA:468;--XOPQ:96;--YOPQ:79;--YTLC:var(--xh);--YTUC:712;--YTAS:750;--YTDE:-203;--YTFI:738}',
           '[data-lx],[data-lx] *{font-optical-sizing:auto;font-weight:var(--wght) !important;'
           'font-variation-settings:"wdth" var(--wdth),"GRAD" var(--GRAD),"slnt" var(--slnt),"XTRA" var(--XTRA),"XOPQ" var(--XOPQ),'
           '"YOPQ" var(--YOPQ),"YTLC" var(--YTLC),"YTUC" var(--YTUC),"YTAS" var(--YTAS),"YTDE" var(--YTDE),"YTFI" var(--YTFI) !important}']
    for key, name, group, size, wght, wdth, track, caps, extra, sels, sample in ROLES:
        if key == 'logo':
            continue
        who = ['[data-lx]'] if key == 'body' else ['[data-lx] ' + s for s in sels]
        who.append('[data-lx] .ty-' + key)
        w, x = ('--dw', '--dx') if group == 'd' else ('--tw', '--tx')
        vals = ['--wght:calc(%d + var(%s))' % (wght, w), '--wdth:calc(%d + var(%s))' % (wdth, x)]
        vals += ['--%s:%s' % kv for kv in sorted(extra.items())]
        out.append('%s{%s}' % (','.join(who), ';'.join(vals)))
    out.append('[data-lx] strong,[data-lx] strong.cut,[data-lx] b{--wght:calc(700 + var(--tw))}')
    out.append('[data-lx] .cut.ty-face,[data-lx] .ty-face{font-weight:400 !important;font-variation-settings:normal !important}')
    return '\n'.join(out)


C3_TYPE_CSS = role_css()


def tag_roles(body):
    """Give every element that sets its font inline the class of its role, read from the tag and the font."""
    def role_of(tag, style):
        if 'var(--display)' in style:
            if tag == 'time':
                return 'clock'
            if tag == 'h1':
                return 'heading'
            return 'numeral' if 'tabular-nums' in style else 'label'
        if 'font: 600' in style and 'var(--text)' in style:
            return 'button'
        if 'font: 500' in style:
            return 'title'
        if 'font: 400' in style:
            return 'meta'
        return ''

    def fix(m):
        tag, attrs = m.group(1), m.group(2)
        style = re.search(r'\sstyle="([^"]*)"', attrs)
        role = role_of(tag, style.group(1)) if style else ''
        if not role or 'ty-' in attrs:
            return m.group(0)
        if re.search(r'\sclass="', attrs):
            attrs = re.sub(r'(\sclass=")', r'\1ty-%s ' % role, attrs, count=1)
        else:
            attrs = ' class="ty-%s"' % role + attrs
        return '<%s%s>' % (tag, attrs)
    return re.sub(r'<([a-z][a-z0-9-]*)((?:\s[^<>]*)?)>', fix, body)
ROLE_ORDER = (9, 8, 7, 6, 1, 0, 2, 4, 5, 3)   # as listed on the Type screen, largest first


def role_rows():
    return json.dumps([[ROLES[k][1], 'Drawn mark' if ROLES[k][0] == 'logo' else '%d / %d / %d' % ROLES[k][3:6]] for k in ROLE_ORDER])


def axis_rows(key):
    """Every setting of one role: size and line height, the thirteen axes, tracking and capitals."""
    role = [r for r in ROLES if r[0] == key][0]
    size, wght, wdth, track, caps, extra = role[3:9]
    now = dict((tag, default) for tag, name, low, high, default in AXES)
    now.update(wght=wght, wdth=wdth, opsz=size)
    now.update((k, v) for k, v in extra.items() if isinstance(v, int))
    share = lambda v, low, high: round(100.0 * (v - low) / (high - low), 1)
    out = [['size', 'Size, px', str(size), share(size, 8, 72)], ['line', 'Line height', '1.00', share(1.0, .8, 1.6)]]
    for tag, name, low, high, default in AXES:
        out.append([tag, name, 'Auto' if tag == 'opsz' else str(now[tag]), share(now[tag], low, high)])
    out.append(['trck', 'Tracking, em', '%.2f' % track, share(track, -.05, .2)])
    out.append(['case', 'Capitals', 'On' if caps else 'Off', 100 if caps else 0])
    return json.dumps(out)
C3_TYPE_PROPS = {
    'grade': {'editor': 'range', 'default': 0, 'min': -200, 'max': 150, 'step': 10, 'section': 'Type'},
    'displayWeight': {'editor': 'range', 'default': 0, 'min': -300, 'max': 200, 'step': 10, 'section': 'Type'},
    'displayWidth': {'editor': 'range', 'default': 0, 'min': -30, 'max': 60, 'step': 2, 'section': 'Type'},
    'textWeight': {'editor': 'range', 'default': 0, 'min': -200, 'max': 300, 'step': 10, 'section': 'Type'},
    'textWidth': {'editor': 'range', 'default': 0, 'min': -40, 'max': 40, 'step': 2, 'section': 'Type'},
    'xHeight': {'editor': 'range', 'default': 514, 'min': 416, 'max': 554, 'step': 2, 'section': 'Type'},
}
C3_TYPE_VARS = ('--g: {{ vGrade }}; --dw: {{ vDw }}; --dx: {{ vDx }}; --tw: {{ vTw }}; --tx: {{ vTx }}; --xh: {{ vXh }}; ')
NEED = set()


def at(c, r, w, h):
    return 'grid-area: %d / %d / span %d / span %d' % (r, c, h, w)


def rows(src, n):
    """Ask for the first n rows of a sample list, and give back the name the template reads them by."""
    NEED.add((src, n))
    return '%s_%d' % (src, n)


ROW = {
    'pair': '<div class="r3"><span class="cut" style="flex: 1">{{ r.title }}</span><span class="n3">{{ r.note }}</span></div>',
    'plain': '<div class="r3"><span class="cut" style="flex: 1">{{ r.title }}</span></div>',
    'tag': '<div class="r3"><button class="t3" aria-label="Mark done" style="background: {{ r.box }}"></button><span class="cut" style="flex: 1">{{ r.title }}</span><span class="g3">{{ r.note }}</span></div>',
    'note': '<div class="r3"><button class="t3" aria-label="Mark done" style="background: {{ r.box }}"></button><span class="cut" style="flex: 1">{{ r.title }}</span><span class="n3">{{ r.note }}</span></div>',
    'tick': '<div class="r3"><button class="t3" aria-label="Mark done" style="background: {{ r.box }}"></button><span class="cut" style="flex: 1">{{ r.title }}</span></div>',
    'day': '<div class="r3" style="background: {{ r.bg }}; color: {{ r.fg }}; border-top-color: {{ r.edge }}"><span style="flex: none; width: calc(var(--u) * 2.5); font: 600 calc(14px * var(--t))/1 var(--display); font-variant-numeric: tabular-nums">{{ r.time }}</span><span class="cut" style="flex: 1">{{ r.title }}</span><span class="n3">{{ r.note }}</span></div>',
    'pick': '<button class="r3" aria-pressed="{{ r.on }}" style="width: 100%; background: {{ r.bg }}; color: {{ r.fg }}"><span class="cut" style="flex: 1">{{ r.title }}</span><span class="n3">{{ r.note }}</span></button>',
    'axis': ('<div class="r3" style="padding-right: 0"><span class="g3" style="width: calc(var(--u) * 3); text-transform: none">{{ r.tag }}</span>'
             '<span class="cut" style="flex: 1">{{ r.title }}</span>'
             '<span aria-hidden="true" style="flex: none; width: calc(var(--u) * 8); height: var(--u); display: flex; border: var(--rule) solid #000">'
             '<span style="width: {{ r.pct }}; background: #000"></span></span>'
             '<span class="n3" style="width: calc(var(--u) * 3); text-align: right; font-variant-numeric: tabular-nums">{{ r.note }}</span>'
             '<button class="i3" aria-label="Less" style="border-left: var(--rule) solid #000; font-size: calc(16px * var(--t))">&minus;</button>'
             '<button class="i3" aria-label="More" style="border-left: var(--rule) solid #000; font-size: calc(16px * var(--t))">+</button></div>'),
    'entry': '<div class="r3"><span style="flex: none; width: calc(var(--u) * 5); font: 600 calc(14px * var(--t))/1 var(--display); white-space: nowrap">{{ r.title }}</span><span class="cut" style="flex: 1">{{ r.line }}</span><span class="n3">{{ r.note }}</span></div>',
}
CAPTURE_ROW = ('<div class="r3" style="padding-right: 0"><label style="flex: 1; min-width: 0; display: flex"><span class="vh">Capture to Inbox</span>'
               '<input type="text" placeholder="Capture" style="flex: 1; min-width: 0"></label>'
               '<button style="align-self: stretch; padding: 0 10px; background: #000; color: #fff; font: 600 calc(12px * var(--t))/1 var(--text)">Send</button></div>')


def each(src, n, kind):
    return '<sc-for list="{{ %s }}" as="r" hint-placeholder-count="%d">\n%s\n</sc-for>' % (rows(src, n), n, ROW[kind])


def widget(title, right, inner, n):
    """A widget is a strip and n rows, so it is 2 + 2n cells tall. Returns (cells tall, html for a place)."""
    head = '%s <span>%s</span>' % (title, right) if right else title
    return (2 + 2 * n, lambda place: '<section class="w3" style="%s">\n<h3 class="h3">%s</h3>\n%s\n</section>' % (place, head, inner))


def w3(title, right, src, n, kind='pair'):
    return widget(title, right, each(src, n, kind), n)


def w3_inbox(n):
    return widget('Inbox', '6', CAPTURE_ROW + '\n' + each('inbox', n - 1, 'plain'), n)


def w3_page(n):
    inner = '''<div style="flex: 1; position: relative; overflow: hidden">
%s
<div style="position: absolute; right: var(--u); bottom: var(--u); display: flex; gap: var(--u)">
<button class="b3" style="width: calc(var(--u) * 4); background: #fff">Pages</button>
<button class="b3" style="width: calc(var(--u) * 4); background: var(--accent); border-color: var(--accent); color: #fff">Write</button>
</div>
</div>''' % ink_page()
    return widget('Today&#39;s page', 'Sun 13 Dec, page 1 of 2', inner, n)


def w3_calendar(counts):
    """December 2026 on 14 columns, so a day is a square of 2 x 2 cells. Six rows for the month, then counts."""
    cell = '<span style="flex: 1; align-self: stretch; display: flex; align-items: center; justify-content: center%s">%s</span>'
    num = 'font: 600 calc(14px * var(--t))/1 var(--display); font-variant-numeric: tabular-nums'
    out = ['<div class="r3" style="padding: 0; gap: 0; font: 600 calc(10px * var(--t))/1 var(--display); letter-spacing: .08em">%s</div>'
           % ''.join(cell % ('', d) for d in 'MTWTFSS')]
    written = {1, 2, 3, 5, 6, 7, 8, 9, 10, 11, 12}
    for week in range(5):
        cells = []
        for col in range(7):
            day = week * 7 + col
            if day < 1 or day > 31:
                cells.append(cell % ('', ''))
            elif day == 13:
                cells.append(cell % ('; background: var(--accent); color: #fff; ' + num, '<span aria-label="Today, 13 December">13</span>'))
            elif day in written:
                cells.append(cell % ('; ' + num, '<span style="padding: 0 2px 2px; border-bottom: var(--rule) solid #000">%d</span>' % day))
            else:
                cells.append(cell % ('; ' + num, day))
        out.append('<div class="r3" style="padding: 0; gap: 0">%s</div>' % ''.join(cells))
    return widget('December 2026', 'Week 50', '\n'.join(out) + '\n' + each('month', counts, 'pair'), 6 + counts)


def stack(c, r, w, widgets):
    """Widgets one under another from row r, with no cells between them. Returns (html, next free row)."""
    out = []
    for tall, make in widgets:
        out.append(make(at(c, r, w, tall)))
        r += tall
    return '\n'.join(out), r


def band(r, places, widgets):
    """Widgets side by side on one row: places are (column, width) pairs."""
    return '\n'.join(make(at(c, r, w, tall)) for (c, w), (tall, make) in zip(places, widgets))


# The header as the owner drew it on the canvas: the logo in outline, the date in bold over the week and the day
# of the year, then the clock and battery behind a rule. In portrait that rule stands on the left edge of
# column `split`, the edge of the field under it.
# The Mux wordmark as its owner drew it on the identity canvas: a light micro sign in front of the switch mark,
# which together read "mux". It is a drawing, so no type role or axis touches it. One ink by default, because the
# panel is sharpest in black. The logoColour tweak fills it with the identity's three colours.
MUX_MU = ('M0.005 39.244V26.033H0.935V31.945Q0.935 33.326 1.658 34.017Q2.381 34.708 3.593 34.708Q4.512 34.708 5.254 34.3'
          'Q5.996 33.891 6.434 33.118Q6.873 32.344 6.873 31.258V26.033H7.803V35.336H7.021L6.952 33.376Q6.557 34.352 5.643 34.937'
          'Q4.73 35.522 3.528 35.522Q2.672 35.522 1.985 35.168Q1.298 34.814 0.935 34.111V39.244Z')
MUX_COLOURS = {'mu': '#0254b5', 'arm': '#1cc8b7', 'bar': '#a6e22e'}


def mux_logo(cells=3):
    """The wordmark cut to its own edges (56.5 by 49 units), drawn `cells` cells high."""
    return ('<svg role="img" aria-label="Mux" viewBox="0 7.5 56.5 49" style="flex: none; display: block; '
            'height: calc(var(--u) * %s); width: calc(var(--u) * %s * 56.5 / 49)">'
            '<path d="%s" style="fill: {{ lgMu }}"></path>'
            '<path d="M17.43 28.32 L9.76 20.64 A7.7 7.7 0 0 1 20.64 9.76 L28.32 17.43 Z" style="fill: {{ lgArm }}"></path>'
            '<path d="M35.68 46.57 L43.36 54.24 A7.7 7.7 0 0 0 54.24 43.36 L46.57 35.68 Z" style="fill: {{ lgArm }}"></path>'
            '<path d="M15.2 48.8 L48.8 15.2" style="fill: none; stroke: {{ lgBar }}; stroke-width: 15.4; stroke-linecap: round"></path></svg>'
            % (cells, cells, MUX_MU))
STATUS3 = '''<div style="display: flex; align-items: baseline; gap: 10px; ''' + PAIR + '''; padding-left: 14px; border-left: var(--rule) solid #000; white-space: nowrap">
<time class="ty-clock" datetime="08:14" style="font-size: calc(31px * var(--t)); line-height: 1.1; font-variant-numeric: tabular-nums">08:14</time>
<p class="ty-label" style="margin: 0; display: flex; align-items: center; gap: 6px; font-size: calc(13px * var(--t)); line-height: 1; letter-spacing: .04em">''' + BATT_IC + '''<span class="vh">Battery</span>82%</p>
</div>'''


def identity(split=None, row=3):
    """split: the column the clock's rule stands on. None lets the clock follow the date, as in landscape."""
    left = '\n'.join([
        '<h1 style="margin: 0; line-height: 0">%s</h1>' % mux_logo(),
        '<p class="ty-title" style="margin: 0; %s; white-space: nowrap; font-size: calc(13px * var(--t)); line-height: calc(16px * var(--t))">'
        '<b>Sun 13 Dec</b><br>week 50 &bull; day 347</p>' % PAIR])
    show = '<sc-if value="{{ showStatus }}" hint-placeholder-val="{{ true }}">\n%s\n</sc-if>'
    box = '<div style="%s; display: flex; align-items: flex-end; gap: 14px">\n%s\n</div>'
    if split is None:
        return box % (at(2, row, 30, 3), left + '\n' + show % STATUS3)
    return box % (at(2, row, split - 2, 3), left) + '\n' + show % (box % (at(split, row, 12, 3), STATUS3))


def field3(place, key, label, hint, kind='text'):
    return ('<label class="f3" style="%s">%s<span class="vh">%s</span><input type="%s" placeholder="%s"></label>'
            % (place, ic(key), label, kind, hint))


def controls(r, search, add, group):
    """The header's three controls, each given the columns of the body part it sits over."""
    return '\n'.join([
        field3(at(search[0], r, search[1], 2), 'search', 'Search', 'Search notebooks and apps', 'search'),
        field3(at(add[0], r, add[1], 2), 'new', 'Quick add', 'Add a task, note or event'),
        '<div style="%s; display: flex">' % at(group[0], r, group[1], 2),
        '<button class="b3" style="flex: 1 1 auto; background: #000; color: #fff">Add</button>',
        '<button class="b3" style="flex: 1 1 auto; margin-left: calc(var(--rule) * -1); font-variant-numeric: tabular-nums">Timer 00:42</button>',
        '<button class="b3" style="flex: 1 1 auto; margin-left: calc(var(--rule) * -1)">Edit canvas</button>',
        '</div>'])


def head_rule(r, w):
    return ('<div aria-hidden="true" style="%s; display: flex; align-items: center"><div style="flex: 1; height: calc(var(--rule) * 2); background: #000"></div></div>'
            % at(2, r, w, 1))


def split_rule(c, r, h):
    return ('<div aria-hidden="true" style="%s; display: flex; justify-content: center"><div style="width: var(--rule); background: #000"></div></div>'
            % at(c, r, 1, h))


def pager3(prev, word, nxt):
    return ('<div style="display: flex; align-items: center; height: calc(var(--u) * 2)">'
            '<button class="i3" aria-label="%s">%s</button>'
            '<span style="padding: 0 4px; font: 600 calc(13px * var(--t))/1 var(--display); letter-spacing: .06em; white-space: nowrap">%s</span>'
            '<button class="i3" aria-label="%s">%s</button></div>' % (prev, ic('prev'), word, nxt, ic('fwd')))


def word3(word):
    return ('<span style="height: calc(var(--u) * 2); display: flex; align-items: center; font: 600 calc(13px * var(--t))/1 var(--display); '
            'letter-spacing: .06em; white-space: nowrap">%s</span>' % word)


def view_title(c, r, w, title, right):
    """Two cells tall: the title on the left, a pager or a word on the right."""
    return '''<div style="%s; display: flex; align-items: center; justify-content: space-between; gap: 8px">
<h2 class="lbl" style="height: calc(var(--u) * 2); display: flex; align-items: center; font-size: calc(16px * var(--t))">%s</h2>
%s
</div>''' % (at(c, r, w, 2), title, right)


def rb3(label, glyph, extra=''):
    return '<button class="rb3"%s>%s%s</button>' % (extra, ic(glyph), label)


RAIL3_TOP = [('Tune', 'tune'), ('Light', 'light'), ('Regal', 'regal'), ('Clean', 'clean')]
RAIL3_NAV = [('Home', 'home'), ('Today', 'today'), ('Diary', 'diary')]


def rail3(c, r, h, on, pages='1 / 1'):
    """The rail is 3 cells wide. Every button is a square of 3 x 3 cells with its stroke inside, and the
    accent button is 3 x 5."""
    return '\n'.join([
        '<nav aria-label="Launcher" style="%s; display: flex; flex-direction: column; border-left: {{ railL }}; border-right: {{ railR }}">' % at(c, r, 3, h)]
        + [rb3(word, key, ON if word == on else '') for word, key in RAIL3_TOP]
        + ['<div style="flex: 1; border-bottom: var(--rule) solid #000"></div>']
        + [rb3(word, key, ON if word == on else '') for word, key in RAIL3_NAV]
        + [rb3('Back', 'back', ' aria-label="Previous page"'),
           '<p style="margin: 0; flex: none; height: calc(var(--u) * 2); display: flex; align-items: center; justify-content: center; border-bottom: var(--rule) solid #000; '
           'font: 600 calc(13px * var(--t))/1 var(--display); letter-spacing: .06em">%s</p>' % pages,
           rb3('Next', 'next', ' aria-label="Next page"'),
           rb3('Note', 'new', ' aria-label="New note" style="height: calc(var(--u) * 5); border-bottom: 0; background: var(--accent); color: #fff"'),
           '</nav>'])


def tabs3(c, r):
    out = []
    for i, word in enumerate(['Recent', 'Pinned', 'Folders']):
        on = ' aria-pressed="true"' if i == 0 else ''
        ink = '; background: #000; color: #fff' if i == 0 else ''
        out.append('<button class="b3"%s style="%s%s">%s</button>' % (on, at(c + 7 * i, r, 6, 2), ink, word))
    return '\n'.join(out)


def new_notebook(c, r):
    """One tap makes a notebook of a kind: a group of 20 x 2 with shared strokes. Pen, Text and Infinite open the
    name builder with the kind set. Quick skips it and names the notebook by the quick pattern."""
    seg = 'flex: 1 1 0; min-width: 0; margin-left: calc(var(--rule) * -1)'
    return '\n'.join([
        '<div role="group" aria-label="New notebook" style="%s; display: flex">' % at(c, r, 20, 2),
        '<span class="b3" style="flex: 1 1 0; min-width: 0; background: #000; color: #fff">%sNew</span>' % ic('new'),
        '\n'.join('<button class="b3" style="%s">%s</button>' % (seg, word) for word in ['Pen', 'Text', 'Infinite', 'Quick']),
        '</div>'])


def thumbs3(c, r, n, tile, gap):
    """Notebook tiles, 3 across. A thumbnail is 6 x 8 cells (3:4, as the page is) over a caption of 2 cells.
    `tile` is the pitch from one row of tiles to the next and `gap` the clear cells above each thumbnail."""
    down = n // 3
    return '''<div style="%s; display: grid; grid-template-columns: repeat(3, calc(var(--u) * 6)); column-gap: var(--u); grid-auto-rows: calc(var(--u) * %d)">
<sc-for list="{{ %s }}" as="b" hint-placeholder-count="%d">
<button aria-label="{{ b.title }}" style="display: flex; flex-direction: column; align-items: stretch; min-width: 0; padding-top: calc(var(--u) * %d)">
<span style="position: relative; flex: none; height: calc(var(--u) * 8); border: var(--rule) solid #000"><svg viewBox="0 0 60 80" preserveAspectRatio="none" aria-hidden="true" style="position: absolute; inset: 0; width: 100%%; height: 100%%; stroke-width: 1.4"><path d="{{ b.ink }}" vector-effect="non-scaling-stroke"></path></svg></span>
<span class="cut" style="flex: none; height: var(--u); font: 600 calc(12px * var(--t))/var(--u) var(--text)">{{ b.title }}</span>
<span class="cut" style="flex: none; height: var(--u); font: 400 calc(11px * var(--t))/var(--u) var(--text)">{{ b.meta }}</span>
</button>
</sc-for>
</div>''' % (at(c, r, 20, tile * down), tile, rows('books', n), n, gap)


APP3 = '''<sc-for list="{{ %s }}" as="a" hint-placeholder-count="%d">
<button class="r3" aria-label="{{ a.label }}">
<sc-if value="{{ showGlyph }}" hint-placeholder-val="{{ true }}"><svg class="ic app" viewBox="0 0 24 24" aria-hidden="true"><path d="{{ a.d }}"></path></svg></sc-if>
<sc-if value="{{ showMono }}" hint-placeholder-val="{{ false }}"><span style="flex: none; width: calc(var(--u) * 1.5); background: #000; color: #fff; font: 700 calc(11px * var(--t))/calc(var(--u) * 1.5) var(--display); text-align: center">{{ a.mono }}</span></sc-if>
<sc-if value="{{ showWord }}" hint-placeholder-val="{{ true }}"><span class="cut" style="font: 500 calc(13px * var(--t))/1.1 var(--text)">{{ a.label }}</span></sc-if>
</button>
</sc-for>'''


def apps3(c, r, w, n, across):
    """Pinned apps as open rows of 2 cells, `across` columns of them."""
    return ('<div class="o3" style="%s; display: grid; grid-template-columns: repeat(%d, minmax(0, 1fr)); column-gap: var(--u); grid-auto-rows: calc(var(--u) * 2)">\n%s\n</div>'
            % (at(c, r, w, 2 * n // across), across, APP3 % (rows('apps', n), n)))


APP3_FIXED = '''<button class="r3" aria-label="%s" style="width: 100%%">
<sc-if value="{{ showGlyph }}" hint-placeholder-val="{{ true }}">%s</sc-if>
<sc-if value="{{ showMono }}" hint-placeholder-val="{{ false }}"><span style="flex: none; width: calc(var(--u) * 1.5); background: #000; color: #fff; font: 700 calc(11px * var(--t))/calc(var(--u) * 1.5) var(--display); text-align: center">%s</span></sc-if>
<sc-if value="{{ showWord }}" hint-placeholder-val="{{ true }}"><span class="cut" style="font: 500 calc(13px * var(--t))/1.1 var(--text)">%s</span></sc-if>
</button>'''


def app_group(name, count, src, n, fixed=()):
    """One app group as rows of 2 cells: a title row with the group's size, then n apps. The title row opens
    the whole group. `fixed` adds apps the sample icon list lacks, as (label, monogram, icon key)."""
    title = ('<button class="lbl r3" aria-label="Open %s, %d apps" style="width: 100%%; padding: 0 4px; justify-content: space-between"><span>%s</span>'
             '<span style="display: flex; align-items: center; gap: 2px">%d%s</span></button>' % (name, count, name, count, ic('fwd')))
    listed = APP3.replace('<button class="r3"', '<button class="r3" style="width: 100%%"') % (rows(src, n), n)
    extra = [APP3_FIXED % (label, ic(key).replace('class="ic"', 'class="ic app"'), mono, label) for label, mono, key in fixed]
    return '\n'.join([title, listed] + extra)


def app_groups(c, r, w, groups):
    """App groups one under another in an open panel. Each group is (name, count, sample list, shown, fixed)."""
    tall = sum(2 + 2 * (g[3] + len(g[4])) for g in groups)
    return '<div class="o3" style="%s">\n%s\n</div>' % (at(c, r, w, tall), '\n'.join(app_group(*g) for g in groups))


SYSTEM_FIXED = (('Keyboard', 'Kb', 'keyboard'), ('Launcher', 'La', 'launcher'))
C3_EXTRA = r''',
      showGrid: this.props.grid ?? @GRID@,
      lgMu: (this.props.logoColour ?? false) ? '#0254b5' : '#000', lgArm: (this.props.logoColour ?? false) ? '#1cc8b7' : '#000',
      lgBar: (this.props.logoColour ?? false) ? '#a6e22e' : '#000',
      vGrade: String(this.props.grade ?? 0), vDw: String(this.props.displayWeight ?? 0), vDx: String(this.props.displayWidth ?? 0),
      vTw: String(this.props.textWeight ?? 0), vTx: String(this.props.textWidth ?? 0), vXh: String(this.props.xHeight ?? 514),
      rtl: left ? 'rtl' : 'ltr',
      ...(() => {
        const pool = [['Draft the widget list', 'Launcher'], ['Read Kotlin chapter 5', 'Study'], ['Pay the invoice', 'Admin'],
          ['Tidy the desk', 'Home'], ['Outline the settings page', 'Launcher'], ['Book the service', 'Admin'],
          ['Revise chapter 4 notes', 'Study'], ['Sort the notebook folders', 'Notes'], ['Test paging on device', 'Launcher'],
          ['Water the seedlings', 'Home'], ['Write the weekly summary', 'Review'], ['Check the YAML keys', 'Launcher'],
          ['Return the parcel', 'Admin'], ['Practice exercises 5.1', 'Study'], ['Label the templates', 'Notes'],
          ['Draw the icon grid', 'Launcher'], ['Call the library', 'Admin'], ['Plan the weekend', 'Home'],
          ['Merge loose pages', 'Notes'], ['Try the rows split', 'Launcher'], ['Renew the domain', 'Admin'],
          ['Summarise chapter 5', 'Study'], ['Clear the downloads', 'Admin'], ['Measure the shelf', 'Home']];
        const run = (from, n) => Array.from({ length: n }, (_, i) => pool[(from + i) % pool.length])
          .map((k) => ({ title: k[0], note: k[1], box: 'transparent' }));
        const steps = (list) => list.map((r) => ({ title: r[0], note: r[1], box: r[2] ? '#000' : 'transparent' }));
        const picks = (list, sel) => list.map((r, i) => ({ title: r[0], note: r[1] || '', on: i === sel ? 'true' : 'false',
          bg: i === sel ? '#000' : 'transparent', fg: i === sel ? '#fff' : '#000' }));
        const week = [['Mon 14 Dec', '4 tasks'], ['Tue 15 Dec', '2 tasks'], ['Wed 16 Dec', '5 tasks'], ['Thu 17 Dec', '3 tasks'],
          ['Fri 18 Dec', '2 tasks'], ['Sat 19 Dec', '1 task'], ['Sun 20 Dec', 'Review']];
        const S = {
          day: dayList.concat([{ time: '22:00', title: 'Lights out', note: '', bg: 'transparent', fg: '#000', edge: '#000' }]),
          tasks: taskList.map((k) => ({ title: k.title, note: k.tag, box: 'transparent' })).concat(run(0, 2)),
          inbox: inboxList.concat(pairs([['Idea: a week strip'], ['Scan the receipt']])),
          waiting: waitingList.concat(pairs([['Warranty claim', '2 weeks'], ['Booking confirmation', 'Wed']])),
          duties: dutyList.concat(pairs([['Vacuum', 'Sun']])),
          projects: pairs([['Launcher', '6 open'], ['Kotlin course', '3 open'], ['Garden', '2 open'], ['Reading list', '5 open'],
            ['Home office', '1 open'], ['Archive 2025', 'Stalled']]),
          week: pairs(week),
          next: pairs(week.concat([['Unscheduled', '9 tasks'], ['Someday', '7']])),
          mon: run(0, 10), tue: run(6, 8), wed: run(13, 8), thu: run(20, 8), fri: run(2, 8), sat: run(9, 8), sun: run(16, 8), loose: run(11, 8),
          someday: pairs([['Learn bookbinding', ''], ['Stylus shortcut sheet', ''], ['Scan the old notebooks', ''], ['Second pen profile', ''],
            ['A reading stand', ''], ['Colour test pages', ''], ['Template for letters', '']]),
          overdue: steps([['Send the form', '3 days'], ['Book the check-up', '2 days'], ['Reply to the quote', '1 day'], ['Update the backup', '1 day']]),
          habits: steps([['Read 20 pages', '9 days', 1], ['Walk', '4 days', 1], ['Diary page', '12 days', 0], ['Stretch', '2 days', 0]]),
          focus: pairs([['Timer', '00:42'], ['Today', '2 h 10'], ['Sessions', '3'], ['Longest', '50 min']]),
          steps: steps([['Clear the inbox', '6 left', 1], ['Empty loose pages', 'Done', 1], ['Review the calendar', 'Done', 1],
            ['Check waiting', '8 items', 0], ['Review projects', '6', 0], ['Review someday', '7', 0], ['Pick three goals', 'Open', 0],
            ['Plan next week', 'Open', 0], ['Write the summary', 'Open', 0]]),
          thisweek: pairs([['Tasks done', '23'], ['Tasks added', '31'], ['Inbox cleared', '14'], ['Diary pages', '12'],
            ['Focus time', '9 h 20'], ['Notebook pages', '41'], ['Carried over', '6']]),
          carried: steps([['Order pen nibs', '2 weeks'], ['Renew library card', '1 week'], ['Export the course notes', '1 week'],
            ['File loose pages', '1 week'], ['Charge the pen case', '3 days'], ['Clean the screen', '2 days']]),
          goals: steps([['Ship the grid sheet', '', 0], ['Finish chapter 5', '', 0], ['Three diary pages', '', 0]]),
          review: pairs([['Weekly review', 'Today'], ['Clear the inbox', '6 left'], ['Check waiting', '8 items'], ['Plan next week', 'Open'], ['Write the summary', 'Open']]),
          plan: pairs(week),
          entries: [['Sat 12 Dec', 'Walked early. Finished the grid sketch.', '2 pages'],
            ['Fri 11 Dec', 'Short day. Notes from the call.', '1 page'],
            ['Thu 10 Dec', 'Long study block, chapter 4 done.', '3 pages'],
            ['Wed 9 Dec', 'Quiet. Sorted the folders.', '1 page'],
            ['Tue 8 Dec', 'First pass at the widget sizes.', '2 pages'],
            ['Mon 7 Dec', 'Week plan, three goals.', '1 page'],
            ['Sun 6 Dec', 'Weekly review, long entry.', '4 pages'],
            ['Sat 5 Dec', 'Diagrams for the launcher.', '2 pages'],
            ['Fri 4 Dec', 'No entry.', ''],
            ['Thu 3 Dec', 'Rain. Read two chapters.', '1 page']].map((e) => ({ title: e[0], line: e[1], note: e[2] })),
          diary: pairs([['Sat 12 Dec', '2 pages'], ['Fri 11 Dec', '1 page'], ['Thu 10 Dec', '3 pages'], ['Wed 9 Dec', '1 page'],
            ['Tue 8 Dec', '2 pages'], ['Mon 7 Dec', '1 page'], ['Sun 6 Dec', '4 pages'], ['Sat 5 Dec', '2 pages']]),
          month: pairs([['Entries this month', '11'], ['Pages this month', '21'], ['Longest run', '9 days'], ['Pages this year', '412']]),
          onthisday: pairs([['13 Dec 2025', '2 pages'], ['13 Nov 2026', '1 page'], ['13 Oct 2026', '3 pages'], ['13 Sep 2026', '1 page'], ['13 Aug 2026', '2 pages']]),
          prompts: steps([['Three good things', 'Done', 1], ['What moved today', 'Done', 1], ['What is stuck', 'Open', 0], ['First step tomorrow', 'Open', 0],
            ['Sleep', '7 h', 1], ['Energy', 'Open', 0], ['One line for the week', 'Open', 0]]),
          device: pairs([['Wi-Fi', 'On'], ['Bluetooth', 'Off'], ['Storage', '41 GB'], ['Sync', '08:10']]),
          apps: appList,
          boox: ['Notes', 'Reader', 'Library', 'Store', 'Files', 'Dictionary', 'Gallery', 'Recorder', 'Calendar', 'Calculator', 'Clock', 'Music']
            .map((n) => appList.find((a) => a.label === n)),
          mine: ['Browser', 'Mail', 'Docs', 'Maps', 'Code', 'Terminal', 'Camera'].map((n) => appList.find((a) => a.label === n)),
          system: ['Settings'].map((n) => appList.find((a) => a.label === n)),
          areas: picks([['Work'], ['Study'], ['Home'], ['Personal'], ['Admin'], ['Health'], ['Money'], ['Travel'], ['New area', '+']], 1),
          topics: picks([['Course notes'], ['Kotlin course'], ['Language'], ['Maths'], ['Reading list'], ['Research'], ['Writing'], ['Unsorted'], ['New topic', '+']], 1),
          kinds: picks([['Notes'], ['Meeting'], ['Journal'], ['Sketch'], ['Plan'], ['Log'], ['Draft'], ['Review'], ['New kind', '+']], 1),
          stamps: picks([['Date', '2026-12-13'], ['Date and time', '12-13 08:14'], ['Week', '2026-W50'], ['Month', '2026-12'], ['Year', '2026'],
            ['Number', '03'], ['Date and number', '12-13 01'], ['None', ''], ['New stamp', '+']], 0),
          types: picks([['Pen', 'Pages'], ['Text', 'Typed'], ['Infinite', 'One canvas'], ['Quick', 'No name step']], 0),
          templates: picks([['Blank'], ['Lined'], ['Grid'], ['Dotted']], 1),
          folders: picks([['Study / Kotlin course', 'From name'], ['Study', ''], ['Choose a folder', ''], ['No folder', '']], 0),
          thens: picks([['Open now'], ['Pin to Home'], ['Link to a project'], ['Stay here']], 0),
          presets: pairs([['Daily page', 'Personal / Journal / Daily page 2026-12-13'], ['Meeting, last topic', 'Study / Kotlin course / Meeting 2026-12-13'],
            ['Scratch', 'Scratch 03'], ['Reading notes', 'Study / Reading list / Notes 2026-12'], ['Week plan', 'Home / Plan 2026-W50']]),
          recentnames: pairs([['Work / Launcher / Sketch 2026-12-12', 'Sat'], ['Personal / Journal / Daily page 2026-12-11', 'Fri'],
            ['Study / Kotlin course / Notes 2026-12-10', 'Thu'], ['Home / Garden / Plan 2026-W49', 'Wed'], ['Scratch 02', 'Tue']]),
          lands: picks([['Exercises 2026-11-30'], ['Lecture 2026-12-01'], ['Lecture 2026-12-08'], ['Meeting 2026-12-06'], ['Meeting 2026-12-13', 'New'],
            ['Notes 2026-11-21'], ['Notes 2026-12-10'], ['Plan 2026-W49'], ['Review 2026-11']], 4),
          roles: picks(@ROLEROWS@, 2),
          typeglobal: pairs([['Family', 'Roboto Flex'], ['Text scale', '1.00'], ['Grade, added to every role', '0'], ['Optical size', 'Follows size'],
            ['Figures', 'Tabular'], ['Roles that differ from Default', '0']]),
          axes: @AXISROWS@.map((a) => ({ tag: a[0], title: a[1], note: a[2], pct: a[3] + '%' })),
          taxonomy: pairs([['Areas', '8'], ['Topics', '23'], ['Kinds', '8'], ['Stamps', '8'], ['Pattern', 'Area / Topic / Kind Date'],
            ['Folders follow', 'Area / Topic'], ['Quick pattern', 'Quick Date and time'], ['Unfiled notebooks', '4'], ['Edit taxonomy', 'Open']])@MORE@
        };
        return { @LISTS@ };
      })()'''
C3_PROPS = dict((k, v) for k, v in PROPS.items() if k not in ('chromeScale', 'display', 'text'))
C3_PROPS.update(C3_TYPE_PROPS)
C3_PROPS['logoColour'] = {'editor': 'boolean', 'default': False, 'section': 'Look'}


def grid_overlay(cols, rws, left, top):
    line = 'linear-gradient(to %s, rgba(0, 110, 255, %s) 1px, transparent 1px)'
    return '''<sc-if value="{{ showGrid }}" hint-placeholder-val="{{ false }}">
<div aria-hidden="true" style="position: absolute; left: %dpx; top: %dpx; width: calc(var(--u) * %d + 1px); height: calc(var(--u) * %d + 1px); z-index: 3; pointer-events: none; background-image: %s, %s, %s, %s; background-size: calc(var(--u) * 10) 100%%, 100%% calc(var(--u) * 10), var(--u) 100%%, 100%% var(--u)" data-locked="true"></div>
</sc-if>''' % (left, top, cols, rws, line % ('right', '.85'), line % ('bottom', '.85'), line % ('right', '.3'), line % ('bottom', '.3'))


def board3(name, ident, title, wide, parts, grid=False, more='', fonts=''):
    """wide: landscape. parts: the placed components. NEED holds the sample rows they asked for.
    more: sample sources only this board needs. fonts: a stylesheet link for faces only this board draws."""
    w, h, cols, rws = (1323, 992, 80, 60) if wide else (992, 1323, 60, 80)
    pad = '1px 2px 1px 1px' if wide else '2px 1px 1px'
    body = tag_roles('\n'.join(parts + [grid_overlay(cols, rws, 1, 1 if wide else 2)]))
    lists = ', '.join('%s_%d: %s' % (s, n, 'pick(%d)' % n if s == 'books' else 'S.%s.slice(0, %d)' % (s, n)) for s, n in sorted(NEED))
    NEED.clear()
    props = dict(C3_PROPS)
    props['grid'] = {'editor': 'boolean', 'default': grid, 'section': 'Look'}
    props['$preview'] = {'width': w, 'height': h}
    logic = LOGIC.replace('@ID@', ident).replace('@EXTRA@', C3_EXTRA.replace('@GRID@', 'true' if grid else 'false').replace('@LISTS@', lists).replace('@MORE@', more)
                          .replace('@ROLEROWS@', role_rows()).replace('@AXISROWS@', axis_rows('heading')))
    for key, val in BASE.items():
        logic = logic.replace('@%s@' % key, str(val))
    logic = logic.replace('@IC@', json.dumps(icon_data(body), separators=(',', ':')))
    assert not re.findall(r'@[A-Z]+@', logic), re.findall(r'@[A-Z]+@', logic)
    root = ('<div data-lx="%s" ref="{{ setRoot }}" style="position: relative; width: %dpx; height: %dpx; overflow: hidden; background: #fff; color: #000; '
            'font-family: var(--text); font-size: calc(13px * var(--t)); line-height: 1.25; padding: %s; display: grid; '
            'grid-template-columns: repeat(%d, var(--u)); grid-template-rows: repeat(%d, var(--u)); direction: {{ rtl }}; '
            '--t: {{ vT }}; --rule: {{ vRule }}; --accent: {{ accent }}; ' + C3_TYPE_VARS +
            '--ifill: {{ vIfill }}; --istroke: {{ vIstroke }}; --isw: {{ vIsw }}; --isc: {{ vIsc }}">') % (ident, w, h, pad, cols, rws)
    write(name, page(title, FONT3 + fonts + '\n<style>\n' + CSS + '\n' + C3_CSS + '\n' + C3_TYPE_CSS + '\n</style>', root, body, props, logic))


def frame3(wide, name, on, split=23):
    """What every screen has: the identity block, the header rule and the rail. The screen's name is not drawn:
    the rail marks the screen and the view titles name its parts."""
    if wide:
        return [identity(), head_rule(6, 75), rail3(78, 3, 58, on)]
    return [identity(split), head_rule(9, 55), rail3(58, 3, 78, on)]


TODAY3 = word3('Sun 13 Dec')
# Portrait: rows 1-2 stay clear for the system bar, identity 3-5, controls 7-8, header rule 9, view titles 10-11,
# widgets 12-79 (34 rows of 2 cells), row 80 clear. Landscape: identity 3-5 with the controls on 4-5, rule 6,
# view titles 8-9, widgets 10-59 (25 rows of 2 cells), row 60 clear.
PT, LT = 12, 10

# ---------------------------------------------------------------- Home, portrait
# Notebooks 20 columns | rule | canvas 34 columns: Day 14 and Tasks 19. Under the notebooks, the three app
# groups on two columns of 9: Boox on the left, Apps and System on the right.
parts = frame3(False, 'Home', 'Home') + [
    controls(7, (2, 20), (23, 14), (38, 19)),
    view_title(2, 10, 20, 'Notebooks', pager3('Previous notebooks', '1 / 3', 'Next notebooks')),
    split_rule(22, 10, 70),
    view_title(23, 10, 34, 'Canvas', word3('8 widgets')),
    tabs3(2, PT),
    thumbs3(2, PT + 2, 12, 11, 1),
    new_notebook(2, 58),
    '<div style="%s; display: flex; align-items: center; justify-content: space-between"><h2 class="lbl">Apps</h2>'
    '<button style="display: flex; align-items: center; gap: 4px; font: 600 calc(12px * var(--t))/1 var(--text)">All apps%s</button></div>' % (at(2, 60, 20, 2), ic('fwd', 14)),
    app_groups(2, 62, 9, [('Boox', 12, 'boox', 8, ())]),
    app_groups(13, 62, 9, [('Apps', 7, 'mine', 4, ()), ('System', 5, 'system', 1, SYSTEM_FIXED)]),
    stack(23, PT, 14, [w3('Day', 'Sun 13 Dec', 'day', 10, 'day'), w3_inbox(8), w3('Waiting', '8', 'waiting', 7), w3('Duties', '', 'duties', 5)])[0],
    stack(38, PT, 19, [w3('Tasks', '16 of 16', 'tasks', 16, 'tag'), w3('Projects', '6', 'projects', 6), w3('Plan', 'Week 51', 'plan', 4), w3('Diary', '', 'diary', 4)])[0]]
board3('C3-home-portrait.dc.html', 'c3-home-portrait', 'C3 Home, portrait, 60 x 80 cells', False, parts)

# ---------------------------------------------------------------- Home, landscape
# Notebooks 20 | apps 8 | rule | canvas 45: 13, 17 and 13. The apps column lists the three app groups
# one under another, 20 rows in all, over the Device panel.
parts = frame3(True, 'Home', 'Home') + [
    controls(4, (32, 13), (46, 17), (64, 13)),
    view_title(2, 8, 20, 'Notebooks', pager3('Previous notebooks', '1 / 3', 'Next notebooks')),
    '<button class="b3" style="%s; border-bottom: 0">All apps</button>' % at(23, 8, 8, 2),
    split_rule(31, 8, 52),
    view_title(32, 8, 45, 'Canvas', word3('9 widgets')),
    tabs3(2, LT),
    thumbs3(2, LT + 2, 12, 11, 1),
    new_notebook(2, 58),
    app_groups(23, LT, 8, [('Boox', 12, 'boox', 8, ()), ('Apps', 7, 'mine', 6, ()), ('System', 5, 'system', 1, SYSTEM_FIXED)]),
    '<div class="o3" style="%s"><h2 class="lbl r3" style="padding: 0 4px">Device</h2>\n%s\n</div>' % (at(23, 50, 8, 10), each('device', 4, 'pair')),
    stack(32, LT, 13, [w3('Day', 'Sun 13 Dec', 'day', 10, 'day'), w3_inbox(7), w3('Review', 'Week 50', 'review', 5)])[0],
    stack(46, LT, 17, [w3('Tasks', '13 of 16', 'tasks', 13, 'tag'), w3('Projects', '', 'projects', 4), w3('Duties', '', 'duties', 5)])[0],
    stack(64, LT, 13, [w3('Waiting', '8', 'waiting', 7), w3('Plan', 'Week 51', 'plan', 7), w3('Diary', '', 'diary', 8)])[0]]
board3('C3-home-landscape.dc.html', 'c3-home-landscape', 'C3 Home, landscape, 80 x 60 cells', True, parts)

# ---------------------------------------------------------------- Today and plan, portrait
# Today 35 columns: Day 14 and Tasks 20 over a band of three widgets of 11. Rule. Plan 19.
parts = frame3(False, 'Today and plan', 'Today', 17) + [
    controls(7, (2, 14), (17, 20), (38, 19)),
    view_title(2, 10, 35, 'Today', TODAY3),
    split_rule(37, 10, 70),
    view_title(38, 10, 19, 'Plan', pager3('Previous week', 'Week 51', 'Next week')),
    stack(2, PT, 14, [w3('Day', 'Sun 13 Dec', 'day', 10, 'day'), w3_inbox(8), w3('Waiting', '8', 'waiting', 8)])[0],
    stack(17, PT, 20, [w3('Tasks', '16 of 16', 'tasks', 16, 'tag'), w3('Overdue', '4', 'overdue', 4, 'note'), w3('Projects', '6', 'projects', 6)])[0],
    band(70, [(2, 11), (14, 11), (26, 11)], [w3('Duties', '', 'duties', 4), w3('Habits', '2 of 4', 'habits', 4, 'note'), w3('Focus', '', 'focus', 4)]),
    stack(38, PT, 19, [w3('Week 51', '17 tasks', 'week', 7), w3('Mon 14 Dec', 'Tomorrow', 'mon', 10, 'tag'),
                        w3('Unscheduled', '9', 'loose', 8, 'tag'), w3('Someday', '', 'someday', 5, 'plain')])[0]]
board3('C3-today-portrait.dc.html', 'c3-today-portrait', 'C3 Today and plan, portrait', False, parts)

# ---------------------------------------------------------------- Today and plan, landscape
# Today 33: Day 13 and Tasks 19. Rule. Plan 41: three day columns of 13.
parts = frame3(True, 'Today and plan', 'Today') + [
    controls(4, (36, 13), (50, 13), (64, 13)),
    view_title(2, 8, 33, 'Today', TODAY3),
    split_rule(35, 8, 52),
    view_title(36, 8, 41, 'Plan', pager3('Previous week', 'Week 51', 'Next week')),
    stack(2, LT, 13, [w3('Day', 'Sun 13 Dec', 'day', 10, 'day'), w3_inbox(7), w3('Duties', '', 'duties', 5)])[0],
    stack(16, LT, 19, [w3('Tasks', '14 of 16', 'tasks', 14, 'tag'), w3('Waiting', '8', 'waiting', 5), w3('Projects', '', 'projects', 3)])[0],
    stack(36, LT, 13, [w3('Mon 14 Dec', '7', 'mon', 7, 'tick'), w3('Tue 15 Dec', '7', 'tue', 7, 'tick'), w3('Wed 16 Dec', '8', 'wed', 8, 'tick')])[0],
    stack(50, LT, 13, [w3('Thu 17 Dec', '7', 'thu', 7, 'tick'), w3('Fri 18 Dec', '7', 'fri', 7, 'tick'), w3('Sat 19 Dec', '8', 'sat', 8, 'tick')])[0],
    stack(64, LT, 13, [w3('Sun 20 Dec', '7', 'sun', 7, 'tick'), w3('Unscheduled', '9', 'loose', 8, 'tick'), w3('Someday', '', 'someday', 7, 'plain')])[0]]
board3('C3-today-landscape.dc.html', 'c3-today-landscape', 'C3 Today and plan, landscape', True, parts)

# ---------------------------------------------------------------- Diary and review, portrait
# Diary 35: the page over a calendar of 14 and entries of 20. Rule. Review 19.
parts = frame3(False, 'Diary and review', 'Diary', 17) + [
    controls(7, (2, 14), (17, 20), (38, 19)),
    view_title(2, 10, 35, 'Diary', pager3('Previous day', 'Sun 13 Dec', 'Next day')),
    split_rule(37, 10, 70),
    view_title(38, 10, 19, 'Review', pager3('Previous week', 'Week 50', 'Next week')),
    stack(2, PT, 35, [w3_page(22)])[0],
    stack(2, 58, 14, [w3_calendar(4)])[0],
    stack(17, 58, 20, [w3('Entries', 'December', 'entries', 10, 'entry')])[0],
    stack(38, PT, 19, [w3('Weekly review', '3 of 9', 'steps', 9, 'note'), w3('This week', '', 'thisweek', 7), w3('Projects', '6', 'projects', 6),
                        w3('Carried over', '4', 'carried', 4, 'note'), w3('Goals for week 51', '', 'goals', 3, 'tick')])[0]]
board3('C3-diary-portrait.dc.html', 'c3-diary-portrait', 'C3 Diary and review, portrait', False, parts)

# ---------------------------------------------------------------- Diary and review, landscape
# Diary 43: the page of 28 over entries, beside a column of 14. Rule. Review 31: two columns of 15.
parts = frame3(True, 'Diary and review', 'Diary') + [
    controls(4, (31, 14), (46, 15), (62, 15)),
    view_title(2, 8, 43, 'Diary', pager3('Previous day', 'Sun 13 Dec', 'Next day')),
    split_rule(45, 8, 52),
    view_title(46, 8, 31, 'Review', pager3('Previous week', 'Week 50', 'Next week')),
    stack(2, LT, 28, [w3_page(18), w3('Entries', 'December', 'entries', 5, 'entry')])[0],
    stack(31, LT, 14, [w3_calendar(4), w3('On this day', '', 'onthisday', 5), w3('Prompts', '3 of 7', 'prompts', 7, 'note')])[0],
    stack(46, LT, 15, [w3('Weekly review', '3 of 9', 'steps', 9, 'note'), w3('This week', '', 'thisweek', 7), w3('Carried over', '6', 'carried', 6, 'note')])[0],
    stack(62, LT, 15, [w3('Projects', '6', 'projects', 6), w3('Waiting', '8', 'waiting', 7), w3('Next week', '17 tasks', 'next', 9)])[0]]
board3('C3-diary-landscape.dc.html', 'c3-diary-landscape', 'C3 Diary and review, landscape', True, parts)


# ---------------------------------------------------------------- The component sheet, with the grid shown
def cap(c, r, w, text):
    return '<p class="cap" style="%s">%s</p>' % (at(c, r, w, 1), text)


def rail_piece(c, r, h, inner):
    return ('<div style="%s; display: flex; flex-direction: column; border-left: var(--rule) solid #000; border-top: var(--rule) solid #000">\n%s\n</div>'
            % (at(c, r, 3, h), '\n'.join(inner)))


parts = [
    '<h1 style="%s; margin: 0; display: flex; align-items: center; font: 700 calc(28px * var(--t))/1 var(--display)">C3 components on the cell grid</h1>' % at(2, 3, 40, 2),
    cap(2, 5, 56, 'One cell is 16.5 dp, 62 device pixels. The screen is 60 x 80 cells in portrait and 80 x 60 in landscape. Sizes below are width x height in cells.'),
    cap(2, 6, 56, 'Strokes are drawn inside the cells a component takes. A row and a widget strip are 2 cells tall. Heavy lines mark every tenth cell.'),
    # Rail
    cap(2, 8, 12, 'Rail button, 3 x 3'),
    rail_piece(2, 9, 12, [rb3(word, key) for word, key in RAIL3_TOP]),
    cap(2, 22, 12, 'Selected, 3 x 3'),
    rail_piece(2, 23, 9, [rb3(word, key, ON if word == 'Today' else '') for word, key in RAIL3_NAV]),
    cap(2, 33, 12, 'Pager, 3 x 3, 3 x 2, 3 x 3'),
    rail_piece(2, 34, 8, [rb3('Back', 'back'),
                          '<p style="margin: 0; flex: none; height: calc(var(--u) * 2); display: flex; align-items: center; justify-content: center; border-bottom: var(--rule) solid #000; '
                          'font: 600 calc(13px * var(--t))/1 var(--display); letter-spacing: .06em">1 / 2</p>', rb3('Next', 'next')]),
    cap(2, 43, 12, 'New note, 3 x 5'),
    rail_piece(2, 44, 5, [rb3('Note', 'new', ' style="height: calc(var(--u) * 5); border-bottom: 0; background: var(--accent); color: #fff"')]),
    # Icons and small parts
    cap(2, 51, 12, 'Icons, 1 x 1 and 1.5 x 1.5'),
    '<div style="%s; display: flex; align-items: center; justify-content: center">%s</div>' % (at(2, 52, 1, 1), ic('search', 16.5)),
    '<div style="%s; display: flex; align-items: center; justify-content: center">%s</div>' % (at(4, 52, 2, 2), ic('home', 24.75)),
    cap(2, 55, 12, 'Tick box, 1 x 1'),
    '<button class="t3" aria-label="Open" style="%s"></button>' % at(2, 56, 1, 1),
    '<button class="t3" aria-label="Done" style="%s; background: #000"></button>' % at(4, 56, 1, 1),
    cap(2, 58, 12, 'Arrow button, 2 x 2'),
    '<button class="i3" aria-label="Previous" style="%s">%s</button>' % (at(2, 59, 2, 2), ic('prev')),
    '<button class="i3" aria-label="Next" style="%s">%s</button>' % (at(4, 59, 2, 2), ic('fwd')),
    # Buttons, fields, titles
    cap(15, 8, 20, 'Button, 4 x 2 and 7 x 2'),
    '<button class="b3" style="%s; background: #000; color: #fff">Add</button>' % at(15, 9, 4, 2),
    '<button class="b3" style="%s">Edit canvas</button>' % at(20, 9, 7, 2),
    cap(15, 12, 20, 'Button group, 13 x 2, strokes shared'),
    controls(13, (15, 14), (15, 14), (15, 13)).split('\n', 2)[2],
    cap(15, 16, 20, 'Field, 14 x 2'),
    field3(at(15, 17, 14, 2), 'search', 'Search', 'Search notebooks and apps', 'search'),
    cap(15, 20, 20, 'Tabs, 6 x 2 each, 1 between'),
    tabs3(15, 21),
    cap(15, 24, 20, 'View title, 20 x 2'),
    view_title(15, 25, 20, 'Plan', pager3('Previous week', 'Week 51', 'Next week')),
    cap(15, 28, 20, 'Notebook tile, 6 x 10: thumbnail 6 x 8, caption 6 x 2'),
    thumbs3(15, 29, 3, 10, 0),
    cap(15, 40, 20, 'App group, 8 x 2 per row: title row, then apps'),
    app_groups(15, 41, 8, [('Boox', 12, 'boox', 2, ())]),
    cap(15, 47, 20, 'New notebook group, 20 x 2'),
    new_notebook(15, 48),
    cap(15, 50, 20, 'Calendar, 14 x 18: a day is 2 x 2'),
    stack(15, 51, 14, [w3_calendar(2)])[0],
    # Widgets
    cap(37, 8, 20, 'Day widget, 14 x 8: strip and 3 rows'),
    stack(37, 9, 14, [w3('Day', 'Sun 13 Dec', 'day', 3, 'day')])[0],
    cap(37, 18, 20, 'Checklist with tags, 20 x 8'),
    stack(37, 19, 20, [w3('Tasks', '3 of 16', 'tasks', 3, 'tag')])[0],
    cap(37, 28, 20, 'Checklist with notes, 15 x 8'),
    stack(37, 29, 15, [w3('Weekly review', '3 of 9', 'steps', 3, 'note')])[0],
    cap(37, 38, 20, 'Checklist, 12 x 8'),
    stack(37, 39, 12, [w3('Mon 14 Dec', '7', 'mon', 3, 'tick')])[0],
    cap(37, 48, 20, 'Inbox, 14 x 8: capture row and 2 rows'),
    stack(37, 49, 14, [w3_inbox(3)])[0],
    cap(37, 58, 20, 'List, 11 x 8'),
    stack(37, 59, 11, [w3('Duties', '', 'duties', 3)])[0],
    cap(37, 68, 20, 'Entries, 20 x 8'),
    stack(37, 69, 20, [w3('Entries', 'December', 'entries', 3, 'entry')])[0],
    # Header pieces
    cap(2, 70, 30, 'Identity block, 3 tall: logo, date over week and day, clock and battery'),
    identity(None, 71),
    cap(2, 75, 30, 'Header rule, 30 x 1, 4 px line on its centre'),
    head_rule(76, 30),
]
board3('C3-components.dc.html', 'c3-components', 'C3 Components on the cell grid', False, parts, grid=True)


# ---------------------------------------------------------------- New notebook: the name builder
# A name is built from a taxonomy: one pick per level, joined by the pattern. The levels, their entries and
# the pattern come from yaml/taxonomy.yaml. Every list below is a widget on the grid, 13 columns wide.
parts = frame3(False, 'New notebook', 'Home', 30) + [
    '<div class="f3" style="%s"><span class="g3">Name</span><strong class="cut" style="flex: 1">Study / Kotlin course / Meeting 2026-12-13</strong></div>' % at(2, 7, 42, 2),
    '<button class="b3" style="%s">Cancel</button>' % at(45, 7, 5, 2),
    '<button class="b3" style="%s; background: var(--accent); border-color: var(--accent); color: #fff">Create</button>' % at(51, 7, 6, 2),
    view_title(2, 10, 55, 'Name', word3('Pattern: Area / Topic / Kind Date')),
    band(12, [(2, 13), (16, 13), (30, 13), (44, 13)], [
        w3('1 Area', '8', 'areas', 9, 'pick'), w3('2 Topic', 'Study, 8', 'topics', 9, 'pick'),
        w3('3 Kind', '8', 'kinds', 9, 'pick'), w3('4 Stamp', '8', 'stamps', 9, 'pick')]),
    view_title(2, 32, 55, 'Notebook', word3('Opens after Create')),
    band(34, [(2, 13), (16, 13), (30, 13), (44, 13)], [
        w3('Type', '', 'types', 4, 'pick'), w3('Template', '', 'templates', 4, 'pick'),
        w3('Folder', '', 'folders', 4, 'pick'), w3('After create', '', 'thens', 4, 'pick')]),
    view_title(2, 44, 55, 'Shortcuts', word3('One tap fills the name')),
    band(46, [(2, 27), (30, 27)], [w3('Presets', '5', 'presets', 5), w3('Recent names', '', 'recentnames', 5)]),
    view_title(2, 58, 55, 'Folder contents', word3('Sorted by name')),
    band(60, [(2, 27), (30, 27)], [w3('Study / Kotlin course', '9', 'lands', 9, 'pick'), w3('Taxonomy', 'taxonomy.yaml', 'taxonomy', 9)])]
board3('C3-new-notebook.dc.html', 'c3-new-notebook', 'C3 New notebook, name from the taxonomy', False, parts)

# ---------------------------------------------------------------- Type settings
# Reached from Tune. Roles on the left, every setting of the picked role on the right, and under both a line
# per role drawn with its own settings. Nothing slides: a value moves one step per tap on its two buttons.
def spec_row(i, role):
    key, name, group, size, wght, wdth, track, caps, extra, sels, sample = role
    style = 'font-size: calc(%dpx * var(--t)); line-height: 1; white-space: nowrap' % size
    if track:
        style += '; letter-spacing: %sem' % ('%.2f' % track).lstrip('0')
    if caps:
        style += '; text-transform: uppercase'
    if key in ('numeral', 'clock'):
        style += '; font-variant-numeric: tabular-nums'
    text = '<span class="ty-%s" style="%s">%s</span>' % (key, style, sample)
    if key == 'logo':
        text = mux_logo(2.5)
    if key == 'subheading':
        text = ('<span class="ty-subheading" style="%s; height: calc(var(--u) * 2); padding: 0 8px; display: flex; align-items: center; '
                'background: #000; color: #fff">%s</span>' % (style, sample))
    if key == 'button':
        text = '<span class="b3">%s</span>' % sample
    last = '; border-bottom: var(--rule) solid #000' if i == len(ROLES) - 1 else ''
    return ('<div style="%s; display: flex; align-items: center; gap: 8px; padding: 0 8px; overflow: hidden; border-top: var(--rule) solid #000%s">'
            '<span class="g3" style="width: calc(var(--u) * 6)">%s</span><span style="flex: 1; min-width: 0; display: flex">%s</span>'
            '<span class="n3" style="font-variant-numeric: tabular-nums">%s</span></div>'
            % (at(2, 50 + 3 * i, 55, 3), last, name, text,
               'Drawn, 3 cells high in the header' if key == 'logo' else '%d px, wght %d, wdth %d' % (size, wght, wdth)))


SHOWN = [ROLES[k] for k in ROLE_ORDER]
parts = frame3(False, 'Type', 'Tune') + [
    '<div class="f3" style="%s"><span class="g3">Preset</span><strong class="cut" style="flex: 1">Default</strong>%s</div>' % (at(2, 7, 20, 2), ic('fwd')),
    '<div style="%s; display: flex">' % at(23, 7, 34, 2),
    '<button class="b3" style="flex: 1 1 auto">Copy from role</button>',
    '<button class="b3" style="flex: 1 1 auto; margin-left: calc(var(--rule) * -1)">Reset role</button>',
    '<button class="b3" style="flex: 1 1 auto; margin-left: calc(var(--rule) * -1)">Reset all</button>',
    '<button class="b3" style="flex: 1 1 auto; margin-left: calc(var(--rule) * -1); background: #000; color: #fff">Save</button>',
    '</div>',
    view_title(2, 10, 20, 'Roles', word3('9 and the logo')),
    view_title(23, 10, 34, 'Heading', word3('Roboto Flex, 13 axes')),
    split_rule(22, PT, 36),
    stack(2, PT, 20, [w3('Role', 'Size / wght / wdth', 'roles', 10, 'pick'), w3('All roles', 'type.yaml', 'typeglobal', 6)])[0],
    stack(23, PT, 34, [w3('Setting', 'Step', 'axes', 17, 'axis')])[0],
    view_title(2, 48, 55, 'Preview', word3('Every role as set')),
] + [spec_row(i, role) for i, role in enumerate(SHOWN)]
board3('C3-type.dc.html', 'c3-type', 'C3 Type, Roboto Flex roles and axes', False, parts)

# ---------------------------------------------------------------- Fonts: the variable families, by type
# The launcher reads the Google Fonts catalogue, keeps the Latin families with two or more axes (no colour or
# symbol fonts) and groups them by type.
# The numbers and the one page of families drawn here come from tools/fonts_sample.json, a snapshot made by
# tools/font_catalogue.py. Each family name is drawn in its own face.
CAT = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'fonts_sample.json')))
# Axis names come from the catalogue's own registry, in sentence case to match the rest of the screen.
AXIS_NAME = dict((tag, entry[0][0] + entry[0][1:].lower()) for tag, entry in CAT.get('axis_registry', {}).items())
for a in AXES:
    AXIS_NAME.setdefault(a[0], a[1])


def fonts_link(fams):
    """One request for every face on the page, cut down to the letters of the names."""
    letters = ''.join(sorted(set(''.join(fams)) - set(' ')))
    return ('<link rel="stylesheet" href="https://fonts.googleapis.com/css2?%s&amp;text=%s&amp;display=swap">'
            % ('&amp;'.join('family=' + f.replace(' ', '+') for f in fams), letters))


def tag_line(axes):
    tags = [a[0] for a in axes]
    return ' '.join(tags[:4]) + (' +%d' % (len(tags) - 4) if len(tags) > 4 else '')


def fonts_sources():
    page = CAT['page']
    first = page[0]
    rows = [[f['family'], tag_line(f['axes'])] for f in page]
    counts = CAT['axis_counts']
    span = lambda a: '%s to %s' % (a[1], a[2])
    y, m, d = first['updated'].split('-')
    return ''',
          fonttypes: picks(%s, 0),
          fontaxes: picks(%s, -1),
          fontsort: picks([['Most axes'], ['Name'], ['Most used'], ['Newest']], 0),
          catalogue: pairs([['Families', '%s'], ['With axes', '%s'], ['Two or more axes', '%s'], ['Latin, no colour or symbols', '%s'],
            ['Refresh', 'Every 30 days'], ['Refresh now', 'Open']]),
          ondevice: pairs([['Roboto Flex', '9 roles'], ['Literata', 'Not used'], ['Martian Mono', 'Not used'], ['Recursive', 'Not used'],
            ['Fraunces', 'Not used'], ['Bundled with the app', '1'], ['Downloaded', '4']]),
          fontlist: %s.map((f, i) => ({ title: f[0], note: f[1], face: "'" + f[0] + "', sans-serif", on: i === 0 ? 'true' : 'false',
            bg: i === 0 ? '#000' : 'transparent', fg: i === 0 ? '#fff' : '#000' })),
          fontaxislist: %s.map((a) => ({ tag: a[0], title: a[1], note: a[2] })),
          fontinfo: pairs([['Type', 'Sans serif'], ['Scripts', '%d'], ['Updated', '%s'], ['Most used rank', '%s'], ['File', '%s MB'], ['Status', 'On device']]),
          fontuse: pairs([['All roles', 'Now'], ['Display roles', 'Now'], ['Text roles', 'Now'], ['Heading only', 'Now'], ['Clock only', 'Now'], ['Keep on device', 'Yes']])''' % (
        json.dumps([[label, '{:,}'.format(n)] for key, label, n in CAT['types']]),
        json.dumps([['Weight', str(counts['wght'])], ['Width', str(counts['wdth'])], ['Optical size', str(counts['opsz'])],
                    ['Slant', str(counts['slnt'])], ['Grade', str(counts['GRAD'])], ['Three or more axes', str(CAT['three_or_more_axes'])],
                    ['Custom axes', str(CAT['custom_axis_families'])]]),
        '{:,}'.format(CAT['families']), '{:,}'.format(CAT['variable']), str(CAT['two_or_more_axes']), str(CAT['listed']),
        json.dumps(rows),
        json.dumps([[a[0], AXIS_NAME.get(a[0], a[0]), span(a)] for a in first['axes']]),
        len(first['subsets']), '%d %s %s' % (int(d), ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'][int(m) - 1], y),
        first.get('rank') or '[RANK]',
        ('%.1f' % (first.get('bytes', 0) / 1e6)) if first.get('bytes') else '[SIZE]')


ROW['font'] = ('<button class="r3" aria-pressed="{{ r.on }}" style="width: 100%; background: {{ r.bg }}; color: {{ r.fg }}">'
               '<span class="cut ty-face" style="flex: 1; font-family: {{ r.face }}; font-size: calc(14px * var(--t))">{{ r.title }}</span>'
               '<span class="g3" style="text-transform: none">{{ r.note }}</span></button>')
ROW['axisinfo'] = ('<div class="r3"><span class="g3" style="width: calc(var(--u) * 3); text-transform: none">{{ r.tag }}</span>'
                   '<span class="cut" style="flex: 1">{{ r.title }}</span><span class="n3" style="font-variant-numeric: tabular-nums">{{ r.note }}</span></div>')
FACE = "font-family: 'Roboto Flex', sans-serif; white-space: nowrap"
SAMPLE = ('<div style="flex: none; height: calc(var(--u) * 10); padding: 0 8px; display: flex; flex-direction: column; justify-content: space-evenly; '
          'overflow: hidden; border-top: var(--rule) solid #000">'
          '<span class="ty-face" style="%s; font-size: calc(44px * var(--t)); line-height: 1">Aa Gg 39</span>'
          '<span class="ty-face" style="%s; font-size: calc(16px * var(--t)); line-height: 1">Sketch the launcher grid</span>'
          '<span class="ty-face" style="%s; font-size: calc(12px * var(--t)); line-height: 1">Walked early, 0123456789</span></div>') % (FACE, FACE, FACE)
shown = [f['family'] for f in CAT['page']]
n_shown = len(shown)
first = CAT['page'][0]
parts = frame3(False, 'Fonts', 'Tune', 17) + [
    field3(at(2, 7, 14, 2), 'search', 'Search families', 'Search %d families' % CAT['listed'], 'search'),
    '<div class="f3" style="%s"><span class="g3">For</span><strong class="cut" style="flex: 1">Heading</strong>%s</div>' % (at(17, 7, 22, 2), ic('fwd')),
    '<div style="%s; display: flex">' % at(40, 7, 17, 2),
    '<button class="b3" style="flex: 1 1 auto">Preview</button>',
    '<button class="b3" style="flex: 1 1 auto; margin-left: calc(var(--rule) * -1); background: #000; color: #fff">Use</button>',
    '</div>',
    view_title(2, 10, 14, 'Fonts', word3('{:,} of {:,}'.format(CAT['listed'], CAT['families']))),
    view_title(17, 10, 22, 'Sans serif', pager3('Previous families', '1 / %d' % CAT['pages'], 'Next families')),
    view_title(40, 10, 17, first['family'], word3('%d axes' % len(first['axes']))),
    split_rule(16, PT, 68),
    split_rule(39, PT, 68),
    stack(2, PT, 14, [w3('Type', 'Families', 'fonttypes', 5, 'pick'), w3('Has axis', 'Families', 'fontaxes', 7, 'pick'),
                      w3('Sort', '', 'fontsort', 4, 'pick'), w3('Catalogue', '10 Dec 2026', 'catalogue', 6), w3('On device', '5', 'ondevice', 7)])[0],
    stack(17, PT, 22, [w3('Family', 'Axes', 'fontlist', n_shown, 'font')])[0],
    stack(40, PT, 17, [w3('Axis', 'Range', 'fontaxislist', len(first['axes']), 'axisinfo'), widget('Sample', 'Default', SAMPLE, 5),
                       w3('About', '', 'fontinfo', 6), w3('Use for', '', 'fontuse', 6)])[0],
]
board3('C3-fonts.dc.html', 'c3-fonts', 'C3 Fonts, variable families by type', False, parts, more=fonts_sources(), fonts=fonts_link(shown))


# ---------------------------------------------------------------- Header options
# The owner's first screenshot from the tablet showed the header band mostly empty, and asked for more items in
# it, with the logo either on the left and the items packed to the right, or in the centre with items on both
# sides. These two boards draw the choices. An item takes whole cells, is 3 cells tall, and stands behind a rule.
# Each entry: key, name, cells wide, first line, second line, where the value comes from.
BATT_SMALL = ic('battery').replace('aria-hidden="true"', 'aria-hidden="true" style="display: inline-block; vertical-align: calc(-2px * var(--t)); '
                                   'width: calc(13px * var(--t)); height: calc(13px * var(--t)); margin-right: 3px"')
HEAD_ITEMS = [
    ('date', 'Date', 8, 'Sun 13 Dec', 'week 50 &bull; day 347', 'Device clock'),
    ('clock', 'Clock', 6, '08:14', '', 'Device clock'),
    # The owner: the icon already says battery, so the second line holds another value, the charge left in mAh.
    ('battery', 'Battery', 5, BATT_SMALL + '82%', '3,030 mAh', 'Android battery state'),
    ('wifi', 'Wi-Fi', 6, 'Wi-Fi on', 'connected', 'Android network state'),
    ('bluetooth', 'Bluetooth', 6, 'Bluetooth on', '1 connected', 'Android Bluetooth state'),
    ('light', 'Front light', 6, 'Light 40%', 'warm 25%', 'Boox setting, not tested'),
    ('refresh', 'Refresh mode', 5, 'Regal', 'refresh', 'Boox setting, not tested'),
    ('storage', 'Storage', 6, '41 GB free', 'of 64 GB', 'Android storage'),
    ('next', 'Next event', 7, 'Next 09:30', 'Planning call', 'Android calendar, with permission'),
    ('notebook', 'Last notebook', 9, 'Launcher sketches', '14 pages, 08:10', 'Boox Notes list'),
    ('tasks', 'Tasks due', 6, '6 due today', 'of 16 tasks', 'Mux summary, not built'),
    ('inbox', 'Inbox', 5, '6 in inbox', 'last 07:52', 'Mux summary, not built'),
    ('timer', 'Timer', 5, '00:42', 'timer', 'Mux summary, not built'),
    ('sync', 'Mux sync', 6, 'Mux 08:02', 'last sync', 'Mux summary, not built'),
]
HEAD_ITEM = dict((item[0], item) for item in HEAD_ITEMS)
# The battery as the app drew it on 15 Dec 2026, for the two rows that show the header as built.
HEAD_ITEM['battery_built'] = ('battery_built', 'Battery', 4, BATT_SMALL + '82%', 'battery', 'Android battery state')
HEAD_LINES = ('<p class="ty-title" style="margin: 0; ' + PAIR + '; white-space: nowrap; font-size: calc(13px * var(--t)); '
              'line-height: calc(16px * var(--t))"><b>%s</b><br>%s</p>')
HEAD_CLOCK = ('<div style="display: flex; align-items: baseline; ' + PAIR + '; white-space: nowrap">'
              '<time class="ty-clock" datetime="%s" style="font-size: calc(31px * var(--t)); line-height: 1.1; font-variant-numeric: tabular-nums">%s</time></div>')


# What stands in front of an item. kind 'rule' is a stroke: its colour, its width, and whether it is as tall as
# the logo (the 3 cells of the band) or as tall as the text (cap top of line one to the baseline of line two,
# 25 px). kind 'glyph' is a character centred on the cell edge where the stroke would stand.
SEP_BLACK = {'kind': 'rule', 'colour': '#000', 'width': 'var(--rule)', 'tall': 'logo'}
TEXT_TALL = 'calc(25px * var(--t))'


# Items stand on the bottom of the band by default, with the baseline of line two on the logo's bottom edge.
# A divider with 'top' set hangs them from the top instead: the capitals of line one, and the clock's digits,
# start on the logo's top edge, which leaves clear space between the items and whatever is under the band.
PAIR_TOP = 'height: calc(32px * var(--t)); margin-top: calc(-3px * var(--t))'
CLOCK_TOP = 'height: calc(32px * var(--t)); margin-top: calc(-5.5px * var(--t))'


def head_item(c, r, key, rule=True, sep=SEP_BLACK):
    name, cells, top, bottom = HEAD_ITEM[key][1:5]
    inner = HEAD_CLOCK % (top, top) if key == 'clock' else HEAD_LINES % (top, bottom)
    hang = bool(sep.get('top'))
    if hang:
        inner = inner.replace(PAIR, CLOCK_TOP if key == 'clock' else PAIR_TOP)
    edge, lead, pad = '', '', 'padding-left: 8px'
    if rule and sep['kind'] == 'glyph':
        pad = ''
        lead = ('<span aria-hidden="true" style="flex: none; width: 12px; height: %s; margin: 0 2px 0 -6px; display: flex; align-items: center; '
                'justify-content: center; --wght: %d; font-size: calc(%dpx * var(--t)); line-height: 1; color: %s">%s</span>'
                % (TEXT_TALL, sep['weight'], sep['size'], sep.get('colour', '#000'), sep['glyph']))
    elif rule and sep['tall'] == 'text':
        pad = ''
        lead = ('<span aria-hidden="true" style="flex: none; width: %s; height: %s; margin-right: 8px; background: %s"></span>'
                % (sep['width'], TEXT_TALL, sep['colour']))
    elif rule:
        edge = 'border-left: %s solid %s; ' % (sep['width'], sep['colour'])
    return ('<div data-item="%s" style="%s; display: flex; align-items: %s; %s%s">%s%s</div>'
            % (key, at(c, r, cells, 3), 'flex-start' if hang else 'flex-end', edge, pad, lead, inner))


def head_run(r, keys, start=None, end=None, first_rule=True, sep=SEP_BLACK):
    """Items side by side: from column `start` rightwards, or packed so the last one ends on column `end`."""
    c = start if start is not None else end + 1 - sum(HEAD_ITEM[k][2] for k in keys)
    out = []
    for i, key in enumerate(keys):
        out.append(head_item(c, r, key, first_rule or i > 0, sep))
        c += HEAD_ITEM[key][2]
    return out


def head_logo(c, r, cells, centred=False):
    return ('<div style="%s; display: flex; align-items: flex-end; justify-content: %s">%s</div>'
            % (at(c, r, cells, 3), 'center' if centred else 'flex-start', mux_logo()))


def head_option(r, last, text, band, ctl):
    """One header: a caption, the band of 3 rows, the controls 2 rows under it and the header rule."""
    return [cap(2, r, last - 1, text)] + band + [controls(r + 5, *ctl), head_rule(r + 7, last - 1)]


def head_table(c, r, w):
    rows_ = ['<div class="r3"><strong class="cut" style="flex: none; width: calc(var(--u) * 8)">%s</strong>'
             '<span class="cut" style="flex: 1">%s</span><span class="n3">%d cells &bull; %s</span></div>'
             % (name, ', '.join(x for x in (re.sub(r'<svg.*?</svg>', '', top), bottom) if x), cells, source)
             for key, name, cells, top, bottom, source in HEAD_ITEMS]
    return ('<section class="w3" style="%s">\n<h3 class="h3">Items the header can hold <span>Width, source</span></h3>\n%s\n</section>'
            % (at(c, r, w, 2 + 2 * len(rows_)), '\n'.join(rows_)))


def head_title(text, w):
    return '<h1 style="%s; margin: 0; display: flex; align-items: center; font: 700 calc(28px * var(--t))/1 var(--display)">%s</h1>' % (at(2, 3, w, 2), text)


# Portrait: the band is columns 2 to 56, 55 cells. The rail takes 58 to 60.
P_CTL = ((2, 20), (23, 14), (38, 19))
DAY_ITEMS, DEVICE_ITEMS = ['date', 'next', 'tasks'], ['wifi', 'light', 'battery', 'clock']
parts = [
    head_title('C3 header options, portrait', 50),
    cap(2, 5, 56, 'The header band is 55 x 3 cells. An item takes whole cells and stands behind a rule. Each header below shows the band, the controls and the header rule.'),
    cap(2, 6, 56, 'The items would be a list in config.yaml, so any of them can be added, removed or put in another order.'),
] + head_option(8, 56, 'Now, as built on the tablet: logo, date, clock and battery. 33 of the 55 cells are empty.',
                [head_logo(2, 9, 4)] + head_run(9, ['date'], start=6, first_rule=False) + head_run(9, ['clock', 'battery_built'], start=23), P_CTL
) + head_option(17, 56, '1. Logo on the left, every item packed to the right. 7 items, 44 cells.',
                [head_logo(2, 18, 4)] + head_run(18, ['next', 'tasks', 'wifi', 'light', 'battery', 'date', 'clock'], end=56), P_CTL
) + head_option(26, 56, '2. Logo in the centre. Items about the day on the left, items about the device on the right. 7 items, 44 cells.',
                head_run(27, DAY_ITEMS, start=2, first_rule=False) + [head_logo(27, 27, 5, True)] + head_run(27, DEVICE_ITEMS, end=56), P_CTL
) + head_option(35, 56, '3. Logo and date on the left as now, the other items packed to the right. 7 items, 44 cells.',
                [head_logo(2, 36, 4)] + head_run(36, ['date'], start=6, first_rule=False)
                + head_run(36, ['next', 'tasks', 'wifi', 'light', 'battery', 'clock'], end=56), P_CTL
) + [
    head_table(2, 45, 55),
    cap(2, 76, 56, 'Light and refresh mode read Boox settings, which have not been tested on the tablet. Tasks, inbox, timer and sync wait on a Mux summary.'),
    cap(2, 77, 56, 'Wi-Fi shows the state only, since the network name needs the location permission. The Bluetooth count needs the Nearby devices permission.'),
    cap(2, 78, 56, 'The clock redraws each minute. Every other item should redraw only when its value changes, to keep refreshes few.'),
]
board3('C3-header-portrait.dc.html', 'c3-header-portrait', 'C3 Header options, portrait', False, parts)

# Landscape: the band is columns 2 to 76, 75 cells. The rail takes 78 to 80. Today the controls share the band
# (rows 4 and 5 from column 32), which leaves 26 cells beside the logo. A header with more items needs the
# controls on their own rows, as in portrait, and that costs one widget row of the 25.
L_CTL = ((2, 28), (31, 26), (58, 19))
parts = [
    head_title('C3 header options, landscape', 60),
    cap(2, 5, 75, 'The header band is 75 x 3 cells. Now the controls share it, which leaves 26 cells for items. Options 1 to 3 move the controls under the band, as in portrait.'),
    cap(2, 6, 75, 'That move costs 2 cells of height: the widgets under the header get 24 rows in place of 25.'),
    cap(2, 8, 75, 'Now, with the controls in the band: logo, date, clock and battery. One more item of up to 8 cells fits.'),
    head_logo(2, 9, 4)] + head_run(9, ['date'], start=6, first_rule=False) + head_run(9, ['clock', 'battery_built'], start=14) + [
    controls(10, (32, 13), (46, 17), (64, 13)),
    head_rule(12, 75),
] + head_option(14, 76, '1. Logo on the left, every item packed to the right. 10 items, 65 cells.',
                [head_logo(2, 15, 4)] + head_run(15, ['notebook', 'sync', 'storage', 'next', 'tasks', 'wifi', 'light', 'battery', 'date', 'clock'], end=76), L_CTL
) + head_option(23, 76, '2. Logo in the centre. Items about the day on the left, items about the device on the right. 10 items, 65 cells.',
                head_run(24, ['date', 'next', 'tasks', 'notebook'], start=2, first_rule=False) + [head_logo(37, 24, 5, True)]
                + head_run(24, ['sync', 'storage', 'wifi', 'light', 'battery', 'clock'], end=76), L_CTL
) + head_option(32, 76, '3. Logo and date on the left as now, the other items packed to the right. 10 items, 65 cells.',
                [head_logo(2, 33, 4)] + head_run(33, ['date'], start=6, first_rule=False)
                + head_run(33, ['notebook', 'sync', 'storage', 'next', 'tasks', 'wifi', 'light', 'battery', 'clock'], end=76), L_CTL
) + [
    cap(2, 42, 75, 'The same list in config.yaml can hold a shorter set for portrait and a longer one for landscape, since landscape has 20 more cells of width.'),
    cap(2, 43, 75, 'In option 2 the logo sits in a box of 5 cells on the middle column of the band, so both sides have the same width.'),
]
board3('C3-header-landscape.dc.html', 'c3-header-landscape', 'C3 Header options, landscape', True, parts)


# ---------------------------------------------------------------- Header dividers
# Landscape leaves Mux sync out of the run since Bluetooth came in, so that clear cells stay between the date and
# the first item.
# The owner copied the two Header options boards to the Screenshots page of the canvas and asked for work on the
# copies: the black rules between items read as too strong. These two boards replace the copies, under the file
# names the canvas gave them. Every header is layout 3 (logo and date on the left, the rest packed to the right),
# and only what stands between the items changes.
GREY = '#808080'
HALF = 'calc(var(--rule) / 2)'
SEPS = [
    ('As drawn before: black, full stroke, as tall as the logo.', SEP_BLACK),
    ('1. Grey #808080, full stroke, as tall as the logo.', {'kind': 'rule', 'colour': GREY, 'width': 'var(--rule)', 'tall': 'logo'}),
    ('2. Grey #808080, half stroke, as tall as the logo.', {'kind': 'rule', 'colour': GREY, 'width': HALF, 'tall': 'logo'}),
    ('3. Black, full stroke, as tall as the text.', {'kind': 'rule', 'colour': '#000', 'width': 'var(--rule)', 'tall': 'text'}),
    ('4. Grey #808080, full stroke, as tall as the text.', {'kind': 'rule', 'colour': GREY, 'width': 'var(--rule)', 'tall': 'text'}),
    ('5. Grey #808080, half stroke, as tall as the text.', {'kind': 'rule', 'colour': GREY, 'width': HALF, 'tall': 'text'}),
    ('6. Bullets in place of strokes, centred on the two lines of text.', {'kind': 'glyph', 'glyph': '&bull;', 'size': 16, 'weight': 700}),
    # The owner liked this one, moved the header rule up to stand right under the band, and asked for the items
    # to hang from the top of the logo so that clear space is left over that rule.
    # Then: no slash in front of the first item, and the slashes in grey.
    # The owner chose this header for both orientations on 15 Dec 2026, and asked for a Bluetooth item and for a
    # second battery value in place of the word "battery".
    # Later the same day the owner drew the header by hand from this one (the "portrait header" board), and that
    # drawing is the chosen header. It is built on the grid in the section after this one.
    ('7. Grey #808080 slashes, none in front of the first item. Items hang from the top of the logo. The owner drew the chosen header from this one.',
     {'kind': 'glyph', 'glyph': '/', 'size': 27, 'weight': 300, 'top': True, 'colour': GREY, 'lead': False}),
]


# The owner then edited the rule under the chosen header on the portrait board by hand: a quarter of full
# strength, and set in 7 px at each end. It is kept here as edited until the owner says whether the app's header
# rule should change too.
OWNER_RULE = ('display: flex; align-items: center"',
              'display: block; align-items: center; opacity: 0.25; height: 17px; padding-top: 7px; padding-right: 7px; '
              'padding-bottom: 7px; padding-left: 7px"')


def head_study(first, step, last, keys, ctl):
    """The same header once per divider. ctl: the controls' columns, or None to leave the controls out."""
    out = []
    for i, (text, sep) in enumerate(SEPS):
        r = first + i * step
        band = ([head_logo(2, r + 1, 4)] + head_run(r + 1, ['date'], start=6, first_rule=False, sep=sep)
                + head_run(r + 1, keys, end=last, first_rule=sep.get('lead', True), sep=sep))
        # Hung items start on the band's top edge, so the owner moved that header's caption up a row to clear them.
        if ctl and sep.get('top'):
            out += [cap(2, r - 1, last - 1, text)] + band + [head_rule(r + 4, last - 1).replace(*OWNER_RULE), controls(r + 5, *ctl)]
        elif ctl:
            out += head_option(r, last, text, band, ctl)
        else:
            out += [cap(2, r - 1 if sep.get('top') else r, last - 1, text)] + band + [head_rule(r + 4, last - 1)]
    return out


parts = [
    head_title('C3 header dividers, portrait', 50),
    cap(2, 5, 56, 'Eight ways to separate the items, all on layout 3 of the Header options board. Only what stands between the items changes.'),
    cap(2, 6, 56, 'On this board a full stroke is 2 px and a half stroke is 1 px. Text height runs from the top of the capitals on line one to the baseline of line two.'),
] + head_study(8, 9, 56, ['next', 'tasks', 'wifi', 'bluetooth', 'light', 'battery', 'clock'], P_CTL)
board3('C3-header-portrait-dzl0.dc.html', 'c3-header-dividers-portrait', 'C3 Header dividers, portrait', False, parts)

parts = [
    head_title('C3 header dividers, landscape', 60),
    cap(2, 5, 75, 'Eight ways to separate the items, all on layout 3 of the Header options board. Only what stands between the items changes. The controls are left out to fit all eight.'),
    cap(2, 6, 75, 'On this board a full stroke is 2 px and a half stroke is 1 px. Text height runs from the top of the capitals on line one to the baseline of line two.'),
] + head_study(8, 6, 76, ['notebook', 'storage', 'next', 'tasks', 'wifi', 'bluetooth', 'light', 'battery', 'clock'], None)
board3('C3-header-landscape-5gzl.dc.html', 'c3-header-dividers-landscape', 'C3 Header dividers, landscape', True, parts)


# ---------------------------------------------------------------- Header as chosen
# The owner drew the header by hand on a board of their own ("portrait header", Artboard-c66n.dc.html), starting
# from version 7 above, and chose it for both orientations. These two boards put that drawing on the cell grid.
# What the drawing changed:
#   - the date joins the run of items and is set flush right against the first slash;
#   - the text stands on the bottom edge of the band and is no longer hung from the top;
#   - the clock is 56 px at weight 900 with tight tracking, on the right edge, its baseline on the band's bottom;
#   - the black header rule is gone. One light stroke runs under the items, from the date to the clock's slash;
#   - the logo is about a fifth larger, 3.5 cells, and hangs half a cell under the band.
BAR_CLOCK_CELLS = 9
BAR_SLASH = ('<span aria-hidden="true" style="flex: none; width: 12px; height: %s; margin: 0 2px calc(4px * var(--t)) -6px; display: flex; '
             'align-items: center; justify-content: center; --wght: 300; font-size: calc(27px * var(--t)); line-height: 1; color: %s">/</span>'
             % (TEXT_TALL, GREY))
BAR_LINES = HEAD_LINES.replace(PAIR, 'height: calc(32px * var(--t))')
BAR_CLOCK = ('<time class="ty-clock" datetime="%s" style="--wght: 900; margin-left: auto; margin-bottom: calc(-9px * var(--t)); '
             'font-size: calc(56px * var(--t)); line-height: 1; letter-spacing: -0.03em; font-variant-numeric: tabular-nums; white-space: nowrap">%s</time>')


def bar_width(key):
    return BAR_CLOCK_CELLS if key == 'clock' else HEAD_ITEM[key][2]


def bar_item(c, r, key, first):
    top, bottom = HEAD_ITEM[key][3:5]
    lead, extra = ('' if first else BAR_SLASH), ''
    if key == 'clock':
        inner = BAR_CLOCK % (top, top)
    elif key == 'date':
        # Flush right, so the date ends the same distance before the slash as the next item starts after it.
        inner = BAR_LINES.replace('margin: 0; ', 'margin: 0 0 0 auto; text-align: right; ') % (top, bottom)
        extra = '; padding-right: 8px'
    else:
        inner = BAR_LINES % (top, bottom)
        extra = '; padding-left: 8px' if first else ''
    return ('<div data-item="%s" style="%s; display: flex; align-items: flex-end%s">%s%s</div>'
            % (key, at(c, r, bar_width(key), 3), extra, lead, inner))


def status_bar(r, last, text, keys, ctl):
    """One header: a caption on row r, the band on the 3 rows under it, a clear row, then the controls."""
    first = last + 1 - sum(bar_width(k) for k in keys)
    out = [cap(2, r, last - 1, text),
           '<div style="%s; display: flex; align-items: flex-start">%s</div>' % (at(2, r + 1, 5, 4), mux_logo(3.5))]
    c = first
    for i, key in enumerate(keys):
        out.append(bar_item(c, r + 1, key, i == 0))
        c += bar_width(key)
    # The light stroke: on the top edge of the row under the band, from the first item to the clock's slash.
    end = last + 1 - BAR_CLOCK_CELLS if keys[-1] == 'clock' else last + 1
    out.append('<div aria-hidden="true" style="%s; padding-left: 7px"><div style="height: var(--rule); background: #000; opacity: 0.25"></div></div>'
               % at(first, r + 4, end - first, 1))
    return out + [controls(r + 5, *ctl)]


BAR_NOTES = [
    'The logo is 3.5 cells high. It starts on the top edge of the band and hangs half a cell under it.',
    'The date, the items and the clock are one run, packed to the right edge. The date is set flush right against the first slash.',
    'Both lines of an item stand on the bottom edge of the band. The slashes are grey #808080, and none stands in front of the date.',
    'The clock is 56 px at weight 900 with tracking of -0.03 em. Its baseline is on the bottom edge of the band.',
    'The rule under the items is one stroke at a quarter of full strength. It runs from the date to the slash in front of the clock.',
    'There is no black header rule. The controls start one clear row under the band.',
    'The list of items is a setting for each orientation. A list too wide for the band loses items from the left, after the date.',
]

parts = [
    head_title('C3 header as chosen, portrait', 50),
    cap(2, 5, 56, 'The header the owner drew by hand on the board named portrait header, put on the cell grid. The band is 55 x 3 cells.'),
    cap(2, 6, 56, 'The drawing was made before Bluetooth and the battery charge were added, so both are shown here and Light is left out to fit.'),
] + status_bar(8, 56, 'With seven items: date, next event, tasks, Wi-Fi, Bluetooth, battery, clock. 47 of the 50 cells beside the logo.',
               ['date', 'next', 'tasks', 'wifi', 'bluetooth', 'battery', 'clock'], P_CTL
) + status_bar(17, 56, 'With four items: date, Wi-Fi, battery, clock. The run stays packed to the right.',
               ['date', 'wifi', 'battery', 'clock'], P_CTL
) + [cap(2, 26 + i, 56, text) for i, text in enumerate(BAR_NOTES)]
board3('C3-header-chosen-portrait.dc.html', 'c3-header-chosen-portrait', 'C3 Header as chosen, portrait', False, parts)

parts = [
    head_title('C3 header as chosen, landscape', 60),
    cap(2, 5, 75, 'The same header in landscape. The band is 75 x 3 cells, and the controls stand under it as in portrait.'),
    cap(2, 6, 75, 'That costs landscape 2 rows against the header as built: the widgets get 24 rows in place of 25.'),
] + status_bar(8, 76, 'With ten items: date, last notebook, storage, next event, tasks, Wi-Fi, Bluetooth, light, battery, clock. 68 of the 70 cells beside the logo.',
               ['date', 'notebook', 'storage', 'next', 'tasks', 'wifi', 'bluetooth', 'light', 'battery', 'clock'], L_CTL
) + status_bar(17, 76, 'With four items: date, Wi-Fi, battery, clock.',
               ['date', 'wifi', 'battery', 'clock'], L_CTL
) + [cap(2, 26 + i, 75, text) for i, text in enumerate(BAR_NOTES)]
board3('C3-header-chosen-landscape.dc.html', 'c3-header-chosen-landscape', 'C3 Header as chosen, landscape', True, parts)
