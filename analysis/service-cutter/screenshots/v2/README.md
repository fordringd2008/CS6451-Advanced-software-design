# Figures (rules v2)

- `fig4_CW_scenarioB_default_graph.png` — graph area only, for the report.
- `fig4_CW_scenarioB_default_fullpage.jpg` — whole solver page, showing the system (#4 HL_v2_ScenarioB_saga), the default priorities (cohesiveness and constraints M, compatibility XS) and the Chinese Whispers randomness hint.

Captured 2 Dec 2026 in the Service Cutter editor (Docker, localhost:8090). Chinese Whispers, default parameters.
This is the modal result (8 of 10 runs in step 1): Service F = Account incl. User.level, D = User.current_point + PointsTransaction,
B = Order, E = PaymentMethod, A = Product, C = PointsRule. It fails rule 1 because User.level (points zone) sits with
User.password/role/status (credentials zone); rule 1b then moves User.level to Service D (see step2/STEP2_RESULTS.md).
Suggested caption: "Figure 2.1: Chinese Whispers result for scenario B with default priorities (modal result, 8 of 10 runs)".
