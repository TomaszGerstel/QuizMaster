package com.tgerstel.quizmaster.survey.domain;

/**
 * The Survey aggregate: its content (ordered Questions), lifecycle and ownership.
 *
 * <p>Lifecycle: DRAFT → PUBLISHED → CLOSED. Content can change only while DRAFT and not Locked (ADR-0005).
 * Publishing needs a confirmed Author email (ADR-0004) and at least one Question. Surveys are never Featured.
 */
public final class Survey {

    private final String id;
    private final String publicId;
    private final String authorEmail;
    private final String adminTokenHash;

    private SurveyContent content;
    private SurveyStatus status;
    private boolean authorConfirmed;
    private boolean locked;

    private Survey(String id, String publicId, String authorEmail, String adminTokenHash, SurveyContent content,
                   SurveyStatus status, boolean authorConfirmed, boolean locked) {
        this.id = SurveyRules.requireText(id, "Survey id");
        this.publicId = SurveyRules.requireText(publicId, "Survey public id");
        this.authorEmail = SurveyRules.requireEmail(authorEmail, "Author email");
        this.adminTokenHash = SurveyRules.requireText(adminTokenHash, "Admin token hash");
        if (content == null) {
            throw new SurveyValidationException("Survey content is required");
        }
        this.content = content;
        this.status = status;
        this.authorConfirmed = authorConfirmed;
        this.locked = locked;
    }

    /** A new, unconfirmed Draft owned by {@code authorEmail}. */
    public static Survey createDraft(String id, String publicId, String authorEmail, String adminTokenHash,
                                     SurveyContent content) {
        return new Survey(id, publicId, authorEmail, adminTokenHash, content, SurveyStatus.DRAFT, false, false);
    }

    /** Rebuilds a stored Survey without applying lifecycle transitions; for persistence adapters only. */
    public static Survey restore(String id, String publicId, String authorEmail, String adminTokenHash,
                                 SurveyContent content, SurveyStatus status, boolean authorConfirmed, boolean locked) {
        if (status == null) {
            throw new SurveyValidationException("Survey status is required");
        }
        return new Survey(id, publicId, authorEmail, adminTokenHash, content, status, authorConfirmed, locked);
    }

    public void replaceContent(SurveyContent newContent) {
        if (newContent == null) {
            throw new SurveyValidationException("Survey content is required");
        }
        if (status != SurveyStatus.DRAFT) {
            throw new SurveyStateConflictException("Survey " + id + " is " + status + "; only a draft can be edited");
        }
        if (locked) {
            throw new SurveyStateConflictException("Survey " + id + " is locked because a response has started");
        }
        this.content = newContent;
    }

    /** Marks the Author's email as confirmed. Idempotent. */
    public void confirmAuthor() {
        this.authorConfirmed = true;
    }

    public void publish() {
        if (status != SurveyStatus.DRAFT) {
            throw new SurveyStateConflictException("Survey " + id + " is " + status + "; only a draft can be published");
        }
        if (!authorConfirmed) {
            throw new SurveyStateConflictException(
                    "Survey " + id + " cannot be published before the author confirms their email");
        }
        if (content.questions().isEmpty()) {
            throw new SurveyStateConflictException("Survey " + id + " cannot be published without questions");
        }
        this.status = SurveyStatus.PUBLISHED;
    }

    public void close() {
        if (status != SurveyStatus.PUBLISHED) {
            throw new SurveyStateConflictException(
                    "Survey " + id + " is " + status + "; only a published survey can be closed");
        }
        this.status = SurveyStatus.CLOSED;
    }

    /** Freezes the content when the first Response starts (ADR-0005). Idempotent; only a published Survey. */
    public void lock() {
        requireOpenForResponses();
        this.locked = true;
    }

    public void requireOpenForResponses() {
        if (status != SurveyStatus.PUBLISHED) {
            throw new SurveyStateConflictException("Survey " + id + " is " + status + " and does not accept responses");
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

    public SurveyContent content() {
        return content;
    }

    public SurveyStatus status() {
        return status;
    }

    public boolean authorConfirmed() {
        return authorConfirmed;
    }

    public boolean locked() {
        return locked;
    }
}
