// PreToolUse hook: an agent commits on a feature branch, so its work lands through a PR.
import { execFileSync } from "node:child_process";
import { readFileSync } from "node:fs";

const PROTECTED = new Set(["main", "master"]);

const input = JSON.parse(readFileSync(0, "utf8"));
const command = input.tool_input?.command ?? "";
if (!/\bgit\b[^;&|\n]*\bcommit\b/.test(command)) process.exit(0);

let branch;
try {
  branch = execFileSync("git", ["rev-parse", "--abbrev-ref", "HEAD"], {
    cwd: input.cwd || process.cwd(),
    encoding: "utf8",
  }).trim();
} catch {
  process.exit(0);
}

if (PROTECTED.has(branch)) {
  console.error(
    `On ${branch}: create a feature branch first (git switch -c <type>/<topic>), then commit there.`,
  );
  process.exit(2);
}
