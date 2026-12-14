package com.gms.model;

import java.time.LocalDateTime;

public class Booking {
    private int id;
    private int memberId;
    private int classId;
    private LocalDateTime bookingDate;
    private Status status = Status.BOOKED;

    // populated by joins, not stored
    private String memberName;
    private String className;
    private LocalDateTime classTime;
    private String trainerName;

    public enum Status { BOOKED, ATTENDED, CANCELLED }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getMemberId() { return memberId; }
    public void setMemberId(int memberId) { this.memberId = memberId; }

    public int getClassId() { return classId; }
    public void setClassId(int classId) { this.classId = classId; }

    public LocalDateTime getBookingDate() { return bookingDate; }
    public void setBookingDate(LocalDateTime bookingDate) { this.bookingDate = bookingDate; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public LocalDateTime getClassTime() { return classTime; }
    public void setClassTime(LocalDateTime classTime) { this.classTime = classTime; }

    public String getTrainerName() { return trainerName == null ? "\u2014" : trainerName; }
    public void setTrainerName(String trainerName) { this.trainerName = trainerName; }

    public boolean isUpcoming() {
        return classTime != null && classTime.isAfter(LocalDateTime.now())
                && status == Status.BOOKED;
    }
}
