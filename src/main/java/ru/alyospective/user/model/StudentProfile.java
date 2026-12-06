package ru.alyospective.user.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import ru.alyospective.common.security.UserRole;
import ru.alyospective.common.util.StringNormalizer;

@Entity
@Table(name = "student_profiles", schema = "users")
public class StudentProfile {
    public static final int MIN_COURSE = 1;
    public static final int MAX_COURSE = 6;
    public static final int MAX_DIRECTION = 200;
    public static final int MAX_ABOUT = 2000;
    public static final int MAX_URL = 300;
    public static final int MAX_CONTACT = 200;

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, updatable = false)
    private UserRole role;

    @Column(name = "course", nullable = false)
    private short course;

    @Column(name = "direction", length = MAX_DIRECTION, nullable = false)
    private String direction;

    @Column(name = "about")
    private String about;

    @Column(name = "github_url", length = MAX_URL)
    private String githubUrl;

    @Column(name = "portfolio_url", length = MAX_URL)
    private String portfolioUrl;

    @Column(name = "contact", length = MAX_CONTACT)
    private String contact;

    protected StudentProfile() {}

    private StudentProfile(UUID userId, int course, String direction) {
        this.userId = userId;
        this.role = UserRole.STUDENT;
        this.course = (short) validateCourse(course);
        this.direction = normalizeDirection(direction);
    }

    public static StudentProfile create(User user, int course, String direction) {
        Objects.requireNonNull(user, "user cannot be null");
        if (user.getRole() != UserRole.STUDENT) {
            throw new IllegalStateException("student profile can be created only for STUDENT role");
        }
        return new StudentProfile(user.getId(), course, direction);
    }

    public void update(
            int course,
            String direction,
            String about,
            String githubUrl,
            String portfolioUrl,
            String contact) {
        this.course = (short) validateCourse(course);
        this.direction = normalizeDirection(direction);
        this.about = Fields.optional(about, MAX_ABOUT, "about");
        this.githubUrl = Fields.optional(githubUrl, MAX_URL, "githubUrl");
        this.portfolioUrl = Fields.optional(portfolioUrl, MAX_URL, "portfolioUrl");
        this.contact = Fields.optional(contact, MAX_CONTACT, "contact");
    }

    private static int validateCourse(int course) {
        if (course < MIN_COURSE || course > MAX_COURSE) {
            throw new IllegalArgumentException(
                    "Course must be between "
                            + MIN_COURSE
                            + " and "
                            + MAX_COURSE
                            + ", got: "
                            + course);
        }
        return course;
    }

    private static String normalizeDirection(String direction) {
        String normalized = StringNormalizer.normalize(direction);
        if (normalized == null || normalized.isEmpty()) {
            throw new IllegalArgumentException("direction cannot be blank");
        }
        if (normalized.length() > MAX_DIRECTION) {
            throw new IllegalArgumentException(
                    "direction must not exceed " + MAX_DIRECTION + " characters");
        }
        return normalized;
    }

    public UUID getUserId() {
        return userId;
    }

    public UserRole getRole() {
        return role;
    }

    public int getCourse() {
        return course;
    }

    public String getDirection() {
        return direction;
    }

    public String getAbout() {
        return about;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public String getPortfolioUrl() {
        return portfolioUrl;
    }

    public String getContact() {
        return contact;
    }
}
