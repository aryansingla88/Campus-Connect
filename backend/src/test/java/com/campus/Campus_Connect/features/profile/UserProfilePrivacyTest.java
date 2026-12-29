package com.campus.Campus_Connect.features.profile;

import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.connection.ConnectionService;
import com.campus.Campus_Connect.features.connection.repository.ConnectionRepository;
import com.campus.Campus_Connect.features.honor.repository.UserHonorRepository;
import com.campus.Campus_Connect.features.honor.entity.HonorItem;
import com.campus.Campus_Connect.features.honor.entity.UserHonor;
import com.campus.Campus_Connect.features.honor.enums.HonorType;
import com.campus.Campus_Connect.features.metadata.courses.CourseRepository;
import com.campus.Campus_Connect.features.metadata.hostels.HostelRepository;
import com.campus.Campus_Connect.features.metadata.hostels.entity.Hostel;
import com.campus.Campus_Connect.features.metadata.interest.repo.UserInterestRepository;
import com.campus.Campus_Connect.features.profile.dto.response.UserProfileResponse;
import com.campus.Campus_Connect.features.profile.dto.response.ProfileStatsResponse;
import com.campus.Campus_Connect.features.profile.controller.UserProfileController;
import com.campus.Campus_Connect.features.profile.service.ProfileHeaderService;
import com.campus.Campus_Connect.features.profile.entity.UserProfile;
import com.campus.Campus_Connect.features.profile.repository.UserProfileRepository;
import com.campus.Campus_Connect.features.profile.service.UserProfileService;
import com.campus.Campus_Connect.features.settings.entity.UserPreference;
import com.campus.Campus_Connect.features.settings.repository.UserPreferenceRepository;
import com.campus.Campus_Connect.features.club.repository.ClubMemberRepository;
import com.campus.Campus_Connect.common.storage.MediaStorageService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UserProfilePrivacyTest {

    @Mock private UserProfileRepository userProfileRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private HostelRepository hostelRepository;
    @Mock private UserPreferenceRepository userPreferenceRepository;
    @Mock private ClubMemberRepository clubMemberRepository;
    @Mock private UserHonorRepository userHonorRepository;
    @Mock private UserInterestRepository userInterestRepository;
    @Mock private ConnectionRepository connectionRepository;
    @Mock private MediaStorageService mediaStorageService;
    @Mock private ConnectionService connectionService;
    @Spy @InjectMocks private ProfileHeaderService profileHeaderService;
    private UserProfileService service;

    private final User requester = User.builder().id(2).username("requester").build();

    @BeforeEach
    void authenticate() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(requester, null, List.of())
        );
        service = new UserProfileService(
                userProfileRepository,
                courseRepository,
                hostelRepository,
                userPreferenceRepository,
                clubMemberRepository,
                userHonorRepository,
                userInterestRepository,
                connectionRepository,
                mediaStorageService,
                profileHeaderService
        );
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void ownerReceivesCompleteProfileRegardlessOfPreferences() {
        UserProfile profile = profile(2);
        profile.setHostelMetadata(Hostel.builder().id(6).hostel("DS").name("Day Scholar").active(true).build());
        when(userProfileRepository.findByUserIdWithUser(2)).thenReturn(Optional.of(profile));
        when(userPreferenceRepository.findById(2)).thenReturn(Optional.of(preferences(false)));

        UserProfileResponse response = service.getMyProfile().getData();

        assertEquals("person@example.com", response.getEmail());
        assertEquals(6, response.getHostelId());
        assertEquals("12345", response.getPhone());
        assertEquals("home", response.getHometown());
        assertEquals("X", response.getGender());
        assertEquals("2000-01-02", response.getDob());
        assertNotNull(response.getAge());
        assertEquals("git", response.getGithub());
        assertEquals(Boolean.FALSE, response.getShowHonor());

        JsonNode json = serialize(response);
        for (String field : List.of("relationshipStatus", "showPhone", "showSocials",
                "showHometown", "showGender", "showAge")) {
            assertFalse(json.has(field), "owner response must omit " + field);
        }
        assertTrue(json.has("showHonor"));
        assertFalse(json.get("showHonor").asBoolean());
    }

    @Test
    void publicProfileHidesDisabledFieldsAndNeverReturnsExactDob() {
        UserProfile profile = profile(9);
        when(userProfileRepository.findById(9)).thenReturn(Optional.of(profile));
        when(userPreferenceRepository.findById(9)).thenReturn(Optional.of(preferences(false)));

        UserProfileResponse response = service.getUserProfile(9).getData();

        assertEquals("person@example.com", response.getEmail());
        assertEquals(4, response.getHostelId());
        assertNull(response.getPhone());
        assertNull(response.getGithub());
        assertNull(response.getLinkedin());
        assertNull(response.getInstagram());
        assertNull(response.getHometown());
        assertNull(response.getGender());
        assertNull(response.getDob());
        assertNull(response.getAge());

        JsonNode json = serialize(response);
        for (String field : List.of("showPhone", "showSocials", "showHometown",
                "showGender", "showAge", "showHonor")) {
            assertFalse(json.has(field), "viewed profile must omit " + field);
        }
    }

    @Test
    void publicProfileReturnsOnlyCalculatedAgeWhenEnabled() {
        UserProfile profile = profile(9);
        UserPreference preference = preferences(false);
        preference.setShowAge(true);
        preference.setShowPhone(true);
        preference.setShowSocials(true);
        preference.setShowHometown(true);
        preference.setShowGender(true);
        preference.setShowHonor(true);
        when(userHonorRepository.findTop3ByUser_IdAndHonor_TypeOrderByPriorityAsc(9, HonorType.BADGE))
                .thenReturn(List.of(userHonor(1, HonorType.BADGE, "Builder")));
        when(userHonorRepository.findTop3ByUser_IdAndHonor_TypeInOrderByPriorityAsc(eq(9), anyCollection()))
                .thenReturn(List.of(userHonor(2, HonorType.GOLD, "Hackathon")));
        when(userProfileRepository.findById(9)).thenReturn(Optional.of(profile));
        when(userPreferenceRepository.findById(9)).thenReturn(Optional.of(preference));

        UserProfileResponse response = service.getUserProfile(9).getData();

        assertEquals(Period.between(profile.getDob(), LocalDate.now()).getYears(), response.getAge());
        assertNull(response.getDob());
        assertEquals("12345", response.getPhone());
        assertEquals("git", response.getGithub());
        assertEquals("home", response.getHometown());
        assertEquals("X", response.getGender());
        assertNull(response.getShowHonor(), "viewed profile must not expose showHonor");
        assertEquals("Builder", response.getHeaderBadges().get(0).getTitle());
        assertEquals("Hackathon", response.getHeaderMedals().get(0).getTitle());
    }

    @Test
    void profileUpdateRequestDoesNotExposeReadOnlyFields() {
        var fieldNames = java.util.Arrays.stream(
                        com.campus.Campus_Connect.features.profile.dto.request.UpdateUserProfileRequest.class.getDeclaredFields()
                ).map(java.lang.reflect.Field::getName).toList();
        assertFalse(fieldNames.contains("fullName"));
        assertFalse(fieldNames.contains("courseId"));
        assertFalse(fieldNames.contains("admissionYear"));
        assertFalse(fieldNames.contains("gender"));
        assertFalse(fieldNames.contains("dob"));
        assertFalse(fieldNames.contains("hostel"));

        var responseFieldNames = java.util.Arrays.stream(UserProfileResponse.class.getDeclaredFields())
                .map(java.lang.reflect.Field::getName).toList();
        assertFalse(responseFieldNames.contains("hostel"));
        assertTrue(responseFieldNames.contains("hostelId"));
    }

    @Test
    void showHonorFiltersOnlyHeaderDataAndDoesNotChangeHonorStatistics() {
        UserProfile profile = profile(9);
        UserPreference preference = preferences(false);
        when(userProfileRepository.findById(9)).thenReturn(Optional.of(profile));
        when(userPreferenceRepository.findById(9)).thenReturn(Optional.of(preference));
        when(userHonorRepository.countByUser_Id(9)).thenReturn(3L);

        UserProfileResponse response = service.getUserProfile(9).getData();
        ProfileStatsResponse stats = service.getProfileStats(9).getData();

        assertNull(response.getHeaderBadges());
        assertNull(response.getHeaderMedals());
        JsonNode json = serialize(response);
        assertTrue(json.has("headerBadges") && json.get("headerBadges").isNull());
        assertTrue(json.has("headerMedals") && json.get("headerMedals").isNull());
        assertEquals(3, stats.getHonorCount());
        verify(userHonorRepository, never()).findTop3ByUser_IdAndHonor_TypeOrderByPriorityAsc(eq(9), any());
    }

    @Test
    void userProfileControllerSerializesNullHeaderHonorsWhenHidden() throws Exception {
        when(userProfileRepository.findById(9)).thenReturn(Optional.of(profile(9)));
        when(userPreferenceRepository.findById(9)).thenReturn(Optional.of(preferences(false)));

        JsonNode data = requestProfileThroughController(9);

        assertTrue(data.has("headerBadges") && data.get("headerBadges").isNull());
        assertTrue(data.has("headerMedals") && data.get("headerMedals").isNull());
        assertFalse(data.has("showHonor"));
    }

    @Test
    void userProfileControllerSerializesHeaderHonorsWhenVisible() throws Exception {
        UserPreference preference = preferences(true);
        when(userProfileRepository.findById(9)).thenReturn(Optional.of(profile(9)));
        when(userPreferenceRepository.findById(9)).thenReturn(Optional.of(preference));
        when(userHonorRepository.findTop3ByUser_IdAndHonor_TypeOrderByPriorityAsc(9, HonorType.BADGE))
                .thenReturn(List.of(userHonor(1, HonorType.BADGE, "Builder")));
        when(userHonorRepository.findTop3ByUser_IdAndHonor_TypeInOrderByPriorityAsc(eq(9), anyCollection()))
                .thenReturn(List.of(userHonor(2, HonorType.GOLD, "Hackathon")));
        JsonNode data = requestProfileThroughController(9);

        assertEquals("Builder", data.get("headerBadges").get(0).get("title").asText());
        assertEquals("Hackathon", data.get("headerMedals").get(0).get("title").asText());
        assertEquals("https://example.com/badge.png",
                data.get("headerBadges").get(0).get("iconUrl").asText());
        assertTrue(data.get("headerMedals").get(0).get("iconUrl").isNull());
        assertFalse(data.has("showHonor"));
    }

    @Test
    void ownerAndViewedProfileUseHeaderLimitedQueries() {
        UserProfile ownerProfile = profile(2);
        when(userProfileRepository.findByUserIdWithUser(2)).thenReturn(Optional.of(ownerProfile));
        when(userPreferenceRepository.findById(2)).thenReturn(Optional.of(preferences(true)));
        when(userProfileRepository.findById(9)).thenReturn(Optional.of(profile(9)));
        when(userPreferenceRepository.findById(9)).thenReturn(Optional.of(preferences(true)));
        when(userHonorRepository.findTop3ByUser_IdAndHonor_TypeOrderByPriorityAsc(2, HonorType.BADGE))
                .thenReturn(List.of(userHonor(3, HonorType.BADGE, "Owner badge")));
        when(userHonorRepository.findTop3ByUser_IdAndHonor_TypeInOrderByPriorityAsc(eq(2), anyCollection()))
                .thenReturn(List.of(userHonor(4, HonorType.SILVER, "Owner medal")));

        service.getMyProfile();
        service.getUserProfile(9);

        verify(userHonorRepository, times(2))
                .findTop3ByUser_IdAndHonor_TypeOrderByPriorityAsc(anyInt(), eq(HonorType.BADGE));
        verify(userHonorRepository, times(2))
                .findTop3ByUser_IdAndHonor_TypeInOrderByPriorityAsc(anyInt(), anyCollection());
        verify(userHonorRepository, never())
                .findByUser_IdAndHonor_TypeOrderByPriorityAsc(anyInt(), any());
        verify(userHonorRepository, never())
                .findByUser_IdAndHonor_TypeInOrderByPriorityAsc(anyInt(), anyCollection());
    }

    @Test
    void missingPreferenceDefaultsMatchCurrentMigrationDefaults() {
        UserPreference defaults = UserPreference.builder().build();
        assertFalse(defaults.getShowPhone());
        assertTrue(defaults.getShowSocials());
        assertTrue(defaults.getShowHometown());
        assertTrue(defaults.getShowGender());
        assertFalse(defaults.getShowAge());
        assertTrue(defaults.getShowHonor());
    }

    @Test
    void changedPreferenceIsAppliedToTheNextPublicProfileResponse() {
        UserProfile profile = profile(9);
        UserPreference preference = preferences(false);
        when(userProfileRepository.findById(9)).thenReturn(Optional.of(profile));
        when(userPreferenceRepository.findById(9)).thenReturn(Optional.of(preference));

        UserProfileResponse hidden = service.getUserProfile(9).getData();
        preference.setShowPhone(true);
        UserProfileResponse visible = service.getUserProfile(9).getData();

        assertNull(hidden.getPhone());
        assertEquals("12345", visible.getPhone());
    }

    @Test
    void validHostelIdCanBeAssignedAndReturned() {
        UserProfile profile = profile(2);
        Hostel hostel = Hostel.builder().id(3).hostel("H3").name("Chakradhar Bhawan").active(true).build();
        when(userProfileRepository.findById(2)).thenReturn(Optional.of(profile));
        when(userPreferenceRepository.findById(2)).thenReturn(Optional.of(preferences(false)));
        when(hostelRepository.findByIdAndActiveTrue(3)).thenReturn(Optional.of(hostel));
        when(userProfileRepository.save(profile)).thenReturn(profile);

        var response = service.updateMyProfile(
                com.campus.Campus_Connect.features.profile.dto.request.UpdateUserProfileRequest.builder()
                        .hostelId(3).build(), null
        ).getData();

        assertEquals(3, response.getHostelId());
        assertSame(hostel, profile.getHostelMetadata());
    }

    @Test
    void invalidHostelIdIsRejected() {
        when(userProfileRepository.findById(2)).thenReturn(Optional.of(profile(2)));
        when(hostelRepository.findByIdAndActiveTrue(999)).thenReturn(Optional.empty());

        assertThrows(com.campus.Campus_Connect.common.exception.BadRequestException.class, () ->
                service.updateMyProfile(
                        com.campus.Campus_Connect.features.profile.dto.request.UpdateUserProfileRequest.builder()
                                .hostelId(999).build(), null
                )
        );
    }

    @Test
    void hostelAssignmentCanBeClearedExplicitly() {
        UserProfile profile = profile(2);
        profile.setHostelMetadata(Hostel.builder().id(3).hostel("H3").name("Chakradhar Bhawan").active(true).build());
        when(userProfileRepository.findById(2)).thenReturn(Optional.of(profile));
        when(userPreferenceRepository.findById(2)).thenReturn(Optional.of(preferences(false)));
        when(userProfileRepository.save(profile)).thenReturn(profile);

        var response = service.updateMyProfile(
                com.campus.Campus_Connect.features.profile.dto.request.UpdateUserProfileRequest.builder()
                        .clearHostel(true).build(), null
        ).getData();

        assertNull(profile.getHostelMetadata());
        assertNull(response.getHostelId());
    }

    private UserProfile profile(Integer id) {
        User user = User.builder().id(id).username("person").email("person@example.com").build();
        return UserProfile.builder()
                .userId(id).user(user).fullName("Person").courseId(1).admissionYear(2020)
                .hostelMetadata(Hostel.builder().id(4).hostel("H4").name("Dronacharya Bhawan").active(true).build())
                .hometown("home").gender("X")
                .dob(LocalDate.of(2000, 1, 2)).phone("12345").github("git")
                .linkedin("linkedin").instagram("instagram").createdAt(LocalDateTime.now())
                .build();
    }

    private UserPreference preferences(boolean showHonor) {
        return UserPreference.builder().userId(9).user(User.builder().id(9).build())
                .showPhone(false).showSocials(false).showHometown(false).showGender(false)
                .showAge(false).showHonor(showHonor).build();
    }

    private UserHonor userHonor(Integer id, HonorType type, String title) {
        return UserHonor.builder()
                .honor(HonorItem.builder().id(id).type(type).title(title)
                        .iconUrl(type == HonorType.BADGE ? "https://example.com/badge.png" : "medal-image.png")
                        .build())
                .priority(1)
                .build();
    }

    private JsonNode serialize(UserProfileResponse response) {
        try {
            ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
            return mapper.readTree(mapper.writeValueAsBytes(response));
        } catch (Exception exception) {
            throw new AssertionError("Could not serialize profile response", exception);
        }
    }

    private JsonNode requestProfileThroughController(Integer userId) throws Exception {
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new UserProfileController(service))
                .setMessageConverters(new MappingJackson2HttpMessageConverter(mapper))
                .build();
        String body = mockMvc.perform(get("/users/{userId}", userId))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return mapper.readTree(body).get("data");
    }
}
