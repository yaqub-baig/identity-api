package com.autoadda.apis.identity.request;

import com.autoadda.apis.identity.util.Gender;
import com.autoadda.apis.identity.util.LanguageSpoken;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserUpdateRequest {
    private String firstName;
    private String lastName;
    private Long profileImageId;

    // null = leave unchanged
    private Gender gender;

    // ISO 3166-1 alpha-2, e.g. "AE"; null = leave unchanged
    private String nationality;

    // null = leave unchanged, empty = clear
    private Set<LanguageSpoken> languagesSpoken;
}
