# EmailZeno Java SDK

Official Java client for the [EmailZeno](https://emailzeno.com) real-time SMTP email verification API.
Every probe uses `EHLO → MAIL FROM → RCPT TO → QUIT` — no `DATA` is ever sent, so your sender reputation stays clean.

Zero HTTP dependencies (uses the built-in `java.net.http.HttpClient`, JDK 11+), Jackson for JSON, Java 11+.

## Install

### Gradle

```groovy
dependencies {
    implementation 'com.emailzeno:emailzeno:0.1.0'
}
```

### Maven

```xml
<dependency>
    <groupId>com.emailzeno</groupId>
    <artifactId>emailzeno</artifactId>
    <version>0.1.0</version>
</dependency>
```

## Quickstart

```java
import com.emailzeno.EmailZenoClient;
import com.emailzeno.model.VerifyResult;

EmailZenoClient client = EmailZenoClient.builder("ec_live_your_api_key").build();

VerifyResult result = client.verify("someone@example.com");
System.out.println(result.status + " " + result.qualityScore + " " + result.isDeliverable());
```

`result` exposes both EmailZeno fields (`status`, `qualityScore`, `signals`, …) and Emailable-compatible
aliases (`state`, `reason`, `score`, …) as public fields. Use `result.isDeliverable()` / `isRisky()` /
`isValid()` for quick booleans. Fields map to the API's snake_case names automatically (e.g. `smtpCode`
<-> `smtp_code`).

## Bulk verification

Bulk is asynchronous: submit returns a **job handle** (not results). Poll for results.

```java
import com.emailzeno.model.VerifyBulkResponse;
import com.emailzeno.model.JobStatus;
import com.emailzeno.WaitForJobOptions;

import java.util.List;

VerifyBulkResponse job = client.verifyBulk(List.of("a@example.com", "b@example.com"));
// or: client.verifyBulk("a@example.com\nb@example.com"); // CSV string, split SDK-side

if (!job.isTestModeResult()) {
    // live mode: async job handle
    JobStatus finished = client.waitForJob(job.jobId, new WaitForJobOptions().timeoutMs(300_000));
    var page1 = client.getJobResults(finished.id, 1, 50);
    System.out.println(page1.data);
} else {
    // test mode (ec_test_ keys): results are inlined, no jobId
    System.out.println(job.results);
}
```

`emails` accepts a `List<String>` (≤100,000 entries) or a CSV string that the SDK splits before sending —
the server rejects a raw CSV string with a 422.

## Error handling

```java
import com.emailzeno.errors.*;

try {
    client.verify("someone@example.com");
} catch (InsufficientCreditsException e) {
    System.err.println("out of credits: required=" + e.getRequired() + " balance=" + e.getBalance());
} catch (RateLimitException e) {
    System.err.println("rate limited, retry after " + e.getRetryAfter() + "s");
} catch (EmailZenoException e) {
    System.err.println(e.getStatus() + " " + e.getCode() + " " + e.getMessage());
}
```

Exceptions: `AuthenticationException` (401), `InsufficientCreditsException` (402, exposes `getRequired()` /
`getBalance()`), `PermissionException` (403, exposes `getCode()`), `ValidationException` (422, exposes
`getErrors()`), `RateLimitException` (429, exposes `getRetryAfter()`), `ServiceUnavailableException`
(503/504), `EmailZenoTimeoutException`, `ConnectionException` — all extend `EmailZenoException`
(unchecked / `RuntimeException`-based).

> **Retry note:** the SDK auto-retries only idempotent GETs (`429`/`503`/`5xx`, honoring `Retry-After`, up
> to `maxRetries`). `verify` / `verifyBulk` / `autoresponders().pushJob` are **never** auto-retried — they
> charge credits or write to third parties, so a blind retry after a timeout could double-charge or
> duplicate work. Handle their failures yourself.

## Configuration

```java
import java.net.http.HttpClient;

EmailZenoClient client = EmailZenoClient.builder("ec_live_your_api_key")
    .baseUrl("https://app.emailzeno.com/api") // must be https unless allowInsecure(true)
    .timeout(15_000)      // ms, per-request
    .bulkTimeout(60_000)  // ms, for verifyBulk submits
    .maxRetries(2)        // GET-only auto-retry attempts
    .userAgent("my-app/1.0")
    .allowInsecure(false) // set true only for local http:// testing
    .httpClient(HttpClient.newHttpClient()) // optional: inject a custom HttpClient
    .build();
```

## Autoresponders (permission-gated)

Requires an OAuth-connected ESP and the `autoresponders.view` / `autoresponders.push` permissions on the key.

```java
import com.emailzeno.model.*;

var connections = client.autoresponders().listConnections();
var lists = client.autoresponders().listLists(connections.get(0).id);
AutoresponderPush push = client.autoresponders().pushJob(
    job.jobId,
    new AutoresponderPushRequest(connections.get(0).id, lists.get(0).id));
AutoresponderPush status = client.autoresponders().getPush(push.id);
```

`pushJob` is credit/ESP-write-mutating and is never auto-retried.

## Migrating from Emailable

Change the base URL to `https://app.emailzeno.com/api` and use an `ec_live_` key. The response includes
Emailable-style `state` / `reason` / `score` fields, so most code needs no other change.

## Get an API key

Sign up at [emailzeno.com](https://emailzeno.com) → **API & Usage**. Keys are prefixed `ec_live_`
(production) or `ec_test_` (test mode — synthetic results, no credits used, reduced response fields).

## Links

- API docs: https://emailzeno.com/docs
- All SDKs: https://emailzeno.com/docs/sdks
- OpenAPI spec: https://emailzeno.com/openapi.yaml

## License

MIT — see [LICENSE](./LICENSE).
