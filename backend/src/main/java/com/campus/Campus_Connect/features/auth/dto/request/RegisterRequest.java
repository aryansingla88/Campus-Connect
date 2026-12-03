package com.campus.Campus_Connect.features.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegisterRequest {

    @NotBlank(message = "Username is required.")
    @Size(min = 6, max = 20, message = "Username must be 6-20 characters.")
    @Pattern(
            regexp = "^[A-Za-z0-9_]{6,20}$",
            message = "Username may contain only letters, numbers and underscores."
    )
    private String username;

    @NotBlank(message = "Institutional email is required.")
    @Email(message = "Enter a valid email address.")
    @Size(max = 255, message = "Email is too long.")
    private String email;

    @NotBlank(message = "Password is required.")
    @Size(max = 16, message = "Password must not exceed 16 characters.")
    @Pattern(
            regexp = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[@#$%^&+=!]).{8,16}$",
            message = "Password must be 8-16 characters and include uppercase, lowercase, a number and a supported symbol."
    )
    private String password;

    @NotBlank(message = "Google email verification is required.")
    @Size(max = 8192, message = "Google ID token is invalid.")
    private String googleIdToken;

    // Student full names are validated conditionally after Google role classification.
    // Teacher registration temporarily stores the agreed placeholder value "A".
    @Size(max = 100, message = "Full name must not exceed 100 characters.")
    private String fullName;

    // Required only for STUDENT accounts.
    @Positive(message = "Select a valid course.")
    private Integer courseId;

    @Min(value = 2000, message = "Admission year is invalid.")
    @Max(value = 2100, message = "Admission year is invalid.")
    private Integer admissionYear;

    @Pattern(
            regexp = "^(Male|Female|Others)$",
            message = "Select a supported gender."
    )
    private String gender;

    @PastOrPresent(message = "Date of birth cannot be in the future.")
    private LocalDate dob;

    @Size(max = 20, message = "Roll number is too long.")
    private String rollNumber;
}
