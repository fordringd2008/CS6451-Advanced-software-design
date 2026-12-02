#!/usr/bin/env python3
"""
Behavioural parity check: monolith vs microservices.

Sends the same scenarios to the original monolith (http://localhost:8080, session login) and to the
four microservices (JWT login at :8081), then compares each response's code, message and data.
The scenarios cover the business cases exercised by the monolith's test suite (security, guest
redemption, product management, points rules, manual points adjustment).

Both systems must be freshly started (seed data), e.g.
    (cd ../hotel-loyalty && ./mvnw spring-boot:run)    # monolith on 8080
    ./start.sh --no-open                               # microservices on 8081-8084
    python3 scripts/parity_check.py

Exit code 0 when every scenario matches, 1 otherwise.
"""
import json
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from http.cookiejar import CookieJar

MONO = "http://localhost:8080"
MICRO = {
    "identity": "http://localhost:8081",
    "points": "http://localhost:8082",
    "catalog": "http://localhost:8083",
    "redemption": "http://localhost:8084",
}

# Generated business keys differ between runs; normalise them before comparing.
ID_PATTERNS = [(re.compile(r"\b(O|PT|PR)-[0-9A-F]{8}\b"), r"\1-*"),
               (re.compile(r"\bP-[0-9A-F]{8}\b"), "P-*")]
# Timestamps of records created during the run cannot match.
VOLATILE_KEYS = {"gmtCreate", "gmtCreateDisplay", "gmtModified"}


def normalise(value):
    if isinstance(value, dict):
        return {k: normalise(v) for k, v in value.items() if k not in VOLATILE_KEYS}
    if isinstance(value, list):
        return [normalise(v) for v in value]
    if isinstance(value, str):
        for pattern, repl in ID_PATTERNS:
            value = pattern.sub(repl, value)
    return value


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


def send(opener, method, url, body=None, headers=None):
    data = None
    headers = dict(headers or {})
    if body is not None:
        data = json.dumps(body).encode()
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(url, data=data, method=method, headers=headers)
    try:
        with opener.open(req, timeout=15) as resp:
            status, raw, location = resp.status, resp.read(), resp.headers.get("Location")
    except urllib.error.HTTPError as e:
        status, raw, location = e.code, e.read(), e.headers.get("Location")
    try:
        payload = json.loads(raw) if raw else None
    except ValueError:
        payload = None
    return status, payload, location


class Monolith:
    """Session (form) login; REST calls carry the JSESSIONID cookie."""
    name = "monolith"

    def __init__(self):
        self.opener = None

    def login(self, uid, password, portal):
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(CookieJar()), NoRedirect)
        form = urllib.parse.urlencode({"username": uid, "password": password, "portal": portal}).encode()
        req = urllib.request.Request(MONO + "/auth/login", data=form, method="POST")
        try:
            self.opener.open(req, timeout=15)
            location = None
        except urllib.error.HTTPError as e:
            location = e.headers.get("Location", "")
        # Success lands on /admin/products or /guest/{uid}/my-points; failure goes back to a login page.
        ok = bool(location) and "login" not in location
        landing = urllib.parse.urlparse(location).path if ok else None
        return {"ok": ok, "landing": landing}

    def logout(self):
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(CookieJar()), NoRedirect)

    def call(self, method, path, body=None):
        opener = self.opener or urllib.request.build_opener(NoRedirect)
        status, payload, location = send(opener, method, MONO + path, body)
        if status in (301, 302) and location and "login" in location:
            status = 401  # unauthenticated: monolith redirects to its login page
        return status, payload


class Microservices:
    """JWT login at identity-service; each path is routed to the service that owns it."""
    name = "microservices"

    # (pattern on the monolith path, owning service, path on that service). Use-case ownership follows
    # the Service Cutter result: UC1 account and UC5 verify member -> identity; UC3 points mall and
    # confirm payment -> catalog; UC2 my points and UC3 redeem -> redemption.
    ROUTES = [(r"^/api/auth", "identity", None), (r"^/api/admin/users", "identity", None),
              (r"^/api/admin/points/user/(.+)$", "identity", r"/api/admin/members/\1"),
              (r"^/api/guest/[^/]+/account$", "identity", None),
              (r"^/api/guest/[^/]+/(points-mall|confirm-payment/.+)$", "catalog", None),
              (r"^/api/admin/products", "catalog", None), (r"^/api/admin/rules", "points", None),
              (r"^/api/admin/points", "points", None), (r"^/api/guest", "redemption", None)]

    def __init__(self):
        self.token = None
        self.opener = urllib.request.build_opener(NoRedirect)

    def login(self, uid, password, portal):
        body = {"uid": uid, "password": password}
        if portal == "admin":
            body["portal"] = "admin"
        status, payload, _ = send(self.opener, "POST", MICRO["identity"] + "/api/auth/login", body)
        ok = status == 200 and payload and payload.get("code") == 0
        self.token = payload["data"]["accessToken"] if ok else None
        # identity returns the monolith's REST landing path; map it to the monolith's page path.
        landing = payload["data"]["landingPath"].replace("/api", "", 1) if ok else None
        return {"ok": bool(ok), "landing": landing}

    def logout(self):
        self.token = None

    def call(self, method, path, body=None):
        pattern, service, rewrite = next(r for r in self.ROUTES if re.search(r[0], path))
        if rewrite:
            path = re.sub(pattern, rewrite, path)
        headers = {"Authorization": "Bearer " + self.token} if self.token else {}
        status, payload, _ = send(self.opener, method, MICRO[service] + path, body, headers)
        return status, payload


def outcome(status, payload):
    """What we compare: the HTTP-level class plus the Result envelope."""
    if status in (401, 403):
        return {"http": status}
    if payload is None:
        return {"http": status, "body": None}
    return {"code": payload.get("code"), "message": payload.get("message"),
            "data": normalise(payload.get("data"))}


# ---------------------------------------------------------------------------------------------
# Scenarios. Each step is ("login", uid, pwd, portal) | ("logout",) | ("call", method, path, body)
# | ("sleep", seconds). Every login/call result is compared between the two systems.
# ---------------------------------------------------------------------------------------------
RULE_LEVEL = {"name": "Parity L6", "type": 1, "threshold": 999, "pointsRatio": 250, "description": "parity"}
RULE_PERIOD_BAD = {"name": "Bad period", "type": 2, "threshold": 100, "pointsRatio": 200,
                   "startTime": "2026-12-31T00:00:00", "endTime": "2026-01-01T00:00:00"}
NEW_PRODUCT = {"name": "Parity Mug", "imageUrl": "https://images.example.com/mug.jpg",
               "totalPointsRequired": 300, "minPointsRequired": 100, "totalStock": 5}

SCENARIOS = [
    ("Security: login chain, portals and RBAC (SecurityIntegrationTest)", [
        ("login", "guest", "wrong", "guest"),
        ("login", "guest", "guest123", "admin"),
        ("login", "admin", "admin123", "guest"),
        ("logout",),
        ("call", "GET", "/api/guest/guest/account", None),
        ("call", "GET", "/api/admin/products", None),
        ("login", "admin", "admin123", "admin"),
        ("call", "GET", "/api/guest/guest/account", None),
        ("login", "guest", "guest123", "guest"),
        ("call", "GET", "/api/admin/products", None),
        ("call", "GET", "/api/admin/rules", None),
        ("call", "GET", "/api/guest/admin/account", None),
        ("call", "GET", "/api/guest/admin/points-mall", None),
    ]),
    ("Guest queries (GuestPointsServiceImplTest / GuestJspControllerTest)", [
        ("login", "guest", "guest123", "guest"),
        ("call", "GET", "/api/guest/guest/account", None),
        ("call", "GET", "/api/guest/guest/points-mall", None),
        ("call", "GET", "/api/guest/guest/my-points", None),
        ("call", "GET", "/api/guest/guest/confirm-payment/P-004", None),
        ("call", "GET", "/api/guest/guest/confirm-payment/P-404", None),
    ]),
    ("Redemption failures leave no trace (GuestPointsServiceImplIntegrationTest)", [
        ("login", "guest", "guest123", "guest"),
        ("call", "POST", "/api/guest/redemptions", {"uid": "guest", "pid": "P-006", "pmid": "PM-1", "pointsUsed": 15000}),
        ("call", "POST", "/api/guest/redemptions", {"uid": "guest", "pid": "P-001", "pmid": "PM-9", "pointsUsed": 500}),
        ("call", "POST", "/api/guest/redemptions", {"uid": "guest", "pid": "P-404", "pmid": "PM-1", "pointsUsed": 500}),
        ("call", "POST", "/api/guest/redemptions", {"uid": "guest", "pid": "P-001", "pmid": "PM-1", "pointsUsed": 400}),
        ("call", "POST", "/api/guest/redemptions", {"uid": "guest", "pid": "P-004", "pmid": "PM-2", "pointsUsed": 900, "cashUsed": 210}),
        ("call", "POST", "/api/guest/redemptions", {"uid": "guest", "pid": "P-004", "pmid": "PM-2", "pointsUsed": 1000, "cashUsed": 100}),
        ("call", "POST", "/api/guest/redemptions", {"uid": "guest", "pid": "P-004", "pmid": "PM-3", "pointsUsed": 1000, "voucherUsed": 0}),
        ("call", "POST", "/api/guest/redemptions", {"uid": "guest", "pid": "P-001", "pmid": "PM-1", "pointsUsed": 500, "cashUsed": 5}),
        ("call", "POST", "/api/guest/redemptions", {"uid": "admin", "pid": "P-001", "pmid": "PM-1", "pointsUsed": 500}),
        ("call", "POST", "/api/guest/redemptions", {"uid": "guest", "pid": "P-001", "pmid": "PM-1"}),
        ("call", "GET", "/api/guest/guest/my-points", None),
    ]),
    ("Successful redemptions: points only / cash / voucher", [
        ("login", "guest", "guest123", "guest"),
        ("call", "POST", "/api/guest/redemptions", {"uid": "guest", "pid": "P-001", "pmid": "PM-1", "pointsUsed": 500}),
        ("call", "POST", "/api/guest/redemptions", {"uid": "guest", "pid": "P-004", "pmid": "PM-2", "pointsUsed": 1000, "cashUsed": 200}),
        ("call", "POST", "/api/guest/redemptions", {"uid": "guest", "pid": "P-004", "pmid": "PM-3", "pointsUsed": 2000, "voucherUsed": 100}),
        ("call", "GET", "/api/guest/guest/my-points", None),
        ("call", "GET", "/api/guest/guest/account", None),
    ]),
    ("Product management (ProductManagementServiceImplTest)", [
        ("login", "admin", "admin123", "admin"),
        ("call", "GET", "/api/admin/products", None),
        ("call", "GET", "/api/admin/products/P-004", None),
        ("call", "GET", "/api/admin/products/P-404", None),
        ("call", "POST", "/api/admin/products", dict(NEW_PRODUCT, minPointsRequired=400)),
        ("call", "POST", "/api/admin/products", dict(NEW_PRODUCT, name="")),
        ("call", "POST", "/api/admin/products", NEW_PRODUCT),
        ("call", "PUT", "/api/admin/products/P-003", {"name": "Lounge", "imageUrl": "https://x/y.jpg", "totalPointsRequired": 1500,
                                                      "minPointsRequired": 1500, "totalStock": 50, "remainingStock": 51}),
        ("call", "PUT", "/api/admin/products/P-404", {"name": "X", "imageUrl": "https://x/y.jpg", "totalPointsRequired": 10,
                                                      "minPointsRequired": 5, "totalStock": 5, "remainingStock": 5}),
        ("call", "PUT", "/api/admin/products/P-002", {"name": "Afternoon Tea for Two", "imageUrl": "https://images.example.com/afternoon-tea.jpg",
                                                      "totalPointsRequired": 800, "minPointsRequired": 800, "totalStock": 100, "remainingStock": 0}),
        ("call", "DELETE", "/api/admin/products/P-001", None),
        ("call", "DELETE", "/api/admin/products/P-005", None),
        ("call", "DELETE", "/api/admin/products/P-404", None),
        ("call", "GET", "/api/admin/products", None),
        ("login", "guest", "guest123", "guest"),
        ("call", "GET", "/api/guest/guest/points-mall", None),
        ("call", "POST", "/api/guest/redemptions", {"uid": "guest", "pid": "P-002", "pmid": "PM-1", "pointsUsed": 800}),
    ]),
    ("Points rules (PointsRuleController)", [
        ("login", "admin", "admin123", "admin"),
        ("call", "GET", "/api/admin/rules", None),
        ("call", "GET", "/api/admin/rules/PR-404", None),
        ("call", "POST", "/api/admin/rules", RULE_LEVEL),
        ("call", "POST", "/api/admin/rules", dict(RULE_LEVEL, type=9)),
        ("call", "POST", "/api/admin/rules", RULE_PERIOD_BAD),
        ("call", "POST", "/api/admin/rules", dict(RULE_LEVEL, pointsRatio=0)),
        ("call", "PUT", "/api/admin/rules/PR-404", RULE_LEVEL),
        ("call", "GET", "/api/admin/rules", None),
    ]),
    ("Manual points adjustment UC5 (PointsAdjustmentMessagingTest / ConsumerTest)", [
        ("login", "admin", "admin123", "admin"),
        ("call", "GET", "/api/admin/points/user/guest", None),
        ("call", "GET", "/api/admin/points/user/nobody", None),
        ("call", "POST", "/api/admin/points/adjustment", {"uid": "nobody", "points": 100}),
        ("call", "POST", "/api/admin/points/adjustment", {"uid": "guest", "points": 0}),
        ("call", "POST", "/api/admin/points/adjustment", {"uid": "guest", "points": -50}),
        ("call", "POST", "/api/admin/points/adjustment", {"uid": "guest", "points": 250, "reason": "parity"}),
        ("sleep", 1.5),
        ("call", "GET", "/api/admin/points/user/guest", None),
        ("login", "guest", "guest123", "guest"),
        ("call", "GET", "/api/guest/guest/my-points", None),
    ]),
]


def main():
    systems = [Monolith(), Microservices()]
    total = mismatches = 0
    for title, steps in SCENARIOS:
        print(f"\n### {title}")
        for step in steps:
            kind = step[0]
            if kind == "sleep":
                time.sleep(step[1])
                continue
            if kind == "logout":
                for s in systems:
                    s.logout()
                continue
            if kind == "login":
                label = f"login {step[1]} on {step[3]} portal" + (" (wrong password)" if step[2] == "wrong" else "")
                results = [s.login(step[1], step[2], step[3]) for s in systems]
            else:
                _, method, path, body = step
                label = f"{method} {path}" + (f" {json.dumps(body)}" if body else "")
                results = [outcome(*s.call(method, path, body)) for s in systems]
            total += 1
            if results[0] == results[1]:
                print(f"  PASS  {label}")
            else:
                mismatches += 1
                print(f"  DIFF  {label}")
                for s, r in zip(systems, results):
                    print(f"        {s.name:13} {json.dumps(r, ensure_ascii=False)[:600]}")
    print(f"\n{total - mismatches}/{total} steps behave the same, {mismatches} differ")
    return 0 if mismatches == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
