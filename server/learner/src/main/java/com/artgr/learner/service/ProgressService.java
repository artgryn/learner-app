package com.artgr.learner.service;

import com.artgr.learner.data.entity.Account;
import com.artgr.learner.data.entity.ListProgressKind;
import com.artgr.learner.data.entity.UserList;
import com.artgr.learner.data.entity.UserListId;
import com.artgr.learner.data.enums.LanguageCode;
import com.artgr.learner.data.repository.AccountRepository;
import com.artgr.learner.data.repository.LearningSessionRepository;
import com.artgr.learner.data.repository.ListItemRepository;
import com.artgr.learner.data.repository.LexemeEligibilityRepository;
import com.artgr.learner.data.repository.ListProgressKindRepository;
import com.artgr.learner.data.repository.ListProgressRepository;
import com.artgr.learner.data.repository.UserListRepository;
import com.artgr.learner.exceptions.NotFoundException;
import com.artgr.learner.properties.SessionProperties;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProgressService {

    // doc/app-info/MVP.md item 7: ">= 3 spaced encounters across different
    // sessions". A floor, not a tunable - it is the only mastery signal the
    // product actually specifies.
    private static final int MIN_SPACED_SESSIONS = 3;

    private final AccountRepository accountRepository;
    private final UserListRepository userListRepository;
    private final ListItemRepository listItemRepository;
    private final ListProgressRepository listProgressRepository;
    private final LearningSessionRepository learningSessionRepository;
    private final ListProgressKindRepository listProgressKindRepository;
    private final LexemeEligibilityRepository lexemeEligibilityRepository;
    private final SessionProperties sessionProperties;

    public ProgressService(
            AccountRepository accountRepository,
            UserListRepository userListRepository,
            ListItemRepository listItemRepository,
            ListProgressRepository listProgressRepository,
            LearningSessionRepository learningSessionRepository,
            ListProgressKindRepository listProgressKindRepository,
            LexemeEligibilityRepository lexemeEligibilityRepository,
            SessionProperties sessionProperties
    ) {
        this.accountRepository = accountRepository;
        this.userListRepository = userListRepository;
        this.listItemRepository = listItemRepository;
        this.listProgressRepository = listProgressRepository;
        this.learningSessionRepository = learningSessionRepository;
        this.listProgressKindRepository = listProgressKindRepository;
        this.lexemeEligibilityRepository = lexemeEligibilityRepository;
        this.sessionProperties = sessionProperties;
    }

    public Account requireAccount(Long userId) {
        return accountRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Account " + userId + " not found"));
    }

    public List<UserList> enrollments(Long userId) {
        return userListRepository.findByUserId(userId);
    }

    public int totalWords(Long listId) {
        return (int) listItemRepository.countByListId(listId);
    }

    // Counts the mastery STAMP, not a live re-evaluation. Mastery is decided
    // once, at session-complete, by evaluateMastery below - so every read here
    // is a null check rather than a per-word applicability query, and a later
    // content update cannot silently change an answer already given.
    public int wordsMastered(Long userId, Long listId) {
        return (int) listProgressRepository.countMastered(userId, listId);
    }

    // MASTERY: every applicable kind answered CORRECTLY at least once, with
    // attempts spanning >= 3 distinct sessions.
    //
    // The spaced-session clause is a SEPARATE gate on purpose. Without it a word
    // whose list permits only `translate` has one applicable kind and would be
    // mastered by a single correct answer in one sitting, which collapses the
    // ">= 3 spaced encounters" floor entirely.
    //
    // Monotonic: once stamped, never cleared. A later wrong answer does not
    // un-master a word, which keeps a list reliably completable and is what
    // EnrollmentService.completeIfMastered assumes. ListProgressKind also records
    // lastIsCorrect, so a "currently knows" rule could replace this without a
    // schema change - that is a product decision, not a technical constraint.
    //
    // Returns the applicable set when mastery is newly granted, empty otherwise.
    public Optional<String[]> evaluateMastery(Long userId, Long listId, Long lexemeId, String baseLang) {
        List<String> applicable = lexemeEligibilityRepository.findEligible(lexemeId, baseLang);
        if (applicable == null || applicable.isEmpty()) {
            return Optional.empty();
        }
        Map<String, ListProgressKind> done = listProgressKindRepository
                .findByIdUserIdAndIdListIdAndIdLexemeId(userId, listId, lexemeId).stream()
                .collect(Collectors.toMap(k -> k.getId().getKindCode(), k -> k, (a, b) -> a));

        boolean allCovered = applicable.stream().allMatch(kind -> {
            ListProgressKind k = done.get(kind);
            return k != null && k.getCorrectCount() > 0;
        });
        int spacedSessions = done.values().stream()
                .mapToInt(ListProgressKind::getSessionsSeen).max().orElse(0);
        return allCovered && spacedSessions >= MIN_SPACED_SESSIONS
                ? Optional.of(applicable.toArray(new String[0]))
                : Optional.empty();
    }

    // Exercise-level fraction for a progress bar toward "list learned". Counts
    // kinds COVERED (one correct answer each), so it advances with every new
    // kind passed rather than with every answer - repeat answers of an
    // already-passed kind do not move it, since they do not move mastery either.
    public int exercisesCompleted(Long userId, Long listId) {
        return (int) listProgressKindRepository.findByIdUserIdAndIdListId(userId, listId).stream()
                .filter(k -> k.getCorrectCount() > 0)
                .count();
    }

    // Sum over the list's words of their applicable kinds, already intersected
    // with the target language's registrations and the list's allowed_exercises.
    //
    // Replaces totalWords x masteryThreshold, which overstated the real catalog
    // by 93% (34,389 against 17,853) because 27% of words can never supply the
    // flat per-word figure - progress bars under-reported by roughly half on
    // grammar-heavy lists.
    public int exercisesNeeded(Long userId, Long listId) {
        return (int) lexemeEligibilityRepository.sumApplicableKinds(listId, baseLangOf(userId, listId));
    }

    // The kinds a list will actually generate - union over its words after both
    // intersections. What the catalog should publish instead of the curator's
    // allowed_exercises.
    public List<String> practisedExercises(Long listId, String baseLang) {
        return lexemeEligibilityRepository.findAchievableKinds(listId, baseLang);
    }

    private String baseLangOf(Long userId, Long listId) {
        return userListRepository.findById(new UserListId(userId, listId))
                .map(e -> e.getBaseLang().getCode().trim())
                .orElse(LanguageCode.en.name());
    }

    public int sessionsDone(Long userId, Long listId) {
        return (int) learningSessionRepository.countByUserIdAndListId(userId, listId);
    }

    // Derived from the three parameters SessionScheduler actually uses. An
    // earlier version divided by a `words-per-session` setting (since removed)
    // that named a session size the engine never produces, and so under-
    // reported real session counts by 55-77%.
    //
    // New words are the only thing that advances a list: the scheduler
    // introduces newWordsPerSession per session, so that drives the count.
    // The trailing term is the tail - the last batch introduced still needs
    // (masteryThreshold / exercisesPerWordPerSession - 1) further sessions to
    // reach mastery, since a word gains exercisesPerWordPerSession reps each
    // time it appears. Still an estimate: review slots can finish a word
    // slightly sooner, so this reads a touch high on small lists, which is the
    // right direction to be wrong in for a progress estimate.
    public int estimatedTotalSessions(Long listId) {
        int words = totalWords(listId);
        int sessionsToIntroduce = (int) Math.ceil(words / (double) sessionProperties.getNewWordsPerSession());
        // The tail is now MIN_SPACED_SESSIONS - 1, not a function of a mastery
        // threshold: a word needs its applicable kinds covered across at least
        // that many sessions, and the last batch introduced still needs the
        // remaining ones. It no longer depends on exercises-per-word, because
        // that is a per-sitting pacing cap rather than a per-word total.
        //
        // Still an estimate, and now a floor: a word with more applicable kinds
        // than the per-session cap needs extra sessions to cover them all, so
        // kind-rich lists run slightly longer than this says.
        return sessionsToIntroduce + (MIN_SPACED_SESSIONS - 1);
    }

    public OffsetDateTime lastActiveAt(UserList enrollment) {
        OffsetDateTime lastSession = learningSessionRepository.findLastActiveAt(
                enrollment.getId().getUserId(), enrollment.getId().getListId());
        OffsetDateTime enrolledAt = enrollment.getStartedAt();
        if (lastSession == null) {
            return enrolledAt;
        }
        return lastSession.isAfter(enrolledAt) ? lastSession : enrolledAt;
    }

    public Long resumeListId(List<UserList> enrollments) {
        return enrollments.stream()
                .max(Comparator.comparing(this::lastActiveAt))
                .map(e -> e.getId().getListId())
                .orElse(null);
    }

    public int wordsKnown(Long userId) {
        return (int) listProgressRepository.countDistinctMasteredLexemes(userId);
    }

    public int streakDays(Long userId) {
        Set<LocalDate> activeDates = learningSessionRepository.findActiveTimestamps(userId).stream()
                .map(OffsetDateTime::toLocalDate)
                .collect(Collectors.toSet());
        LocalDate today = LocalDate.now();
        LocalDate cursor = today;
        if (!activeDates.contains(cursor)) {
            cursor = today.minusDays(1);
            if (!activeDates.contains(cursor)) {
                return 0;
            }
        }
        int streak = 0;
        while (activeDates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }
}
