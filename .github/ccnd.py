"""CC Names: Diffusion release steps. Run from the Description checkout."""
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tomllib
import zipfile

TARGETS = {
    "1.18.2-forge": 17, "1.19.2-forge": 17, "1.20.1-fabric": 17,
    "1.21.1-fabric": 21, "1.21.1-neoforge": 21,
    "26.1.2-fabric": 25, "26.1.2-neoforge": 25,
}
LOADERS = {"forge": "Forge", "neoforge": "NeoForge", "fabric": "Fabric"}
VERSION = r"[0-9]{1,5}(?:\.[0-9]{1,5}){1,3}"


def git(*args):
    return subprocess.check_output(["git", *args], encoding="utf-8").strip()


def request():
    event = json.loads(Path(os.environ["GITHUB_EVENT_PATH"]).read_text(encoding="utf-8"))
    if os.environ.get("GITHUB_EVENT_NAME") == "workflow_dispatch":
        data = event["inputs"]
        mode, version, target = (data[key] for key in ("mode", "version", "target"))
        if mode not in ("preview", "publish") or target not in (*TARGETS, "all") or not re.fullmatch(VERSION, version):
            raise ValueError("Invalid release inputs")
        return mode, version, target
    message = event["head_commit"]["message"]
    match = re.fullmatch(rf"ccnd (preview|publish) ({VERSION}) ([a-z0-9.-]+)", message.strip())
    if not match or match[3] not in (*TARGETS, "all"):
        raise ValueError("Expected: ccnd preview|publish VERSION all|PLATFORM")
    return match.groups()


def notes(version):
    sections = []
    for lang in ("zh", "en"):
        text = Path(f"CHANGELOG_{lang}.md").read_text(encoding="utf-8-sig")
        parts = re.split(r"(?m)^## +", text)[1:]
        matches = [part.partition("\n")[2].strip() for part in parts
                   if re.match(rf"{re.escape(version)} +· +", part)]
        if len(matches) != 1 or not matches[0]:
            raise ValueError(f"Expected one nonempty {lang} changelog for {version}")
        sections.append(matches[0].removesuffix("---").strip())
    return "\n\n---\n\n".join(sections)


def describe(target, version, sha):
    mc, loader = target.split("-")
    props = dict(re.findall(r"(?m)^(\w+)=(.+)$", git("show", f"{sha}:gradle.properties")))
    suffix = "-fabric" if loader == "fabric" else ""
    prefix = f"{version}+{mc}{suffix}-"
    mod = props["mod_version"]
    cc = mod.removeprefix(prefix)
    if props["minecraft_version"] != mc or not mod.startswith(prefix) or not re.fullmatch(VERSION, cc):
        raise ValueError(f"{target}: {mod} does not match requested version {version}")
    changes = git("show", f"{sha}:CHANGELOG.md")
    section = re.split(r"(?m)^## ", changes)[1]
    if not section.startswith(f"[{version}] "):
        raise ValueError(f"Update {target} CHANGELOG.md first")
    baseline = re.search(r"同步\s*\[CC Names v?[\d.]+\]\(https://github.com/xiaofuwill/CC-Names/tree/[a-f0-9]{40}\)", section)
    return dict(branch=f"mc/{target}", sha=sha, mod=mod, cc=cc,
                tag=f"v{version}-mc{target}-cct{cc}",
                title=f"v{version} for MC {mc} {LOADERS[loader]} (CCT {cc})",
                baseline=baseline[0] if baseline else "")


def check_tags(rows, publishing):
    tags = {line.split()[-1] for line in git("ls-remote", "--refs", "--tags", "origin").splitlines()}
    for row in rows:
        if "refs/tags/" + row["tag"] in tags:
            if publishing:
                raise ValueError("Existing tag, refusing to overwrite: " + row["tag"])
            print("Preview of existing tag:", row["tag"])


def plan():
    mode, version, selection = request()
    notes(version)
    targets = list(TARGETS) if selection == "all" else [selection]
    refs = [f"refs/heads/mc/{t}:refs/remotes/origin/mc/{t}" for t in targets]
    git("fetch", "--depth=1", "--no-tags", "origin", *refs)
    rows = [describe(t, version, git("rev-parse", f"refs/remotes/origin/mc/{t}")) for t in targets]
    check_tags(rows, mode == "publish")
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as out:
        print("matrix=" + json.dumps(rows), file=out)
        print("publish=" + str(mode == "publish").lower(), file=out)


def validate(jar, row):
    platform = row["branch"].removeprefix("mc/")
    mc, loader = platform.split("-")
    with zipfile.ZipFile(jar) as z:
        if z.testzip() or b"MIT License" not in z.read("META-INF/LICENSE"):
            raise ValueError(f"Invalid archive or license: {jar}")
        for lang in ("zh_cn", "en_us"):
            json.loads(z.read(f"assets/ccnames/lang/{lang}.json"))
        for cls in ("CCNames", "ClientLabels"):
            header = z.read(f"ccnames/{cls}.class")[:8]
            if header[:4] != b"\xca\xfe\xba\xbe" or int.from_bytes(header[6:], "big") != TARGETS[platform] + 44:
                raise ValueError(f"Wrong Java version: {jar}")
        if loader == "fabric":
            meta = json.loads(z.read("fabric.mod.json"))
            deps = meta["depends"]
            valid = (meta["id"] == "ccnames" and meta["version"] == row["mod"]
                     and deps["minecraft"] == mc and deps["computercraft"] == ">=" + row["cc"]
                     and deps["fabricloader"] and deps["fabric-api"])
        else:
            name = "neoforge.mods.toml" if loader == "neoforge" else "mods.toml"
            meta = tomllib.loads(z.read("META-INF/" + name).decode())
            deps = {d["modId"]: d["versionRange"] for d in meta["dependencies"]["ccnames"]}
            valid = (meta["mods"][0]["modId"] == "ccnames" and meta["mods"][0]["version"] == row["mod"]
                     and loader in deps and deps["minecraft"] == f"[{mc}]"
                     and deps["computercraft"] == "[" + row["cc"] + "]")
        if not valid:
            raise ValueError(f"Metadata mismatch: {jar}")


def verify(rows):
    body = notes(request()[1])
    for row in rows:
        target = row["branch"][3:]
        # download-artifact v8 flattens the destination for a single match.
        source = Path("jars") / ("ccnd-" + target)
        if len(rows) == 1 and not source.is_dir():
            source = Path("jars")
        jar, = source.glob("*.jar")
        validate(jar, row)
        directory = Path("bundle") / row["tag"]
        directory.mkdir(parents=True)
        binary = directory / ("CC-Names-Diffusion-" + row["tag"] + ".jar")
        shutil.copyfile(jar, binary)
        digest = hashlib.sha256(binary.read_bytes()).hexdigest()
        (directory / "SHA256SUMS.txt").write_text(f"{digest}  {binary.name}\n", encoding="utf-8")
        (directory / "notes.md").write_text(
            f"**CC Names: Diffusion** · {row['title']}\n\n{row['baseline']}\n\n{body}\n", encoding="utf-8")
        print(row["tag"], row["sha"], digest)


def publish(rows):
    if request()[0] != "publish":
        raise ValueError("Publish requires an explicit publish request")
    check_tags(rows, True)
    # Stage all assets before making any of the releases public.
    for row in rows:
        tag = row["tag"]
        folder = Path("bundle") / tag
        binary, = folder.glob("*.jar")
        subprocess.run(["gh", "release", "create", tag, "--draft", "--target", row["sha"],
                        "--title", row["title"], "--notes-file", folder / "notes.md",
                        binary, folder / "SHA256SUMS.txt"], check=True)
    for row in rows:
        subprocess.run(["gh", "release", "edit", row["tag"], "--draft=false"], check=True)


if __name__ == "__main__":
    if sys.argv[1] == "plan":
        plan()
    else:
        {"verify": verify, "publish": publish}[sys.argv[1]](json.loads(os.environ["MATRIX"]))
