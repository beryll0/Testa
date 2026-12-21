# Testa Runner

## Overview

Testa Runner is a Spring Boot service developed for the Testa project.
Its main purpose is to discover and execute unit tests from an external
Java project and return their results to the Testa backend through a REST API.

The runner works independently from the main Testa application.

## Features

- Automatic discovery of JUnit 5 unit tests
- Execution of individual or multiple tests
- Asynchronous test execution
- Test execution queue
- Unique test and execution IDs
- Test duration and status reporting
- Error messages and stack traces
- Build error detection
- Source code revision tracking
- Local storage of execution results
- API token authentication

## Technologies

- Java 21
- Spring Boot
- Maven
- JUnit 5
- Mockito
- REST API
- JSON

## How It Works

1. The runner creates a working copy of the target Java project.
2. The project is compiled using Maven.
3. The runner discovers available JUnit unit tests.
4. The Testa backend requests the test catalog.
5. The backend sends the selected test IDs to the runner.
6. The runner executes the selected tests in the background.
7. The backend requests the execution results using the execution ID.

Each unit test is identified by its class name and method name.

Example:

`dev.testa.demo.order.OrderTest#newOrderIsPending`

## Project Structure

```text
testa-runner/
├── .mvn/
├── src/
│   ├── main/
│   │   ├── java/
│   │   └── resources/
│   │       ├── worker/
│   │       └── application.properties
│   └── test/
├── .gitignore
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

The worker files are included in the runner resources.
They are copied into the temporary build directory when needed.
The original target project is not modified by this process.

## Configuration

The runner uses environment variables for configuration.

| Variable | Description | Default |
| --- | --- | --- |
| TESTER_PORT | Runner server port | 8081 |
| TESTER_BIND_ADDRESS | Server bind address | 127.0.0.1 |
| TESTA_DEMO_PATH | Path to the target Java project | ../testa-demo-orders |
| TESTER_DATA_PATH | Execution data directory | ./runner-data |
| TESTER_API_TOKEN | API authentication token | Not set |

API tokens should not be stored in source code or committed to GitHub.

## Running Locally

Java 21 or a compatible Java version and internet access for Maven
dependencies are required.

### Windows (PowerShell)

Set the target project path and a local development token:

```powershell
$env:TESTA_DEMO_PATH = "C:\path\to\testa-demo-orders"
$env:TESTER_API_TOKEN = "local-test-token"
```

Start the runner:

```powershell
.\mvnw.cmd spring-boot:run
```

### Linux and macOS

```bash
export TESTA_DEMO_PATH="/path/to/testa-demo-orders"
export TESTER_API_TOKEN="local-test-token"

sh ./mvnw spring-boot:run
```

The runner is available locally at:

```text
http://localhost:8081
```

The example token is only for local development.

## API Endpoints

| Method | Endpoint | Description |
| --- | --- | --- |
| GET | /api/v1/catalog | Returns the available unit tests |
| POST | /api/v1/executions | Starts a new test execution |
| GET | /api/v1/executions/{executionId} | Returns execution status and results |

API requests must include the authentication token in the Authorization
header.

```http
Authorization: Bearer <API_TOKEN>
```

### Get Test Catalog

```http
GET /api/v1/catalog
```

The catalog contains the available test IDs, test names, descriptions,
source code revision and build status.

### Start Test Execution

```http
POST /api/v1/executions
Content-Type: application/json
```

Example request:

```json
{
  "requestId": "550e8400-e29b-41d4-a716-446655440000",
  "testIds": [
    "dev.testa.demo.order.OrderTest#newOrderIsPending",
    "dev.testa.demo.product.ProductTest#cannotDecreaseBelowZero"
  ]
}
```

The runner returns an execution ID which can be used to request
the results.

### Get Execution Results

```http
GET /api/v1/executions/{executionId}
```

The response includes the execution status, build status, start time,
finish time, duration and individual test results.

Each test result contains:

- Test ID
- Test status
- Execution duration
- Error message
- Stack trace

Error messages and stack traces help users understand why a test failed.

## Build Statuses

| Status | Description |
| --- | --- |
| BUILDING | The target project is being prepared and compiled |
| READY | The project is ready for test execution |
| BUILD_FAILED | The project could not be compiled |

## Test Statuses

| Status | Description |
| --- | --- |
| PASSED | The test completed successfully |
| FAILED | A test assertion failed |
| ERROR | An unexpected error occurred |
| SKIPPED | The test was skipped |

A completed execution does not always mean that all tests passed.
The result of each test should be checked separately.

## Asynchronous Execution

Tests are executed in the background so that the backend does not need
to wait for the entire execution to finish during the initial request.

The runner processes one execution at a time and supports a queue
of up to ten waiting executions.

The backend can check the execution status using the execution ID.

## Data Storage

Execution results are stored locally in the runner-data directory.

A database is not required for the runner.

Generated files, build files and execution data are excluded from
version control.

## Testa Backend Integration

The Testa backend communicates with the runner through REST API endpoints.

The backend requires the following environment variables:

```text
TESTER_BASE_URL
TESTER_API_TOKEN
```

The base URL must point to the running runner service.
Both the backend and the runner must use the same API token.

The backend is responsible for managing requirements, test cases,
test scenarios and presenting test results to users.

The runner is only responsible for discovering and executing unit tests
and returning their results.

## Running Runner Tests

The runner also contains its own automated tests.

On Windows:

```powershell
.\mvnw.cmd clean test
```

On Linux and macOS:

```bash
sh ./mvnw clean test
```

## Testing and Validation

The runner has been tested with the Testa Demo Orders project.

The following operations were checked during local development:

- Unit test discovery
- Single test execution
- Multiple test execution
- Successful test results
- Failed assertions
- Unexpected test errors
- Compilation errors
- Execution queue
- Execution result storage
- API authentication

## Current Limitations

- The runner currently supports Maven-based Java projects.
- Test discovery focuses on standard JUnit unit test methods.
- Parameterized and dynamic tests are not currently included.
- Only one execution is processed at a time.
- The target project must be available to the runner.
- Live deployment and full backend integration require additional
  environment configuration.

## Project Information

This service was developed as part of the CENG413 Testa term project.