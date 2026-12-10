# AI agent guidance

This folder contains reusable, repository-level guidance for software
engineering agents.

## Engineering delivery skill

[`skills/reliable-engineering-delivery/SKILL.md`](./skills/reliable-engineering-delivery/SKILL.md)
defines a stack-agnostic workflow for understanding a task, inspecting an
existing project, implementing the smallest complete change, validating it,
and keeping project documentation accurate. It adapts to the repository and
the user's requested technology; it does not prescribe application-specific
business rules.

The root `.github/copilot-instructions.md` points Copilot at this skill.
For other agent tools, register or reference the `SKILL.md` file using that
tool's workspace-skill mechanism. Merely storing a skill file in a custom
folder does not make every agent automatically load it.

Add a new skill here only when it represents reusable guidance with a distinct
purpose. Keep task-specific requirements in the task brief or issue instead.
