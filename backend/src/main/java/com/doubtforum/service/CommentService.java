package com.doubtforum.service;

import com.doubtforum.dto.CommentRequest;
import com.doubtforum.dto.CommentResponse;
import com.doubtforum.entity.Answer;
import com.doubtforum.entity.Comment;
import com.doubtforum.entity.Question;
import com.doubtforum.entity.User;
import com.doubtforum.exception.ResourceNotFoundException;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.CommentRepository;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final QuestionRepository questionRepository;
    private final AnswerRepository answerRepository;
    private final UserRepository userRepository;

    public CommentService(CommentRepository commentRepository, QuestionRepository questionRepository,
                          AnswerRepository answerRepository, UserRepository userRepository) {
        this.commentRepository = commentRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CommentResponse createQuestionComment(Long questionId, Long authorId, CommentRequest request) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));
        Comment comment = new Comment();
        comment.setBodyMd(request.bodyMd());
        comment.setAuthor(findUser(authorId));
        comment.setQuestion(question);
        return CommentResponse.from(commentRepository.save(comment));
    }

    @Transactional
    public CommentResponse createAnswerComment(Long answerId, Long authorId, CommentRequest request) {
        Answer answer = answerRepository.findById(answerId)
                .orElseThrow(() -> new ResourceNotFoundException("Answer not found"));
        Comment comment = new Comment();
        comment.setBodyMd(request.bodyMd());
        comment.setAuthor(findUser(authorId));
        comment.setAnswer(answer);
        return CommentResponse.from(commentRepository.save(comment));
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
