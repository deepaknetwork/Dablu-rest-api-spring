package com.dablu.dto;

import java.util.List;
import java.time.LocalDate;
import java.time.LocalTime;
public record Expence(Double amount,
List<UserShare> users,
    String description,
    LocalDate date,
    LocalTime time,
    Long spentBy) {
    
}
