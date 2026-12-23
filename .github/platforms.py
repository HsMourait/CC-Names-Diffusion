"""Prepare CCND releases for Modrinth and CurseForge. Only distribute can upload."""
import hashlib
from http.client import HTTPSConnection
import json
import os
from pathlib import Path
import re
import subprocess
import sys
from uuid import uuid4

import ccnd

MR = "J2Jr2Xmb"
MR_INITIAL = "1.1.1"
MR_REMAINING = ("1.19.2-forge", "1.20.1-fabric", "1.21.1-fabric",
                "1.21.1-neoforge", "26.1.2-fabric", "26.1.2-neoforge")
CF = 1897085
CCT = "gu7yAYhd"
SITES = {
    "modrinth": ("api.modrinth.com", "Authorization", "data"),
    "curseforge": ("minecraft.curseforge.com", "X-Api-Token", "metadata"),
}
MANIFESTS = Path("manifests")


def summary(line):
    print(line, flush=True)
    with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as out:
        print(line + "\n", file=out)


def selection():
    version, target, platform, mode = (os.environ[k] for k in ("VERSION", "TARGET", "PLATFORM", "MODE"))
    if target == "remaining-six" and platform == "modrinth" and version == MR_INITIAL:
        if mode in ("preview", "check", "publish"):
            return version, list(MR_REMAINING), [platform], mode
    if (not re.fullmatch(ccnd.VERSION, version) or target not in (*ccnd.TARGETS, "all")
            or platform not in (*SITES, "both") or mode not in ("preview", "check", "publish")):
        raise ValueError("Invalid distribution inputs")
    return (version, list(ccnd.TARGETS) if target == "all" else [target],
            list(SITES) if platform == "both" else [platform], mode)


def download(tag):
    result = subprocess.check_output(["gh", "api", "repos/{owner}/{repo}/releases/tags/" + tag])
    release = json.loads(result)
    if release["tag_name"] != tag or release["draft"] or release["prerelease"]:
        raise ValueError(f"{tag}: expected a published stable GitHub release")
    assets = [a for a in release["assets"] if a["name"].endswith(".jar")]
    if len(assets) != 1 or not re.fullmatch(r"[\w.+-]+\.jar", assets[0]["name"]):
        raise ValueError(f"{tag}: expected a single JAR")
    asset = assets[0]
    jar = Path("downloads") / tag / asset["name"]
    jar.parent.mkdir(parents=True)
    subprocess.run(["gh", "release", "download", tag, "--pattern", "*.jar", "--dir", jar.parent],
                   check=True)
    if "sha256:" + hashlib.sha256(jar.read_bytes()).hexdigest() != asset.get("digest"):
        raise ValueError(f"{tag}: missing or mismatched GitHub SHA-256")
    return jar


def metadata(version, target, cc, changes):
    mc, loader = target.split("-")
    name = f"CC Names: Diffusion {version} · {mc} {ccnd.LOADERS[loader]}"
    suffix = "-fabric" if loader == "fabric" else ""
    number = f"{version}+{mc}{suffix}-{cc}"
    intro = "Initial release on Modrinth." if version == MR_INITIAL else f"Updated to version {version}."
    mr_notes = (intro + "\n\nFor full details, see the [changelog on GitHub]"
                "(https://github.com/HsMourait/CC-Names-Diffusion/blob/Description/CHANGELOG_en.md).")
    requirement = f"CC:Tweaked {cc}" + ("+ · Fabric API" if loader == "fabric" else "")
    notes = f"**{requirement}**\n\n{changes}"
    deps = [(CCT, "cc-tweaked", "282001")]
    if loader == "fabric":
        deps.append(("P7dR8mSH", "fabric-api", "306612"))
    return {
        "modrinth": dict(
            project_id=MR, name=f"CC Names: Diffusion {number} [{ccnd.LOADERS[loader]}]",
            version_number=number, changelog=mr_notes, version_type="release", featured=False,
            environment="client_only_server_optional", game_versions=[mc], loaders=[loader],
            file_parts=["file"], primary_file="file",
            dependencies=[dict(project_id=mid, dependency_type="required") for mid, _, _ in deps]),
        "curseforge": dict(
            displayName=name, changelog=notes, changelogType="markdown", releaseType="release",
            gameVersionNames=[mc, ccnd.LOADERS[loader]],
            relations=dict(projects=[dict(slug=slug, projectID=cid, type="requiredDependency")
                                     for _, slug, cid in deps])),
    }


def prepare():
    version, targets, sites, mode = selection()
    changes = ccnd.notes(version)
    bundle = Path("bundle")
    if bundle.exists():
        if mode != "preview":
            raise ValueError("Local bundles are only allowed for previews")
        tags = [p.name for p in bundle.iterdir()]
    else:
        refs = ccnd.git("ls-remote", "--refs", "--tags", "origin", f"refs/tags/v{version}-mc*")
        tags = [line.split("/")[-1] for line in refs.splitlines()]
    summary(f"## CC Names: Diffusion {version} · {mode} · {', '.join(sites)}")
    for target in targets:
        prefix = f"v{version}-mc{target}-cct"
        matches = [t for t in tags if t.startswith(prefix) and re.fullmatch(ccnd.VERSION, t[len(prefix):])]
        if len(matches) != 1:
            raise ValueError(f"{target}: expected one matching tag for {version}, found {len(matches)}")
        tag = matches[0]
        cc = tag[len(prefix):]
        if bundle.exists():
            jar, = (bundle / tag).glob("*.jar")
        else:
            jar = download(tag)
        mc, loader = target.split("-")
        suffix = "-fabric" if loader == "fabric" else ""
        ccnd.validate(jar, dict(branch="mc/" + target, mod=f"{version}+{mc}{suffix}-{cc}", cc=cc))
        digest = hashlib.sha256(jar.read_bytes()).hexdigest()
        data = metadata(version, target, cc, changes)
        manifest = dict(tag=tag, cc=cc, jar=str(jar), sha256=digest,
                        platforms={site: data[site] for site in sites})
        if "curseforge" in sites:
            manifest["curseforge_project"] = CF
        MANIFESTS.mkdir(exist_ok=True)
        (MANIFESTS / f"{target}.json").write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n",
                                                  encoding="utf-8")
        summary(f"- {tag} · SHA-256 {digest}")
        if "modrinth" in sites:
            summary(f"  - `{data['modrinth']['name']}`")


def multipart(field, metadata, jar):
    boundary = uuid4().hex
    data = json.dumps(metadata, ensure_ascii=False).encode()
    body = (f'--{boundary}\r\nContent-Disposition: form-data; name="{field}"\r\n'
            'Content-Type: application/json\r\n\r\n').encode() + data
    body += (f'\r\n--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="{jar.name}"\r\n'
             'Content-Type: application/java-archive\r\n\r\n').encode()
    return boundary, body + jar.read_bytes() + f"\r\n--{boundary}--\r\n".encode()


def api(site, path, metadata=None, jar=None):
    host, header, field = SITES[site]
    headers = {header: os.environ[site.upper() + "_TOKEN"],
               "User-Agent": "CC-Names-Diffusion/1.0 (https://github.com/HsMourait/CC-Names-Diffusion)"}
    body = None
    if jar:
        boundary, body = multipart(field, metadata, jar)
        headers["Content-Type"] = "multipart/form-data; boundary=" + boundary
    # Keep credentials on the original host and never retry an ambiguous upload.
    conn = HTTPSConnection(host, timeout=60)
    try:
        conn.request("POST" if jar else "GET", path, body, headers)
        response = conn.getresponse()
        if not 200 <= response.status < 300:
            raise ValueError(f"{site} {path}: HTTP {response.status}")
        return json.loads(response.read())
    finally:
        conn.close()


def check_modrinth(items):
    project = api("modrinth", f"/v2/project/{MR}")
    if project["id"] != MR or project["slug"] != "cc-names-diffusion":
        raise ValueError("Unexpected Modrinth project")
    existing = api("modrinth", f"/v2/project/{MR}/version")
    cct_versions = None
    for item in items:
        data = item["platforms"]["modrinth"]
        digest = hashlib.sha512(Path(item["jar"]).read_bytes()).hexdigest()
        if any(f["hashes"]["sha512"] == digest for v in existing for f in v["files"]):
            summary(f"- Modrinth · {item['tag']} already uploaded, skipping")
            del item["platforms"]["modrinth"]
            continue
        if any(v["version_number"] == data["version_number"] for v in existing):
            raise ValueError(f"{item['tag']}: different Modrinth file with the same version number")
        loader, mc, cc = data["loaders"][0], data["game_versions"][0], item["cc"]
        if loader != "fabric":
            if cct_versions is None:
                cct_versions = api("modrinth", f"/v2/project/{CCT}/version")
            ids = [v["id"] for v in cct_versions if mc in v["game_versions"] and loader in v["loaders"]
                   and v["version_number"] in (cc, f"{mc}-{cc}")]
            if len(ids) != 1:
                raise ValueError(f"{item['tag']}: no unique matching CC:Tweaked version on Modrinth")
            data["dependencies"][0]["version_id"] = ids[0]
    summary(f"Modrinth · project {MR} and dependencies checked")


def check_curseforge(items):
    versions = api("curseforge", "/api/game/versions")
    # Different version types can share a name. Let the upload API resolve
    # gameVersionNames in the project's context instead of guessing numeric IDs.
    names = {v["name"] for v in versions}
    required = {name for item in items for name in item["platforms"]["curseforge"]["gameVersionNames"]}
    missing = sorted(required - names)
    if missing:
        raise ValueError("CurseForge: missing version names: " + ", ".join(missing))
    summary("CurseForge · checked " + ", ".join(sorted(required)))


def distribute():
    version, targets, sites, mode = selection()
    initial_batch = (os.environ.get("INITIAL_BATCH") == "0b09e9de92b10a8ba63df4a304dd7fb8cf415ffc"
                     and os.environ["GITHUB_EVENT_NAME"] == "push"
                     and os.environ["TARGET"] == "remaining-six" and sites == ["modrinth"])
    if mode == "preview" or (os.environ["GITHUB_EVENT_NAME"] != "workflow_dispatch" and not initial_batch):
        raise ValueError("Platform access requires a manual check or publish request")
    for site in sites:
        if not os.environ.get(site.upper() + "_TOKEN"):
            raise ValueError("Missing GitHub secret " + site.upper() + "_TOKEN")
    items = []
    for target in targets:
        item = json.loads((MANIFESTS / f"{target}.json").read_text(encoding="utf-8"))
        if (item["tag"] != f"v{version}-mc{target}-cct{item['cc']}"
                or item["sha256"] != hashlib.sha256(Path(item["jar"]).read_bytes()).hexdigest()):
            raise ValueError(f"{target}: release changed after verification")
        items.append(item)
    if "modrinth" in sites:
        check_modrinth(items)
    if "curseforge" in sites:
        check_curseforge(items)
    if mode == "check":
        return
    for site in sites:
        path = "/v2/version" if site == "modrinth" else f"/api/projects/{CF}/upload-file"
        for item in items:
            if site in item["platforms"]:
                summary(f"- Submitting {item['tag']} to {site}")
                result = api(site, path, item["platforms"][site], Path(item["jar"]))
                summary(f"- {site} · {item['tag']} · ID {result['id']}")


if __name__ == "__main__":
    try:
        {"prepare": prepare, "distribute": distribute}[sys.argv[1]]()
    except (ValueError, OSError, subprocess.CalledProcessError) as error:
        print(f"::error title=CCND distribution::{error}")
        sys.exit(1)
