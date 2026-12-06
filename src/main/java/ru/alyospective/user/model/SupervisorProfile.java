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

@Entity
@Table(name = "supervisor_profiles", schema = "users")
public class SupervisorProfile {
    public static final int MAX_ABOUT = 2000;
    public static final int MAX_URL = 300;
    public static final int MAX_CONTACT = 200;

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, updatable = false)
    private UserRole role;

    @Column(name = "about")
    private String about;

    @Column(name = "github_url", length = MAX_URL)
    private String githubUrl;

    @Column(name = "contact", length = MAX_CONTACT)
    private String contact;

    protected SupervisorProfile() {}

    private SupervisorProfile(UUID userId) {
        this.userId = userId;
        this.role = UserRole.ADVISOR;
    }

    public static SupervisorProfile create(User user) {
        Objects.requireNonNull(user, "user cannot be null");
        if (user.getRole() != UserRole.ADVISOR) {
            throw new IllegalStateException(
                    "supervisor profile can be created only for ADVISOR role");
        }
        return new SupervisorProfile(user.getId());
    }

    public void update(String about, String githubUrl, String contact) {
        this.about = Fields.optional(about, MAX_ABOUT, "about");
        this.githubUrl = Fields.optional(githubUrl, MAX_URL, "githubUrl");
        this.contact = Fields.optional(contact, MAX_CONTACT, "contact");
    }

    public UUID getUserId() {
        return userId;
    }

    public UserRole getRole() {
        return role;
    }

    public String getAbout() {
        return about;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public String getContact() {
        return contact;
    }
}
