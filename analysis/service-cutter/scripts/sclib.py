"""Shared library for the v2 decision-rule analysis.

- loads the user's model (ERM + scenario A/B user representations)
- rules 1-3
- a Python port of Service Cutter's ServiceCutAnalyzer (use-case responsibility, service relations)
  and of the SemanticProximityCriterionScorer it relies on
- a Python port of MicroValid's four tests used in rule 5
  (DEPENDENCIES_COMPOSITION_TEST, NANOENTITIES_COMPOSITION_TEST, ENTITIES_COMPOSITION_TEST,
   RESPONSIBILITIES_COMPOSITION_TEST), including its quirks (int-truncated sum in the std-dev,
   'balanced' shortcut, duplicate-entity rule, one-decimal rounding).
"""
import json, math, os, itertools
from collections import Counter, defaultdict

HERE = os.path.dirname(os.path.abspath(__file__))
MODELS = os.path.join(os.path.dirname(HERE), "models", "v2")
ERM = json.load(open(os.path.join(MODELS, "1_erm.json")))
UR = {"A": json.load(open(os.path.join(MODELS, "2_userReps_A_strict.json"))),
      "B": json.load(open(os.path.join(MODELS, "2_userReps_B_saga.json")))}
NE = [e["name"] + "." + n for e in ERM["entities"] for n in e["nanoentities"]]
ENTITY_OF = {n: n.split(".")[0] for n in NE}
UCS = [u["name"] for u in UR["B"]["useCases"]]
MAX_FIELDS = len(NE) // 2      # rule 2: 19

# ---------------------------------------------------------------- partitions
def parse_line(line):
    scen, alg, run, part, resp, rel = line.split()
    return dict(scen=scen, alg=alg, run=int(run), part=part, resp=resp, rel=rel)

def services_from_part(part):
    """part: 39-char label string -> ordered list of (label, [nanoentities]) in label order A,B,C..."""
    groups = defaultdict(list)
    for n, lab in zip(NE, part):
        groups[lab].append(n)
    return [(lab, groups[lab]) for lab in sorted(groups)]

def canon(part):
    """label-independent form of a partition (frozenset of frozensets)"""
    return frozenset(frozenset(ns) for _, ns in services_from_part(part))

def canon_services(svcs):
    return frozenset(frozenset(ns) for ns in svcs)

# ---------------------------------------------------------------- rules 1 and 2
def rule1(svcs, scen):
    """svcs: list of nanoentity lists. Returns (ok, reasons). Uses the scenario's own
    aggregates and separated security zones (scenario A has no zones)."""
    ur = UR[scen]
    where = {n: i for i, ns in enumerate(svcs) for n in ns}
    reasons = []
    for ag in ur.get("aggregates", []):
        homes = {where[n] for n in ag["nanoentities"]}
        if len(homes) > 1:
            reasons.append(f"aggregate {ag['name']} split over {len(homes)} services")
    zones = ur.get("separatedSecurityZones", [])
    for za, zb in itertools.combinations(zones, 2):
        for i, ns in enumerate(svcs):
            a = sorted(set(ns) & set(za["nanoentities"])); b = sorted(set(ns) & set(zb["nanoentities"]))
            if a and b:
                reasons.append(f"zones {za['name']}+{zb['name']} share a service ({', '.join(a)} with {', '.join(b)})")
    return (not reasons), reasons

def rule2(svcs):
    m = max(len(ns) for ns in svcs)
    return m <= MAX_FIELDS, m

# ---------------------------------------------------------------- Service Cutter: semantic proximity scorer
def semantic_proximity(scen):
    """Port of SemanticProximityCriterionScorer (unprioritised, normalised 0..10)."""
    res = defaultdict(float)
    def add(a, b, s):
        res[frozenset((a, b))] += s
    for u in UR[scen]["useCases"]:
        w, r = u["nanoentitiesWritten"], u["nanoentitiesRead"]
        for i in range(len(w) - 1):
            for j in range(i + 1, len(w)): add(w[i], w[j], 10)
        for i in range(len(r) - 1):
            for j in range(i + 1, len(r)): add(r[i], r[j], 3)
        for x in w:
            for y in r: add(y, x, 3)
    ents = {e["name"]: [e["name"] + "." + n for n in e["nanoentities"]] for e in ERM["entities"]}
    for rel in ERM["relations"]:
        alln = ents[rel["origin"]] + ents[rel["destination"]]
        for a in alln:
            for b in alln: add(a, b, 1)
    scores = sorted(res.values(), reverse=True)
    ten = max(1, int(len(scores) * 0.1))
    ref = scores[ten - 1]; div = ref / 10.0
    return {k: min(10.0, v / div) for k, v in res.items()}

_SP = {}
def SP(scen):
    if scen not in _SP: _SP[scen] = semantic_proximity(scen)
    return _SP[scen]

def proximity(sa, sb, scen, priority=3.0):
    """ServiceCutAnalyzer.getProximityScoreFor: sum of prioritised SP scores between two services."""
    sp = SP(scen); tot = 0.0
    for a in sa:
        for b in sb:
            v = sp.get(frozenset((a, b)))
            if v is not None and a != b: tot += v * priority
    return tot

# ---------------------------------------------------------------- Service Cutter: analyzer
def responsibility(svcs, scen):
    """ServiceCutAnalyzer.getResponsibleService: read 0.25, write 1, highest strictly wins
    (ties -> first service in iteration order). Returns {uc: service index}."""
    out = {}
    for u in UR[scen]["useCases"]:
        best, bi = 0.0, None
        for i, ns in enumerate(svcs):
            s = 0.25 * sum(n in ns for n in u["nanoentitiesRead"]) + 1.0 * sum(n in ns for n in u["nanoentitiesWritten"])
            if s > best: best, bi = s, i
        out[u["name"]] = bi
    return out

def relations(svcs, scen, resp=None):
    """ServiceCutAnalyzer relations: for each pair (a<b) with proximity>0 and shared nanoentities,
    direction OUTGOING if a's use cases touch b, INCOMING if b's touch a, BIDIRECTIONAL if both."""
    resp = resp if resp is not None else responsibility(svcs, scen)
    ucs = {u["name"]: set(u["nanoentitiesRead"]) | set(u["nanoentitiesWritten"]) for u in UR[scen]["useCases"]}
    owned = defaultdict(list)
    for uc, i in resp.items(): owned[i].append(uc)
    rels = []
    for a, b in itertools.combinations(range(len(svcs)), 2):
        aToB = {n for uc in owned[a] for n in ucs[uc] if n in svcs[b]}
        bToA = {n for uc in owned[b] for n in ucs[uc] if n in svcs[a]}
        shared = aToB | bToA
        if proximity(svcs[a], svcs[b], scen) > 0 and shared:
            d = "BIDIRECTIONAL" if aToB and bToA else ("OUTGOING" if aToB else "INCOMING")
            rels.append((a, b, d, sorted(shared)))
    return rels

# ---------------------------------------------------------------- MicroValid port
def _std_java(arr):
    s = 0                       # Java: int sum; sum += num  -> truncation after each add
    for x in arr: s = int(s + x)
    mean = s / len(arr)
    return math.sqrt(sum((x - mean) ** 2 for x in arr) / len(arr))

def _cv(arr, avg):
    arr = list(arr); std = _std_java(arr)
    if avg == "MEDIAN":
        a = sorted(arr); n = len(a)
        m = (a[n // 2] + a[n // 2 - 1]) / 2 if n % 2 == 0 else a[n // 2]
    else:
        m = sum(arr) / len(arr)
    return std / m if m else float("inf")

def _norm(arr):
    mx = max(arr)
    return [x / mx for x in arr] if mx > 0 else list(arr)

def _r1(x):  # DecimalFormat(".#") -> HALF_EVEN to one decimal
    from decimal import Decimal, ROUND_HALF_EVEN
    return float(Decimal(repr(x)).quantize(Decimal("0.1"), rounding=ROUND_HALF_EVEN)) if math.isfinite(x) else x

def microvalid(svcs, rels, resp, avg="MEAN", order=None):
    """Returns dict with the four rule-5 scores. `order` = service order fed to MicroValid
    (matters for the 'balanced' shortcut); default = list order."""
    order = order if order is not None else list(range(len(svcs)))
    # coupling: outward dependency counts
    out = Counter()
    for a, b, d, _ in rels:
        if d == "OUTGOING": out[a] += 1
        elif d == "INCOMING": out[b] += 1
        else: out[a] += 1; out[b] += 1
    cs = [out[i] for i in order]
    terminal = sum(1 for x in cs if x == 0)
    diffs = sum(1 for j in range(len(cs) - 1) if cs[j] != cs[j + 1])
    balanced = terminal <= 1 and diffs <= 1
    coupling = 10.0 if balanced else abs(_cv(cs, avg) - 1) * 10
    # granularity: nanoentities per service
    g = _norm([len(svcs[i]) for i in order]); gran = abs(_cv(g, avg) - 1) * 10
    # entity cohesion: entities per service, 0 if any entity appears in two services
    ent_sets = [{ENTITY_OF[n] for n in svcs[i]} for i in order]
    dup = any(c > 1 for c in Counter(e for s in ent_sets for e in s).values())
    ent = 0.0 if dup else abs(_cv(_norm([len(s) for s in ent_sets]), avg) - 1) * 10
    ent_nodup = abs(_cv(_norm([len(s) for s in ent_sets]), avg) - 1) * 10
    # responsibility cohesion: use cases per responsible service (services with no use case are absent)
    cnt = Counter(resp.values()); rc = [cnt[i] for i in order if cnt[i] > 0]
    respc = abs(_cv(rc, avg) - 1) * 10
    return dict(coupling=_r1(coupling), granularity=_r1(gran), entity=_r1(ent), responsibility=_r1(respc),
                entity_if_no_dup_rule=_r1(ent_nodup), balanced_shortcut=balanced, outward=cs)

def name_service(ns):
    """Readable label for a service, by entity content."""
    ents = Counter(ENTITY_OF[n] for n in ns)
    parts = []
    for e, c in ents.most_common():
        total = sum(1 for n in NE if ENTITY_OF[n] == e)
        parts.append(e if c == total else f"{e}[{','.join(n.split('.')[1] for n in ns if ENTITY_OF[n] == e)}]")
    return " + ".join(parts)
