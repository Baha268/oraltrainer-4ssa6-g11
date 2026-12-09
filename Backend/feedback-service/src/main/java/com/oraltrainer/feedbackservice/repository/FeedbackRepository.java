package com.oraltrainer.feedbackservice.repository;

import com.oraltrainer.feedbackservice.entity.Feedback;
import com.oraltrainer.feedbackservice.entity.StatutFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    Optional<Feedback> findByRecordingId(Long recordingId);
    boolean existsByRecordingId(Long recordingId);
    List<Feedback> findByUserId(Long userId);
    List<Feedback> findByStatut(StatutFeedback statut);
    List<Feedback> findByUserIdAndStatut(Long userId, StatutFeedback statut);
}
