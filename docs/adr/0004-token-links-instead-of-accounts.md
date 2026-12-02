# Access through secret links instead of user accounts

Authors must manage their Quizzes and Surveys, Review Attempts and read Survey results before user accounts exist. Participants need to return to their results. We grant access through capability links:

- an **Admin Link** per Quiz or Survey, emailed to the Author;
- a **Result Link** per Attempt;
- a **Public Link** with a random, unguessable identifier (not a Mongo `ObjectId`, which is partly predictable).

Clicking the Admin Link confirms the Author's email, and a Quiz or Survey cannot be published before that. Tokens travel in the URL fragment (`#token=…`), so they stay out of server logs and `Referer` headers. The frontend sends them in a request header. Only token hashes are stored. Starting an Attempt returns a one-time attempt token that is required to submit. Creating content and sending email are rate-limited per IP and per address, and emails to Participants carry no Author-supplied free text, so the platform cannot easily be used to send spam. A **Platform Admin** is authenticated with a secret from configuration. These rules are enforced by Spring Security.

## Considered Options

- Accounts first: rejected, because Author-graded Quizzes and Surveys were wanted earlier.
- A single platform administrator who creates all content: rejected, because anyone should be able to create a Survey.
- Showing the Admin Link on screen instead of email only: rejected, because it leaves the Author's email unconfirmed and turns the platform into an open mail relay.

## Consequences

- Losing the email means losing access. A "resend Admin Link to this email" action is required.
- The Author's email is the key for later migration to accounts: an account claims everything created with its email.
