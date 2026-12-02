# Quiz and Survey are separate concepts in separate modules

The original model treated a survey as one of seven values of `Quiz.Type`. The two differ in who gets the outcome (the Participant or the Author), in whether correct answers exist, and in whether the value is one Attempt or many Responses taken together. Squeezing both into one type produced contradictory compatibility rules: some quiz types could never hold any question. We split them into two concepts, **Quiz** and **Survey**, and give each its own vertical module (`quiz`, `survey`), with shared concerns in `access` (links, tokens, email confirmation, rate limits) and `notification` (outbox, email). `quiz` and `survey` must not depend on each other. Each has its own Question model, even where Question Kinds look alike (single choice exists in both), because a Quiz Question carries an Answer Key and a Weight, while a Survey Question carries "required" and scale labels.

## Considered Options

- One "form" or "activity" concept with pluggable grading, distribution and notification policies, where Quiz and Survey are presets. Rejected because it reproduces the combinatorial policy problem we are leaving behind.
- Keep Survey as a quiz type and fix only the email and answer storage. Rejected because it leaves the root cause in place.

## Consequences

- Similar-looking code (choice questions, snapshots, public links) exists twice on purpose. Do not "deduplicate" it into a shared domain model. Share it on the frontend (question rendering) or in `access` and `notification`, where the similarity is real.
