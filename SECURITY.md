# Security policy

## Supported version

Security fixes are accepted for the latest released version and the current
default branch.

## Reporting a vulnerability

Please do not report exploitable vulnerabilities in public issues. Use GitHub's
private vulnerability reporting for this repository. Include affected versions,
impact, and reproducible details. Do not include real credentials, private
viewing URLs, or copyrighted media in a report.

Nova Media treats provider manifests as untrusted JSON data, requires HTTPS for
manifest registration, and does not execute provider-supplied code. Playback
URLs are user supplied and should only be used when the user has authorization.
