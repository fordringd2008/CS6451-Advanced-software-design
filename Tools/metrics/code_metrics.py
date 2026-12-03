"""Size, complexity and coupling metrics for the monolith and the four microservices.

Run from the project folder:  python3 Tools/metrics/code_metrics.py
Writes Tools/metrics/METRICS.md and Tools/metrics/metrics.json.

What is counted (all by simple text scanning, no compiler):
- LOC: non-blank, non-comment lines in src/main/java
- classes: top-level Java types (class / interface / enum / record) in src/main/java
- endpoints: handler methods (@Get/@Post/@Put/@Delete/@PatchMapping, or @RequestMapping on a method)
- decision points: if, for, while, case, catch, &&, ||, ?: (approximate McCabe: CC = 1 + decisions per method)
- tables / columns: CREATE TABLE statements in schema.sql
- tests: from the surefire XML of the last verify-all run (Tools/verify/logs/surefire)
- outward dependencies: services named in each service's client package (RestClient base URLs)
MicroValid scores use the port in analysis/service-cutter/scripts/sclib.py (Cojocaru et al., 2019).
"""
import json, math, os, re, sys, glob, statistics
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
MS = os.path.join(ROOT, "Project", "hotel-loyalty-microservices")
MONO = os.path.join(ROOT, "Project", "hotel-loyalty")
SUREFIRE = os.path.join(ROOT, "Tools", "verify", "logs", "surefire")
sys.path.insert(0, os.path.join(ROOT, "analysis", "service-cutter", "scripts"))
from sclib import _cv, _norm, _r1  # noqa: E402

SERVICES = ["identity", "points", "catalog", "redemption"]
MAPPING = re.compile(r"@(Get|Post|Put|Delete|Patch)Mapping\b|@RequestMapping\([^)]*method")
DECISION = re.compile(r"\bif\s*\(|\bfor\s*\(|\bwhile\s*\(|\bcase\b|\bcatch\s*\(|&&|\|\||\?(?=[^:;]*:)")
METHOD = re.compile(r"^\s*(public|protected|private)[^=;(]*\([^;]*\)\s*(throws [\w., ]+)?\s*\{", re.M)
TYPE = re.compile(r"^\s*(public\s+)?(final\s+|abstract\s+)*(class|interface|enum|record)\s+\w+", re.M)


def strip_comments(src):
    src = re.sub(r"/\*.*?\*/", "", src, flags=re.S)
    src = re.sub(r"//[^\n]*", "", src)
    return re.sub(r'"(\\.|[^"\\])*"', '""', src)


def java_metrics(src_dir):
    loc = classes = endpoints = internal = decisions = methods = 0
    for path in glob.glob(os.path.join(src_dir, "**", "*.java"), recursive=True):
        raw = open(path, encoding="utf-8").read()
        code = strip_comments(raw)
        loc += sum(1 for line in code.splitlines() if line.strip())
        classes += len(TYPE.findall(code))
        endpoints += len(MAPPING.findall(code))
        cls = re.search(r'@RequestMapping\(\s*"([^"]*)"\s*\)\s*(public\s+)?class', raw)
        prefix = cls.group(1) if cls else ""
        for m in re.finditer(r'@(Get|Post|Put|Delete|Patch)Mapping(\(\s*"([^"]*)")?', raw):
            if (prefix + (m.group(3) or "")).startswith("/internal"):
                internal += 1
        decisions += len(DECISION.findall(code))
        methods += len(METHOD.findall(code))
    return dict(loc=loc, classes=classes, endpoints=endpoints, internal_endpoints=internal,
                methods=methods, avg_cc=round(1 + decisions / methods, 2) if methods else None)


def schema(path):
    sql = open(path, encoding="utf-8").read()
    tables = {}
    for m in re.finditer(r'CREATE TABLE\s+"?(\w+)"?\s*\((.*?)\);', sql, flags=re.S | re.I):
        cols = [l.strip().split()[0].strip('"') for l in m.group(2).split("\n")
                if l.strip() and not re.match(r"(PRIMARY|UNIQUE|CONSTRAINT|FOREIGN|KEY|INDEX)", l.strip(), re.I)]
        tables[m.group(1)] = len(cols)
    return tables


def tests(folder):
    total = 0
    for path in glob.glob(os.path.join(SUREFIRE, folder, "TEST-*.xml")):
        r = ET.parse(path).getroot()
        total += int(r.get("tests", 0))
    return total


def outward(svc):
    targets = set()
    for path in glob.glob(os.path.join(MS, f"{svc}-service", "src", "main", "java", "**", "client", "*.java"),
                          recursive=True):
        for t in re.findall(r"loyalty\.services\.(\w+)-url", open(path, encoding="utf-8").read()):
            if t != svc:
                targets.add(t)
    return sorted(targets)


def find_cycles(deps):
    """Strongly connected components (Tarjan) of the service dependency graph."""
    index, low, stack, on, out, i = {}, {}, [], set(), [], [0]

    def visit(v):
        index[v] = low[v] = i[0]; i[0] += 1; stack.append(v); on.add(v)
        for w in deps[v]:
            if w not in index:
                visit(w); low[v] = min(low[v], low[w])
            elif w in on:
                low[v] = min(low[v], index[w])
        if low[v] == index[v]:
            comp = []
            while True:
                w = stack.pop(); on.discard(w); comp.append(w)
                if w == v:
                    break
            out.append(sorted(comp))
    for v in deps:
        if v not in index:
            visit(v)
    return out


def microvalid_code(rows, resp_counts):
    """The four MicroValid tests on the implemented services, in the order identity, points, catalog, redemption."""
    cs = [len(r["outward"]) for r in rows]
    balanced = sum(1 for x in cs if x == 0) <= 1 and sum(1 for j in range(len(cs) - 1) if cs[j] != cs[j + 1]) <= 1
    coupling_cv = abs(_cv(cs, "MEAN") - 1) * 10
    gran = abs(_cv(_norm([r["columns"] for r in rows]), "MEAN") - 1) * 10
    ent = abs(_cv(_norm([len(r["tables"]) for r in rows]), "MEAN") - 1) * 10
    resp = abs(_cv([resp_counts[r["service"]] for r in rows], "MEAN") - 1) * 10
    exact = lambda arr: abs(statistics.pstdev(arr) / (sum(arr) / len(arr)) - 1) * 10   # float sum, no int truncation
    mv_exact = dict(low_coupling=_r1(exact(cs)), granularity=_r1(exact(_norm([r["columns"] for r in rows]))),
                    entity_cohesion=_r1(exact(_norm([len(r["tables"]) for r in rows]))),
                    responsibility_cohesion=_r1(exact([resp_counts[r["service"]] for r in rows])))
    return dict(outward_counts=cs, balanced_shortcut=balanced, exact_cv=mv_exact,
                low_coupling=10.0 if balanced else _r1(coupling_cv),
                low_coupling_without_shortcut=_r1(coupling_cv), granularity=_r1(gran),
                entity_cohesion=_r1(ent), responsibility_cohesion=_r1(resp))


# use cases implemented by each service (controllers in the code)
RESPONSIBLE = {"UC1a Login": "identity", "UC1b ViewAccount": "identity", "UC2 ViewMyPoints": "redemption",
               "UC3a BrowseMall": "catalog", "UC3b ConfirmPayment": "catalog", "UC3c Redeem": "redemption",
               "UC4 ManagePointsRules": "points", "UC5 AddPointsManually": "points", "UC6 ManageProducts": "catalog"}


def main():
    rows = []
    for s in SERVICES:
        base = os.path.join(MS, f"{s}-service", "src", "main")
        m = java_metrics(os.path.join(base, "java"))
        t = schema(os.path.join(base, "resources", "schema.sql"))
        m.update(service=s, tables=t, columns=sum(t.values()), tests=tests(f"{s}-service"), outward=outward(s))
        rows.append(m)
    mono = java_metrics(os.path.join(MONO, "src", "main", "java"))
    mt = schema(os.path.join(MONO, "src", "main", "resources", "schema.sql"))
    mono.update(service="monolith", tables=mt, columns=sum(mt.values()), tests=tests("monolith"), outward=[])

    deps = {r["service"]: r["outward"] for r in rows}
    sccs = find_cycles(deps)
    resp_counts = {s: sum(1 for v in RESPONSIBLE.values() if v == s) for s in SERVICES}
    mv = microvalid_code(rows, resp_counts)
    mv["scc_count"] = len(sccs)
    mv["sccs"] = sccs
    mv["scc_score"] = _r1(len(sccs) / len(SERVICES) * 10)

    out_dir = os.path.dirname(os.path.abspath(__file__))
    json.dump(dict(services=rows, monolith=mono, microvalid=mv, responsibility=RESPONSIBLE), open(
        os.path.join(out_dir, "metrics.json"), "w"), indent=2)

    tot = {k: sum(r[k] for r in rows) for k in ("loc", "classes", "endpoints", "internal_endpoints", "columns", "tests")}
    lines = ["# Code metrics: monolith vs microservices", "",
             "Generated by `code_metrics.py`. Counted by text scanning; CC is approximate (1 + decision points per method).", "",
             "| | LOC | Types | Endpoints (internal) | Tables | Columns | Avg CC | Tests | Calls to |",
             "|---|---|---|---|---|---|---|---|---|"]
    for r in rows + [mono]:
        lines.append(f"| {r['service']} | {r['loc']} | {r['classes']} | {r['endpoints']} ({r['internal_endpoints']}) | "
                     f"{len(r['tables'])} | {r['columns']} | {r['avg_cc']} | {r['tests']} | {', '.join(r['outward']) or '-'} |")
    lines.append(f"| microservices total | {tot['loc']} | {tot['classes']} | {tot['endpoints']} ({tot['internal_endpoints']}) | "
                 f"{sum(len(r['tables']) for r in rows)} | {tot['columns']} | | {tot['tests']} | |")
    lines += ["", "## MicroValid on the implemented services", "", "```", json.dumps(mv, indent=2), "```"]
    open(os.path.join(out_dir, "METRICS.md"), "w").write("\n".join(lines) + "\n")
    print("\n".join(lines))


if __name__ == "__main__":
    main()
