#!/usr/bin/env python3
"""Score the 63 candidates using the official MicroValid HTTP service.

This script is only an HTTP client. MicroValid computes all scores in its Java
application; this script reports the rank of the currently implemented split.
Run it from any directory with the official service listening on port 8040.
"""

import json
import sys
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen


BASE_URL = "http://localhost:8040"
INPUT_FILE = Path(__file__).with_name("input_candidates.json")
CURRENT_DESIGN = "Account | Balance+PointsRule | Order+PaymentMethod | Product"
SCORE_KEYS = (
    "DEPENDENCIES_COMPOSITION_TEST",
    "NANOENTITIES_COMPOSITION_TEST",
    "ENTITIES_COMPOSITION_TEST",
    "RESPONSIBILITIES_COMPOSITION_TEST",
)
DIRECTIONS = {"O": "OUTGOING", "I": "INCOMING", "B": "BIDIRECTIONAL"}


def build_request(candidate, data, index):
    service_names = [
        "Service " + chr(ord("A") + service_index)
        for service_index in range(len(candidate["svc"]))
    ]
    services = [
        {
            "id": chr(ord("A") + service_index),
            "name": service_names[service_index],
            "nanoentities": [data["NE"][item_index] for item_index in service],
        }
        for service_index, service in enumerate(candidate["svc"])
    ]
    relations = [
        {
            "serviceA": service_names[service_a],
            "serviceB": service_names[service_b],
            "direction": DIRECTIONS[direction],
            "sharedEntities": [data["NE"][item_index] for item_index in shared],
        }
        for service_a, service_b, direction, shared in candidate["rel"]
    ]
    responsibility = {}
    for use_case, service_index in zip(data["UCS"], candidate["resp"]):
        if service_index is not None:
            responsibility.setdefault(service_names[service_index], []).append(use_case)

    return {
        "name": f"hotel_cand{index}",
        "services": services,
        "relations": relations,
        "useCaseResponsibility": responsibility,
        "averageType": "MEAN",
        "similaritiesAlgorithms": [],
        "repo": None,
    }


def evaluate(candidate, data, index):
    body = json.dumps(build_request(candidate, data, index)).encode("utf-8")
    request = Request(
        f"{BASE_URL}/evaluateSystem",
        data=body,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    try:
        with urlopen(request, timeout=30) as response:
            result = json.loads(response.read())
    except HTTPError as error:
        details = error.read().decode("utf-8", errors="replace")
        raise RuntimeError(
            f"Candidate {index + 1} returned HTTP {error.code}: {details}"
        ) from error
    except URLError as error:
        raise RuntimeError(
            f"Cannot reach official MicroValid at {BASE_URL}: {error}"
        ) from error
    except json.JSONDecodeError as error:
        raise RuntimeError(
            f"Candidate {index + 1} returned invalid JSON: {error}"
        ) from error

    if result.get("errorMessage"):
        raise RuntimeError(
            f"Candidate {index + 1} failed: {result['errorMessage']}"
        )

    flat_scores = {
        key: value["score"]
        for group in result["results"].values()
        for key, value in group.items()
    }
    return [flat_scores[key] for key in SCORE_KEYS]


def main():
    if not INPUT_FILE.is_file():
        raise SystemExit(f"Input file not found: {INPUT_FILE}")

    data = json.loads(INPUT_FILE.read_text(encoding="utf-8"))
    candidates = data["C"]
    current_matches = [
        index for index, candidate in enumerate(candidates)
        if candidate["name"] == CURRENT_DESIGN
    ]
    if len(current_matches) != 1:
        raise SystemExit(
            f"Expected exactly one current-design candidate "
            f"({CURRENT_DESIGN!r}), found {len(current_matches)}"
        )

    scored = []
    for index, candidate in enumerate(candidates):
        scores = evaluate(candidate, data, index)
        scored.append((candidate["name"], scores))

    ranked = sorted(scored, key=lambda row: sum(row[1]), reverse=True)
    current_rank = next(
        rank for rank, (name, _) in enumerate(ranked, start=1)
        if name == CURRENT_DESIGN
    )
    current_scores = ranked[current_rank - 1][1]

    print(f"Official Java MicroValid: {BASE_URL}")
    print(f"Completed: {len(scored)}/{len(candidates)} candidates; no API errors.")
    print(
        f"Current implementation rank: {current_rank}/{len(ranked)}, "
        f"total {sum(current_scores):.1f}/40"
    )
    print(f"Current implementation scores: {current_scores}")
    print("Top 15 candidates:")
    for name, scores in ranked[:15]:
        print(f"{sum(scores):.1f}  {scores}  {name}")


if __name__ == "__main__":
    try:
        main()
    except (KeyError, TypeError, ValueError, RuntimeError) as error:
        sys.exit(str(error))
