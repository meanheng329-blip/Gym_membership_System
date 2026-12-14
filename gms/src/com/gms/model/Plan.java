package com.gms.model;

import java.math.BigDecimal;

public class Plan {
    private int id;
    private String name;
    private int durationMonths;
    private BigDecimal price;
    private String description;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getDurationMonths() { return durationMonths; }
    public void setDurationMonths(int durationMonths) { this.durationMonths = durationMonths; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    @Override public String toString() {
        return name + " \u2014 " + durationMonths + " mo \u2014 $" + price;
    }
}
