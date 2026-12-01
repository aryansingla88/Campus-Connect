package com.campus.Campus_Connect.features.honor.service;

import com.campus.Campus_Connect.features.honor.entity.HonorItem;
import com.campus.Campus_Connect.features.honor.enums.HonorType;
import com.campus.Campus_Connect.features.honor.enums.StatisticType;
import com.campus.Campus_Connect.features.honor.repository.HonorItemRepository;
import com.campus.Campus_Connect.features.honor.repository.UserHonorRepository;
import com.campus.Campus_Connect.features.connection.entity.ConnectionStatus;
import com.campus.Campus_Connect.features.connection.repository.ConnectionRepository;
import com.campus.Campus_Connect.features.club.entity.enums.ClubMemberStatus;
import com.campus.Campus_Connect.features.club.repository.ClubMemberRepository;
import com.campus.Campus_Connect.features.event.entity.enums.ApprovalStatus;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.registration.entity.enums.RegistrationStatus;
import com.campus.Campus_Connect.features.registration.repository.EventRegistrationRepository;
import com.campus.Campus_Connect.features.post.repository.CommentRepository;
import com.campus.Campus_Connect.features.post.repository.PostRepository;
import com.campus.Campus_Connect.features.post.repository.PostVoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BadgeEvaluatorService {

    private final HonorItemRepository honorItemRepository;
    private final UserHonorRepository userHonorRepository;
    private final ConnectionRepository connectionRepository;
    private final ClubMemberRepository clubMemberRepository;
    private final EventRepository eventRepository;
    private final EventRegistrationRepository registrationRepository;
    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final PostVoteRepository postVoteRepository;

    @Transactional
    public void evaluateCurrentStatistic(Integer userId, StatisticType statisticType) {
        long currentValue = switch (statisticType) {
            case CONNECTIONS -> connectionRepository.countConnectionsByUserIdAndStatus(userId, ConnectionStatus.CONNECTED);
            case CLUBS -> clubMemberRepository.countByIdUserIdAndMemberStatus(userId, ClubMemberStatus.APPROVED);
            case HOSTED_EVENTS -> eventRepository.countByCreator_IdAndApprovalStatusIn(
                    userId, List.of(ApprovalStatus.VERIFIED, ApprovalStatus.COMPLETED));
            case MEDALS_WON -> userHonorRepository.countByUser_IdAndHonor_TypeIn(userId, List.of(
                    HonorType.GOLD, HonorType.SILVER, HonorType.BRONZE));
            case EVENTS_REGISTERED -> registrationRepository.countByUser_IdAndStatus(userId, RegistrationStatus.CONFIRMED);
            case COMMENTS_POSTED -> commentRepository.countCurrentByCreatorId(userId);
            case POSTS_CREATED -> postRepository.countByCreator_IdAndDeletedAtIsNull(userId);
            case VOTES_CAST -> postVoteRepository.countCurrentByUserId(userId);
        };
        evaluateBadges(userId, statisticType, Math.toIntExact(currentValue));
    }

    public void evaluateBadges(
            Integer userId,
            StatisticType statisticType,
            int currentValue
    ) {

        List<HonorItem> badges =
                honorItemRepository.findByTypeAndStatisticTypeOrderByThresholdAsc(
                        HonorType.BADGE,
                        statisticType
                );

        for (HonorItem badge : badges) {

            if (badge.getThreshold() > currentValue) {
                break;
            }

            userHonorRepository.awardBadgeIfAbsent(userId, badge.getId());
        }
    }
}
