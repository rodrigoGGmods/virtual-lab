#!/usr/bin/env python3
"""Build host and separately-packaged fixture through the conventional Gradle project."""
import argparse
import os
import pathlib
import re
import shutil
import subprocess

ROOT = pathlib.Path(__file__).resolve().parent
SDK = pathlib.Path(os.environ.get('ANDROID_HOME', str(pathlib.Path.home() / 'Android/Sdk')))
VERSION = re.search(r"versionName '([^']+)'", (ROOT / 'app/build.gradle').read_text()).group(1)
parser = argparse.ArgumentParser()
parser.add_argument('--offline', action='store_true', help='Require Gradle dependencies to be cached')
args = parser.parse_args()
key = ROOT / 'local-signing/test-key.p12'
key.parent.mkdir(exist_ok=True)
if not key.exists():
    subprocess.run(['keytool', '-genkeypair', '-keystore', str(key), '-storepass', 'android',
        '-keypass', 'android', '-alias', 'virtual-lab-test', '-keyalg', 'RSA', '-keysize', '2048',
        '-validity', '3650', '-dname', 'CN=Virtual Lab Test', '-storetype', 'PKCS12'], check=True)
    key.chmod(0o600)
command = [str(ROOT / 'gradlew'), '-p', str(ROOT), '--no-daemon']
if args.offline:
    command.append('--offline')
subprocess.run(command + [':app:assembleRelease'], check=True, cwd=ROOT)
output = ROOT / 'build' / f'virtual-lab-{VERSION}-test.apk'
output.parent.mkdir(exist_ok=True)
shutil.copy2(ROOT / 'app/build/outputs/apk/release/app-release.apk', output)
subprocess.run([str(SDK / 'build-tools/35.0.0/apksigner'), 'verify', '--verbose', str(output)], check=True)
print(output)
