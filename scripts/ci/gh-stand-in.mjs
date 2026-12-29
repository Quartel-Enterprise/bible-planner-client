// A stand-in for gh, for the tests of the scripts that ask GitHub: no test reaches it.
//
// It logs the call, then answers from the JSON object of GH_ANSWERS: `gh api <path>` by its path, any other command by
// its first two words. `--jq` goes through jq, as gh's own filter does. A request with no answer stored fails, as one
// GitHub refuses does; any other command with none does nothing, and the log tells it was made. A key listed in
// GH_FAILS fails whatever is stored for it.
export const GH = [
  "#!/usr/bin/env bash",
  "printf '%s\\n' \"$*\" >> \"$GH_LOG\"",
  'key="$1 $2"',
  'filter=""',
  'args=("$@")',
  "for ((i = 0; i < ${#args[@]}; i++)); do",
  '  case "${args[i]}" in',
  "    --jq) filter=${args[i + 1]}; i=$((i + 1)) ;;",
  "    -H | --method | -f | -F | --json | --state | --label | --limit | --body) i=$((i + 1)) ;;",
  "    --*) ;;",
  '    *) if [ "$1" = api ] && [ "${args[i]}" != api ]; then key=${args[i]}; fi ;;',
  "  esac",
  "done",
  'if [[ ",${GH_FAILS:-}," == *",$key,"* ]]; then',
  '  echo "gh: $key failed" >&2',
  "  exit 1",
  "fi",
  "if ! answer=$(jq -e -c --arg key \"$key\" 'if has($key) then .[$key] else empty end' \"$GH_ANSWERS\"); then",
  '  if [ "$1" = api ]; then',
  '    echo "gh: no answer for $key" >&2',
  "    exit 1",
  "  fi",
  "  exit 0",
  "fi",
  'if [ -n "$filter" ]; then',
  '  jq -r "$filter" <<< "$answer"',
  "elif [ \"$(jq -r type <<< \"$answer\")\" = string ]; then",
  '  jq -r . <<< "$answer"',
  "else",
  "  printf '%s\\n' \"$answer\"",
  "fi",
  "",
].join("\n");
