"""Refresh only the marked block in README from the two public GitHub projects."""
import argparse
import json
import re
import subprocess
import time
from dataclasses import dataclass
from datetime import datetime
from pathlib import Path
from urllib.parse import quote

MAIN = 'xiaofuwill/CC-Names'
PORT = 'HsMourait/CC-Names-Diffusion'
WEB = 'https://github.com/'
HOME = WEB + MAIN
FORK = WEB + PORT
README = Path(__file__).resolve().parents[2] / 'README.md'
START, END = '<!-- catalog:start -->', '<!-- catalog:end -->'
LOADERS = {'forge': 'Forge', 'fabric': 'Fabric', 'neoforge': 'NeoForge'}
ORIGINAL = ('1.20.1', 'forge')
REQUIRED = {('1.18.2', 'forge'), ('1.19.2', 'forge'), ('1.20.1', 'fabric'),
            ('1.21.1', 'fabric'), ('1.21.1', 'neoforge'),
            ('26.1.2', 'fabric'), ('26.1.2', 'neoforge')}
VERSION = r'[0-9]{1,5}(?:\.[0-9]{1,5}){1,3}'
PORT_TAG = rf'v({VERSION})-mc({VERSION})-(forge|fabric|neoforge)-cct({VERSION})'


def numbers(version):
    return tuple(map(int, version.split('.')))


def api(path, pages=False):
    cmd = ['gh', 'api', 'repos/' + path]
    if pages:
        cmd += ['--paginate', '--slurp']
    for attempt in range(3):
        try:
            raw = subprocess.check_output(cmd, timeout=90)
            data = json.loads(raw)
            return [r for page in data for r in page] if pages else data
        except (subprocess.CalledProcessError, subprocess.TimeoutExpired):
            if attempt == 2:
                raise
            time.sleep(2 ** attempt)


@dataclass(frozen=True)
class Entry:
    version: str
    cc: str
    date: str
    url: str
    notes: str
    baseline: str


def select(releases, repo):
    # Never render free-form release titles, Markdown, or arbitrary URLs from a fork.
    best = {}
    for release in releases:
        if release['draft'] or release['prerelease']:
            continue
        tag = release['tag_name']
        if repo == MAIN:
            match = re.fullmatch(rf'v({VERSION})', tag)
            if not match:
                continue
            version, cc, key = match[1], '', ORIGINAL
        else:
            match = re.fullmatch(PORT_TAG, tag)
            if not match:
                if '-mc' in tag and tag.startswith('v'):
                    raise ValueError('Unrecognized Diffusion tag; review the naming convention')
                continue
            version, mc, loader, cc = match.groups()
            key = mc, loader
            if key == ORIGINAL:
                continue
        rank = numbers(version), numbers(cc) if cc else ()
        if key not in best or rank > best[key][0]:
            best[key] = rank, release, version, cc

    required = {ORIGINAL} if repo == MAIN else REQUIRED
    if not required.issubset(best):
        raise ValueError(f'Missing release platforms: {required - best.keys()}')
    entries = {}
    for key, (_, release, version, cc) in best.items():
        tag = release['tag_name']
        jars = [a for a in release['assets'] if a['name'].endswith('.jar')
                and not a['name'].endswith(('-sources.jar', '-javadoc.jar', '-dev.jar'))]
        if len(jars) != 1 or jars[0]['state'] != 'uploaded' or jars[0]['size'] <= 0:
            raise ValueError(f'Expected one complete runtime JAR: {tag}')
        asset = jars[0]
        name = asset['name']
        if not re.fullmatch(r'[A-Za-z0-9_+.\-]{1,150}\.jar', name):
            raise ValueError(f'Unexpected asset name: {tag}')
        url = f'{WEB}{repo}/releases/download/{tag}/{quote(name)}'
        if url != asset['browser_download_url']:
            raise ValueError(f'Unexpected asset URL: {tag}')
        notes = f'{WEB}{repo}/releases/tag/{tag}'
        date = datetime.fromisoformat(release['published_at'].replace('Z', '+00:00')).date()
        # Only a declared upstream baseline counts, not equal release numbers.
        body = release.get('body') or ''
        sections = re.split(r'(?m)^## +\[([^\]]+)\]', body)
        if len(sections) > 1:
            body = sections[2] if sections[1].removeprefix('v') == version else ''
        baseline = re.search(rf'同步\s*\[CC Names v?({VERSION})\]\({re.escape(HOME)}/tree/[0-9a-f]{{40}}\)',
                             body)
        entries[key] = Entry(version, cc, date.isoformat(), url, notes,
                             'v' + baseline[1] if baseline else '未注明')
    return entries


def render(entries, issues):
    main = entries[ORIGINAL]
    rows = ['| Minecraft | Forge | Fabric | NeoForge |', '| --- | --- | --- | --- |']
    for mc in sorted({mc for mc, _ in entries}, key=numbers):
        cells = [mc]
        for loader in LOADERS:
            key = mc, loader
            item = entries.get(key)
            if not item:
                cells.append('—')
            else:
                label = '原版 ' if key == ORIGINAL else ''
                cells.append(f'[{label}v{item.version}]({item.url})')
        rows.append('| ' + ' | '.join(cells) + ' |')
    feedback = (f'[移植问题与新平台请求]({FORK}/issues/new/choose)' if issues else
                f'[移植问题与新平台请求]({HOME}/issues/new?template=port.yml)（移植仓库未开启 Issues，主仓库代收）')
    rows += ['', f'**反馈** · [原版问题与通用建议]({HOME}/issues/new?template=main.yml) · {feedback}',
             '', '### 移植进度看板', '',
             f'当前主线：[v{main.version}]({main.notes})。下表列出各平台最新正式版；点击版本查看发布说明。'
             'CC:Tweaked 是发布标签标注的版本，不代表完整兼容范围。', '',
             '| Minecraft | 加载器 | 已发布 | CC:Tweaked | 声明同步至 | 发布日期（UTC） |',
             '| --- | --- | --- | --- | --- | --- |']
    for mc, loader in sorted(entries, key=lambda k: (numbers(k[0]), k[1])):
        if (mc, loader) == ORIGINAL:
            continue
        item = entries[mc, loader]
        rows.append(f'| {mc} | {LOADERS[loader]} | [v{item.version}]({item.notes}) | '
                    f'{item.cc} | {item.baseline} | {item.date} |')
    rows += ['', '“声明同步至”取自移植版发布说明。版本号不同不代表缺少功能或不兼容；'
             '例如主线 v1.2.0 扩展的是 1.20.1 Forge 的 CC 兼容范围。表中“—”表示未收录对应正式包。']
    return '\n'.join(rows)


def update(text, entries, issues):
    if text.count(START) != 1 or text.count(END) != 1 or text.index(START) > text.index(END):
        raise ValueError('Invalid README markers')
    before, tail = text.split(START)
    old, after = tail.split(END)
    # A deleted release or a partial response must not silently downgrade a row.
    for tag in re.findall(r'/releases/download/([^/]+)/', old):
        if match := re.fullmatch(PORT_TAG, tag):
            v, mc, loader, cc = match.groups()
            item = entries.get((mc, loader))
            if not item or (numbers(item.version), numbers(item.cc)) < (numbers(v), numbers(cc)):
                raise ValueError(f'Port rollback: {tag}')
        elif numbers(entries[ORIGINAL].version) < numbers(tag.removeprefix('v')):
            raise ValueError('Main release rollback')
    return before + START + '\n' + render(entries, issues) + '\n' + END + after


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true', help='Fail instead of writing pending changes')
    args = parser.parse_args()
    issues = api(PORT)['has_issues']
    entries = {}
    for repo in (MAIN, PORT):
        entries.update(select(api(repo + '/releases?per_page=100', pages=True), repo))
    original = README.read_text(encoding='utf-8')
    refreshed = update(original, entries, issues)
    print(f'{len(entries)} platforms; Diffusion issues: {issues}')
    if original == refreshed:
        print('Catalog is current.')
    elif args.check:
        raise SystemExit('Catalog needs refresh.')
    else:
        README.write_text(refreshed, encoding='utf-8', newline='\n')
        print('Updated README.md')


if __name__ == '__main__':
    main()
