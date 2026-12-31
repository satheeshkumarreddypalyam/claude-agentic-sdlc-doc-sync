package com.example.employee;

import java.util.List;

public record EmployeeResponse(long id, String firstName, String lastName, String email,
        String department, boolean active, List<Skill> skills) {
}
