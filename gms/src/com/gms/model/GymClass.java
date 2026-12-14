package com.gms.model;

import java.time.LocalDateTime;

public class GymClass {
    private int id;
    private Integer trainerId;
    private String name;
    private int capacity;
    private LocalDateTime scheduleTime;

    private String trainerName;
    private int bookedCount;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public Integer getTrainerId() { return trainerId; }
    public void setTrainerId(Integer trainerId) { this.trainerId = trainerId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }

    public LocalDateTime getScheduleTime() { return scheduleTime; }
    public void setScheduleTime(LocalDateTime scheduleTime) { this.scheduleTime = scheduleTime; }

    public String getTrainerName() { return trainerName == null ? "\u2014 unassigned \u2014" : trainerName; }
    public void setTrainerName(String trainerName) { this.trainerName = trainerName; }

    public int getBookedCount() { return bookedCount; }
    public void setBookedCount(int bookedCount) { this.bookedCount = bookedCount; }

    public int seatsLeft() { return Math.max(0, capacity - bookedCount); }
    public boolean isFull() { return bookedCount >= capacity; }

    @Override public String toString() { return name + " \u00b7 " + scheduleTime; }
}
