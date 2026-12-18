# Resource Freshness Proof of Concept

Proof of concept for data freshness labeling (Fresh/Aging/Stale) in the
Community Resource Finder emergency resource system.

## What it does
Labels a resource listing based on how long ago it was updated and
whether the system is in normal or active emergency mode.

| Mode | Aging begins | Stale begins |
|---|---|---|
| Normal | 2 hours | 4 hours |
| Active emergency | 30 minutes | 1 hour |

A missing timestamp is labeled Stale. A future timestamp is labeled
Fresh and logs a "Clock problem" warning.

## How to run
Requires a JDK (version 17 or newer).

    javac ResourceFreshness.java ResourceFreshnessTest.java
    java ResourceFreshnessTest

Expected output ends with: 13 checks passed.

## Limitations
This tests only the labeling rule. It does not include the database,
the scheduled stale check, provider reminders, or notifications. The
caller supplies the mode and timestamps, and one limit is used for
all resource types.
