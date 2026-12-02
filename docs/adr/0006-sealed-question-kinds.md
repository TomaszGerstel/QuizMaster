# Question Kinds are a sealed type hierarchy with a `kind` discriminator

The old Question was one flat record holding the union of all kinds' fields (`expectedAnswer`, `correctNumber`, `correctBoolean`, `ratingMin`…), with scoring picked by a separate `type` × `scoringStrategyType` pair. We model each module's Questions as a Java `sealed interface` with one record per **Question Kind**, and participant answers as a parallel sealed hierarchy:

- Quiz: `SingleChoice`, `MultipleChoice`, `TrueFalse`, `NumericAnswer`, `OpenText`;
- Survey: `SingleChoice`, `MultipleChoice`, `RatingScale`, `Text`.

JSON and Mongo documents carry a `kind` discriminator. Each Quiz Question Kind scores its own answer, so there is no strategy factory, and exhaustive `switch` over the sealed type makes the compiler point at every place a new Kind must be handled. The frontend mirrors this with TypeScript discriminated unions and a component registry keyed by `kind`.

## Considered Options

- Keep the flat record with better validation: rejected, because every new kind adds nullable fields everywhere.
- Data-driven kinds (schema plus rule engine in the database): rejected as building a platform for building quiz platforms.
