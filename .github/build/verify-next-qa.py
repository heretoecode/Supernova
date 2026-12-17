#!/usr/bin/env python3
"""Secret-free Foundation source and binary conformance gates."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import subprocess
import struct
import xml.etree.ElementTree as ET
import zipfile

APP = 'app.supernova.player'
ANDROID = '{http://schemas.android.com/apk/res/android}'
LEGACY = ('browser.SearchProviderVideocommunity', 'com.archos.media.videocommunity', 'com.archos.media.scrapercommunity', 'org.courville.nova.markpreview')


def current_follows(current, last, count):
    """Owner, 16 Nov 2026: point releases are allowed (0.157.1) and codes are version x 10 from then on (0.158 = 1580)."""
    version = current.get('version', '')
    following = f'0.{count + 1}'
    if version != following and not version.startswith((last + '.', following + '.')):
        return False
    parts = version.split('.')
    if int(parts[1]) >= 159:
        # 0.159.1: x10 ran out at 0.158.26 (1606); from 0.159 the codes simply keep rising.
        return isinstance(current.get('version_code'), int) and current['version_code'] > 1606
    expected_code = int(parts[1]) * 10 + (int(parts[2]) if len(parts) > 2 else 0)
    return current.get('version_code') == expected_code

def verified_baseline_record(video, entry):
    if entry.get('version')!='0.134' or entry.get('recorded_binary_verification')!='docs/foundation/UI_CORRECTED_SIGNED_APK_VERIFICATION.json':return False
    proof=json.loads((video/entry['recorded_binary_verification']).read_text())
    return proof.get('apk_sha256')=='8d159d9ffc70d5ffbe335c0caa280fdf742909911581c85d55865d906ff58e29' and proof.get('source_commit')=='cf1211ceea12a6e1ae82e10cbfb247d33d4ad01f' and proof.get('signature_verified') is True and proof.get('apk_zip_crc_verified') is True and proof.get('application_id')=='app.supernova.player' and proof.get('version_code')==134 and proof.get('version_name')=='0.134' and proof.get('certificate_sha256')=='79ed34c52c3e359756ade0634d7bbb6f8e94e42a059020c1220bd8c7092a9f5e' and len(entry.get('apks',[]))==1 and entry['apks'][0]['sha256']==proof.get('apk_sha256') and entry.get('source_sha')==proof.get('source_commit')

def verified_143_delivery_record(video, entry):
    # Preserve the immutable prior delivery receipt when its CI archive is no longer downloadable.
    if entry.get('version')!='0.143' or entry.get('recorded_binary_verification')!='docs/0.143/SIGNED_QA_DELIVERY.json':return False
    proof=json.loads((video/entry['recorded_binary_verification']).read_text())
    return (entry.get('source_sha')==proof.get('source_commit')=='7b826443363af00b236e5b6af309046456d719df'
        and proof.get('apk_sha256')=='7885f505eba0d6d317e9d10178d7cd2853e8ba0b00d9dabfbe8648f14692ec55'
        and proof.get('certificate_sha256')=='79ed34c52c3e359756ade0634d7bbb6f8e94e42a059020c1220bd8c7092a9f5e'
        and proof.get('signature_verified') is True and proof.get('zip_crc_verified') is True
        and proof.get('payload_matches_tested_unsigned_verified_in_ci') is True
        and proof.get('native_hashes_independently_matched')==88
        and proof.get('application_id')=='app.supernova.player' and proof.get('version_code')==143 and proof.get('version_name')=='0.143'
        and entry.get('run_id')==proof.get('signing_run',{}).get('id')==40575517211
        and len(entry.get('apks',[]))==1 and entry['apks'][0]['sha256']==proof['apk_sha256'])

def verified_144_delivery_record(video, entry):
    # Preserve the immutable prior delivery receipt when its CI archive is no longer downloadable.
    if entry.get('version')!='0.144' or entry.get('recorded_binary_verification')!='docs/0.144/SIGNED_QA_DELIVERY.json':return False
    proof=json.loads((video/entry['recorded_binary_verification']).read_text())
    return (entry.get('source_sha')==proof.get('source_commit')=='4e6f1f8f5691c34cd429c17421f92b6290ce3539'
        and proof.get('apk_sha256')=='a841b6bcb49296b8968a40eef1b305178bfadb5f26aff759e5ee6aef5552ea61'
        and proof.get('certificate_sha256')=='79ed34c52c3e359756ade0634d7bbb6f8e94e42a059020c1220bd8c7092a9f5e'
        and proof.get('signature_verified') is True and proof.get('zip_crc_verified') is True
        and proof.get('payload_matches_tested_unsigned_verified_in_ci') is True
        and proof.get('native_hashes_independently_matched')==88
        and proof.get('application_id')=='app.supernova.player' and proof.get('version_code')==144 and proof.get('version_name')=='0.144'
        and entry.get('run_id')==proof.get('signing_run',{}).get('id')==40735286063
        and len(entry.get('apks',[]))==1 and entry['apks'][0]['sha256']==proof['apk_sha256'])

def verified_135_ci_record(video, entry):
    if entry.get('version')!='0.135' or entry.get('recorded_ci_verification')!='docs/0.135/SIGNED_QA_VERIFICATION.json' or entry.get('apks') or entry.get('archive_digest_verified') is not False:return False
    proof=json.loads((video/entry['recorded_ci_verification']).read_text())
    return entry.get('source_sha')==proof.get('source_commit')=='cfc2ca2376fb77f79a85a3a5e45333d38b9689e7' and entry.get('run_id')==proof.get('run_id')==38043018820 and entry.get('artifact_id')==proof.get('signed_artifact',{}).get('id')==11667311650 and entry.get('archive_sha256')=='8db243c753051e5ba1860a548ac2c1c1caf474834bf7fa7039b1775fcc797ab1' and proof.get('certificate_sha256_verified_in_ci')=='79ed34c52c3e359756ade0634d7bbb6f8e94e42a059020c1220bd8c7092a9f5e' and proof.get('application_id')=='app.supernova.player' and proof.get('version_code')==135 and proof.get('version_name')=='0.135' and proof.get('signature_verified_in_ci') is True and proof.get('payload_matches_tested_unsigned_verified_in_ci') is True and proof.get('apk_zip_crc_verified_in_ci') is True and proof.get('signed_apk_sha256') is None

def verified_136_ci_record(video,entry):
    if entry.get('version')!='0.136' or entry.get('recorded_ci_verification')!='docs/next-refinement/SIGNED_QA_VERIFICATION.json' or entry.get('apks') or entry.get('archive_digest_verified') is not False:return False
    proof=json.loads((video/entry['recorded_ci_verification']).read_text())
    return entry.get('source_sha')==proof.get('source_commit')=='00bb55e6082ecf4081f2e8e524e83b2bb75b2f13' and entry.get('run_id')==proof.get('run_id')==38093972688 and entry.get('artifact_id')==proof.get('signed_artifact',{}).get('id')==11685453791 and proof.get('apk_sha256')=='2c315580483e1086435ac72ae9809e005435da5c4bb72a3538468c7d1eb86e3c' and proof.get('signature_verified') is True and proof.get('apk_zip_crc_verified') is True and proof.get('original_ci_payload_parity_verified') is True and proof.get('certificate_sha256')=='79ed34c52c3e359756ade0634d7bbb6f8e94e42a059020c1220bd8c7092a9f5e'

def sources(root, ready=False):
    video = root / 'Video'
    manifest = ET.parse(video / 'AndroidManifest.xml').getroot()
    text = (video / 'AndroidManifest.xml').read_text()
    if any(x in text for x in LEGACY) or any(ANDROID+x in manifest.attrib for x in ('sharedUserId','sharedUserMaxSdkVersion')):
        raise ValueError('Foundation provider/shared-UID source isolation incomplete')
    for path in (root/'MediaLib').rglob('*'):
        if path.suffix in ('.java','.xml') and 'build' not in path.relative_to(root/'MediaLib').parts and any(x in path.read_text() for x in LEGACY):
            raise ValueError('Foundation sibling authority mismatch')
    history=json.loads((video/'assets/foundation/release-history.json').read_text())
    # P119 (owner, 11 Dec 2026): the history the app shows starts at 0.133; it stays contiguous from there.
    first=int(history['history'][-1]['version'].split('.')[1]) if history['history'] else 1
    expected=[f'0.{i}' for i in range(first,first+len(history['history']))]
    if first>133 or [x['version'] for x in reversed(history['history'])] != expected or not current_follows(history['current'], expected[-1], first-1+len(expected)):
        raise ValueError('Literal Foundation version counter is inconsistent')
    for entry in history['history']:
        if verified_135_ci_record(video,entry) or verified_136_ci_record(video,entry) or verified_143_delivery_record(video,entry) or verified_144_delivery_record(video,entry):continue
        if not (entry.get('archive_digest_verified') is True or verified_baseline_record(video,entry)) or not entry.get('apks') or not all(re.fullmatch('[0-9a-f]{64}',a['sha256']) for a in entry['apks']):
            raise ValueError('Historical APK binary evidence is incomplete')
    licences=json.loads((video/'assets/foundation/licences.json').read_text())
    for entry in licences['components']:
        path=entry['text_asset']
        if not path.startswith('foundation/legal/') or '..' in path or len((video/'assets'/path).read_bytes()) < 500:
            raise ValueError('Missing full offline legal text')
        if not entry['url'].startswith('https://') or any(x in entry['url'] for x in ('?','#')):
            raise ValueError('Invalid public official QR destination')
    if ready:
        evidence=json.loads((video/'docs/next-refinement/QA_READINESS.json').read_text())
        required=('unit_tests','binary_conformance','native_source_compliance','protected_key_validation','foundation_review')
        if evidence.get('release_ready') is not True or evidence.get('blockers') or not all(evidence.get('gates',{}).get(name) is True for name in required):
            raise ValueError('Foundation readiness evidence contains unresolved gates')
    return history['current']

def binary(apk, analyzer, video, aapt2=None):
    def inspect(part):
        result=subprocess.run([analyzer,'manifest',part,str(apk)],capture_output=True,text=True,check=True,timeout=120)
        return result.stdout.strip()
    history=json.loads((video/'assets/foundation/release-history.json').read_text())
    version=history['current']
    if inspect('application-id') != APP or inspect('version-name') != version['version'] or int(inspect('version-code')) != version['version_code']:
        raise ValueError('Actual APK identity/version differs from approved Foundation source')
    manifest_text=inspect('print');manifest=ET.fromstring(manifest_text)
    application=manifest.find('application')
    if application is None or application.get(ANDROID+'label') != 'Supernova':
        raise ValueError('Actual APK label is not Supernova')
    if any(x in manifest_text for x in LEGACY) or any(ANDROID+x in manifest.attrib for x in ('sharedUserId','sharedUserMaxSdkVersion')):
        raise ValueError('Actual APK manifest isolation failed')
    authorities=[p.get(ANDROID+'authorities','') for p in manifest.iter('provider')]
    if not all(value.startswith(APP+'.') for group in authorities for value in group.split(';')):
        raise ValueError('APK provider authority is outside permanent identity')
    required={APP+'.media',APP+'.scraper',APP+'.browser',APP+'.provider'}
    if not required.issubset({value for group in authorities for value in group.split(';')}):
        raise ValueError('Expected isolated providers absent from APK')
    with zipfile.ZipFile(apk) as archive:
        names=archive.namelist()
        if any(n.lower().endswith(('.p12','.pfx','.jks','.keystore','keystore.properties')) for n in names):
            raise ValueError('Signing material must never be packaged')
        for source in (video/'assets/foundation').rglob('*'):
            if source.is_file() and archive.read('assets/'+str(source.relative_to(video/'assets'))) != source.read_bytes():
                raise ValueError('APK offline Foundation legal/history asset differs from source')
        native=[n for n in names if n.startswith('lib/') and n.endswith('.so')]
        if not native or {n.split('/')[1] for n in native} != {'arm64-v8a','armeabi-v7a','x86','x86_64'}:
            raise ValueError('Universal APK is missing approved native ABIs')
        if aapt2:
            table=subprocess.run([aapt2,'dump','resources',str(apk)],capture_output=True,text=True,check=True,timeout=120).stdout
            def resource(name):
                match=re.search(r'^    resource (0x[0-9a-f]+) '+re.escape(name)+r'\n(.*?)(?=^    resource |\Z)',table,re.M|re.S)
                if not match:raise ValueError('Required Foundation resource absent from APK')
                return match.group(1),match.group(2)
            def image_dimensions(name,expected):
                _,values=resource(name)
                for config,width,height in expected:
                    match=re.search(r'\('+re.escape(config)+r'\) \(file\) (\S+) type=PNG',values)
                    if not match:raise ValueError('Foundation image configuration missing')
                    header=archive.read(match.group(1))[:24]
                    if header[:8] != b'\x89PNG\r\n\x1a\n' or struct.unpack('>II',header[16:24])!=(width,height):
                        raise ValueError('Foundation image dimensions differ from approved export')
            icon,icon_values=resource('mipmap/foundation_launcher');banner,_=resource('drawable/foundation_banner')
            if application.get(ANDROID+'icon') not in ('@ref/'+icon,'@'+icon,'@mipmap/foundation_launcher') or application.get(ANDROID+'banner') not in ('@ref/'+banner,'@'+banner,'@drawable/foundation_banner'):
                raise ValueError('Actual APK does not select approved Foundation launcher branding')
            image_dimensions('mipmap/foundation_launcher',[(d,s,s)for d,s in [('mdpi',48),('hdpi',72),('xhdpi',96),('xxhdpi',144),('xxxhdpi',192)]])
            if '(anydpi-v26)' not in icon_values:raise ValueError('Adaptive Foundation launcher icon missing')
            image_dimensions('drawable/foundation_banner',[('nodpi',320,180)])
            image_dimensions('drawable/foundation_splash_image',[('nodpi',1920,1080)])
            image_dimensions('drawable/foundation_adaptive_foreground',[('nodpi',1024,1024)])
            for theme in ['style/FoundationEntry','style/FoundationLaunch']:
                _,values=resource(theme)
                if '@drawable/foundation_splash' not in values or '@drawable/foundation_adaptive_foreground' not in values or '#ff000206' not in values:
                    raise ValueError('Foundation static splash integration is incomplete')
    return {'application_id':APP,'version_name':version['version'],'version_code':version['version_code'],
            'provider_authorities':authorities,'native_library_count':len(native),
            'apk_sha256':hashlib.sha256(apk.read_bytes()).hexdigest()}

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--root',type=Path,required=True)
    parser.add_argument('--readiness',action='store_true')
    parser.add_argument('--apk',type=Path)
    parser.add_argument('--apkanalyzer')
    parser.add_argument('--aapt2')
    args=parser.parse_args()
    try:
        sources(args.root,args.readiness)
        if args.apk:
            if not args.apkanalyzer or not args.aapt2:raise ValueError('Android APK and resource analyzers required')
            print(json.dumps(binary(args.apk,args.apkanalyzer,args.root/'Video',args.aapt2),indent=2))
        else:print('Foundation source conformance passed')
    except (ValueError,OSError,KeyError,ET.ParseError,subprocess.SubprocessError,zipfile.BadZipFile):
        raise SystemExit('Foundation conformance failed; release refused. Inspect secret-free readiness evidence.')
