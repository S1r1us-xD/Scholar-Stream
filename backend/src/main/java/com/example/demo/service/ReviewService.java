package com.example.demo.service;

import com.example.demo.exception.PaperNotFoundException;
import com.example.demo.model.Paper;
import com.example.demo.model.PaperStatus;
import com.example.demo.model.Review;
import com.example.demo.repository.PaperRepository;
import com.example.demo.repository.ReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final PaperRepository paperRepository;

    // Phase 2: server-side notifications (null-guarded, setter-injected).
    @Autowired(required = false)
    private com.example.demo.service.NotificationService notificationService;

    // Phase 3B: immutable audit entries (null-guarded, setter-injected).
    @Autowired(required = false)
    private com.example.demo.service.AuditService auditService;

    public ReviewService(ReviewRepository reviewRepository, PaperRepository paperRepository) {
        this.reviewRepository = reviewRepository;
        this.paperRepository = paperRepository;
    }

    public List<Review> listAll() {
        return reviewRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<Review> listByPaper(Long paperId) {
        return reviewRepository.findByPaperIdOrderByCreatedAtDesc(paperId);
    }

    // Records a reviewer's decision: stores the review AND updates the paper
    // (status + reviewer remark) so every papers page can display the outcome.
    @Transactional
    public Review create(Long paperId, String decision, String remark, String reviewer) {
        if (paperId == null) {
            throw new jakarta.validation.ValidationException("Paper is required");
        }
        if (decision == null || decision.isBlank()) {
            throw new jakarta.validation.ValidationException("Decision is required");
        }
        decision = decision.trim().toUpperCase();
        if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) {
            throw new jakarta.validation.ValidationException("Decision must be APPROVED or REJECTED");
        }
        if (remark == null || remark.trim().isEmpty()) {
            throw new jakarta.validation.ValidationException("Reviewer remark is required");
        }

        Paper paper = paperRepository.findById(paperId)
                .orElseThrow(() -> new PaperNotFoundException("Paper was not found"));

        Review review = new Review();
        review.setPaperId(paperId);
        review.setReviewer(reviewer);
        review.setDecision(decision);
        review.setRemark(remark.trim());
        review.setCreatedAt(LocalDateTime.now());
        reviewRepository.save(review);

        // Mirror the outcome on the paper itself (Phase 1 status workflow).
        paper.setStatus(PaperStatus.valueOf(decision));
        paper.setReviewedBy(reviewer);
        paper.setReviewRemark(remark.trim());
        paperRepository.save(paper);

        // Phase 2: the Author is notified about their own paper's outcome,
        // with the reviewer's remarks included in the message.
        boolean approved = "APPROVED".equals(decision);
        if (notificationService != null) {
            notificationService.notifyUsername(paper.getAuthor(),
                    approved ? com.example.demo.model.NotificationType.PAPER_APPROVED
                            : com.example.demo.model.NotificationType.PAPER_REJECTED,
                    approved ? "Your paper was approved" : "Your paper was rejected",
                    "\"" + paper.getTitle() + "\" was " + decision.toLowerCase() + " by "
                            + reviewer + ". Remark: " + remark.trim(),
                    paperId);
        }
        // Phase 3B: immutable audit entries for the review action and outcome.
        if (auditService != null) {
            auditService.record(com.example.demo.model.AuditActionType.REVIEW_SUBMITTED,
                    reviewer, "REVIEW", paperId,
                    "Review " + decision.toLowerCase() + " with remark by " + reviewer);
            auditService.record(approved ? com.example.demo.model.AuditActionType.PAPER_APPROVED
                            : com.example.demo.model.AuditActionType.PAPER_REJECTED,
                    reviewer, "PAPER", paperId,
                    "Paper " + decision.toLowerCase() + ": " + paper.getTitle());
        }

        return review;
    }

    public void delete(Long id) {
        if (!reviewRepository.existsById(id)) {
            throw new PaperNotFoundException("Review was not found");
        }
        reviewRepository.deleteById(id);
    }
}


