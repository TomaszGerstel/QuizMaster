# QuizMaster: Product Vision

Vocabulary follows [GLOSSARY.md](../../GLOSSARY.md). Architectural decisions are recorded in [docs/adr](../adr).

## What QuizMaster is

A platform where anyone, without an account, can author a **Quiz** to test knowledge or a **Survey** to collect opinions, share it by link, and get the results:

- **Quizzes** produce a score for the **Participant**: graded automatically, or by the **Author** when the Quiz has open questions.
- **Surveys** produce collected answers for the **Author**: named or anonymous, with per-question aggregates.

A small set of **Featured** Quizzes, chosen by the **Platform Admin**, forms a public catalogue that anyone can take without logging in.

## Who it is for

| Actor | Wants |
|---|---|
| **Author** | Build a Quiz or Survey quickly, share a link, see Attempts or Responses, Review open answers, be notified. |
| **Participant** | Take a Quiz, get a fair score and feedback, return to the result later. |
| **Respondent** | Fill in a Survey with minimal friction, anonymously if the Author allows it. |
| **Platform Admin** | Curate the public catalogue and remove abuse. |

## Principles

- **Two concepts, not one with modes.** A Quiz and a Survey differ in purpose and in who receives the outcome. They are modelled separately (ADR-0001).
- **Content belongs to its Quiz or Survey.** No shared question bank for now. Reuse means copying (ADR-0002).
- **One structural choice per Quiz:** its Grading Mode. Everything else is an independent setting (ADR-0003).
- **Links before accounts.** Ownership and access come from secret links tied to an email address, which later becomes the key for accounts (ADR-0004).
- **Results are trustworthy.** Content locks once taken, and every Attempt or Response keeps a Snapshot of what was shown (ADR-0005).
- **New Question Kinds are cheap to add, without touching existing ones** (ADR-0006).

## Stage 1 scope

- Quiz in two Grading Modes: *Auto* and *Author-graded*.
  - Kinds: single choice, multiple choice, true/false, numeric answer with tolerance, and open text (Author-graded only).
  - Scoring: per-question Weight; multiple choice either all-or-nothing or partial with a penalty for wrong picks; open answers graded from 0 to the Weight in 0.5 steps; optional Pass Threshold.
  - After submission: the Author chooses whether to reveal correct answers. Each Attempt has a private Result Link. The Author can comment on open answers.
- Survey, named or anonymous.
  - Kinds: single choice, multiple choice, rating scale with end labels, and text. Each Question can be required or optional.
  - Results page under the Admin Link: list of Responses and per-question aggregates.
  - The Author chooses per-Response notifications or none. The Respondent gets an informational email.
- Lifecycle: Draft → Published → Closed, with an optional auto-close date. Content locks once taken, except for text corrections. "Duplicate as Draft" is available. Hard delete with a warning.
- Settings: Author-defined question order, optional shuffling of questions and answers (rating scales are never shuffled), and the participant data to collect (none, name, email, or both).
- The Platform Admin features Quizzes on the public list. Everything else is link-only, and Surveys are never listed.
- Abuse protection: email confirmation before publishing, rate limits, and no Author free text in emails to Participants.
- English UI and emails, with all texts externalised.

Delivery plan and acceptance criteria: `D:\dev\.scratch\QuizMaster-stage-1\spec.md`.

## Deferred

- User accounts, which will claim existing content by email.
- History and statistics of results.
- Comments on questions. It is still open whether this means Participant discussion or error reports. Author comments on Review already exist.
- Extended admin panel.
- Template library for importing Questions as copies.
- Quiz versioning as an alternative to duplication.
- Time limits and attempt limits, which need verified participant identity.
- One-question-per-page presentation.
- Survey summary email on close and CSV export.
- Further Question Kinds (ordering, matching, fill-in-the-blank).
- Polish (or other) translations.
- CAPTCHA, only if abuse appears.
