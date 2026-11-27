# Incident Postmortem Template

- **Incident ID**: `INC-YYYY-MM-DD-01`
- **Date / Time (UTC)**:
- **Duration**:
- **Severity**:
- **Services Affected**:

## Summary
Brief description of what failed, what users/clients observed, and how service was restored.

## Timeline (UTC)
| Time | Event |
|---|---|
| `HH:MM:SS` | Trigger / change deployed |
| `HH:MM:SS` | Alert or probe failure observed |
| `HH:MM:SS` | Mitigation executed (e.g. `kubectl rollout undo`) |
| `HH:MM:SS` | Readiness & smoke checks verified healthy |

## Impact
- Requests affected / error rate (`5xx` or `503` count)
- Whether any committed writes were lost (note: local single-node PostgreSQL has no HA replication)

## Root Cause
Technical explanation of the failure mechanism.

## Remediation & Follow-Up Actions
- [ ] Immediate fix verified
- [ ] Preventive guardrail / CI check / alert rule added
