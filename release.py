#!/usr/bin/env python3
"""Erzeugt app/index.html (alles in einer Datei) und app/version.json.
Aufruf: python3 release.py VERSION   Danach committen und auf main pushen, dann laden die Apps das Update."""
import base64, hashlib, json, pathlib, re, sys
R = pathlib.Path(__file__).parent; v = int(sys.argv[1]); V = R/'vendor'
old = R/'app/version.json'
if old.exists() and json.loads(old.read_text())['version'] > v: sys.exit('Version muss steigen')
fonts = ''.join("@font-face{font-family:'%s';font-weight:%d;src:url(data:font/woff2;base64,%s) format('woff2')}" % (n, w, base64.b64encode((V/f'{k}-latin-{w}-normal.woff2').read_bytes()).decode())
    for n, k, w in [('Lilita One', 'lilita-one', 400), ('Nunito', 'nunito', 600), ('Nunito', 'nunito', 800)])
h = (R/'index.html').read_text()
def sub(p, new):
    global h
    h, n = re.subn(p, lambda m: new, h); assert n == 1, p
sub(r'<link rel="stylesheet" href="https://fonts[^>]*>', f'<style>{fonts}</style>')
sub(r'<script src="https://cdnjs[^>]*></script>', f'<script>window.SPIEL_VERSION={v}</script><script>{(V/"three.min.js").read_text()}</script>')
assert 'src="http' not in h
(R/'app').mkdir(exist_ok=True); b = h.encode(); (R/'app/index.html').write_bytes(b)
old.write_text(json.dumps({'version': v, 'sha256': hashlib.sha256(b).hexdigest()}) + '\n')
print('Version', v, len(b), 'Bytes')
