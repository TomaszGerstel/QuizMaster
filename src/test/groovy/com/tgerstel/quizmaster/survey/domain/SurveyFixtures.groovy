package com.tgerstel.quizmaster.survey.domain

import java.time.Instant

/**
 * Builders for survey-domain tests.
 */
class SurveyFixtures {

    static final Instant NOW = Instant.parse('2026-11-29T10:00:00Z')

    static List<SurveyOption> options(List<String> ids) {
        ids.collect { new SurveyOption(it, "option $it") }
    }

    static SingleChoice singleChoice(String id = 'single', boolean required = false) {
        new SingleChoice(id, 'Pick one', required, options(['a', 'b', 'c']))
    }

    static MultipleChoice multipleChoice(String id = 'multi', boolean required = false) {
        new MultipleChoice(id, 'Pick any', required, options(['a', 'b', 'c', 'd', 'e']))
    }

    static RatingScale rating(String id = 'rating', boolean required = false, int min = 1, int max = 5) {
        new RatingScale(id, 'How do you rate it?', required, min, max, 'poor', 'excellent')
    }

    static Text text(String id = 'text', boolean required = false, Text.Length length = Text.Length.SHORT) {
        new Text(id, 'Any comments?', required, length)
    }

    static SurveySettings settings(Map overrides = [:]) {
        new SurveySettings(
                (overrides.respondentData ?: RespondentData.NONE) as RespondentData,
                (overrides.notifyAuthor ?: SurveySettings.AuthorNotification.EACH_RESPONSE) as SurveySettings.AuthorNotification,
                overrides.shuffleQuestions != null ? overrides.shuffleQuestions : false,
                overrides.shuffleOptions != null ? overrides.shuffleOptions : false)
    }

    static SurveyContent content(List<SurveyQuestion> questions = [singleChoice()], SurveySettings settings = settings()) {
        new SurveyContent('Team feedback', 'Tell us what you think', settings, questions)
    }

    static Survey draft(SurveyContent content = content()) {
        Survey.createDraft('survey-1', 'pubsurvey1', 'Author@Example.com', 'admin-hash', content)
    }

    static Survey published(SurveyContent content = content()) {
        def survey = draft(content)
        survey.confirmAuthor()
        survey.publish()
        survey
    }

    static Response start(Survey survey, Respondent respondent = Respondent.ANONYMOUS, long seed = 42L) {
        Response.start('response-1', survey, respondent, 'response-hash', new Random(seed), NOW)
    }

    static SurveyAnswer.ChoiceAnswer choice(String questionId, Collection<String> selected) {
        new SurveyAnswer.ChoiceAnswer(questionId, selected as Set)
    }

    static SurveyAnswer.RatingAnswer ratingAnswer(String questionId, Integer value) {
        new SurveyAnswer.RatingAnswer(questionId, value)
    }

    static SurveyAnswer.TextAnswer textAnswer(String questionId, String value) {
        new SurveyAnswer.TextAnswer(questionId, value)
    }
}
