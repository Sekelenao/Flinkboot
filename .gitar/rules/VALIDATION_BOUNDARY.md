---
title: "Single Validation Boundary"
description: "Keep configuration validation exclusively in Jakarta Bean Validation and properties validators"
type: check
when: "PRs using or manipulating configuration properties"
actions: "Verify no configuration validation logic or ConfigurationValidationException is added outside Jakarta Bean Validation and properties validators"
---

# Single Validation Boundary

Configuration validation in Flinkboot belongs exclusively to Jakarta Bean Validation and properties validators:

- Downstream components consuming configuration properties must assume those properties have already been validated and must not duplicate validation checks or throw `ConfigurationValidationException`.
- If a user disables or bypasses configuration validation, downstream components do not compensate for unvalidated inputs.
