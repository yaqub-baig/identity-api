package com.autoadda.apis.identity.response;

import com.autoadda.apis.identity.entity.MediaFile;
import com.autoadda.apis.identity.util.Gender;
import com.autoadda.apis.identity.util.LanguageSpoken;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserResponse {
    private Integer id;
    private String name;
    private String email;
    private String mobileNumber;
    private MediaFile profileImage;
    private boolean isVerified;
    private Gender gender;
    private String nationality;
    private Set<LanguageSpoken> languagesSpoken;
}
