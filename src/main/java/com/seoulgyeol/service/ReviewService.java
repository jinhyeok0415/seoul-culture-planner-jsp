package com.seoulgyeol.service;

import com.seoulgyeol.dao.EventDao;
import com.seoulgyeol.dao.ReviewDao;
import com.seoulgyeol.model.Review;
import com.seoulgyeol.util.Validators;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 후기 비즈니스 로직: 별점(1~5)·한줄평(300자) 검증, 행사당 후기 1건, 항상 본인 후기만 다룬다. */
public class ReviewService {
    private final ReviewDao reviewDao;
    private final EventDao eventDao;

    public ReviewService() {
        this(new ReviewDao(), new EventDao());
    }

    public ReviewService(ReviewDao reviewDao, EventDao eventDao) {
        this.reviewDao = reviewDao;
        this.eventDao = eventDao;
    }

    public List<Review> list(long userId) throws SQLException {
        return reviewDao.findByUser(userId);
    }

    public Review get(long userId, long reviewId) throws ResourceNotFoundException, SQLException {
        return reviewDao.findByIdAndUser(reviewId, userId).orElseThrow(() -> new ResourceNotFoundException("후기를 찾을 수 없습니다."));
    }

    public Optional<Review> findForEvent(long userId, long eventId) throws SQLException {
        return reviewDao.findByUserAndEvent(userId, eventId);
    }

    public Review create(long userId, long eventId, Integer rating, String comment)
            throws ValidationException, ResourceNotFoundException, SQLException {
        eventDao.findById(eventId).orElseThrow(() -> new ResourceNotFoundException("행사를 찾을 수 없습니다."));
        validate(rating, comment);
        try {
            long id = reviewDao.insert(userId, eventId, rating, trim(comment));
            return reviewDao.findByIdAndUser(id, userId).orElseThrow(() -> new SQLException("저장한 후기를 다시 읽지 못했습니다."));
        } catch (ReviewDao.DuplicateReviewException e) {
            throw new ValidationException("form", e.getMessage());
        }
    }

    public Review update(long userId, long reviewId, Integer rating, String comment)
            throws ValidationException, ResourceNotFoundException, SQLException {
        get(userId, reviewId); // 본인 후기인지 먼저 확인 (남의 후기면 404)
        validate(rating, comment);
        if (!reviewDao.update(reviewId, userId, rating, trim(comment))) {
            throw new ResourceNotFoundException("후기를 찾을 수 없습니다.");
        }
        return get(userId, reviewId);
    }

    public void delete(long userId, long reviewId) throws ResourceNotFoundException, SQLException {
        if (!reviewDao.delete(reviewId, userId)) {
            throw new ResourceNotFoundException("후기를 찾을 수 없습니다.");
        }
    }

    private static void validate(Integer rating, String comment) throws ValidationException {
        Map<String, String> errors = new LinkedHashMap<>();
        String ratingErr = Validators.rating(rating);
        if (!ratingErr.isEmpty()) {
            errors.put("rating", ratingErr);
        }
        String commentErr = Validators.reviewComment(comment);
        if (!commentErr.isEmpty()) {
            errors.put("comment", commentErr);
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
