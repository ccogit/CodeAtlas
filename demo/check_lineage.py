"""Reproduce the CodeAtlas CLI comparison. Only uses synthetic demo files."""
import csv
import json
import os
from collections import defaultdict
from decimal import Decimal
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parent
CLI = ROOT.parent / "codeatlas"
JAR = ROOT / "app/target/app-1.0.0.jar"
OUT = ROOT / "target/lineage"
SEGMENTS = {"HostVertrag", "HostVorgang", "HostPartner", "HostRisiko", "HostBeitrag",
            "HostDeckung", "HostSelbstbeteiligung"}
BASE = "https://github.com/ccogit/CodeAtlas/blob/main/demo/"


def scan(tmp):
    # Compare production sources only. Test fixtures can introduce additional call sites.
    sources = tmp / "source"
    for src in ROOT.glob("*/src/main/java"):
        dest = sources / src.parents[2].name
        shutil.copytree(src, dest / "src/main/java")
        shutil.copy2(src.parents[2] / "pom.xml", dest)
    with zipfile.ZipFile(JAR) as jar:
        deps = []
        for name in jar.namelist():
            if name.startswith("BOOT-INF/lib/") and name.endswith(".jar"):
                dest = tmp / Path(name).name
                dest.write_bytes(jar.read(name))
                deps.append(str(dest))
    subprocess.run([sys.executable, CLI, "scan", sources, "--force", "--out", OUT,
                    "--classpath", os.pathsep.join(sorted(deps))], check=True)
    subprocess.run([sys.executable, CLI, "report", "--index", OUT,
                    "--out", OUT / "architecture.html"], check=True)
    return json.loads((OUT / "graph.json").read_text(encoding="utf-8"))


def flatten(entity, values):
    """Nested target objects become attributes such as Beitrag.annualPremium."""
    result = {}
    for name, value in values.items():
        if isinstance(value, dict):
            result.update(flatten(name[0].upper() + name[1:], value))
        else:
            result[entity + "." + name] = value
    return result


def evaluate(graph):
    errors = [d for d in graph["diagnostics"] if "compiler.err" in d[1]]
    if errors:
        raise ValueError(errors[:4])
    incoming = defaultdict(list)
    nodes = {n["id"]: n for n in graph["nodes"]}
    for edge in graph["edges"]:
        if edge["kind"] not in {"MODULE", "DEPENDS_ON", "CALLS", "DECLARES"}:
            incoming[edge["b"]].append(edge["a"])

    def origins(target):
        key = "storage:lab.migration.storage." + target.replace(".", "#")
        pending = [i for i,n in nodes.items() if n["field"] == key and n["kind"] == "WRITE"]
        visited, found = set(), set()
        while pending:
            i = pending.pop()
            if i in visited:
                continue
            visited.add(i)
            n = nodes[i]
            if n["kind"] == "READ" and n["field"].startswith("domain:lab.migration.domain.Host"):
                owner, component = n["field"].rsplit(".", 1)[-1].split("#")
                if owner in SEGMENTS:
                    found.add(owner + "." + component)
            pending.extend(incoming[i])
        return sorted(found)

    def link(name, token):
        path, = ROOT.glob("*/src/main/java/**/" + name + ".java")
        lines = path.read_text(encoding="utf-8").splitlines()
        line = next(i for i,s in enumerate(lines, 1) if token in s)
        return BASE + path.relative_to(ROOT).as_posix() + "#L" + str(line)

    with (ROOT / "lineage.csv").open(encoding="utf-8") as file:
        matrix = list(csv.DictReader(file, delimiter=";"))
    stored = flatten("Vertrag", json.loads((ROOT / "evidence/policy.json").read_text(encoding="utf-8"),
                                           parse_float=Decimal))
    evidence = json.loads((ROOT / "evidence/preview.json").read_text(encoding="utf-8"))["fields"]
    preview = {e["target"]: e for e in evidence}
    if set(stored) != {r["target"] for r in matrix} or len(matrix) != len(evidence):
        raise ValueError("Mismatch between fields and reference data")
    for row in matrix:
        name = row["target"]
        entity, attribute = name.split(".")
        observed = preview[row["column"]]
        value = stored[name]
        output = "null" if value is None else str(value).lower() if isinstance(value, bool) else str(value)
        if (row["expected"] != output or output != observed["output"]
                or row["host"] != observed["source"] or row["rule"] != observed["rule"]):
            raise ValueError(name)
        row["input"] = observed["input"]
        row["found"] = origins(name)
        row["match"] = row["found"] == sorted(row["components"].split(","))
        setter = "set" + attribute[0].upper() + attribute[1:]
        row["links"] = {
            **{host: link("HostDecoder", "/* " + host + " */") for host in row["host"].split(" + ")},
            "Regel": link(row["rule"], " apply("),
            "Zuweisung": link("PolicyAssembler", setter + "("),
            "Spalte": link(entity, 'name = "' + row["column"].split(".")[1] + '"')
        }
    return matrix


if __name__ == "__main__":
    if not JAR.exists():
        sys.exit("Zuerst im Demo-Verzeichnis mvn clean verify ausführen.")
    with tempfile.TemporaryDirectory(dir=ROOT / "app/target") as work:
        result = evaluate(scan(Path(work)))
    for row in result:
        print(row["target"], "OK" if row["match"] else "CHECK", row["found"])
    print("Exakte Quellmengen:", sum(r["match"] for r in result), "/", len(result))
    payload = json.dumps(result, ensure_ascii=False, indent=2)
    (OUT / "comparison.json").write_text(payload, encoding="utf-8")
    template = (ROOT / "matrix.html").read_text(encoding="utf-8")
    (OUT / "Vertragsmigration.html").write_text(
        template.replace("/*DATA*/", payload.replace("<", r"\u003c")), encoding="utf-8")
