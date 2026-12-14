package com.gms.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Membership {
    private int id;
    private int memberId;
    private int planId;
    private LocalDate startDate;
    private LocalDate endDate;
    private Status status = Status.ACTIVE;

    // populated by joins, not stored
    private String memberName;
    private String planName;

    public enum Status { ACTIVE, EXPIRED, CANCELLED }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getMemberId() { return memberId; }
    public void setMemberId(int memberId) { this.memberId = memberId; }

    public int getPlanId() { return planId; }
    public void setPlanId(int planId) { this.planId = planId; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }

    public String getPlanName() { return planName; }
    public void setPlanName(String planName) { this.planName = planName; }

    public long daysRemaining() {
        if (endDate == null) return 0;
        return ChronoUnit.DAYS.between(LocalDate.now(), endDate);
    }

    @Override public String toString() {
        return "#" + id + " \u00b7 " + memberName + " \u00b7 " + planName + " (ends " + endDate + ")";
    }
}
