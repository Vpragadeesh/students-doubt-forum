package com.doubtforum.service;

import com.doubtforum.dto.AnswerRequest;
import com.doubtforum.dto.AnswerResponse;
import com.doubtforum.entity.Answer;
import com.doubtforum.entity.Question;
import com.doubtforum.entity.User;
import com.doubtforum.exception.FieldValidationException;
import com.doubtforum.exception.ResourceNotFoundException;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.AnswerVoteRepository;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnswerService {

    private final AnswerRepository answerRepository;
    private final AnswerVoteRepository answerVoteRepository;
    private final QuestionRepository questionRepository;
    private final UserRepository userRepository;

    public AnswerService(AnswerRepository answerRepository, AnswerVoteRepository answerVoteRepository,
                         QuestionRepository questionRepository, UserRepository userRepository) {
        this.answerRepository = answerRepository;
        this.answerVoteRepository = answerVoteRepository;
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public AnswerResponse createAnswer(Long questionId, Long authorId, AnswerRequest request) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));
        User author = userRepository.findById(authorId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Answer parent = null;
        if (request.parentAnswerId() != null) {
            parent = answerRepository.findById(request.parentAnswerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent answer not found"));
            if (!parent.getQuestion().getId().equals(questionId)) {
                throw new FieldValidationException(Map.of(
                        "parentAnswerId", "Parent answer belongs to a different question"));
            }
            if (parent.getParentAnswer() != null) {
                throw new FieldValidationException(Map.of(
                        "parentAnswerId", "Replies can only be added to a top-level answer"));
            }
        }

        Answer answer = new Answer();
        answer.setBodyMd(request.bodyMd());
        answer.setQuestion(question);
        answer.setAuthor(author);
        answer.setParentAnswer(parent);
        Answer saved = answerRepository.save(answer);
        return AnswerResponse.from(saved, false, List.of());
    }

    @Transactional(readOnly = true)
    public List<AnswerResponse> getAnswerTree(Long questionId, Long currentUserIdOrNull) {
        if (!questionRepository.existsById(questionId)) {
            throw new ResourceNotFoundException("Question not found");
        }
        List<Answer> all = answerRepository.findByQuestionIdOrderByCreatedAtAsc(questionId);
        Map<Long, List<Answer>> repliesByParentId = new LinkedHashMap<>();
        List<Answer> topLevel = new ArrayList<>();
        for (Answer answer : all) {
            if (answer.getParentAnswer() == null) {
                topLevel.add(answer);
            } else {
                repliesByParentId.computeIfAbsent(answer.getParentAnswer().getId(), k -> new ArrayList<>())
                        .add(answer);
            }
        }
        List<AnswerResponse> result = new ArrayList<>();
        for (Answer top : topLevel) {
            List<AnswerResponse> replies = repliesByParentId.getOrDefault(top.getId(), List.of()).stream()
                    .map(reply -> AnswerResponse.from(reply, isUpvotedBy(reply, currentUserIdOrNull), List.of()))
                    .toList();
            result.add(AnswerResponse.from(top, isUpvotedBy(top, currentUserIdOrNull), replies));
        }
        return result;
    }

    private boolean isUpvotedBy(Answer answer, Long currentUserIdOrNull) {
        return currentUserIdOrNull != null
                && answerVoteRepository.existsByAnswerIdAndUserId(answer.getId(), currentUserIdOrNull);
    }
}
