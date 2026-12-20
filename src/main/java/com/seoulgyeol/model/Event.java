package com.seoulgyeol.model;

import com.seoulgyeol.util.DateUtil;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 문화행사 (Model). 서울 API 의 한 행이 DTO 변환을 거쳐 이 객체가 되고, DB(events)에 저장된다. */
public class Event {
    private long id;
    private String externalId;
    private String category = "";
    private String district = "";
    private String title;
    private LocalDate startDate;
    private LocalDate endDate;
    private String place = "";
    private String orgName = "";
    private String target = "";
    private String feeText = "";
    private boolean free;
    private String imageUrl;
    private String linkUrl;
    private Double lat;
    private Double lng;
    private String runTime = "";
    private String performer = "";
    private String program = "";
    private String description = "";
    private LocalDateTime syncedAt;

    // ── JSP(EL) 에서 쓰는 파생 값 ──

    /** 진행중 / 예정 / 종료 : ongoing, upcoming, ended */
    public String getStatus() {
        return DateUtil.eventStatus(startDate, endDate, DateUtil.today());
    }

    public String getStatusLabel() {
        switch (getStatus()) {
            case "ended":
                return "종료";
            case "upcoming":
                return "예정";
            default:
                return "진행중";
        }
    }

    /** 2026.12.18 ~ 2027.04.04 (하루짜리 행사는 날짜 하나만) */
    public String getPeriodText() {
        return DateUtil.periodText(startDate, endDate);
    }

    /** 종료까지 남은 일수 (오늘 종료면 0) */
    public long getDaysLeft() {
        return DateUtil.daysBetween(DateUtil.today(), endDate);
    }

    public String getStartDateStr() {
        return startDate == null ? "" : startDate.toString();
    }

    public String getEndDateStr() {
        return endDate == null ? "" : endDate.toString();
    }

    // ── getter / setter ──
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getPlace() { return place; }
    public void setPlace(String place) { this.place = place; }
    public String getOrgName() { return orgName; }
    public void setOrgName(String orgName) { this.orgName = orgName; }
    public String getTarget() { return target; }
    public void setTarget(String target) { this.target = target; }
    public String getFeeText() { return feeText; }
    public void setFeeText(String feeText) { this.feeText = feeText; }
    public boolean isFree() { return free; }
    public void setFree(boolean free) { this.free = free; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getLinkUrl() { return linkUrl; }
    public void setLinkUrl(String linkUrl) { this.linkUrl = linkUrl; }
    public Double getLat() { return lat; }
    public void setLat(Double lat) { this.lat = lat; }
    public Double getLng() { return lng; }
    public void setLng(Double lng) { this.lng = lng; }
    public String getRunTime() { return runTime; }
    public void setRunTime(String runTime) { this.runTime = runTime; }
    public String getPerformer() { return performer; }
    public void setPerformer(String performer) { this.performer = performer; }
    public String getProgram() { return program; }
    public void setProgram(String program) { this.program = program; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDateTime getSyncedAt() { return syncedAt; }
    public void setSyncedAt(LocalDateTime syncedAt) { this.syncedAt = syncedAt; }
}
