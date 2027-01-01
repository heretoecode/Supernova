"""Release resource contracts for dynamic flag lookup; no APK assembly required."""
import re
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

class AgreedFixResourcesTest(unittest.TestCase):
    def test_dynamic_drawables_survive_resource_shrinking(self):
        keep = ET.parse(ROOT / 'res/raw/keep.xml').getroot().attrib['{http://schemas.android.com/tools}keep'].split(',')
        self.assertIn('@drawable/region_*', keep)
        self.assertIn('@drawable/provider_*', keep)
        for region in ('gb', 'us'):
            self.assertTrue((ROOT / f'res/drawable-nodpi/region_{region}.png').is_file())

    def test_no_text_in_any_language_has_the_old_name(self):
        """#377: Android showed "Nova Video Player" for the screensaver and the television's search."""
        old = []
        for file in sorted(ROOT.glob('res/values*/*.xml')):
            for text in ET.parse(file).getroot().iter():
                if re.search(r'(?<![\w/@.])N(?:ova|OVA)(?![\w/])', ''.join(text.itertext())) and text.get('name'):
                    old.append(f'{file.parent.name}: {text.get("name")}')
        self.assertEqual([], old)
        names = {text.get('name'): text.text for text in ET.parse(ROOT / 'res/values/donottranslate.xml').getroot()}
        self.assertEqual('Supernova', names['nova'])
