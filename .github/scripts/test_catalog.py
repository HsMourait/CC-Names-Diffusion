import unittest
from urllib.parse import quote

import catalog as c


def release(key, v='1.1.1', cc='1.122.0'):
    mc, loader = key
    main = key == c.ORIGINAL
    repo = c.MAIN if main else c.PORT
    tag = f'v{v}' if main else f'v{v}-mc{mc}-{loader}-cct{cc}'
    name = f'CC-Names-1.20.1-Forge-{v}.jar' if main else f'ccnames-{v}+{mc}-{loader}-{cc}.jar'
    return dict(tag_name=tag, published_at='2026-12-22T01:00:00Z', draft=False, prerelease=False,
                body=f'同步 [CC Names 1.1.1]({c.HOME}/tree/{"a" * 40})',
                assets=[dict(name=name, state='uploaded', size=123,
                             browser_download_url=f'{c.WEB}{repo}/releases/download/{tag}/{quote(name)}')])


class CatalogTests(unittest.TestCase):
    def setUp(self):
        self.ports = [release(key) for key in c.REQUIRED]
        self.key = ('1.21.1', 'fabric')
        self.main = c.select([release(c.ORIGINAL, '1.2.0')], c.MAIN)
        self.template = f'preface\n{c.START}\n{c.END}\nepilogue'

    def entries(self):
        return self.main | c.select(self.ports, c.PORT)

    def test_matrix_and_idempotence(self):
        entries = self.entries()
        out = c.update(self.template, entries, False)
        self.assertEqual(out.count('/releases/download/'), 8)
        self.assertEqual(out.count('/releases/tag/'), 8)
        self.assertTrue(out.startswith('preface\n') and out.endswith('\nepilogue'))
        self.assertIn('%2B', out)
        self.assertIn('template=port.yml', out)
        self.assertEqual(out, c.update(out, entries, False))
        self.assertIn(c.FORK + '/issues/', c.update(out, entries, True))

    def test_numeric_order_and_filter(self):
        self.ports += [release(self.key, '1.10.0'), release(self.key, '1.9.0'),
                       release(self.key, '1.10.0', '1.123.0'),
                       dict(release(self.key, '1.11.0'), draft=True),
                       dict(release(self.key, '1.12.0'), prerelease=True),
                       release(c.ORIGINAL, '9.9.9')]
        entries = self.entries()
        self.assertEqual(entries[c.ORIGINAL].version, '1.2.0')
        self.assertEqual(entries[self.key].version, '1.10.0')
        self.assertEqual(entries[self.key].cc, '1.123.0')

    def test_new_platform_and_untrusted_text(self):
        self.ports.append(dict(release(('27.1', 'fabric')), body='[bad](https://example.org)'))
        entries = self.entries()
        self.assertEqual(entries[self.key].baseline, 'v1.1.1')
        self.assertEqual(entries['27.1', 'fabric'].baseline, '未注明')
        self.assertNotIn('example.org', c.render(entries, False))
        self.assertEqual(len(entries), 9)

    def test_dont_attribute_a_previous_changelog_entry(self):
        item = release(self.key, '1.2.0')
        item['body'] = '## [1.2.0]\nChanges\n## [1.1.1]\n' + item['body']
        self.ports.append(item)
        self.assertEqual(self.entries()[self.key].baseline, '未注明')

    def test_broken_downloads(self):
        asset = self.ports[0]['assets'][0]
        for bad in ([], [asset, asset], [dict(asset, size=0)], [dict(asset, state='new')],
                    [dict(asset, browser_download_url='https://example.org/evil.jar')],
                    [dict(asset, name='a](evil).jar')]):
            with self.subTest(bad=bad), self.assertRaises(ValueError):
                c.select([dict(self.ports[0], assets=bad), *self.ports[1:]], c.PORT)

    def test_missing_data_and_bad_markers(self):
        with self.assertRaises(ValueError):
            c.select(self.ports[1:], c.PORT)
        for broken in ('', c.END + c.START, self.template + c.START):
            with self.assertRaises(ValueError):
                c.update(broken, self.entries(), False)

    def test_no_downgrades(self):
        entries = self.entries()
        for key in (self.key, c.ORIGINAL):
            newer = dict(entries)
            newer.update(c.select(([release(key, '1.3.0')] if key == c.ORIGINAL else
                                   self.ports + [release(key, '1.3.0')]),
                                  c.MAIN if key == c.ORIGINAL else c.PORT))
            with self.assertRaises(ValueError):
                c.update(c.update(self.template, newer, False), entries, False)
