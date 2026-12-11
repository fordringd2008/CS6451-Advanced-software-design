# MicroValid: check with the official program

On 4 Dec 2026 we scored the 63 candidates of step 3 (all merges that pass rules 1 and 2) with the official MicroValid
program, to check the scores of our Python port (`scripts/sclib.py`).

## Version and set-up

| Item | Value |
|---|---|
| Program | MicroValid (Cojocaru et al., 2019), github.com/michelcojocaru/MasterProject |
| Version | branch `master`, commit `1a0fb49` (17 Jun 2019, the latest commit) |
| How it was started | Docker image `maven:3.6.3-jdk-8`, `mvn -DskipTests spring-boot:run`, port 8040 (script `run_microvalid.bat` in this folder, on Kewei's Windows PC) |
| Call | `POST /evaluateSystem`, one call per candidate, `averageType` = `MEAN` |
| Run by | Kewei Wu, with Claude |

## Files

| File | Content |
|---|---|
| `build_input.py` | Builds `input_candidates.json` from `../step3/step3_candidates.json` and `../step2/step2_results.json`. Use-case owners and relations come from the analyser port in `scripts/sclib.py`, the same inputs our port uses. Re-running it gives a byte-identical file. |
| `input_candidates.json` | The input: 39 nanoentities (`NE`), 9 use cases (`UCS`), and the 63 candidates (`C`). For each candidate: services as lists of nanoentity indexes (`svc`), the service that owns each use case (`resp`), and the relations between services (`rel`: service A, service B, direction, shared nanoentities). |
| `run_in_browser.js` | The script that sends each candidate to the program and collects the four scores. |
| `run_current_implementation.py` | Terminal-only HTTP client that sends all candidates to the official Java program and reports the rank of the implemented service split. It does not calculate the metrics in Python. |
| `run_microvalid.bat` | Windows script that downloads the official program, switches to commit `1a0fb49` and starts it in Docker on port 8040. On a Mac, use the commands in "How to re-run" instead. |
| `output_official_scores.json` | The output: the four scores of the official program for each candidate. |
| `MicroValid_original_vs_port_2026-12-04.csv` | Official scores and port scores side by side, ranked by the official sum. |

The services are named "Service A", "Service B", ... in the calls. The system name must contain "_" (MicroValid splits it
on "_"), so we used `hotel_cand<i>`.

## How to re-run

1. From `analysis/service-cutter`: `python3 results/v2/microvalid_official/build_input.py`.
2. Start MicroValid. On Windows, run `run_microvalid.bat` (it uses the folder `D:\MicroValid`; change it if needed).
   On a Mac or Linux, run in Terminal:
   ```
   git clone https://github.com/michelcojocaru/MasterProject.git ~/MicroValid
   git -C ~/MicroValid checkout 1a0fb49
   docker run -d --name microvalid -p 8040:8040 -v ~/MicroValid:/app -w /app maven:3.6.3-jdk-8 mvn -DskipTests spring-boot:run
   ```
   The first start downloads the dependencies and can take 5 to 10 minutes.
3. Open http://localhost:8040 in a browser, set `window.__P` to the contents of `input_candidates.json` in the developer
   console, and paste `run_in_browser.js`. The scores are in `window.MVOUT`.

   Alternatively, with the official program running on port 8040, run this from the repository root to score all
   candidates from Terminal and print the rank of the implemented split:
   ```
   python3 analysis/service-cutter/results/v2/microvalid_official/run_current_implementation.py
   ```

## Result

| Test | Official program vs our port |
|---|---|
| Low coupling | Same for all 63 candidates |
| Granularity | Same for all 63 candidates |
| Entity cohesion | Different for all 63. The source code gives 0 when an entity is in two services, and our port does the same. In the official program a coding error stops this check from running, so split entities are not set to 0. |
| Responsibility cohesion | Different for 26 candidates. Our port leaves out services with no use case; the official program counts them as 0. |

Effect on the ranking:

- With the official program, the top two candidates score 28.2 and 28.1, so rule 6 cannot pick one. Both put PointsRule
  with Order.
- The cut chosen in the report (Account | Balance | Order + PaymentMethod + PointsRule | Product) ranks 8th; our design
  ranks 14th.
- The key result does not change: the top candidates still put PointsRule with Order, which is the only difference from
  our design (report Section 2.3.3).
