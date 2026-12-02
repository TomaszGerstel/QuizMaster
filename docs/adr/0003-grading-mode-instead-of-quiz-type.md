# Grading Mode replaces Quiz Type

`Quiz.Type` (EXAM, EXAM_OPEN, PRACTICE, ASSESSMENT, ASSESSMENT_OPEN, SURVEY, POLL) decided allowed questions, grading and presentation all at once, which is how it became self-contradictory. We drop it. A Quiz has one structural choice, its **Grading Mode**: *Auto* (closed Question Kinds only, final result on submission) or *Author-graded* (closed and open Question Kinds, final result after the Author's Review). The Author picks it at creation, and it cannot change after publication. Every other difference that used to be implied by a type, such as the Pass Threshold, revealing correct answers, or shuffling, is an independent setting. A "practice" quiz is simply a Quiz with no Pass Threshold that reveals answers.

## Consequences

- The only question-compatibility rule is "open text is allowed only in Author-graded Quizzes". It lives in the Quiz aggregate and is enforced by the backend.
- Author-graded Quizzes require stored participant answers and a Review workflow before user accounts exist (see ADR-0004).
