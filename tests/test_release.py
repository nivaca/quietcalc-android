# SPDX-License-Identifier: GPL-3.0-or-later
"""Pruebas de tools/release.py: que solo deje publicar un APK firmado con el
certificado de siempre, y que ese certificado sea el que se anuncia."""

import pathlib
import sys
import unittest
from unittest import mock

ROOT = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / 'tools'))

import release  # noqa: E402  (tools/ se añade justo antes)


class CertificateTest(unittest.TestCase):

    def check(self, *digests: str) -> str:
        """certificate(), with an apksigner that prints DIGESTS."""
        text = '\n'.join(f'Signer #{n} certificate SHA-256 digest: {d}'
                         for n, d in enumerate(digests, 1))
        with mock.patch.object(release, 'apksigner', return_value='apksigner'), \
                mock.patch.object(release, 'run', return_value=text):
            return release.certificate('x.apk')

    def test_the_right_one(self):
        self.assertEqual(self.check(release.CERTIFICATE), release.CERTIFICATE)

    def test_any_other_stops(self):
        # Otro, ninguno, o el bueno acompañado de otro
        for digests in (['0' * 64], [], [release.CERTIFICATE, '0' * 64]):
            with self.subTest(digests), self.assertRaises(SystemExit):
                self.check(*digests)

    def test_the_same_as_in_fdroid(self):
        recipe = (ROOT / 'fdroid' / 'io.github.nivaca.quietcalc.yml').read_text(encoding='utf-8')
        self.assertIn(f'AllowedAPKSigningKeys: {release.CERTIFICATE}', recipe)


if __name__ == '__main__':
    unittest.main()
