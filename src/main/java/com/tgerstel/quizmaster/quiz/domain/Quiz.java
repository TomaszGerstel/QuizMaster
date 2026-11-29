package com.tgerstel.quizmaster.quiz.domain;

/**
 * The Quiz aggregate: its content (including the ordered Questions with their Answer Key), lifecycle and ownership.
 *
 * <p>Lifecycle: DRAFT → PUBLISHED → CLOSED. Content can change only while DRAFT and not Locked (ADR-0005).
 * Publishing needs a confirmed Author email (ADR-0004) and at least one Question.
 */
public final class Quiz {

    private final String id;
    private final String publicId;
    private final String authorEmail;
    private final String adminTokenHash;

    private QuizContent content;
    private QuizStatus status;
    private boolean authorConfirmed;
    private boolean locked;
    private boolean featured;

    private Quiz(String id, String publicId, String authorEmail, String adminTokenHash, QuizContent content,
                 QuizStatus status, boolean authorConfirmed, boolean locked, boolean featured) {
        this.id = DomainRules.requireText(id, "Quiz id");
        this.publicId = DomainRules.requireText(publicId, "Quiz public id");
        this.authorEmail = DomainRules.requireEmail(authorEmail, "Author email");
        this.adminTokenHash = DomainRules.requireText(adminTokenHash, "Admin token hash");
        if (content == null) {
            throw new QuizValidationException("Quiz content is required");
        }
        this.content = content;
        this.status = status;
        this.authorConfirmed = authorConfirmed;
        this.locked = locked;
        this.featured = featured;
    }

    /** A new, unconfirmed Draft owned by {@code authorEmail}. */
    public static Quiz createDraft(String id, String publicId, String authorEmail, String adminTokenHash,
                                   QuizContent content) {
        return new Quiz(id, publicId, authorEmail, adminTokenHash, content, QuizStatus.DRAFT, false, false, false);
    }

    /** Rebuilds a stored Quiz without applying lifecycle transitions; for persistence adapters only. */
    public static Quiz restore(String id, String publicId, String authorEmail, String adminTokenHash,
                               QuizContent content, QuizStatus status, boolean authorConfirmed,
                               boolean locked, boolean featured) {
        if (status == null) {
            throw new QuizValidationException("Quiz status is required");
        }
        return new Quiz(id, publicId, authorEmail, adminTokenHash, content, status, authorConfirmed, locked, featured);
    }

    public void replaceContent(QuizContent newContent) {
        if (newContent == null) {
            throw new QuizValidationException("Quiz content is required");
        }
        if (status != QuizStatus.DRAFT) {
            throw new QuizStateConflictException("Quiz " + id + " is " + status + "; only a draft can be edited");
        }
        if (locked) {
            throw new QuizStateConflictException("Quiz " + id + " is locked because an attempt has started");
        }
        this.content = newContent;
    }

    /** Marks the Author's email as confirmed. Idempotent. */
    public void confirmAuthor() {
        this.authorConfirmed = true;
    }

    public void publish() {
        if (status != QuizStatus.DRAFT) {
            throw new QuizStateConflictException("Quiz " + id + " is " + status + "; only a draft can be published");
        }
        if (!authorConfirmed) {
            throw new QuizStateConflictException("Quiz " + id + " cannot be published before the author confirms their email");
        }
        if (content.questions().isEmpty()) {
            throw new QuizStateConflictException("Quiz " + id + " cannot be published without questions");
        }
        this.status = QuizStatus.PUBLISHED;
    }

    public void close() {
        if (status != QuizStatus.PUBLISHED) {
            throw new QuizStateConflictException("Quiz " + id + " is " + status + "; only a published quiz can be closed");
        }
        this.status = QuizStatus.CLOSED;
    }

    /**
     * Freezes the content when the first Attempt starts (ADR-0005). Idempotent; only a published Quiz can be taken.
     */
    public void lock() {
        requireOpenForAttempts();
        this.locked = true;
    }

    public void requireOpenForAttempts() {
        if (status != QuizStatus.PUBLISHED) {
            throw new QuizStateConflictException("Quiz " + id + " is " + status + " and does not accept attempts");
        }
    }

    public String id() {
        return id;
    }

    public String publicId() {
        return publicId;
    }

    public String authorEmail() {
        return authorEmail;
    }

    public String adminTokenHash() {
        return adminTokenHash;
    }

    public QuizContent content() {
        return content;
    }

    public QuizStatus status() {
        return status;
    }

    public boolean authorConfirmed() {
        return authorConfirmed;
    }

    public boolean locked() {
        return locked;
    }

    public boolean featured() {
        return featured;
    }
}
