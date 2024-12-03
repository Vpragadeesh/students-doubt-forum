package com.doubtforum.config;

import com.doubtforum.entity.Answer;
import com.doubtforum.entity.AnswerVote;
import com.doubtforum.entity.Bookmark;
import com.doubtforum.entity.Comment;
import com.doubtforum.entity.Question;
import com.doubtforum.entity.QuestionVote;
import com.doubtforum.entity.Tag;
import com.doubtforum.entity.User;
import com.doubtforum.entity.UserRole;
import com.doubtforum.repository.AnswerRepository;
import com.doubtforum.repository.AnswerVoteRepository;
import com.doubtforum.repository.BookmarkRepository;
import com.doubtforum.repository.CommentRepository;
import com.doubtforum.repository.QuestionRepository;
import com.doubtforum.repository.QuestionVoteRepository;
import com.doubtforum.repository.TagRepository;
import com.doubtforum.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds a richer demo dataset (students, a teacher, subject questions with
 * answers, votes, comments and bookmarks) when the "demo" profile is active.
 * Idempotent: existing demo users/questions/answers/votes are reused, so
 * re-running the demo profile tops the database up instead of duplicating.
 * Local development only.
 */
@Component
@Profile("demo")
public class DemoDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final QuestionRepository questionRepository;
    private final AnswerRepository answerRepository;
    private final AnswerVoteRepository answerVoteRepository;
    private final QuestionVoteRepository questionVoteRepository;
    private final BookmarkRepository bookmarkRepository;
    private final TagRepository tagRepository;
    private final CommentRepository commentRepository;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public DemoDataSeeder(UserRepository userRepository, QuestionRepository questionRepository,
                          AnswerRepository answerRepository, AnswerVoteRepository answerVoteRepository,
                          QuestionVoteRepository questionVoteRepository, BookmarkRepository bookmarkRepository,
                          TagRepository tagRepository, CommentRepository commentRepository,
                          PasswordEncoder passwordEncoder,
                          @Value("${DEMO_USER_PASSWORD:password123}") String demoPassword) {
        this.userRepository = userRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.answerVoteRepository = answerVoteRepository;
        this.questionVoteRepository = questionVoteRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.tagRepository = tagRepository;
        this.commentRepository = commentRepository;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Tag dsa = tag("DSA", "dsa");
        Tag dbms = tag("DBMS", "dbms");
        Tag os = tag("OS", "os");
        Tag cn = tag("CN", "cn");
        Tag oop = tag("OOP", "oop");
        Tag lab = tag("Lab", "lab");

        User alice = user("Alice Kumar", "alice@college.edu", UserRole.STUDENT);
        User bob = user("Bob Raj", "bob@college.edu", UserRole.STUDENT);
        User carol = user("Carol Mary", "carol@college.edu", UserRole.STUDENT);
        User teacher = user("Prof. Sharma", "prof@college.edu", UserRole.TEACHER);
        User deepak = user("Deepak S", "deepak@college.edu", UserRole.STUDENT);
        User divya = user("Divya Nair", "divya@college.edu", UserRole.STUDENT);
        User arun = user("Arun V", "arun@college.edu", UserRole.STUDENT);
        User meera = user("Meera Krishnan", "meera@college.edu", UserRole.STUDENT);
        User karthik = user("Karthik R", "karthik@college.edu", UserRole.STUDENT);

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
                dsa, "CS201", "Sem 3", 128);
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
                dbms, "CS301", "Sem 5", 96);
        Question osQuestion = question(bob,
                "Difference between paging and segmentation?",
                """
                For OS lab exam: paging vs segmentation, with one real example each.
                """,
                os, "CS303", "Sem 5", 74);
        Question dbmsQuestion = question(deepak,
                "When should a table be normalized to 3NF?",
                """
                I have one table StudentCourses(student_id, student_name, course_id, course_name, instructor, grade).

                Student names repeat for every course, so updates feel risky. Which functional dependencies are causing the redundancy, and how should I split this into 3NF tables?
                """,
                dbms, "CS301", "Sem 5", 64);
        Question deadlockQuestion = question(divya,
                "What are the four conditions needed for deadlock?",
                """
                Tomorrow's OS quiz has a scenario with two processes: one holds the printer and waits for the scanner, the other holds the scanner and waits for the printer.

                What are the four conditions that make this deadlock possible, and how can we prevent it?
                """,
                os, "CS303", "Sem 5", 142);
        Question cnQuestion = question(arun,
                "TCP 3-way handshake steps in order",
                """
                In the TCP 3-way handshake, what is the exact order of SYN, ACK and SYN-ACK between client and server?

                My diagram keeps mixing up who sends the second ACK.
                """,
                cn, "CS304", "Sem 6", 88);
        Question oopQuestion = question(meera,
                "Inheritance vs composition: when to choose which?",
                """
                In Java, when should I use inheritance and when is composition better?

                Example: class Car has an Engine. I made Car extend Engine in lab and my teacher said that is wrong. Why?
                """,
                oop, "CS201", "Sem 3", 57);
        Question binarySearchQuestion = question(karthik,
                "Binary search loops forever when target is missing",
                """
                My binary search never terminates if the element is not in the array.

                ```java
                while (low <= high) {
                    int mid = (low + high) / 2;
                    if (arr[mid] == target) return mid;
                    else if (arr[mid] < target) low = mid + 1;
                    else high = mid - 1;
                }
                ```

                Wait, my actual lab code updates `low = mid` instead of `mid + 1`. Is that the bug?
                """,
                dsa, "CS201", "Sem 3", 203);
        Question gitQuestion = question(divya,
                "How to resolve a Git merge conflict in lab?",
                """
                After `git merge feature-login`, one file shows `<<<<<<< HEAD`, `=======` and `>>>>>>>` markers.

                What are the steps to resolve this conflict and finish the merge safely?
                """,
                lab, "CS211", "Sem 3", 41);

        // --- Original seed answers (kept identical so re-runs de-duplicate) ---
        acceptedAnswer(alice, bstQuestion, "Visit left subtree, then root, then right subtree:\n\n```java\nvoid inorder(Node r) {\n  if (r == null) return;\n  inorder(r.left);\n  System.out.print(r.data + \" \");\n  inorder(r.right);\n}\n```");
        acceptedAnswer(alice, osQuestion, "Paging divides memory into fixed frames and pages (no external fragmentation). Segmentation divides it into variable logical pieces like code/data/stack, so it can fragment externally.");
        acceptedAnswer(teacher, sqlQuestion, "One student has many enrollments, so the join legitimately returns one row per enrollment. Use DISTINCT or GROUP BY if you only need one row per student.");

        Answer bobSqlAnswer = answer(bob, sqlQuestion, "Check whether student_id is unique in enrollments; the course table join multiplies rows further.");
        Answer bobBstAnswer = answer(bob, bstQuestion, "Recursive solution works, but remember to handle the null/base case first to avoid NPE.");
        upvote(bobBstAnswer, carol);
        upvote(bobBstAnswer, alice);

        questionComment(bob, bstQuestion, "Same doubt came in today's lab session!");

        Answer carolSqlAnswer = answer(carol, sqlQuestion, "Check whether student_id is unique in enrollments. If the course table also joins in, duplicates multiply further.");
        upvote(carolSqlAnswer, alice);
        upvote(carolSqlAnswer, bob);

        // --- DBMS normalization ---
        acceptedAnswer(meera, dbmsQuestion,
                "The dependencies are `student_id -> student_name`, `course_id -> course_name, instructor`, and `(student_id, course_id) -> grade`.\n\nSplit into 3NF:\n\n- `Students(student_id, student_name)`\n- `Courses(course_id, course_name, instructor)`\n- `Enrollments(student_id, course_id, grade)`\n\nNow each fact is stored once, so updating a course name touches one row.");
        Answer divyaDbmsAnswer = answer(divya, dbmsQuestion,
                "Only normalize where redundancy causes anomalies. Here student and course details repeat on every enrollment row, which is exactly the update anomaly 3NF removes.");
        upvote(divyaDbmsAnswer, deepak);
        upvote(divyaDbmsAnswer, karthik);
        questionComment(arun, dbmsQuestion, "Sir explained transitive dependency with exactly this example in class");

        // --- OS deadlock (teacher-verified accepted answer) ---
        acceptedAnswer(teacher, deadlockQuestion,
                "Deadlock needs all four conditions at once:\n\n1. **Mutual exclusion** — resources cannot be shared.\n2. **Hold and wait** — a process holds one resource while waiting for another.\n3. **No preemption** — resources cannot be taken away forcibly.\n4. **Circular wait** — a cycle of processes each waiting for the next.\n\nPrevention: break circular wait by ordering resources (e.g. always acquire printer before scanner).");
        Answer arunDeadlockAnswer = answer(arun, deadlockQuestion,
                "Deadlock happens when two processes wait for each other forever.");
        downvote(arunDeadlockAnswer, karthik);
        questionComment(meera, deadlockQuestion, "This conditions list also came in the unit test");

        // --- CN handshake ---
        acceptedAnswer(deepak, cnQuestion,
                "Order is:\n\n1. Client sends **SYN** with its sequence number `x`.\n2. Server replies **SYN-ACK**: acknowledges `x+1` and sends its own sequence number `y`.\n3. Client sends **ACK** acknowledging `y+1`.\n\nA 2-way handshake is unsafe because a delayed duplicate SYN from an old connection could make the server think a new connection exists.");
        Answer bobCnAnswer = answer(bob, cnQuestion, "Short version: SYN → SYN-ACK → ACK, and only then data flows.");
        upvote(bobCnAnswer, arun);

        // --- OOP inheritance vs composition ---
        acceptedAnswer(alice, oopQuestion,
                "Use inheritance only for a true **is-a** relation (`Penguin extends Bird`). A car **has an engine**, so composition is correct: `class Car { private Engine engine; }`.\n\nPrefer composition in most lab/desktop code because it keeps classes loosely coupled and you can swap the Engine implementation without breaking Car's contract.");
        Answer divyaOopAnswer = answer(divya, oopQuestion,
                "Ask two questions: (1) Is every Car an Engine? No. (2) Will I need to change the Engine behavior independently? If yes to (2), compose them.");
        upvote(divyaOopAnswer, meera);

        // --- DSA binary search ---
        Answer bobDsAnswer = answer(bob, binarySearchQuestion,
                "Yes — that is the bug. With `low = mid`, when `high == low` and `arr[mid] < target`, `low` keeps the same value and the loop never ends.\n\nUse `low = mid + 1` (and symmetrically `high = mid - 1`), and keep the `low <= high` condition so a missing target exits the loop.");
        upvote(bobDsAnswer, karthik);
        Answer meeraDsAnswer = answer(meera, binarySearchQuestion,
                "Also use `int mid = low + (high - low) / 2;` — for very large indexes `(low + high)` can overflow int.");
        upvote(meeraDsAnswer, deepak);
        questionComment(teacher, binarySearchQuestion, "Check the mid calculation for overflow in your viva answer");

        // --- Lab Git merge conflict ---
        acceptedAnswer(karthik, gitQuestion,
                "Open the conflicted file and look for the markers `<<<<<<< HEAD`, `=======` and `>>>>>>> branch`. Keep/edit the lines you want, delete every marker line, then:\n\n```bash\ngit add <file>\ngit commit\n```\n\nIf you want to abandon the merge instead, `git merge --abort` restores the pre-merge state.");
        Answer arunGitAnswer = answer(arun, gitQuestion,
                "If you are not sure which side is correct, `git merge --abort` cancels the merge and you can start again after a pull.");
        upvote(arunGitAnswer, divya);

        // --- Question votes (authors earn +5 per upvote) ---
        upvoteQuestion(bstQuestion, alice);
        upvoteQuestion(bstQuestion, teacher);
        upvoteQuestion(sqlQuestion, carol);
        upvoteQuestion(osQuestion, divya);
        upvoteQuestion(deadlockQuestion, meera);
        upvoteQuestion(binarySearchQuestion, alice);
        upvoteQuestion(binarySearchQuestion, deepak);

        // --- Bookmarks for revision ---
        bookmark(alice, binarySearchQuestion);
        bookmark(alice, dbmsQuestion);
        bookmark(bob, deadlockQuestion);
        bookmark(carol, oopQuestion);
        bookmark(deepak, deadlockQuestion);
        bookmark(teacher, binarySearchQuestion);
    }

    private Tag tag(String name, String slug) {
        return tagRepository.findBySlug(slug).orElseGet(() -> {
            Tag tag = new Tag();
            tag.setName(name);
            tag.setSlug(slug);
            return tagRepository.save(tag);
        });
    }

    private User user(String name, String email, UserRole role) {
        return userRepository.findByEmail(email).map(existing -> {
            if (existing.getRole() != role) {
                existing.setRole(role);
                return userRepository.save(existing);
            }
            return existing;
        }).orElseGet(() -> {
            User user = new User();
            user.setName(name);
            user.setEmail(email);
            user.setPasswordHash(passwordEncoder.encode(demoPassword));
            user.setRole(role);
            return userRepository.save(user);
        });
    }

    private Question question(User author, String title, String body, Tag tag,
                              String courseCode, String semester, int views) {
        return questionRepository.findByTitle(title).orElseGet(() -> {
            Question question = new Question();
            question.setTitle(title);
            question.setBodyMd(body);
            question.setAuthor(author);
            question.setCourseCode(courseCode);
            question.setSemester(semester);
            question.setViewCount(views);
            question.getTags().add(tag);
            return questionRepository.save(question);
        });
    }

    private Answer answer(User author, Question question, String body) {
        return answerRepository.findByQuestionId(question.getId()).stream()
                .filter(existing -> existing.getAuthor().getId().equals(author.getId())
                        && existing.getBodyMd().equals(body))
                .findFirst()
                .orElseGet(() -> {
                    Answer answer = new Answer();
                    answer.setBodyMd(body);
                    answer.setQuestion(question);
                    answer.setAuthor(author);
                    return answerRepository.save(answer);
                });
    }

    private void acceptedAnswer(User author, Question question, String body) {
        Answer answer = answer(author, question, body);
        if (!answer.isAccepted()) {
            answer.setAccepted(true);
            answerRepository.save(answer);
            userRepository.adjustReputation(author.getId(), 15);
        }
    }

    private void upvote(Answer answer, User voter) {
        if (answerVoteRepository.existsByAnswerIdAndUserId(answer.getId(), voter.getId())) {
            return;
        }
        AnswerVote vote = new AnswerVote();
        vote.setAnswer(answer);
        vote.setUser(voter);
        vote.setValue(1);
        answerVoteRepository.save(vote);
        answerRepository.adjustUpvoteCount(answer.getId(), 1);
        userRepository.adjustReputation(answer.getAuthor().getId(), 5);
    }

    private void downvote(Answer answer, User voter) {
        if (answerVoteRepository.existsByAnswerIdAndUserId(answer.getId(), voter.getId())) {
            return;
        }
        AnswerVote vote = new AnswerVote();
        vote.setAnswer(answer);
        vote.setUser(voter);
        vote.setValue(-1);
        answerVoteRepository.save(vote);
        answerRepository.adjustUpvoteCount(answer.getId(), -1);
        userRepository.adjustReputation(answer.getAuthor().getId(), -2);
    }

    private void upvoteQuestion(Question question, User voter) {
        if (questionVoteRepository.existsByQuestionIdAndUserId(question.getId(), voter.getId())) {
            return;
        }
        QuestionVote vote = new QuestionVote();
        vote.setQuestion(question);
        vote.setUser(voter);
        vote.setValue(1);
        questionVoteRepository.save(vote);
        questionRepository.adjustVoteScore(question.getId(), 1);
        userRepository.adjustReputation(question.getAuthor().getId(), 5);
    }

    private void questionComment(User author, Question question, String body) {
        boolean exists = commentRepository.findByQuestionIdOrderByCreatedAtAsc(question.getId()).stream()
                .anyMatch(c -> c.getAuthor().getId().equals(author.getId()) && c.getBodyMd().equals(body));
        if (exists) {
            return;
        }
        Comment comment = new Comment();
        comment.setBodyMd(body);
        comment.setAuthor(author);
        comment.setQuestion(question);
        commentRepository.save(comment);
    }

    private void bookmark(User user, Question question) {
        if (bookmarkRepository.existsByUserIdAndQuestionId(user.getId(), question.getId())) {
            return;
        }
        Bookmark bookmark = new Bookmark();
        bookmark.setUser(user);
        bookmark.setQuestion(question);
        bookmarkRepository.save(bookmark);
    }
}
