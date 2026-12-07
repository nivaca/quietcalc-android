#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Hace la letra de la calculadora, app/src/main/assets/fonts/quietcalc-sans.ttf,
a partir de Google Sans Flex (SIL Open Font License 1.1).

    python3 tools/make_font.py

1. descarga Google Sans Flex del repositorio google/fonts, en un commit fijo,
   y comprueba su SHA-256;
2. la reduce a los caracteres de la app (latín básico y Latin-1, los signos
   de las teclas, comillas y rayas);
3. fija los ejes que no se usan (redondez 100, como la letra de la calculadora
   del sistema; sin inclinación; ancho 100) y deja libres el peso (300 a 500)
   y el tamaño óptico (18 a 72);
4. le da otro nombre, quietcalc Sans: la licencia lo permite, pero «Google
   Sans Flex» es una marca de Google, que no se usa en versiones modificadas.
   El copyright y la licencia de la letra quedan en ella.

Necesita fontTools (python3-fonttools en Fedora), solo para hacer la letra:
la app no lo necesita, y el archivo hecho está en git.
"""
import hashlib
import io
import os
import sys
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'app', 'src', 'main', 'assets', 'fonts', 'quietcalc-sans.ttf')

# Google Sans Flex 5.000, en google/fonts
COMMIT = 'fa826bb2a3e26df8c1bee99351fc0d039aeed7d2'
URL = ('https://raw.githubusercontent.com/google/fonts/' + COMMIT +
       '/ofl/googlesansflex/GoogleSansFlex%5BROND,opsz,slnt,wdth,wght%5D.ttf')
SHA256 = 'a9ac770798857d5e8ac593ced42b22e40a7c08cec98319f92b0eccc2783a77ba'

NAME = 'quietcalc Sans'
# Los caracteres que la app escribe con esta letra (π y ● vienen del sistema)
TEXT = (''.join(chr(c) for c in range(0x20, 0x7F)) +
        ''.join(chr(c) for c in range(0xA0, 0x100)) +
        '−√⁻ˣ…‘’“”–—•')
# Axes fixed, and those left free (min, max)
AXES = {'ROND': 100, 'slnt': 0, 'wdth': 100, 'opsz': (18, 72), 'wght': (300, 500)}


def download() -> bytes:
    print(f'Downloading Google Sans Flex ({COMMIT[:9]})…')
    with urllib.request.urlopen(URL, timeout=60) as response:
        data = response.read()
    digest = hashlib.sha256(data).hexdigest()
    # Si cambió, no se usa: el commit está fijo, así que no debería
    if digest != SHA256:
        sys.exit(f'make_font: unexpected SHA-256 {digest}')
    return data


def rename(font):
    """Gives the font its own name in every record that names the family."""
    names = font['name']
    version = names.getDebugName(5) or ''
    new = {
        1: NAME,
        2: 'Regular',
        3: f'{version};{NAME.replace(" ", "")}-Regular',
        4: f'{NAME} Regular',
        6: NAME.replace(' ', '') + '-Regular',
        16: NAME,
        17: 'Regular',
        25: NAME.replace(' ', ''),
    }
    for record in list(names.names):
        if record.nameID in new:
            names.removeNames(nameID=record.nameID)
    for name_id, value in new.items():
        names.setName(value, name_id, 3, 1, 0x409)
    # The rest (0 copyright, 5 version, 13 and 14 licence) stays as it was
    if 'CFF ' in font:
        font['CFF '].cff.fontNames = [new[6]]


def main():
    try:
        from fontTools.ttLib import TTFont
        from fontTools.varLib import instancer
        from fontTools import subset
    except ImportError:
        sys.exit('make_font: fontTools is needed (dnf install python3-fonttools)')

    font = TTFont(io.BytesIO(download()))
    # Primero los caracteres y después los ejes: al revés, fontTools falla
    options = subset.Options()
    options.layout_features = ['*']
    options.name_IDs = ['*']
    options.notdef_outline = True
    subsetter = subset.Subsetter(options)
    subsetter.populate(text=TEXT)
    subsetter.subset(font)
    font = instancer.instantiateVariableFont(font, AXES)
    rename(font)

    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    font.save(OUT)
    print(f'{os.path.relpath(OUT, ROOT)}: {os.path.getsize(OUT):,} bytes')


if __name__ == '__main__':
    main()
