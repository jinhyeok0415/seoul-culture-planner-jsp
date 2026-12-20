package com.seoulgyeol.model;

import java.time.LocalDateTime;

/** 관람 후기(별점 1~5 + 한줄평) 한 건. */
public class Review {
    private long id;
    private long userId;
    private long eventId;
    private int rating;
    private String comment = "";
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Event event;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public long getEventId() { return eventId; }
    public void setEventId(long eventId) { this.eventId = eventId; }
    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }
}
