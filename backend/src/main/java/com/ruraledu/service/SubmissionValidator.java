package com.ruraledu.service;

import com.ruraledu.dto.SubmitQuizRequest.AnswerSubmission;
import com.ruraledu.exception.ApiException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;

final class SubmissionValidator {

    private SubmissionValidator() {
    }

    static Map<Long, String> validateAndMap(Set<Long> expectedQuestionIds, List<AnswerSubmission> answers) {
        Map<Long, String> submittedByQuestionId = new HashMap<>();
        for (AnswerSubmission submission : answers) {
            String normalized = submission.selectedOption().trim().toUpperCase(Locale.ROOT);
            if (submittedByQuestionId.putIfAbsent(submission.questionId(), normalized) != null) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Duplicate answer submitted for question " + submission.questionId());
            }
        }
        for (Long submittedId : submittedByQuestionId.keySet()) {
            if (!expectedQuestionIds.contains(submittedId)) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Question " + submittedId + " does not belong to this quiz.");
            }
        }
        if (submittedByQuestionId.size() != expectedQuestionIds.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Please answer all " + expectedQuestionIds.size() + " questions.");
        }
        return submittedByQuestionId;
    }
}
