package com.seoulgyeol.model;

import java.time.LocalDateTime;

/** 관심 행사(찜) 한 건. 목록 화면용으로 행사 정보(event)를 함께 담는다. */
public class Favorite {
    private long id;
    private long userId;
    private long eventId;
    private LocalDateTime createdAt;
    private Event event;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public long getEventId() { return eventId; }
    public void setEventId(long eventId) { this.eventId = eventId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }
}
