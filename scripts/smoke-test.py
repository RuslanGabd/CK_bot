#!/usr/bin/env python3
"""Verify packaged startup and SQLite schema without any external services."""
import argparse
import os
from pathlib import Path
import sqlite3
import subprocess
import tempfile
import time
import uuid

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--docker-image', help='Check this image instead of the local JAR')
args = parser.parse_args()
root = Path(__file__).resolve().parent.parent
flags = ['--spring.profiles.active=offline', '--telegram.bot.enabled=false', '--ck.watcher-enabled=false']

with tempfile.TemporaryDirectory(prefix='ckbot-smoke-') as temporary:
    directory = Path(temporary)
    database = directory / 'data' / 'ckbot.db'
    (directory / 'data').mkdir()
    (directory / 'logs').mkdir()
    process = None
    container = None
    try:
        if args.docker_image:
            container = 'ckbot-smoke-' + uuid.uuid4().hex[:12]
            subprocess.run([
                'docker', 'run', '-d', '--name', container, '--network', 'none', '--read-only',
                # SQLite JDBC extracts its native library into the executable /tmp mount.
                '--tmpfs', '/tmp:exec', '--tmpfs', '/app/data:uid=10001,gid=10001',
                '--tmpfs', '/app/logs:uid=10001,gid=10001', args.docker_image, *flags,
            ], check=True, stdout=subprocess.DEVNULL)
        else:
            jar = root / 'target' / 'ckbot.jar'
            if not jar.is_file():
                raise SystemExit('Build target/ckbot.jar first: ./mvnw clean verify')
            java = str(Path(os.environ['JAVA_HOME']) / 'bin' / 'java') if os.environ.get('JAVA_HOME') else 'java'
            with (directory / 'console.log').open('w') as output:
                process = subprocess.Popen([
                    java, '-jar', str(jar), *flags, '--spring.datasource.url=jdbc:sqlite:' + str(database),
                ], cwd=directory, stdout=output, stderr=subprocess.STDOUT)
        for attempt in range(60):
            if container:
                log = subprocess.check_output(['docker', 'logs', container], stderr=subprocess.STDOUT, text=True)
                running = subprocess.check_output(['docker', 'inspect', '-f', '{{.State.Running}}', container], text=True).strip() == 'true'
            else:
                log = (directory / 'console.log').read_text()
                running = process.poll() is None
            if 'Started CkBotApp' in log and running:
                break
            if not running or attempt == 59:
                raise RuntimeError('Offline startup failed:\n' + log[-8000:])
            time.sleep(1)
        if container:
            user = subprocess.check_output(['docker', 'inspect', '-f', '{{.Config.User}}', container], text=True).strip()
            assert user == '10001:10001', 'Expected a non-root runtime'
            # Read inside the container: the Docker archive API cannot read this tmpfs.
            database.write_bytes(subprocess.check_output(['docker', 'exec', container, 'cat', '/app/data/ckbot.db']))
        with sqlite3.connect('file:' + database.as_posix() + '?mode=ro', uri=True) as connection:
            tables = {row[0] for row in connection.execute("SELECT name FROM sqlite_master WHERE type='table'")}
            assert {'subscriptions', 'seen_slots'} <= tables, 'Database schema was not initialized'
        assert 'registered manually' not in log, 'Offline startup unexpectedly registered Telegram'
        print('PASS: packaged offline startup and SQLite schema' + (' in a non-root container with networking disabled.' if container else '.'))
    finally:
        if process is not None:
            process.terminate()
            try:
                process.wait(timeout=15)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait()
        if container:
            subprocess.run(['docker', 'rm', '-fv', container], check=True, stdout=subprocess.DEVNULL)
