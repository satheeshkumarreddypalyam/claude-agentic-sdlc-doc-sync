# API Documentation

Generated from the API annotations. Do not edit by hand.

## `GET /employees`

List employees

### Parameters

| Name | In | Type | Required |
|---|---|---|---|
| `department` | query | `String` | no |
| `active` | query | `boolean` | no |

### Request: none

### Response: list of `EmployeeResponse`

| Field | Type |
|---|---|
| `id` | `long` |
| `firstName` | `String` |
| `lastName` | `String` |
| `email` | `String` |
| `department` | `String` |
| `active` | `boolean` |
| `skills` | `List<Skill>` |

#### `Skill`

| Field | Type |
|---|---|
| `name` | `String` |
| `yearsOfExperience` | `int` |

### Status codes

- 200

## `POST /employees`

Create an employee

### Parameters

None

### Request: `CreateEmployeeRequest`

| Field | Type |
|---|---|
| `firstName` | `String` |
| `lastName` | `String` |
| `email` | `String` |
| `department` | `String` |

### Response: `EmployeeResponse`

| Field | Type |
|---|---|
| `id` | `long` |
| `firstName` | `String` |
| `lastName` | `String` |
| `email` | `String` |
| `department` | `String` |
| `active` | `boolean` |
| `skills` | `List<Skill>` |

#### `Skill`

| Field | Type |
|---|---|
| `name` | `String` |
| `yearsOfExperience` | `int` |

### Status codes

- 201
- 400

## `GET /employees/{id}`

Get one employee

### Parameters

| Name | In | Type | Required |
|---|---|---|---|
| `id` | path | `long` | yes |

### Request: none

### Response: `EmployeeResponse`

| Field | Type |
|---|---|
| `id` | `long` |
| `firstName` | `String` |
| `lastName` | `String` |
| `email` | `String` |
| `department` | `String` |
| `active` | `boolean` |
| `skills` | `List<Skill>` |

#### `Skill`

| Field | Type |
|---|---|
| `name` | `String` |
| `yearsOfExperience` | `int` |

### Status codes

- 200
- 404

## `PUT /employees/{id}`

Update an employee

### Parameters

| Name | In | Type | Required |
|---|---|---|---|
| `id` | path | `long` | yes |

### Request: `UpdateEmployeeRequest`

| Field | Type |
|---|---|
| `firstName` | `String` |
| `lastName` | `String` |
| `email` | `String` |
| `department` | `String` |
| `active` | `boolean` |

### Response: `EmployeeResponse`

| Field | Type |
|---|---|
| `id` | `long` |
| `firstName` | `String` |
| `lastName` | `String` |
| `email` | `String` |
| `department` | `String` |
| `active` | `boolean` |
| `skills` | `List<Skill>` |

#### `Skill`

| Field | Type |
|---|---|
| `name` | `String` |
| `yearsOfExperience` | `int` |

### Status codes

- 200
- 400
- 404

## `DELETE /employees/{id}`

Delete an employee

### Parameters

| Name | In | Type | Required |
|---|---|---|---|
| `id` | path | `long` | yes |

### Request: none

### Response: none

### Status codes

- 204
- 404
