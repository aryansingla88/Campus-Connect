package com.campus.Campus_Connect.features.honor.service.impl;

import com.campus.Campus_Connect.common.exception.BadRequestException;
import com.campus.Campus_Connect.common.exception.ResourceNotFoundException;
import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.dto.response.ParticipantDisplayResponse;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.registration.entity.EventRegistration;
import com.campus.Campus_Connect.features.registration.entity.enums.RegistrationStatus;
import com.campus.Campus_Connect.features.event.entity.EventTeam;
import com.campus.Campus_Connect.features.event.mapper.ParticipantDisplayMapper;
import com.campus.Campus_Connect.features.registration.repository.EventRegistrationRepository;
import com.campus.Campus_Connect.features.event.repository.EventTeamRepository;
import com.campus.Campus_Connect.features.event.security.EventValidationService;
import com.campus.Campus_Connect.features.event.security.EventPermissionService;
import com.campus.Campus_Connect.features.honor.dto.request.AwardMedalRequest;
import com.campus.Campus_Connect.features.honor.dto.response.MedalsResponse;
import com.campus.Campus_Connect.features.honor.dto.response.MedalCandidateResponse;
import com.campus.Campus_Connect.features.honor.dto.response.MedalResponse;
import com.campus.Campus_Connect.features.honor.entity.HonorItem;
import com.campus.Campus_Connect.features.honor.entity.UserHonor;
import com.campus.Campus_Connect.features.honor.entity.UserHonorId;
import com.campus.Campus_Connect.features.honor.enums.HonorType;
import com.campus.Campus_Connect.features.honor.enums.MedalType;
import com.campus.Campus_Connect.features.honor.mapper.HonorMapper;
import com.campus.Campus_Connect.features.honor.repository.HonorItemRepository;
import com.campus.Campus_Connect.features.honor.repository.HonorPointsRepository;
import com.campus.Campus_Connect.features.honor.repository.UserHonorRepository;
import com.campus.Campus_Connect.features.honor.service.BadgeEvaluatorService;
import com.campus.Campus_Connect.features.honor.service.HonorService;
import com.campus.Campus_Connect.features.honor.enums.StatisticType;
import com.campus.Campus_Connect.common.security.SecurityUtils;
import com.campus.Campus_Connect.features.auth.repository.UserRepository;
import com.campus.Campus_Connect.features.honor.dto.response.HonorResponse;
import com.campus.Campus_Connect.features.honor.dto.response.ProfileHonorsResponse;
import com.campus.Campus_Connect.features.honor.dto.request.UpdateHonorPriorityRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HonorServiceImpl implements HonorService {

    private final EventRegistrationRepository eventRegistrationRepository;
    private final EventTeamRepository eventTeamRepository;
    private final ParticipantDisplayMapper participantDisplayMapper;
    private final HonorItemRepository honorItemRepository;
    private final UserHonorRepository userHonorRepository;
    private final EventValidationService eventValidationService;
    private final EventPermissionService permissionService;
    private final HonorMapper honorMapper;
    private final BadgeEvaluatorService badgeEvaluatorService;
    private final UserRepository userRepository;
    private final HonorPointsRepository honorPointsRepository;

    @Override
    public ApiResponse<MedalsResponse> getEventMedals(
            Integer eventId
    ) {

        eventValidationService.getEvent(eventId);

        permissionService.requireCreator(eventId);

        MedalResponse gold =
                buildMedal(
                        eventId,
                        MedalType.GOLD
                );

        MedalResponse silver =
                buildMedal(
                        eventId,
                        MedalType.SILVER
                );

        MedalResponse bronze =
                buildMedal(
                        eventId,
                        MedalType.BRONZE
                );

        int awardedCount = 0;

        if (gold.getAwarded()) awardedCount++;
        if (silver.getAwarded()) awardedCount++;
        if (bronze.getAwarded()) awardedCount++;

        MedalsResponse response =
                MedalsResponse.builder()
                        .gold(gold)
                        .silver(silver)
                        .bronze(bronze)
                        .awardedCount(awardedCount)
                        .build();

        return ApiResponse.success(
                response,
                "Medals fetched successfully."
        );
    }

    private MedalResponse buildMedal(
            Integer eventId,
            MedalType medalType
    ) {

        HonorItem honor =
                honorItemRepository
                        .findByEvent_IdAndType(
                                eventId,
                                medalType.toHonorType()
                        )
                        .orElse(null);

        if (honor == null) {

            return MedalResponse.builder()
                    .title(medalType.getTitle())
                    .awarded(false)
                    .recipient(null)
                    .build();
        }

        return honorMapper.toMedalResponse(
                honor,
                userHonorRepository.findAllByHonor_Id(
                        honor.getId()
                ),
                medalType.getTitle()
        );
    }

    @Override
    public ApiResponse<List<MedalCandidateResponse>> getEligibleParticipants(
            Integer eventId
    ) {

        eventValidationService.getEvent(eventId);

        permissionService.requireCreator(eventId);

        List<EventRegistration> registrations =
                eventRegistrationRepository.findByEventId(eventId).stream()
                        .filter(registration -> registration.getStatus() == RegistrationStatus.CONFIRMED)
                        .toList();

        List<HonorItem> honors =
                honorItemRepository.findAllByEventIdAndTypeIn(
                        eventId,
                        medalTypes()
                );

        List<UserHonor> userHonors =
                userHonorRepository.findAllByHonorIn(honors);

        Set<Integer> awardedUserIds =
                userHonors.stream()
                        .map(userHonor ->
                                userHonor.getUser().getId())
                        .collect(Collectors.toSet());

        Set<Integer> processedTeams = new HashSet<>();

        List<MedalCandidateResponse> response =
                new ArrayList<>();

        for (EventRegistration registration : registrations) {

            if (registration.getTeam() == null) {

                addSoloCandidate(
                        registration,
                        awardedUserIds,
                        response
                );

            } else {

                addTeamCandidate(
                        registration,
                        awardedUserIds,
                        processedTeams,
                        response
                );
            }
        }

        return ApiResponse.success(
                response,
                "Eligible participants fetched successfully."
        );
    }

    @Override
    @Transactional
    public ApiResponse<Void> awardMedal(
            Integer eventId,
            AwardMedalRequest request
    ) {

        Event event = eventValidationService.getEvent(eventId);

        permissionService.requireCreator(eventId);

        if (event.getEndTime().isAfter(Instant.now())) {
            throw new BadRequestException(
                    "Medals can only be awarded after the event ends."
            );
        }

        EventRegistration registration =
                eventRegistrationRepository
                        .findByIdAndEventId(
                                request.getRegistrationId(),
                                eventId
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Participant not found."
                                )
                        );

        if (registration.getStatus() != RegistrationStatus.CONFIRMED) {
            throw new BadRequestException(
                    "Only confirmed registrations can receive medals."
            );
        }

        if (honorItemRepository.existsByEventIdAndType(
                eventId,
                request.getMedalType().toHonorType()
        )) {

            throw new BadRequestException(
                    request.getMedalType().getTitle()
                            + " has already been awarded."
            );
        }

        if (registration.getTeam() == null) {

            if (userHonorRepository.existsByUser_IdAndHonor_Event_Id(
                    registration.getUser().getId(),
                    eventId
            )) {

                throw new BadRequestException(
                        "Participant has already received a medal."
                );
            }

        } else {

            List<EventRegistration> members =
                    eventRegistrationRepository.findByEventIdAndTeamId(
                            eventId,
                            registration.getTeam().getId()
                    );

            for (EventRegistration member : members) {

                if (userHonorRepository.existsByUser_IdAndHonor_Event_Id(
                        member.getUser().getId(),
                        eventId
                )) {

                    throw new BadRequestException(
                            "This team has already received a medal."
                    );
                }
            }
        }

        HonorItem honor = createHonorItem(
                event,
                registration,
                request.getMedalType()
        );

        assignUsers(
                registration,
                honor
        );

        return ApiResponse.success(
                null,
                "Medal awarded successfully."
        );
    }

    @Override
    @Transactional
    public ApiResponse<Void> deleteMedal(
            Integer eventId,
            Integer honorId
    ) {

        Event event = eventValidationService.getEvent(eventId);

        permissionService.requireCreator(eventId);

        HonorItem honor =
                honorItemRepository
                        .findByIdAndEvent_IdAndTypeIn(
                                honorId,
                                eventId,
                                medalTypes()
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Medal not found."
                                ));

        List<Integer> recipientIds = userHonorRepository.findUserIdsByHonorId(honorId);
        userHonorRepository.deleteByHonor_Id(
                honorId
        );

        // Re-evaluate current medal totals for users who held this medal.
        recipientIds.stream().distinct()
                .forEach(userId -> badgeEvaluatorService.evaluateCurrentStatistic(userId, StatisticType.MEDALS_WON));

        honorItemRepository.delete(
                honor
        );

        return ApiResponse.success(
                null,
                "Medal removed successfully."
        );
    }

    private void addSoloCandidate(
            EventRegistration registration,
            Set<Integer> awardedUserIds,
            List<MedalCandidateResponse> response
    ) {

        Integer userId = registration.getUser().getId();

        if (awardedUserIds.contains(userId)) {
            return;
        }

        ParticipantDisplayResponse display =
                participantDisplayMapper.toDisplay(
                        registration.getUser()
                );

        response.add(
                MedalCandidateResponse.builder()
                        .registrationId(registration.getId())
                        .userId(userId)
                        .name(display.getName())
                        .courseId(
                                registration.getUser()
                                        .getProfile()
                                        .getCourseId()
                        )
                        .admissionYear(
                                registration.getUser()
                                        .getProfile()
                                        .getAdmissionYear()
                        )
                        .avatarUrl(display.getAvatarUrl())
                        .team(false)
                        .build()
        );
    }

    private void addTeamCandidate(
            EventRegistration registration,
            Set<Integer> awardedUserIds,
            Set<Integer> processedTeams,
            List<MedalCandidateResponse> response
    ) {

        EventTeam team = registration.getTeam();

        if (team == null || team.getId() == null) {
            return;
        }

        if (processedTeams.contains(team.getId())) {
            return;
        }

        processedTeams.add(team.getId());

        boolean alreadyAwarded =
                team.getRegistrations()
                        .stream()
                        .anyMatch(teamRegistration ->
                                awardedUserIds.contains(
                                        teamRegistration.getUser().getId()
                                )
                        );

        if (alreadyAwarded) {
            return;
        }

        response.add(
                MedalCandidateResponse.builder()
                        .registrationId(registration.getId())
                        .userId(null)
                        .name(team.getTeamName())
                        .courseId(null)
                        .admissionYear(null)
                        .avatarUrl(null)
                        .team(true)
                        .build()
        );
    }

    private HonorItem createHonorItem(
            Event event,
            EventRegistration registration,
            MedalType medalType
    ) {

        HonorItem honor =
                HonorItem.builder()
                        .type(medalType.toHonorType())
                        .title(event.getTitle())
                        .subtitle(
                                registration.getTeam() == null
                                        ? "Solo"
                                        : registration.getTeam().getTeamName()
                        )
                        .event(event)
                        .statisticType(null)
                        .build();

        return honorItemRepository.save(
                honor
        );
    }

    private void assignUsers(
            EventRegistration registration,
            HonorItem honor
    ) {

        if (registration.getTeam() == null) {

            saveUserHonor(
                    registration.getUser(),
                    honor
            );

            return;
        }

        List<EventRegistration> members =
                eventRegistrationRepository.findByEventIdAndTeamId(
                        registration.getEvent().getId(),
                        registration.getTeam().getId()
                );

        for (EventRegistration member : members) {

            if (member.getStatus() != RegistrationStatus.CONFIRMED) {
                continue;
            }

            saveUserHonor(
                    member.getUser(),
                    honor
            );
        }
    }

    private void saveUserHonor(
            User user,
            HonorItem honor
    ) {

        UserHonor userHonor =
                UserHonor.builder()
                        .id(
                                new UserHonorId(
                                        user.getId(),
                                        honor.getId()
                                )
                        )
                        .user(user)
                        .honor(honor)
                        .priority(userHonorRepository.findMaxPriorityByUserAndHonorTypes(
                                user.getId(), medalTypes()) + 1)
                        .awardedAt(Instant.now())
                        .build();

        userHonorRepository.save(
                userHonor
        );

        badgeEvaluatorService.evaluateCurrentStatistic(user.getId(), StatisticType.MEDALS_WON);
    }

//    ------------------------------------------------------

    @Override
    public ApiResponse<ProfileHonorsResponse> getMyHonors() {

        User currentUser = SecurityUtils.getCurrentUser();

        return getHonorsForUser(currentUser.getId());
    }

    @Override
    public ApiResponse<ProfileHonorsResponse> getUserHonors(
            Integer userId
    ) {

        userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found.")
                );

        return getHonorsForUser(userId);
    }

    @Override
    @Transactional
    public ApiResponse<Void> updateHonorPriority(
            UpdateHonorPriorityRequest request
    ) {

        User currentUser = SecurityUtils.getCurrentUser();

        UserHonor targetHonor =
                userHonorRepository
                        .findByUser_IdAndHonor_Id(
                                currentUser.getId(),
                                request.getHonorId()
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Honor not found."
                                )
                        );

        HonorType honorType =
                targetHonor.getHonor().getType();

        List<UserHonor> honors = isMedalType(honorType)
                ? userHonorRepository.findByUser_IdAndHonor_TypeInOrderByPriorityAsc(
                        currentUser.getId(), medalTypes())
                : userHonorRepository.findByUser_IdAndHonor_TypeOrderByPriorityAsc(
                        currentUser.getId(), honorType);

        honors.remove(targetHonor);

        int newIndex = request.getPriority() - 1;

        if (newIndex < 0 || newIndex > honors.size()) {
            throw new BadRequestException(
                    "Invalid honor priority."
            );
        }

        honors.add(newIndex, targetHonor);

        for (int i = 0; i < honors.size(); i++) {
            honors.get(i).setPriority(i + 1);
        }

        userHonorRepository.saveAll(honors);

        return ApiResponse.success(
                null,
                "Honor priority updated successfully."
        );
    }

    private ApiResponse<ProfileHonorsResponse> getHonorsForUser(
            Integer userId
    ) {

        List<UserHonor> badges =
                userHonorRepository
                        .findByUser_IdAndHonor_TypeOrderByPriorityAsc(
                                userId,
                                HonorType.BADGE
                        );

        List<UserHonor> medals =
                userHonorRepository.findByUser_IdAndHonor_TypeInOrderByPriorityAsc(
                        userId, medalTypes());

        List<HonorResponse> badgeResponses =
                badges.stream()
                        .map(this::buildHonorResponse)
                        .toList();

        List<HonorResponse> medalResponses =
                medals.stream()
                        .map(this::buildHonorResponse)
                        .toList();

        ProfileHonorsResponse response =
                ProfileHonorsResponse.builder()
                        .honorRank(getHonorRank(userId))
                        .badges(badgeResponses)
                        .medals(medalResponses)
                        .build();

        return ApiResponse.success(
                response,
                "Honors fetched successfully."
        );
    }

    private HonorResponse buildHonorResponse(
            UserHonor userHonor
    ) {

        HonorItem honor = userHonor.getHonor();

        return HonorResponse.builder()
                .honorId(honor.getId())
                .type(honor.getType())
                .title(honor.getTitle())
                .subtitle(honor.getSubtitle())
                .iconUrl(honor.getIconUrl())
                .eventId(
                        honor.getEvent() != null
                                ? honor.getEvent().getId()
                                : null
                )
                .priority(userHonor.getPriority())
                .awardedAt(userHonor.getAwardedAt())
                .build();
    }

    private Integer getHonorRank(Integer userId) {

        long usersWithMorePoints =
                honorPointsRepository.countUsersWithMorePoints(userId);

        return Math.toIntExact(usersWithMorePoints + 1);
    }

    private static List<HonorType> medalTypes() {
        return List.of(HonorType.GOLD, HonorType.SILVER, HonorType.BRONZE);
    }

    private static boolean isMedalType(HonorType type) {
        return type == HonorType.GOLD || type == HonorType.SILVER || type == HonorType.BRONZE;
    }


}
