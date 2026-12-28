# Refused Past Issues — `flinkboot-fluss`

Module-specific design trade-offs evaluated and rejected in `flinkboot-fluss`. Do not report findings matching these patterns unless you have concrete evidence of a runtime crash or broken contract.

## Duplicate `Objects.requireNonNull` Preconditions in `FlussSourceFactory` / `FlussSinkFactory`
- **Pattern**: Flagging `Objects.requireNonNull(...)` in `supplyFor(...)` as redundant because `supplyBuilderFor(...)` repeats the same null checks.
- **Status**: **REJECTED**
- **Rationale**: Public API entry points intentionally enforce fail-early `Objects.requireNonNull` preconditions at their boundary.

## Declarative Bounded / Stopping Offsets Support in `FlussSourceProperties`
- **Pattern**: Requesting `bounded` / `stopping-offsets` YAML properties in `FlussSourceProperties` to mirror `FlussSourceBuilder#setBounded` / `setStoppingOffsets`.
- **Status**: **REJECTED (Defer Until Needed)**
- **Rationale**: Not needed at this time; users who require bounded Fluss sources can configure the builder returned by `FlussSourceFactory.supplyBuilderFor(...)`.

## `Consumer<Builder>` Overloads on `FlussSourceFactory` / `FlussSinkFactory`
- **Pattern**: Adding `supplyFor(..., Consumer<Builder>)` overloads on `FlussSourceFactory` or `FlussSinkFactory`.
- **Status**: **REJECTED**
- **Rationale**: `supplyBuilderFor(...)` is already exposed for custom builder configuration before calling `.build()`, so `Consumer<Builder>` overloads would expand the public API surface unnecessarily.

## Defensive Copying of Caller-Supplied Collections/Maps in DTO Constructors
- **Pattern**: Flagging `FlussSourceProperties` or `FlussSinkProperties` `@JsonCreator` constructors for storing caller-supplied `List` / `Map` references without defensive copying when getters already return unmodifiable views.
- **Status**: **REJECTED**
- **Rationale**: DTOs are primarily deserialized via Jackson where callers hold no reference to the backing collections; protecting against a programmatic caller mutating their own input collection after construction is unnecessary ceremony.

## Declarative Column Projection (`projected-fields`) in `FlussSourceProperties`
- **Pattern**: Adding `projected-fields` (`List<@NotBlank String>`) to `FlussSourceProperties` and wiring `FlussSourceBuilder#setProjectedFields`.
- **Status**: **REJECTED (Defer Until Needed)**
- **Rationale**: The Fluss connector API is still too young to freeze declarative column projection properties; users who need `setProjectedFields` can configure the builder returned by `FlussSourceFactory.supplyBuilderFor(...)`.
