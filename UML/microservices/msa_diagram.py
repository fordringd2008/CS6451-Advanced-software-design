import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch, Ellipse, Rectangle

fig, ax = plt.subplots(figsize=(16, 12.1), dpi=150)
ax.set_xlim(0, 16); ax.set_ylim(-1.7, 10.4); ax.axis("off")

INK = "#222222"; PUB = "#2b6cb0"; INT = "#c05621"; GREY = "#6b7280"
FILL = {"identity": "#e6f0fa", "points": "#e8f5e9", "redemption": "#fff4e0", "catalog": "#f3e8fd"}


def box(x, y, w, h, fill, lw=1.4, ls="-", ec=INK, r=0.12):
    ax.add_patch(FancyBboxPatch((x, y), w, h, boxstyle=f"round,pad=0.02,rounding_size={r}",
                                fc=fill, ec=ec, lw=lw, ls=ls))


def db(cx, y, label, tables):
    w, h, e = 2.7, 1.0, 0.26
    ax.add_patch(Rectangle((cx - w / 2, y), w, h, fc="#fafafa", ec=INK, lw=1.2))
    ax.add_patch(Ellipse((cx, y), w, e, fc="#fafafa", ec=INK, lw=1.2))
    ax.add_patch(Ellipse((cx, y + h), w, e, fc="#f0f0f0", ec=INK, lw=1.2))
    ax.add_patch(Rectangle((cx - w / 2 + 0.01, y), w - 0.02, 0.02, fc="#fafafa", ec="none"))
    ax.text(cx, y + h - 0.3, label, ha="center", va="center", fontsize=9.5, weight="bold")
    ax.text(cx, y + 0.3, tables, ha="center", va="center", fontsize=8.3, color="#333")


def arrow(p, q, color, rad=0.0, ls="-", lw=1.5, both=False):
    ax.add_patch(FancyArrowPatch(p, q, arrowstyle="<|-|>" if both else "-|>", mutation_scale=13,
                                 color=color, lw=lw, ls=ls, connectionstyle=f"arc3,rad={rad}",
                                 shrinkA=2, shrinkB=2))


def label(x, y, text, color, size=8.2):
    ax.text(x, y, text, ha="center", va="center", fontsize=size, color=color,
            bbox=dict(fc="white", ec="none", pad=1.2))


ax.text(8, 10.1, "Hotel Loyalty: microservices architecture (Docker Compose, one container per service)",
        ha="center", fontsize=13, weight="bold")

# browser
box(4.6, 8.75, 6.8, 0.95, "#f7f7f7")
ax.text(8, 9.38, "Browser UI (index.html + app.js, served by identity-service)", ha="center", fontsize=10.5, weight="bold")
ax.text(8, 9.02, "logs in once, stores the JWT, calls each service directly (CORS origin :8081)",
        ha="center", fontsize=8.6, color="#333")

# compose boundary
box(0.25, 1.1, 15.5, 7.2, "none", lw=1.1, ls=(0, (5, 4)), ec=GREY, r=0.2)
ax.text(0.5, 8.05, "docker compose network  (service URLs: http://<name>-service:<port>)",
        fontsize=8.6, color=GREY, style="italic")

# services
SVC = {  # name: (centre x, title, port, lines)
    "identity": (2.35, "identity-service", ":8081",
                 ["UC1 log-in, account view", "issues user JWT (HS256)", "AuthController, AccountController,", "UserController"]),
    "points": (6.15, "points-service", ":8082",
               ["UC4 points rules, UC5 add points", "balance + ledger (CAS update)", "Artemis queue for adjustments",
                "deduct / refund per order id"]),
    "redemption": (9.95, "redemption-service", ":8084",
                   ["UC2 my points, UC3c redeem", "RedemptionSaga (orchestrator)", "payment strategies + gateway stub",
                    "order state machine"]),
    "catalog": (13.75, "catalog-service", ":8083",
                ["UC3a points mall, UC3b confirm,", "UC6 manage products", "stock reserve / release",
                 "per order id"]),
}
TOP, BOT = 6.55, 4.75
for k, (cx, title, port, lines) in SVC.items():
    box(cx - 1.6, BOT, 3.2, TOP - BOT, FILL[k])
    ax.text(cx, TOP - 0.28, f"{title}  {port}", ha="center", fontsize=10.3, weight="bold")
    for i, t in enumerate(lines):
        ax.text(cx, TOP - 0.68 - i * 0.32, t, ha="center", fontsize=8.4)
    # browser -> service
    arrow((8 + (cx - 8) * 0.38, 8.75), (cx, TOP + 0.03), PUB, lw=1.3)

label(8, 7.55, "public /api/**  +  user JWT (role GUEST or MANAGER)", PUB, 8.6)

# databases
DBS = {"identity": ("H2: identity", '"user" (credentials, profile)'),
       "points": ("H2: points", "points_account,\npoints_transaction, points_rule"),
       "redemption": ("H2: redemption", 'payment_method, "order"'),
       "catalog": ("H2: catalog", "product, stock_reservation")}
for k, (cx, *_rest) in SVC.items():
    db(cx, 1.55, *DBS[k])
    ax.add_patch(FancyArrowPatch((cx, BOT), (cx, 1.55 + 1.0 + 0.14), arrowstyle="-", color=INK, lw=1.3))
    ax.text(cx + 0.08, 2.95, "MyBatis", fontsize=7.6, color=GREY, ha="left")


xI, xP, xR, xC = (SVC[k][0] for k in ("identity", "points", "redemption", "catalog"))
y_mid = 5.65


def num(x, y, n, color):
    ax.add_patch(Ellipse((x, y), 0.34, 0.34, fc="white", ec=color, lw=1.3, zorder=5))
    ax.text(x, y, str(n), ha="center", va="center", fontsize=8.5, color=color, weight="bold", zorder=6)


def call(p, q, n, color, rad=0.0, ls="-"):
    arrow(p, q, color, rad=rad, ls=ls)
    mx, my = (p[0] + q[0]) / 2, (p[1] + q[1]) / 2
    dx, dy = q[0] - p[0], q[1] - p[1]
    num(mx + 0.5 * rad * dy, my - 0.5 * rad * dx, n, color)


L, R_ = 1.6, 1.6
call((xI + R_, y_mid + 0.35), (xP - L, y_mid + 0.35), 1, PUB)
call((xP - L, y_mid - 0.35), (xI + R_, y_mid - 0.35), 2, PUB)
call((xR - L, y_mid + 0.35), (xP + R_, y_mid + 0.35), 3, PUB)
call((xR - L, y_mid - 0.35), (xP + R_, y_mid - 0.35), 4, INT, ls="--")
call((xR + R_, y_mid + 0.55), (xC - L, y_mid + 0.55), 5, PUB)
call((xR + R_, y_mid + 0.0), (xC - L, y_mid + 0.0), 6, INT, ls="--")
call((xC - L, y_mid - 0.55), (xR + R_, y_mid - 0.55), 7, PUB)
call((xC - 0.2, BOT), (xR + 0.2, BOT), 8, INT, rad=-0.55, ls="--")
call((xR - 0.6, BOT), (xI + 0.6, BOT), 9, PUB, rad=-0.22)
call((xC - 0.9, BOT), (xP + 0.9, BOT), 10, PUB, rad=-0.16)

# key
KEY = [
    (1, PUB, "identity → points", "GET /api/points/{uid}/account (account page, member view)"),
    (2, PUB, "points → identity", "GET /api/users/{uid} (check member before adding points)"),
    (3, PUB, "redemption → points", "GET account, GET history (my points page, saga check)"),
    (4, INT, "redemption → points", "POST /internal/points/{uid}/deduct | refund (saga T3, compensation)"),
    (5, PUB, "redemption → catalog", "GET /api/products/{pid} (saga validation)"),
    (6, INT, "redemption → catalog", "POST /internal/.../reserve | release (saga T2, compensation)"),
    (7, PUB, "catalog → redemption", "GET /api/payment-methods (confirm-payment page)"),
    (8, INT, "catalog → redemption", "GET /internal/orders/active-count (before deleting a product)"),
    (9, PUB, "redemption → identity", "GET /api/users/{uid} (member details on my points page)"),
    (10, PUB, "catalog → points", "GET /api/points/{uid}/account (balance in points mall)"),
]
ky = 0.55
for i, (n, c, who, what) in enumerate(KEY):
    col, row = i // 5, i % 5
    x0 = 0.6 + col * 7.75
    y0 = ky - row * 0.36
    num(x0, y0, n, c)
    ax.text(x0 + 0.3, y0, who, va="center", fontsize=8.3, weight="bold", color=c)
    ax.text(x0 + 2.25, y0, what, va="center", fontsize=8.1, color="#222")

lx, ly = 0.6, -1.4
arrow((lx - 0.2, ly), (lx + 0.6, ly), PUB)
ax.text(lx + 0.75, ly, "REST on /api/**: the caller's user JWT is relayed", va="center", fontsize=8.3)
arrow((lx + 5.6, ly), (lx + 6.4, ly), INT, ls="--")
ax.text(lx + 6.55, ly, "REST on /internal/**: the calling service's own SERVICE token", va="center", fontsize=8.3)
ax.text(lx + 12.75, ly, "No service reads another's database.", va="center", fontsize=8.3, style="italic")
plt.savefig("/mnt/user-data/outputs/fig3_1_msa_architecture.png", bbox_inches="tight", facecolor="white")
print("ok")
