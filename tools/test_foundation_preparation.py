import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
import xml.etree.ElementTree as ET

ROOT=Path(__file__).resolve().parents[1]
spec=importlib.util.spec_from_file_location('prepare',ROOT/'.github/build/prepare-foundation.py')
prepare=importlib.util.module_from_spec(spec);spec.loader.exec_module(prepare)

class FoundationPreparationTests(unittest.TestCase):
    def test_isolated_contracts_shared_uid_task_and_external_oauth(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp);(root/'Video').mkdir();(root/'MediaLib').mkdir()
            manifest='''<manifest xmlns:android="http://schemas.android.com/apk/res/android" android:sharedUserId="archos.openmediacenter" android:sharedUserMaxSdkVersion="32"><application android:label="@string/nova"><activity android:taskAffinity="archos.task.video"><intent-filter><data android:scheme="nova.trakt"/></intent-filter></activity><provider android:authorities="browser.SearchProviderVideocommunity"/><provider android:authorities="com.archos.media.videocommunity;com.archos.media.scrapercommunity"/></application></manifest>'''
            (root/'Video/AndroidManifest.xml').write_text(manifest)
            (root/'MediaLib/Provider.java').write_text(' '.join(prepare.REPLACEMENTS))
            result=prepare.prepare(root)
            text=(root/'Video/AndroidManifest.xml').read_text()
            self.assertTrue(result['shared_uid_removed']);self.assertNotIn('sharedUser',text)
            self.assertIn('app.supernova.player.task.video',text);self.assertIn('nova.trakt',text)
            self.assertIn('${novaLabel}',text)
            for old,new in prepare.REPLACEMENTS.items():
                self.assertNotIn(old,text);self.assertIn(new,text)
                self.assertIn(new,(root/'MediaLib/Provider.java').read_text())
            ET.fromstring(text)
            with self.assertRaises(ValueError): prepare.prepare(root)

    def test_missing_pinned_module_refused(self):
        with tempfile.TemporaryDirectory() as tmp:
            (Path(tmp)/'Video').mkdir()
            with self.assertRaises(ValueError):prepare.prepare(tmp)

    def test_history_literal_counter_and_current_follow_verified_records(self):
        data=json.loads((ROOT/'assets/foundation/release-history.json').read_text())
        labels=[x['version'] for x in reversed(data['history'])]
        # P119 (owner, 11 Dec 2026): What's New starts at 0.133; 0.1 to 0.132 were removed.
        self.assertEqual(labels,[f'0.{i}' for i in range(133,133+len(labels))])
        # Owner, 16 Nov 2026: point releases are allowed (0.157.1) and codes are version x 10 from then on
        # (0.157.1 = 1571, 0.158 = 1580).
        current=data['current']['version']
        last=labels[-1]
        following=f'0.{133+len(labels)}'
        self.assertTrue(current in (following,) or current.startswith((last+'.',following+'.')),current)
        parts=current.split('.')
        if int(parts[1])<159:
            expected=int(parts[1])*10+(int(parts[2]) if len(parts)>2 else 0)
            self.assertEqual(data['current']['version_code'],expected)
        else:
            # 0.159.1 (BRIEF_0159_1): x10 ran out at 0.158.26 (1606), whose code is above 0.159.1's 1591; from 0.159
            # the codes simply keep rising, so the Shield always takes the new APK as an update.
            self.assertGreater(data['current']['version_code'],1606)
        self.assertNotIn('0.132',labels)
        self.assertNotIn('0.1',labels)

    def test_disclaimers_and_no_parked_provider_credits(self):
        data=json.loads((ROOT/'assets/foundation/credits.json').read_text())
        tmdb=next(x for x in data['entries'] if x['name']=='TMDB')
        self.assertEqual(tmdb['text'],'This product uses the TMDB API but is not endorsed or certified by TMDB.')
        self.assertEqual(tmdb['logo'],'tmdb')
        names={x['name'] for x in data['entries']}
        self.assertFalse(names & {'SkipDB','TheIntroDB','MDBList','put.io'})
        for x in data['entries']:
            self.assertTrue(x['url'].startswith('https://'))
            self.assertNotIn('?',x['url'])

if __name__=='__main__':unittest.main()
