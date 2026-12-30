package com.example.employee;

import static com.example.docsync.HttpMethod.DELETE;
import static com.example.docsync.HttpMethod.GET;
import static com.example.docsync.HttpMethod.POST;
import static com.example.docsync.HttpMethod.PUT;
import static com.example.docsync.ParamIn.PATH;
import static com.example.docsync.ParamIn.QUERY;
import static com.example.docsync.ParamType.BOOLEAN;
import static com.example.docsync.ParamType.LONG;
import static com.example.docsync.ParamType.STRING;

import com.example.docsync.ApiEndpoint;
import com.example.docsync.ApiParam;
import java.util.List;

public interface EmployeeApi {

    @ApiEndpoint(method = GET, path = "/employees", description = "List employees",
        params = {
            @ApiParam(name = "department", in = QUERY, type = STRING, required = false),
            @ApiParam(name = "active", in = QUERY, type = BOOLEAN, required = false)},
        response = EmployeeResponse.class, responseList = true, status = {200})
    List<EmployeeResponse> list(String department, Boolean active);

    @ApiEndpoint(method = GET, path = "/employees/{id}", description = "Get one employee",
        params = @ApiParam(name = "id", in = PATH, type = LONG, required = true),
        response = EmployeeResponse.class, status = {200, 404})
    EmployeeResponse getById(long id);

    @ApiEndpoint(method = POST, path = "/employees", description = "Create an employee",
        request = CreateEmployeeRequest.class,
        response = EmployeeResponse.class, status = {201, 400})
    EmployeeResponse create(CreateEmployeeRequest request);

    @ApiEndpoint(method = PUT, path = "/employees/{id}", description = "Update an employee",
        params = @ApiParam(name = "id", in = PATH, type = LONG, required = true),
        request = UpdateEmployeeRequest.class,
        response = EmployeeResponse.class, status = {200, 400, 404})
    EmployeeResponse update(long id, UpdateEmployeeRequest request);

    @ApiEndpoint(method = DELETE, path = "/employees/{id}", description = "Delete an employee",
        params = @ApiParam(name = "id", in = PATH, type = LONG, required = true),
        status = {204, 404})
    void delete(long id);
}
