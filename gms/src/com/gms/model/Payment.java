package com.gms.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Payment {
    private int id;
    private int membershipId;
    private BigDecimal amount;
    private LocalDate paymentDate;
    private Method method = Method.CASH;
    private Status status = Status.PAID;

    private String memberName;
    private String planName;

    public enum Method { CASH, CARD, TRANSFER, ONLINE }
    public enum Status { PAID, PENDING, REFUNDED }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getMembershipId() { return membershipId; }
    public void setMembershipId(int membershipId) { this.membershipId = membershipId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public LocalDate getPaymentDate() { return paymentDate; }
    public void setPaymentDate(LocalDate paymentDate) { this.paymentDate = paymentDate; }

    public Method getMethod() { return method; }
    public void setMethod(Method method) { this.method = method; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }

    public String getPlanName() { return planName; }
    public void setPlanName(String planName) { this.planName = planName; }
}
