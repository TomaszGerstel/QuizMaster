# QuizMaster

A platform where anyone can author **Quizzes** that test knowledge and **Surveys** that collect opinions, and share them by link.

## Language

### Content

**Quiz**:
A set of **Questions** with an answer key, used to test a **Participant**'s knowledge and produce a score.
_Avoid_: Exam, test, assessment

**Survey**:
A set of **Questions** without correct answers, used to collect opinions from **Respondents**.
_Avoid_: Poll, questionnaire, form

**Question**:
A single item belonging to exactly one **Quiz** or one **Survey**. Quiz Questions and Survey Questions are different kinds of thing that happen to share a name.
_Avoid_: Item, task

**Question Kind**:
The shape of a **Question** and of the answer it accepts, e.g. single choice, multiple choice, true/false, numeric answer, open text, rating scale.
_Avoid_: Question type

**Answer Key**:
The correct answers of a **Quiz** **Question**, against which a **Participant**'s answer is scored. **Surveys** have no Answer Key.
_Avoid_: Solution, correct answer flag

**Weight**:
The number of points a **Quiz** **Question** is worth.
_Avoid_: Score, value

**Grading Mode**:
How a **Quiz** is graded, chosen by its **Author** before publication: *Auto* (closed **Questions** only, final result on submission) or *Author-graded* (closed and open **Questions**, final result after **Review**).
_Avoid_: Quiz type, scoring strategy

**Pass Threshold**:
The optional minimum percentage a **Participant** needs for an **Attempt** to count as passed. A **Quiz** without one reports a score only.
_Avoid_: Pass rate

### Lifecycle

**Draft**:
A **Quiz** or **Survey** that its **Author** is still editing and that nobody can take.

**Published**:
A **Quiz** or **Survey** that accepts new **Attempts** or **Responses** through its **Public Link**.

**Closed**:
A **Quiz** or **Survey** that no longer accepts new **Attempts** or **Responses**, while its results remain available to the **Author**.
_Avoid_: Archived

**Locked**:
A **Quiz** or **Survey** whose content can no longer change, except for text corrections, because someone has started an **Attempt** or **Response**.

**Snapshot**:
The exact **Questions**, as seen by the **Participant** or **Respondent**, recorded inside an **Attempt** or **Response**.

### Taking

**Attempt**:
One go by a **Participant** at a **Quiz**, holding its **Snapshot**, the given answers and the result.
_Avoid_: Session, submission, quiz attempt (for Surveys)

**Response**:
One completion of a **Survey** by a **Respondent**, holding its **Snapshot** and the given answers.
_Avoid_: Attempt (for Surveys), submission

**Review**:
The **Author**'s grading of an **Attempt** at an *Author-graded* **Quiz**, which makes its result final.
_Avoid_: Manual grading, evaluation

**Featured**:
A **Quiz** that the **Platform Admin** shows on the public list. Everything else is reachable only by link.
_Avoid_: Public, system

### People

**Author**:
The person who created a **Quiz** or **Survey**, identified by their email address.
_Avoid_: Owner, creator, user

**Participant**:
A person taking a **Quiz**.
_Avoid_: User, student, taker

**Respondent**:
A person completing a **Survey**.
_Avoid_: Participant (for Surveys), user

**Platform Admin**:
The person who runs the platform and decides which **Quizzes** are **Featured**.
_Avoid_: Admin (unqualified), moderator

### Access

**Admin Link**:
A secret link that gives the **Author** control over one **Quiz** or **Survey**.
_Avoid_: Edit link, management token

**Public Link**:
The link through which a **Quiz** is taken or a **Survey** is completed.
_Avoid_: Share link

**Result Link**:
A private link through which a **Participant** returns to the result of their **Attempt**.
_Avoid_: Score link
