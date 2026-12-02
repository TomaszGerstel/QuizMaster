# Content locks after the first Attempt; Attempts hold a Snapshot

Once someone starts an Attempt or Response, the Quiz or Survey becomes **Locked**. Only text corrections are still allowed: question text, option text and explanations. Kinds, Answer Keys, Weights and the set or order of Questions and options stay fixed. Bigger changes go through "duplicate as Draft", after which the old one can be Closed or deleted. Every Attempt and Response stores a **Snapshot** of the Questions it showed, and for Quizzes this includes the Answer Key, so scoring and Review always work on what the Participant actually saw, even after text corrections. Locking happens when an Attempt *starts*, through an idempotent conditional update on the Quiz document, rather than on submission.

## Considered Options

- Versioning the whole Quiz, with Attempts pointing at a version: deferred. It is the natural extension if duplication proves tedious.
- Free editing protected only by Snapshots: rejected, because Survey answers to "the same" question would stop being comparable.
