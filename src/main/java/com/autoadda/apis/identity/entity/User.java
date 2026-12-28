package com.autoadda.apis.identity.entity;


import com.autoadda.apis.identity.util.Gender;
import com.autoadda.apis.identity.util.LanguageSpoken;
import com.autoadda.apis.identity.util.Status;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "users", indexes = {
        @Index(name = "idx_phone", columnList = "mobile_number", unique = true),
        // Emails are stored normalized (see EmailNormalizer); NULL means no email and may repeat.
        @Index(name = "uk_users_email", columnList = "email", unique = true)
})
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "id")
    private Integer id;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Column(name = "email")
    private String email;

    @Column(name = "password")
    private String password;

    @Column(name = "mobile_number", unique = true)
    private String mobileNumber;

    @Column(name = "is_verified")
    private Boolean isVerified;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30)
    private Status status;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @ManyToMany(fetch = FetchType.EAGER) // or LAZY if you prefer
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<Role> roles;

    @OneToMany
    @JoinColumn(name = "user_profile_image")
    @Builder.Default
    private List<MediaFile> profileImage = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", length = 10)
    private Gender gender;

    // ISO 3166-1 alpha-2, e.g. "AE"
    @Column(name = "nationality", length = 2)
    private String nationality;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_language", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "language", nullable = false, length = 30)
    @Builder.Default
    private Set<LanguageSpoken> languagesSpoken = new HashSet<>();

}
