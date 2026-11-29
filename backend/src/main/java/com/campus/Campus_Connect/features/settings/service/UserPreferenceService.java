package com.campus.Campus_Connect.features.settings.service;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.common.exception.BadRequestException;
import com.campus.Campus_Connect.common.security.SecurityUtils;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.settings.dto.UpdateUserPreferenceRequest;
import com.campus.Campus_Connect.features.settings.dto.UserPreferenceResponse;
import com.campus.Campus_Connect.features.settings.entity.UserPreference;
import com.campus.Campus_Connect.features.settings.repository.UserPreferenceRepository;
import com.campus.Campus_Connect.features.visibility.domain.VisibilityPolicy;
import com.campus.Campus_Connect.features.visibility.domain.VisibilityScope;
import com.campus.Campus_Connect.features.visibility.validation.VisibilityPolicyValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserPreferenceService {

    private final UserPreferenceRepository userPreferenceRepository;

    public ApiResponse<UserPreferenceResponse> getMyPreferences() {

        User currentUser = SecurityUtils.getCurrentUser();

        UserPreference preference =
                getOrCreateUserPreference(currentUser);


        UserPreferenceResponse response = buildUserPreferenceResponse(preference);

        return ApiResponse.success(
                response,
                "User's Preferences fetched successfully."
        );
    }

    public ApiResponse<UserPreferenceResponse> updateMyPreferences(UpdateUserPreferenceRequest request) {

        User currentUser = SecurityUtils.getCurrentUser();

        UserPreference preference =
                getOrCreateUserPreference(currentUser);

        applyUpdates(preference,request);

        userPreferenceRepository.save(preference);

        UserPreferenceResponse response = buildUserPreferenceResponse(preference);

        return ApiResponse.success(
                response,
                "User preferences updated successfully."
        );

    }

//  ---------------------------------------------

    private UserPreference getOrCreateUserPreference(User user){

        Optional<UserPreference> preference = userPreferenceRepository.findById(user.getId());

        if(preference.isPresent()){
            return preference.get();
        }

        UserPreference newPreference = UserPreference.builder()
                .user(user)
                .build();

        return userPreferenceRepository.save(newPreference);
    }




    private UserPreferenceResponse buildUserPreferenceResponse(
            UserPreference preference
    ){
        return UserPreferenceResponse.builder()
                .showSocials(preference.getShowSocials())
                .showPhone(preference.getShowPhone())
                .showHometown(preference.getShowHometown())
                .showGender(preference.getShowGender())
                .showAge(preference.getShowAge())
                .showHonor(preference.getShowHonor())
                .showPresence(preference.getShowPresence())
                .visibilityType(preference.getVisibilityType())
                .visibilityValue(preference.getVisibilityValue())
                .notifyConnections(preference.getNotifyConnections())
                .notifyEvents(preference.getNotifyEvents())
                .notifyPosts(preference.getNotifyPosts())
                .theme(preference.getTheme())
                .build();

    }

    private void applyUpdates(
            UserPreference preference,
            UpdateUserPreferenceRequest request
    ) {

        if (request.getShowPhone() != null) {
            preference.setShowPhone(request.getShowPhone());
        }

        if (request.getShowSocials() != null) {
            preference.setShowSocials(request.getShowSocials());
        }

        if (request.getShowHometown() != null) {
            preference.setShowHometown(request.getShowHometown());
        }

        if (request.getShowGender() != null) {
            preference.setShowGender(request.getShowGender());
        }

        if (request.getShowAge() != null) {
            preference.setShowAge(request.getShowAge());
        }

        if (request.getShowHonor() != null) {
            preference.setShowHonor(request.getShowHonor());
        }

        if (request.getShowPresence() != null) {
            preference.setShowPresence(request.getShowPresence());
        }

        if (Boolean.TRUE.equals(request.getResetVisibilityToPublic())) {
            if (request.getVisibilityType() != null || request.getVisibilityValue() != null) {
                throw new BadRequestException(
                        "A Public visibility reset cannot include a visibility type or value."
                );
            }
            preference.setVisibilityType(null);
            preference.setVisibilityValue(null);
        } else if (request.getVisibilityType() != null || request.getVisibilityValue() != null) {
            VisibilityScope scope = request.getVisibilityType() == null
                    ? preference.getVisibilityType()
                    : request.getVisibilityType();
            String value;
            if (request.getVisibilityValue() != null) {
                value = request.getVisibilityValue();
            } else if (request.getVisibilityType() != null
                    && (scope == VisibilityScope.OFF || scope == VisibilityScope.CONNECTIONS)) {
                // Selecting a no-value scope replaces any stored contextual value.
                value = null;
            } else {
                value = preference.getVisibilityValue();
            }
            VisibilityPolicy normalized = VisibilityPolicyValidator.normalize(
                    new VisibilityPolicy(scope, value)
            );
            preference.setVisibilityType(normalized.scope());
            preference.setVisibilityValue(normalized.scopeValue());
        }

        if (request.getNotifyConnections() != null) {
            preference.setNotifyConnections(request.getNotifyConnections());
        }

        if (request.getNotifyEvents() != null) {
            preference.setNotifyEvents(request.getNotifyEvents());
        }

        if (request.getNotifyPosts() != null) {
            preference.setNotifyPosts(request.getNotifyPosts());
        }

        if (request.getTheme() != null) {
            preference.setTheme(request.getTheme());
        }
    }


}
