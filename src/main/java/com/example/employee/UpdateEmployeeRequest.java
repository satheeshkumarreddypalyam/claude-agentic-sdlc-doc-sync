package com.example.employee;

public record UpdateEmployeeRequest(String firstName, String lastName, String email,
        String department, boolean active) {
}
