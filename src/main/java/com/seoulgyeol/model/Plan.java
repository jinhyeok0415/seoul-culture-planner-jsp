package com.seoulgyeol.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 내 일정 (Model). 목록 조회 시 행사 정보(event)를 함께 담는다. */
public class Plan {
    public static final String PLANNED = "PLANNED";
    public static final String DONE = "DONE";

    private long id;
    private long userId;
    private long eventId;
    private LocalDate visitDate;
    private String memo = "";
    private String status = PLANNED;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Event event;

    public static boolean isValidStatus(String s) {
        return PLANNED.equals(s) || DONE.equals(s);
    }

    public String getStatusLabel() {
        return DONE.equals(status) ? "다녀옴" : "예정";
    }

    public String getVisitDateStr() {
        return visitDate == null ? "" : visitDate.toString();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public long getEventId() { return eventId; }
    public void setEventId(long eventId) { this.eventId = eventId; }
    public LocalDate getVisitDate() { return visitDate; }
    public void setVisitDate(LocalDate visitDate) { this.visitDate = visitDate; }
    public String getMemo() { return memo; }
    public void setMemo(String memo) { this.memo = memo; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }
}
