# Employee Dashboard - API Reference

## Base URL
```
http://localhost:8082/api
```

## Authentication
All endpoints require Bearer token authentication via OAuth2/JWT:
```
Authorization: Bearer {jwt_token}
```

## Response Format

### Success Response (200 OK)
```json
{
  "status": "success",
  "data": { /* response data */ },
  "timestamp": "2024-01-15T10:30:00Z"
}
```

### Error Response
```json
{
  "timestamp": "2024-01-15T10:30:00Z",
  "status": 400,
  "error": "BAD_REQUEST",
  "message": "Validation failed",
  "details": [
    {
      "field": "email",
      "message": "Invalid email format"
    }
  ],
  "path": "/api/employees",
  "traceId": "a4029c2de3e47c1a"
}
```

## HTTP Status Codes
| Code | Meaning |
|------|---------|
| 200 | OK |
| 201 | Created |
| 204 | No Content |
| 400 | Bad Request |
| 401 | Unauthorized |
| 403 | Forbidden |
| 404 | Not Found |
| 409 | Conflict |
| 500 | Internal Server Error |
| 503 | Service Unavailable |

---

## Endpoints

### Health & System

#### Get Application Health
```http
GET /actuator/health
```

**Response:**
```json
{
  "status": "UP",
  "components": {
    "db": {
      "status": "UP"
    },
    "redis": {
      "status": "UP"
    }
  }
}
```

---

#### Get Application Metrics
```http
GET /actuator/metrics
```

**Response:**
```json
{
  "names": [
    "jvm.memory.used",
    "system.cpu.usage",
    "http.server.requests",
    "cache.gets"
  ]
}
```

---

#### Get Prometheus Metrics
```http
GET /actuator/prometheus
```

**Response:** Prometheus-format metrics

---

### Employees

#### List All Employees
```http
GET /employees
```

**Query Parameters:**
| Parameter | Type | Default | Description |
|-----------|------|---------|-------------|
| page | integer | 0 | Page number (0-indexed) |
| size | integer | 20 | Results per page |
| sort | string | id,desc | Sort field and direction |
| status | string | ACTIVE | Filter by status |
| department | string | - | Filter by department |

**Example:**
```bash
curl -H "Authorization: Bearer $JWT_TOKEN" \
  "http://localhost:8082/api/employees?page=0&size=10&department=Engineering"
```

**Response:**
```json
{
  "status": "success",
  "data": {
    "content": [
      {
        "id": 1,
        "firstName": "John",
        "lastName": "Doe",
        "email": "john.doe@example.com",
        "department": "Engineering",
        "position": "Senior Developer",
        "hireDate": "2020-01-15",
        "salary": 120000,
        "status": "ACTIVE",
        "createdAt": "2024-01-10T10:00:00Z",
        "updatedAt": "2024-01-15T15:30:00Z"
      }
    ],
    "pageable": {
      "pageNumber": 0,
      "pageSize": 10,
      "totalElements": 50,
      "totalPages": 5
    }
  }
}
```

---

#### Get Employee by ID
```http
GET /employees/{id}
```

**Parameters:**
- `id` (path, required): Employee ID

**Example:**
```bash
curl -H "Authorization: Bearer $JWT_TOKEN" \
  http://localhost:8082/api/employees/1
```

**Response:**
```json
{
  "status": "success",
  "data": {
    "id": 1,
    "firstName": "John",
    "lastName": "Doe",
    "email": "john.doe@example.com",
    "department": "Engineering",
    "position": "Senior Developer",
    "hireDate": "2020-01-15",
    "salary": 120000,
    "status": "ACTIVE",
    "createdAt": "2024-01-10T10:00:00Z",
    "updatedAt": "2024-01-15T15:30:00Z"
  }
}
```

**Error:**
```json
{
  "timestamp": "2024-01-15T10:30:00Z",
  "status": 404,
  "error": "NOT_FOUND",
  "message": "Employee with ID 999 not found"
}
```

---

#### Create Employee
```http
POST /employees
Content-Type: application/json
Authorization: Bearer {jwt_token}
```

**Required Scopes:** `EMPLOYEE_WRITE`

**Request Body:**
```json
{
  "firstName": "Jane",
  "lastName": "Smith",
  "email": "jane.smith@example.com",
  "department": "Sales",
  "position": "Sales Manager",
  "hireDate": "2024-01-01",
  "salary": 95000,
  "status": "ACTIVE"
}
```

**Example:**
```bash
curl -X POST http://localhost:8082/api/employees \
  -H "Authorization: Bearer $JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "Jane",
    "lastName": "Smith",
    "email": "jane.smith@example.com",
    "department": "Sales",
    "position": "Sales Manager",
    "hireDate": "2024-01-01",
    "salary": 95000
  }'
```

**Response (201 Created):**
```json
{
  "status": "success",
  "data": {
    "id": 51,
    "firstName": "Jane",
    "lastName": "Smith",
    "email": "jane.smith@example.com",
    "department": "Sales",
    "position": "Sales Manager",
    "hireDate": "2024-01-01",
    "salary": 95000,
    "status": "ACTIVE",
    "createdAt": "2024-01-15T10:30:00Z",
    "updatedAt": "2024-01-15T10:30:00Z"
  }
}
```

---

#### Update Employee
```http
PUT /employees/{id}
Content-Type: application/json
Authorization: Bearer {jwt_token}
```

**Required Scopes:** `EMPLOYEE_WRITE`

**Parameters:**
- `id` (path, required): Employee ID

**Request Body:**
```json
{
  "firstName": "Jane",
  "lastName": "Smith",
  "position": "Senior Sales Manager",
  "salary": 105000
}
```

**Example:**
```bash
curl -X PUT http://localhost:8082/api/employees/1 \
  -H "Authorization: Bearer $JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "position": "Senior Sales Manager",
    "salary": 105000
  }'
```

**Response (200 OK):**
```json
{
  "status": "success",
  "data": {
    "id": 1,
    "firstName": "Jane",
    "lastName": "Smith",
    "email": "jane.smith@example.com",
    "department": "Sales",
    "position": "Senior Sales Manager",
    "hireDate": "2024-01-01",
    "salary": 105000,
    "status": "ACTIVE",
    "createdAt": "2024-01-10T10:00:00Z",
    "updatedAt": "2024-01-15T10:30:00Z"
  }
}
```

---

#### Delete Employee
```http
DELETE /employees/{id}
Authorization: Bearer {jwt_token}
```

**Required Scopes:** `EMPLOYEE_DELETE`

**Parameters:**
- `id` (path, required): Employee ID

**Example:**
```bash
curl -X DELETE http://localhost:8082/api/employees/1 \
  -H "Authorization: Bearer $JWT_TOKEN"
```

**Response (204 No Content):**
```
(empty body)
```

---

### Reports

#### Generate Employee Report (PDF)
```http
GET /employees/{id}/report
Authorization: Bearer {jwt_token}
```

**Required Scopes:** `REPORT_GENERATE`

**Parameters:**
- `id` (path, required): Employee ID

**Query Parameters:**
| Parameter | Type | Description |
|-----------|------|-------------|
| format | string | Report format (PDF, HTML). Default: PDF |
| includeHistory | boolean | Include historical data. Default: false |

**Example:**
```bash
curl -H "Authorization: Bearer $JWT_TOKEN" \
  "http://localhost:8082/api/employees/1/report?format=PDF" \
  -o employee_report.pdf
```

**Response:**
```
Content-Type: application/pdf
Content-Disposition: attachment; filename=employee_report_1.pdf

(binary PDF content)
```

---

#### Generate Department Report
```http
GET /reports/department/{department}
Authorization: Bearer {jwt_token}
```

**Required Scopes:** `REPORT_GENERATE`

**Parameters:**
- `department` (path, required): Department name

**Query Parameters:**
| Parameter | Type | Description |
|-----------|------|-------------|
| format | string | Report format (PDF, Excel). Default: PDF |
| startDate | string | Report period start (ISO 8601). Optional |
| endDate | string | Report period end (ISO 8601). Optional |

**Example:**
```bash
curl -H "Authorization: Bearer $JWT_TOKEN" \
  "http://localhost:8082/api/reports/department/Engineering?format=PDF" \
  -o department_report.pdf
```

**Response:**
```
Content-Type: application/pdf
Content-Disposition: attachment; filename=Engineering_report.pdf

(binary PDF content)
```

---

## Error Codes

### Common Error Responses

#### Validation Error (400)
```json
{
  "timestamp": "2024-01-15T10:30:00Z",
  "status": 400,
  "error": "VALIDATION_FAILED",
  "message": "Input validation failed",
  "details": [
    {
      "field": "email",
      "message": "Invalid email format"
    },
    {
      "field": "salary",
      "message": "Salary must be greater than 0"
    }
  ]
}
```

#### Unauthorized (401)
```json
{
  "timestamp": "2024-01-15T10:30:00Z",
  "status": 401,
  "error": "UNAUTHORIZED",
  "message": "Invalid or expired JWT token"
}
```

#### Forbidden (403)
```json
{
  "timestamp": "2024-01-15T10:30:00Z",
  "status": 403,
  "error": "FORBIDDEN",
  "message": "Insufficient permissions. Required scope: EMPLOYEE_WRITE"
}
```

#### Not Found (404)
```json
{
  "timestamp": "2024-01-15T10:30:00Z",
  "status": 404,
  "error": "NOT_FOUND",
  "message": "Employee with ID 999 not found"
}
```

#### Conflict (409)
```json
{
  "timestamp": "2024-01-15T10:30:00Z",
  "status": 409,
  "error": "CONFLICT",
  "message": "Employee with email john@example.com already exists"
}
```

#### Internal Server Error (500)
```json
{
  "timestamp": "2024-01-15T10:30:00Z",
  "status": 500,
  "error": "INTERNAL_SERVER_ERROR",
  "message": "An unexpected error occurred. Please contact support.",
  "traceId": "a4029c2de3e47c1a"
}
```

---

## Authentication Examples

### Using JWT Token
```bash
# 1. Get token from OAuth2 provider
TOKEN=$(curl -X POST https://auth-provider/oauth/token \
  -d "client_id=YOUR_CLIENT_ID&client_secret=YOUR_CLIENT_SECRET&grant_type=client_credentials" \
  -s | jq -r '.access_token')

# 2. Use token in API call
curl -H "Authorization: Bearer $TOKEN" \
  http://localhost:8082/api/employees
```

### Using cURL with Bearer Token
```bash
curl -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..." \
  http://localhost:8082/api/employees
```

### Using JavaScript/Fetch
```javascript
fetch('http://localhost:8082/api/employees', {
  method: 'GET',
  headers: {
    'Authorization': `Bearer ${jwtToken}`,
    'Content-Type': 'application/json'
  }
})
.then(response => response.json())
.then(data => console.log(data))
.catch(error => console.error('Error:', error));
```

---

## Pagination

All list endpoints support pagination using `page` and `size` parameters:

```bash
# Get page 2 with 25 items per page
curl -H "Authorization: Bearer $JWT_TOKEN" \
  "http://localhost:8082/api/employees?page=1&size=25"
```

**Pagination Response:**
```json
{
  "status": "success",
  "data": {
    "content": [ /* employee objects */ ],
    "pageable": {
      "pageNumber": 1,
      "pageSize": 25,
      "totalElements": 150,
      "totalPages": 6,
      "hasNext": true,
      "hasPrevious": true
    }
  }
}
```

---

## Sorting

Control sort order with the `sort` parameter:

```bash
# Sort by lastName ascending
curl -H "Authorization: Bearer $JWT_TOKEN" \
  "http://localhost:8082/api/employees?sort=lastName,asc"

# Multiple sort fields
curl -H "Authorization: Bearer $JWT_TOKEN" \
  "http://localhost:8082/api/employees?sort=department,asc&sort=lastName,asc"
```

---

## Filtering

Use query parameters to filter results:

```bash
# Filter by status
curl -H "Authorization: Bearer $JWT_TOKEN" \
  "http://localhost:8082/api/employees?status=ACTIVE"

# Filter by department and status
curl -H "Authorization: Bearer $JWT_TOKEN" \
  "http://localhost:8082/api/employees?department=Engineering&status=ACTIVE"
```

---

## Rate Limiting

API endpoints are rate-limited. Check headers for limit info:

```
X-RateLimit-Limit: 1000
X-RateLimit-Remaining: 999
X-RateLimit-Reset: 1705319400
```

---

## API Versioning

Current API Version: `v1`

Future versions will use versioning in the path:
- `/api/v1/employees`
- `/api/v2/employees`

---

## Webhooks (Optional Feature)

Subscribe to events for automated updates:

```bash
POST /webhooks/subscribe
{
  "url": "https://your-app.com/webhook",
  "events": ["employee.created", "employee.updated", "employee.deleted"]
}
```

---

## Testing with cURL

### Get all employees
```bash
curl -H "Authorization: Bearer $JWT_TOKEN" \
  http://localhost:8082/api/employees
```

### Get specific employee
```bash
curl -H "Authorization: Bearer $JWT_TOKEN" \
  http://localhost:8082/api/employees/1
```

### Create employee
```bash
curl -X POST http://localhost:8082/api/employees \
  -H "Authorization: Bearer $JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"firstName":"John","lastName":"Doe","email":"john@example.com","department":"Engineering","position":"Developer","salary":90000}'
```

### Update employee
```bash
curl -X PUT http://localhost:8082/api/employees/1 \
  -H "Authorization: Bearer $JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"position":"Senior Developer","salary":100000}'
```

### Delete employee
```bash
curl -X DELETE http://localhost:8082/api/employees/1 \
  -H "Authorization: Bearer $JWT_TOKEN"
```

### Download PDF report
```bash
curl -H "Authorization: Bearer $JWT_TOKEN" \
  http://localhost:8082/api/employees/1/report \
  -o employee_report.pdf
```

---

## SDK Clients

Automatically generated SDKs are available for:
- JavaScript/TypeScript (`npm install employee-dashboard-js`)
- Python (`pip install employee-dashboard-python`)
- Java (`maven dependency`)
- Go (`go get github.com/...`)

---

**Last Updated:** 2024-01-15
**API Version:** 1.0.0
