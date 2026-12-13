#!/usr/bin/env bash
# Download every Fabric port's Gradle dependencies into GRADLE_USER_HOME without compiling, for the
# cloud environment's setup script (scripts/cloud-setup.sh). Maven Central answers bursts of requests
# from the shared cloud address with 429 Too Many Requests, so failed downloads are retried.
#
# Usage: scripts/warm-gradle-cache.sh [seconds] [lanes]
# Stops starting new work once the time budget (default 180 s) is spent and kills a build that runs
# past it: the environment snapshot is kept only when setup finishes in about five minutes.
# The first port runs alone and fetches what every port shares (the Gradle distribution, Minecraft,
# Loom, Fabric API). The others follow in priority order, base builds before the GameTest add-on
# variants (-PwithX), so a cut-off loses the least. Always exits 0; what was downloaded stays cached
# either way.
#
# lanes (default 1) runs the other ports in that many parallel lanes, each port's builds in one lane
# so two builds never lock the same project. Three lanes ran correctly but drew far more 429s from
# Maven Central than one, so cloud-setup.sh keeps the default.
set -uo pipefail
repo_root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$repo_root"
budget="${1:-180}"
lanes="${2:-1}"
deadline=$(( $(date +%s) + budget ))
init_script="$repo_root/scripts/gradle/warm-dependencies.init.gradle"
log_dir="${TMPDIR:-/tmp}/mystcraft2-warm-gradle"
mkdir -p "$log_dir"

# Projects in order of priority, and the flag sets AGENTS.md runs their GameTests with.
projects=(
    mods/fluidphysics
    mods/mystcraft/fabric
    mods/jurassicraft/fabric
    mods/advancedgenetics/fabric
    mods/agricraft/fabric
    mods/gridwright/fabric
    mods/buildcraft/fabric
    mods/mekanism/fabric
    mods/projecte/fabric
    mods/extremereactors/fabric
    mods/icbm_port
    mods/metalrender
)
declare -A variants=(
    [mods/mystcraft/fabric]="-PwithItemAlchemy -PwithProjectE"
    [mods/jurassicraft/fabric]="-PwithJade -PwithEmi -PwithItemAlchemy -PwithProjectE"
    [mods/agricraft/fabric]="-PwithEmi -PwithJei -PwithRei -PwithJade -PwithWthit"
    [mods/gridwright/fabric]="-PwithEmi -PwithJei -PwithRei"
    [mods/mekanism/fabric]="-PwithJade -PwithWthit -PwithComputerCraft -PwithJei -PwithTrinkets -PwithGender -PwithFluxNetworks;-PwithPortingLib -PwithCraftTweaker"
    [mods/projecte/fabric]="-PwithMekanism -PwithPortingLib -PwithTrinkets"
    [mods/extremereactors/fabric]="-PwithCompat -PwithMekanism"
    [mods/icbm_port]="-PwithEmi -PwithJei -PwithRei"
)

# warm <project dir> [flags...]: resolve one build, retrying download failures. Returns 1 once the
# time budget is spent.
warm() {
    local project_dir="$1"; shift
    local target="$project_dir${*:+ $*}"
    local log="$log_dir/$(tr -c 'A-Za-z0-9\n' '_' <<<"$target").log"
    local attempt remaining start status blocked delay
    for attempt in 1 2 3; do
        remaining=$(( deadline - $(date +%s) ))
        if (( remaining < 15 )); then
            echo "warm-gradle-cache: time budget spent; skipped: $target"
            return 1
        fi
        start=$(date +%s)
        timeout --kill-after=15 "$remaining" ./scripts/gradle.sh -p "$project_dir" --daemon --quiet \
            --init-script "$init_script" "$@" warmDependencies >"$log" 2>&1
        status=$?
        if (( status == 0 )) && ! grep -q 'warmDependencies failure' "$log"; then
            echo "warm-gradle-cache: $target: ok ($(( $(date +%s) - start ))s)"
            return 0
        fi
        if (( status == 124 || status == 137 )); then
            echo "warm-gradle-cache: time budget spent during: $target"
            return 1
        fi
        # A host the network policy blocks stays blocked: report it instead of retrying.
        blocked="$(grep -oE "GET 'https://[^/']+[^']*'\. Received status code 403[^(]*\(agent proxy" "$log" |
            grep -oE 'https://[^/]+' | sort -u | tr '\n' ' ')"
        if [[ -n "$blocked" ]]; then
            echo "warm-gradle-cache: $target: the network policy blocks ${blocked}(allow it in the environment's network settings), see $log"
            return 0
        fi
        if ! grep -qE ' 429 |Too Many Requests|Connection reset|timed out|Remote host terminated' "$log"; then
            echo "warm-gradle-cache: $target: failed (exit $status), see $log"
            return 0
        fi
        (( attempt < 3 )) || break
        # Maven Central keeps refusing a throttled address for a while: back off 15 s, then 45 s,
        # but never past the deadline, and only when time for another attempt is left after it.
        delay=$(( attempt == 1 ? 15 : 45 ))
        if (( deadline - $(date +%s) - delay < 15 )); then
            echo "warm-gradle-cache: time budget spent; no retry for rate limited: $target"
            return 1
        fi
        echo "warm-gradle-cache: $target: attempt $attempt was rate limited or dropped, retrying"
        sleep "$delay"
    done
    echo "warm-gradle-cache: $target: still rate limited after 3 attempts, see $log"
}

# lane <index>: the projects at 1 + index, 1 + index + lanes, ...: base builds, then their variants.
lane() {
    local i project flags sets
    local mine=()
    for (( i = 1 + $1; i < ${#projects[@]}; i += lanes )); do
        mine+=("${projects[i]}")
    done
    for project in "${mine[@]}"; do
        warm "$project" || return
    done
    for project in "${mine[@]}"; do
        [[ -n "${variants[$project]:-}" ]] || continue
        IFS=';' read -r -a sets <<<"${variants[$project]}"
        for flags in "${sets[@]}"; do
            # shellcheck disable=SC2086 # each set is a list of separate -P flags
            warm "$project" $flags || return
        done
    done
}

if warm "${projects[0]}"; then
    for (( lane_index = 0; lane_index < lanes; lane_index++ )); do
        lane "$lane_index" &
    done
    wait
fi

# Stop the daemons this run started. The wrapper installs Gradle before it handles --stop, so skip it
# when no daemon ever ran (the cut-off may have come mid-download), and give it what is left of the
# budget: between 5 and 20 s.
# The Gradle home scripts/env.sh gives every build run here.
gradle_home="${MYSTCRAFT2_GRADLE_HOME:-$repo_root/.local/gradle}"
if [[ -d "$gradle_home/daemon" ]]; then
    stop_budget=$(( deadline - $(date +%s) ))
    (( stop_budget > 20 )) && stop_budget=20
    (( stop_budget < 5 )) && stop_budget=5
    timeout --kill-after=5 "$stop_budget" ./scripts/gradle.sh --stop >/dev/null 2>&1 || true
fi
exit 0
