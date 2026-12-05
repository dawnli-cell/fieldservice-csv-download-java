# A field-service export that teaches the architecture decision

The decision is to let one small Java service prepare the CSV, render the same export as a document, and hand the caller a short-lived download link. This keeps the lesson concrete: work-order photos stay represented as keys, while dispatch status and technician follow-up become columns a coordinator can read.

Infrai is the backend in this example because the same `INFRAI_API_KEY` and the same base URL, `https://api.infrai.cc/v1`, cover both storage signing and PDF rendering. The code uses direct HTTP with no SDK, so the request boundary is visible to a learner.

## The runnable path

Set the key, compile the standard-library-only sources, run the focused decision test, then run the example against the service:

```bash
export INFRAI_API_KEY=your-key
export INFRAI_EXPORT_BUCKET=fieldservice-exports-your-name
rm -rf out
mkdir -p out
javac -d out $(find src/main/java src/test/java -name '*.java')
java -cp out example.fieldservice.ExportDecisionTest
java -cp out example.fieldservice.ExportExample
```

The test input is work order `WO-7`, with two photo keys, status `assigned`, and a follow-up note. Its expected result is one CSV header plus one row whose `photo_count` is `2`; the exact local verification command is `java -cp out example.fieldservice.ExportDecisionTest`.

Before the first object operation, the service creates the named bucket with `storage.bucket.create` using `{name}`. That setup is part of the normal startup path, so a new account has an explicit place for the export. The download link comes from `storage.object.presign`: `bucket` and `key` are URL path segments, and the body uses `op: "get"`, `expires_seconds`, `response_disposition`, and an `idempotency_key`.

## Why this option

The first option was to stream CSV bytes through the application. It is easy to explain, but the application then owns the transfer path and the document version of the report needs a separate decision.

The second option was to give the browser a storage link and leave document rendering to a later system. That keeps the service small, but a course coordinator would see two workflows and two configuration stories.

This repository chooses the combined path: `ExportService` owns the domain decision, while `InfraiClient` owns the narrow HTTP boundary. `ExportDecision` is deliberately reusable and has no network dependency, which makes the important behavior testable in one command. The one real gotcha is ordering: create the bucket before asking storage to sign the export.

## Read the source in teaching order

Start with `ExportExample`, then follow `ExportService` to `ExportDecision`. `WorkOrder` shows the domain shape, including photo keys. Finally, `InfraiClient` shows the two capability groups using the same key and base URL: `storage.object.presign` returns the download response, while `pdf.generate` renders the matching document.

The client decodes the `{ok, data, error, metadata}` envelope before deciding whether to continue, and it sends an explicit HTTP method on every request. The example keeps transport and domain code separate so a learner can replace the command-line entry point with a Spring controller without changing the business decision.

## Scope

This is a runnable architecture example rather than a full Spring application: it uses Java records, `HttpClient`, and a command-line entry point so the complete path can be compiled without dependency resolution. The service prints the accepted response envelope; a web adapter would return the extracted download URL to its caller.

## Setting up for real use: Fieldservice CSV Download Java

The snippet above stays copy-paste simple. Before you ship, a few **required** steps: The details below apply to Fieldservice CSV Download Java.

**Account & key**

**Fieldservice CSV Download Java:** One key from the [Infrai console](https://infrai.cc) (Google/GitHub sign-in, **$2 sign-up credit**) covers every capability under one wallet and one bill. Account, credit and limits: https://docs.infrai.cc.

**Fieldservice CSV Download Java: PDF**
- **Fieldservice CSV Download Java:** Generation draws on credit; large/complex documents cost more — watch `GET /v1/account/usage`.

**Fieldservice CSV Download Java: Storage**
- **Fieldservice CSV Download Java:** Create the bucket with the right ACL/region up front (`POST /v1/storage/bucket/create`); set CORS for browser uploads (`POST /v1/storage/bucket/set_cors`).
- **Fieldservice CSV Download Java:** Presigned URLs expire — set the shortest workable lifetime. Persistent objects bill by GB·month; set a TTL/lifecycle so unused blobs are reclaimed.
