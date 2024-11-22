package com.doubtforum.config;

import com.doubtforum.entity.Answer;
import com.doubtforum.entity.AnswerVote;
import com.doubtforum.entity.Comment;
import com.doubtforum.entity.Question;
import com.doubtforum.entity.Tag;
import com.doubtforum.entity.User;
import com.doubtforum.entity.UserRole;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.AnswerVoteRepository;
import com.doubtforum.repository.CommentRepository;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.TagRepository;
import com.doubtforum.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds demo users/questions only when the "demo" profile is active and the
 * users table is empty. Local development only.
 */
@Component
@Profile("demo")
public class DemoDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final QuestionRepository questionRepository;
    private final AnswerRepository answerRepository;
    private final AnswerVoteRepository answerVoteRepository;
    private final TagRepository tagRepository;
    private final CommentRepository commentRepository;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public DemoDataSeeder(UserRepository userRepository, QuestionRepository questionRepository,
                          AnswerRepository answerRepository, AnswerVoteRepository answerVoteRepository,
                          TagRepository tagRepository, CommentRepository commentRepository,
                          PasswordEncoder passwordEncoder,
                          @Value("${DEMO_USER_PASSWORD:password123}") String demoPassword) {
        this.userRepository = userRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.answerVoteRepository = answerVoteRepository;
        this.tagRepository = tagRepository;
        this.commentRepository = commentRepository;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        Tag dsa = tag("DSA", "dsa");
        Tag dbms = tag("DBMS", "dbms");
        Tag os = tag("OS", "os");

        User alice = user("Alice Kumar", "alice@college.edu");
        User bob = user("Bob Raj", "bob@college.edu");
        User carol = user("Carol Mary", "carol@college.edu");
        User teacher = user("Prof. Sharma", "prof@college.edu");
        teacher.setRole(UserRole.TEACHER);
        userRepository.save(teacher);

        Question bstQuestion = question(carol,
                "How to print BST inorder traversal in Java?",
                """
                I am stuck on inorder traversal. My code prints in preorder.

                ```java
                void traverse(Node root) {
                    // what goes here?
                }
                ```
                """,
                dsa);
        Question sqlQuestion = question(alice,
                "SQL join returning duplicate rows",
                """
                My join between students and enrollments returns duplicates.

                ```sql
                SELECT * FROM students s
                JOIN enrollments e ON e.student_id = s.id;
                ```
                Why is one student appearing many times?
                """,
                dbms);
        Question osQuestion = question(bob,
                "Difference between paging and segmentation?",
                """
                For OS lab exam: paging vs segmentation, with one real example each.
                """,
                os);

        // Alice: two accepted answers -> 30 reputation.
        acceptedAnswer(alice, bstQuestion, "Visit left subtree, then root, then right subtree:\n\n```java\nvoid inorder(Node r) {\n  if (r == null) return;\n  inorder(r.left);\n  System.out.print(r.data + \" \");\n  inorder(r.right);\n}\n```");
        acceptedAnswer(alice, osQuestion, "Paging divides memory into fixed frames and pages (no external fragmentation). Segmentation divides it into variable logical pieces like code/data/stack, so it can fragment externally.");
        userRepository.adjustReputation(alice.getId(), 30);

        // Teacher: verified accepted answer on the SQL question (+15) -> 15.
        acceptedAnswer(teacher, sqlQuestion, "One student has many enrollments, so the join legitimately returns one row per enrollment. Use DISTINCT or GROUP BY if you only need one row per student.");
        userRepository.adjustReputation(teacher.getId(), 15);

        // Bob: two upvotes on his BST answer (+10) -> 10.
        Answer bobSqlAnswer = answer(bob, sqlQuestion, "Check whether student_id is unique in enrollments; the course table join multiplies rows further.");
        Answer bobBstAnswer = answer(bob, bstQuestion, "Recursive solution works, but remember to handle the null/base case first to avoid NPE.");
        upvote(bobBstAnswer, carol);
        upvote(bobBstAnswer, alice);
        answerRepository.adjustUpvoteCount(bobBstAnswer.getId(), 2);
        userRepository.adjustReputation(bob.getId(), 10);

        Comment comment = new Comment();
        comment.setBodyMd("Same doubt came in today's lab session!");
        comment.setAuthor(bob);
        comment.setQuestion(bstQuestion);
        commentRepository.save(comment);

        // Carol: one answer with two upvotes -> 10.
        Answer carolSqlAnswer = answer(carol, sqlQuestion, "Check whether student_id is unique in enrollments. If the course table also joins in, duplicates multiply further.");
        upvote(carolSqlAnswer, alice);
        upvote(carolSqlAnswer, bob);
        answerRepository.adjustUpvoteCount(carolSqlAnswer.getId(), 2);
        userRepository.adjustReputation(carol.getId(), 10);
    }

    private Tag tag(String name, String slug) {
        return tagRepository.findBySlug(slug).orElseGet(() -> {
            Tag tag = new Tag();
            tag.setName(name);
            tag.setSlug(slug);
            return tagRepository.save(tag);
        });
    }

    private User user(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(demoPassword));
        return userRepository.save(user);
    }

    private Question question(User author, String title, String body, Tag tag) {
        Question question = new Question();
        question.setTitle(title);
        question.setBodyMd(body);
        question.setAuthor(author);
        question.getTags().add(tag);
        return questionRepository.save(question);
    }

    private Answer answer(User author, Question question, String body) {
        Answer answer = new Answer();
        answer.setBodyMd(body);
        answer.setQuestion(question);
        answer.setAuthor(author);
        return answerRepository.save(answer);
    }

    private void acceptedAnswer(User author, Question question, String body) {
        Answer answer = answer(author, question, body);
        answer.setAccepted(true);
        answerRepository.save(answer);
    }

    private void upvote(Answer answer, User voter) {
        AnswerVote vote = new AnswerVote();
        vote.setAnswer(answer);
        vote.setUser(voter);
        answerVoteRepository.save(vote);
    }
}
