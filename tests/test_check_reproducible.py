# SPDX-License-Identifier: GPL-3.0-or-later
"""Pruebas de tools/check_reproducible.py: que la compilación de comparación no
encuentre la clave de firma, y que la comparación vea las diferencias."""

import os
import pathlib
import sys
import tempfile
import unittest
import zipfile

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent.parent / 'tools'))

import check_reproducible as check  # noqa: E402  (tools/ se añade justo antes)


class UnsignedBuildTest(unittest.TestCase):

    def test_the_key_is_out_of_reach(self):
        with tempfile.TemporaryDirectory() as tmp:
            command, env = check.unsigned_build(os.path.join(tmp, 'src'), tmp, {'QUIETCALC_KEYS': '/keys', 'LANG': 'C'})
            home = next(a for a in command if a.startswith('-Duser.home=')).split('=', 1)[1]
            # Una carpeta que existe y no tiene nada
            self.assertEqual(os.listdir(home), [])
        self.assertNotIn('QUIETCALC_KEYS', env)
        self.assertEqual(env['LANG'], 'C')
        # Lo ya descargado por Gradle se aprovecha
        self.assertTrue(env['GRADLE_USER_HOME'].endswith('.gradle'))


class CompareTest(unittest.TestCase):

    def apk(self, folder: str, name: str, entries: dict[str, str]) -> str:
        path = os.path.join(folder, name)
        with zipfile.ZipFile(path, 'w') as z:
            for entry, text in entries.items():
                z.writestr(zipfile.ZipInfo(entry), text)
        return path

    def test_same_and_different(self):
        with tempfile.TemporaryDirectory() as tmp:
            one = self.apk(tmp, 'a', {'classes.dex': 'x', 'res': 'y'})
            self.assertEqual(check.compare(one, self.apk(tmp, 'b', {'classes.dex': 'x', 'res': 'y'})), [])
            self.assertTrue(check.compare(one, self.apk(tmp, 'c', {'classes.dex': 'x', 'res': 'z'})))
            self.assertTrue(check.compare(one, self.apk(tmp, 'd', {'classes.dex': 'x'})))


if __name__ == '__main__':
    unittest.main()
