# TODO-408: Smart Due-Date Quick Snooze & Checklist Progress Summary on Task Detail

Status: ready-for-agent

## Problem Statement

When viewing a task on the Task Detail (`Step`) screen, users currently lack an at-a-glance summary of how many checklist steps are finished versus remaining, and must toggle steps one by one to complete all remaining steps or reset a finished checklist for reuse. In addition, rescheduling an active task with an existing due date requires opening full date and time pickers even for common postponement horizons such as later today, tomorrow morning, or next Monday—and manually accounting for weekday-only repeating tasks that should not land on weekends.

## Solution

Enhance the Task Detail (`Step`) feature with two cohesive capabilities:

1. **Checklist Progress Summary & Idempotent Bulk Complete/Reset**: Whenever a task has at least one step, display a checklist progress summary bar above the steps list showing the `"<completed>/<total>"` ratio, a visual linear progress bar, and a single bulk action button (`"Complete all"` when any step is still in progress, or `"Reset all"` when all steps are complete) that updates only steps not already in the target status.
2. **Smart Due-Date Quick Snooze Presets**: Whenever an in-progress task already has a due date set, display three quick snooze preset actions (`"Later Today (+3h)"`, `"Tomorrow (09:00)"`, and `"Next Monday (09:00)"`) in the due-date section, evaluated against the current local date-time from the time provider, respecting midnight boundaries, preserving explicit due times when set (defaulting to `09:00` otherwise), marking due time as set, and rolling weekend target dates forward to Monday for tasks configured with weekday repeat.

## User Stories

1. As a task owner viewing a task with no steps, I want the checklist progress summary bar to stay hidden, so that the Task Detail screen remains uncluttered when a task does not use a checklist.
2. As a task owner viewing a task with one or more steps, I want a checklist progress summary bar rendered above the steps list, so that I can immediately see checklist completion before scrolling through individual steps.
3. As a task owner viewing a task with steps, I want to see completed versus total steps formatted as `"<completed>/<total>"`, so that I know the exact numerical progress of my checklist.
4. As a task owner viewing a task with steps, I want to see a visual linear progress indicator proportional to completed steps divided by total steps, so that I can gauge progress visually at a glance.
5. As a task owner viewing a task where none or only some of the steps are complete, I want the summary bar's quick action button to be labeled `"Complete all"`, so that I know clicking it will finish the remaining checklist items.
6. As a task owner clicking `"Complete all"` on a partially completed checklist, I want only the currently in-progress steps to be updated to complete without issuing redundant persistence updates for already-complete steps, so that existing step timestamps and persistence writes remain clean and idempotent.
7. As a task owner viewing a task where all steps are complete, I want the summary bar's quick action button to switch its label to `"Reset all"`, so that I can reopen the entire checklist in one tap.
8. As a task owner clicking `"Reset all"` when all steps are complete, I want all complete steps marked back to in-progress, so that I can work through the checklist again from the beginning.
9. As a task owner viewing an in-progress task that has a due date set, I want to see quick snooze preset chips (`"Later Today (+3h)"`, `"Tomorrow (09:00)"`, `"Next Monday (09:00)"`) in the due-date section, so that I can reschedule the task with a single tap.
10. As a task owner viewing a task without a due date set, I want quick snooze presets to be hidden, so that snoozing is only offered when rescheduling an existing due date.
11. As a task owner viewing a completed task, I want quick snooze presets to be hidden even if the task had a due date, so that completed tasks do not present active snooze controls.
12. As a task owner viewing an eligible task before 21:00 local time, I want `"Later Today (+3h)"` to be enabled because adding three hours stays on the same calendar day, so that I can defer the task to later today.
13. As a task owner selecting `"Later Today (+3h)"` before 21:00 local time, I want the task's due date-time updated to current time plus three hours with seconds and nanoseconds cleared to zero and due-time explicitly marked as set, so that the reminder moves cleanly to three hours from now.
14. As a task owner viewing an eligible task at or after 21:00 local time, I want `"Later Today (+3h)"` to be disabled because adding three hours would cross midnight into tomorrow, so that `"Later Today"` never silently schedules a task on the next day.
15. As a task owner selecting `"Tomorrow (09:00)"` on a task that does not have a specific due time set, I want the due date updated to tomorrow relative to current date at 09:00 with due-time marked as set, so that the snoozed task defaults to a sensible morning reminder time.
16. As a task owner selecting `"Tomorrow (09:00)"` on a task that already has a specific due time set, I want the due date updated to tomorrow relative to current date while preserving the task's existing due time and keeping due-time marked as set, so that my chosen time of day is not lost.
17. As a task owner selecting `"Next Monday (09:00)"` on any day of the week except Monday when no specific due time is set, I want the due date updated to the upcoming Monday at 09:00 with due-time marked as set, so that I can defer work to the start of next week.
18. As a task owner selecting `"Next Monday (09:00)"` when today is already Monday, I want the due date updated to the Monday seven days later (strictly after today) preserving existing due time if set or using 09:00 otherwise, so that snoozing to next Monday always moves the task forward by a full week.
19. As a task owner selecting `"Tomorrow (09:00)"` on a Friday or Saturday for a task whose repeat rule is weekdays, I want the target date automatically rolled forward from Saturday or Sunday to the upcoming Monday while preserving the target time rule, so that weekday-only tasks never get snoozed onto a weekend.
20. As a task owner selecting any snooze preset on a weekday-repeating task whose computed target date falls on Saturday or Sunday, I want the target date rolled forward to the upcoming Monday while preserving the preset's computed time, so that weekday repeat semantics are respected consistently across all presets.
21. As a task owner selecting `"Tomorrow (09:00)"` on a Friday for a task whose repeat rule is not weekdays (such as never, daily, or weekly), I want the target date to land on Saturday without weekend rollover, so that non-weekday tasks can still be snoozed to weekend days.

## Implementation Decisions

- **Domain Value Modeling**:
  - Introduce a dedicated `DueDateSnoozePreset` enumeration representing the three presets (`LATER_TODAY`, `TOMORROW`, `NEXT_MONDAY`) rather than passing raw strings or magic numbers through actions and state.
  - Introduce pure domain functions on `ToDoTask` and `DueDateSnoozePreset` in the foundation extension layer to determine task snooze eligibility (`dueDate != null` and `status == IN_PROGRESS`), preset availability at a given `now` timestamp (`plusHours(3).toLocalDate() == now.toLocalDate()` for `LATER_TODAY`, always available for `TOMORROW` and `NEXT_MONDAY`), and target `LocalDateTime` computation including second/nanosecond truncation for `LATER_TODAY`, existing due-time preservation when `isDueDateTimeSet` is true (defaulting to `09:00` otherwise), strict next-Monday lookup (`TemporalAdjusters.next(DayOfWeek.MONDAY)`), and weekend-to-Monday rollover whenever `repeat == WEEKDAYS` and the target date falls on `SATURDAY` or `SUNDAY`.
- **UI State Source of Truth (`StepState`)**:
  - Follow the project's Mercury architecture rule that `StepState` acts as the single UI state source of truth so `StepScreen` remains passive and never queries wall-clock time directly.
  - Expose a nullable `StepChecklistSummary` value on `StepState` (non-null only when `task.steps` is non-empty) providing `completedCount`, `totalCount`, `progressText` (`"<completed>/<total>"`), linear `progress` (`Float` in `0f..1f`), and `isAllCompleted` (`completedCount == totalCount`).
  - Expose `snoozeItems` (`List<DueDateSnoozeItem>`, each pairing a `DueDateSnoozePreset` with its `enabled` boolean evaluated against `dateTimeProvider.now()`) on `StepState`, populated with the three presets when the task is eligible for quick snooze and empty otherwise.
- **Deep Feature Environment & Atomic Persistence (`IStepEnvironment` / `StepEnvironment` / `ToDoStepProvider` / `ToDoStepWriteDao`)**:
  - Extend the step write DAO and provider with a batch status update accepting a list of step IDs, target `ToDoStatus`, and `updatedAt` timestamp (`WHERE step_id IN (:ids)`), matching the existing batch-by-ID convention in the task write DAO and ensuring atomic single-query updates. Guard empty ID lists as a no-op.
  - Add a deep `toggleAllStepsStatus(steps)` operation on `IStepEnvironment` / `StepEnvironment` that inspects current steps, determines the target status (`IN_PROGRESS` if all steps are `COMPLETE`, otherwise `COMPLETE`), filters strictly to steps whose current status differs from the target status, and issues a single batch persistence update only for those filtered IDs.
  - Add a deep `snoozeTaskDueDate(task, preset)` operation on `IStepEnvironment` / `StepEnvironment` that reads `dateTimeProvider.now()`, computes the snoozed `LocalDateTime` via the pure domain rule, and persists it with `isDueDateTimeSet = true` (or safely no-ops if ineligible or unavailable at `now`).
- **Actions & ViewModel Coordination (`StepAction` / `StepViewModel`)**:
  - Add `ToggleAllStatus` under step item edit actions, and `SelectDueDateSnooze(preset)` plus `RefreshSnoozeAvailability` under task actions.
  - Recompute `snoozeItems` in `StepViewModel` whenever task state is collected from the reactive task stream, on screen resume (`RefreshSnoozeAvailability`), and whenever a snooze action does not trigger a persistence re-emission (so a clock transition past `21:00` refreshes preset availability without requiring a database write).
- **Task Detail Compose UI (`StepScreen` & Localized Resources)**:
  - Add string resources for `"Complete all"`, `"Reset all"`, `"Later Today (+3h)"`, `"Tomorrow (09:00)"`, and `"Next Monday (09:00)"` in default English resources (with matching entries in Indonesian resources to keep resource tables consistent).
  - Render the checklist progress summary bar directly above the steps list container in `StepScreen` when `checklistSummary != null`, displaying `"<completed>/<total>"`, a Material 3 `LinearProgressIndicator`, and a `TextButton` labeled `"Complete all"` or `"Reset all"`, keeping step list item indices unchanged for scroll-to-new-step effects.
  - Render the horizontal row of Material 3 `AssistChip` presets in the due-date section of `StepScreen` when `snoozeItems` is non-empty, binding each chip's `enabled` state and click action to `SelectDueDateSnooze(preset)`.

## Testing Decisions

- **What Makes a Good Test**:
  - Tests must exercise observable behavior through public interfaces rather than internal implementation details, private helpers, or mock call-count assertions, adhering both to TDD seam discipline and the repository's documented `Do not mock` policy.
  - Expected values must be concrete, hand-verified domain literals from the specification (never tautologically recomputed using production formulas).
- **Agreed Test Seam (Single Highest Seam)**:
  - **Primary Seam — `StepViewModel` backed by real `StepEnvironment`, real `ToDoListProvider` / `ToDoTaskProvider` / `ToDoStepProvider`, and a real local-substitutable in-memory Room `ToDoDatabase`**, with only the system clock (`DateTimeProvider`) and `IdProvider` controlled via simple deterministic test fakes.
  - Driving `viewModel.dispatch(StepAction)` and asserting on `viewModel.state` (which reflects reactive Room database emissions) tests the entire vertical slice—action handling, pure domain snooze/progress calculations, environment orchestration, SQL queries, reactive re-emission, and idempotent persistence (verified observably via step `updatedAt` timestamps remaining untouched on steps already in the target status)—through a single public interface.
- **Prior Art in the Codebase**:
  - ViewModel state tests subclass `BaseViewModelTest` (`UnconfinedTestDispatcher`) and inspect `viewModel.state` using Turbine (`app.cash.turbine.test`).
  - Room DAO tests use `@RunWith(RobolectricTestRunner::class)` with `Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ToDoDatabase::class.java).allowMainThreadQueries().build()`. Combining `BaseViewModelTest` with the in-memory `ToDoDatabase` gives fast, deterministic, zero-mock integration tests at the `StepViewModel` seam.

## Out of Scope

- Changing notification shade snooze behavior (`In 15 min` alarm notification action remains unchanged).
- Automatically completing or resetting the parent `ToDoTask` when all child steps are completed or reset.
- Custom user-configurable snooze durations or custom default morning snooze hours beyond `09:00`.
- Reordering or drag-and-drop rearranging of checklist steps.

## Further Notes

- Preserving `StepEffect.ScrollTo` indices and existing single-step toggle/create/delete flows ensures full backward compatibility with current Task Detail interactions.
