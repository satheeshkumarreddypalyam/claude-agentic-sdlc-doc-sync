package com.example.employee;

public record CreateEmployeeRequest(String firstName, String lastName, String email,
        String department) {
}
