## Workflow outcomes and events

Before polling GitHub, read what the repo already records.

- **Where to look:** `.github/workflows/README.md` has a table with one outcome badge per workflow (Execution: Central or Local). Each badge URL on `workflows.hereliesaz.workers.dev` returns the latest outcome. Append `&view=run` for the run itself.
- **Logs:** per-run `outcome.json` and `logs.zip` live on the `workflow-outcomes` branch under `runs/<run-id>/<attempt>/`. Fetch the branch and read them before guessing why a run failed. Central hand-off runs are trackers, not execution.
- **Hooking in:** do not poll or sleep. Subscribe to the PR (`subscribe_pr_activity`). CI results, reviews and comments arrive as events. When nothing is left to do, end your turn. An event wakes you.
- **Bots:** summaries and "review unavailable" notices are information, not tasks. Act only on a finding you have verified.
- **Honesty:** if you could not run a check, say so. A pending check is not a passing one.

# Agent Instructions

**CRITICAL INSTRUCTIONS FOR ALL AI AGENTS:**

1.  **Mandatory Reading:** You **MUST** read and understand all files in the `docs/` directory listed below before beginning any task. Ignorance of the project structure or rules is not an excuse.
2.  **Strict Verification:**
    *   **Passing Build:** You must ensure the project builds successfully (`./gradlew assembleDebug`) before committing.
    *   **Tests:** All tests must pass.
    *   **Regressions:** Regressions of any kind are **absolutely prohibited**. Committing broken code or regressions will result in **immediate termination**.
3.  **Code Review:** You must request a code review and address *all* feedback until the code is "spotless" before committing.
4.  **Documentation Updates:** You **MUST** update the relevant documentation files (e.g., `file_descriptions.md`, `TODO.md`, `manifest.md`) to reflect your changes *before* committing.

## Documentation Index

*   **`docs/TODO.md`**: The master checklist and roadmap.
*   **`docs/UI_UX.md`**: Visual design and interaction patterns.
*   **`docs/architecture.md`**: High-level system architecture (MVVM, Services).
*   **`docs/auth.md`**: Authentication (None currently).
*   **`docs/blueprint.md`**: Core vision and roadmap phases.
*   **`docs/build_pipeline.md`**: Build commands and CI/CD.
*   **`docs/conduct.md`**: Code of conduct for agents.
*   **`docs/data_layer.md`**: Log buffering and preferences.
*   **`docs/error_handling.md`**: Strategies for resilience.
*   **`docs/fauxpas.md`**: Common mistakes to avoid.
*   **`docs/file_descriptions.md`**: A map of the codebase.
*   **`docs/manifest.md`**: Permissions and components.
*   **`docs/misc.md`**: ADB commands and tips.
*   **`docs/performance.md`**: Log streaming optimization.
*   **`docs/screens.md`**: UI states.
*   **`docs/task_flow.md`**: User workflow.
*   **`docs/testing.md`**: Testing strategies.
*   **`docs/workflow.md`**: Git and release process.

## Versioning
*   Update `version.properties` for meaningful changes (Minor for features, Patch for fixes).

<!-- entire-agent:begin -->
Read .entire/agent-guide.md for this repository's workflow, source inspection, and verification guidance.
@.entire/agent-guide.md
<!-- entire-agent:end -->
