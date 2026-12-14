package com.gms.model;

import java.time.Duration;
import java.time.LocalDateTime;

public class Attendance {
    private int id;
    private int memberId;
    private LocalDateTime checkIn;
    private LocalDateTime checkOut;

    private String memberName;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getMemberId() { return memberId; }
    public void setMemberId(int memberId) { this.memberId = memberId; }

    public LocalDateTime getCheckIn() { return checkIn; }
    public void setCheckIn(LocalDateTime checkIn) { this.checkIn = checkIn; }

    public LocalDateTime getCheckOut() { return checkOut; }
    public void setCheckOut(LocalDateTime checkOut) { this.checkOut = checkOut; }

    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }

    public boolean isOnSite() { return checkOut == null; }

    public String durationText() {
        LocalDateTime end = checkOut == null ? LocalDateTime.now() : checkOut;
        Duration d = Duration.between(checkIn, end);
        if (d.isNegative()) return "\u2014";
        return d.toHours() + "h " + (d.toMinutesPart()) + "m";
    }
}
