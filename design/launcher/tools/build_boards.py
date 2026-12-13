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
