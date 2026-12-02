# Questions belong to their Quiz or Survey; no shared question bank

Questions used to live in a global, versioned bank and were attached to quizzes afterwards, filtered by compatibility with the quiz type. That design caused three diverging compatibility matrices, no validation when attaching, and silent changes to published quizzes, because every quiz always showed the latest version of each shared question. Now every Question is created inside, and belongs to, exactly one Quiz or Survey, and its editor only offers the Question Kinds that the Quiz's Grading Mode, or the Survey, allows. Reuse means copying, not sharing.

## Considered Options

- Keep the shared bank, pin a question version per quiz, and validate on attach. Rejected for now: the sharing need is not confirmed, and the bank is the main source of complexity.
- A template library from which Questions are imported as copies. Accepted as the likely future direction; it fits this model without breaking it.
